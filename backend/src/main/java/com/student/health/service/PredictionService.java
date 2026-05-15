package com.student.health.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.student.health.common.BusinessException;
import com.student.health.common.ErrorCode;
import com.student.health.domain.entity.HealthRecord;
import com.student.health.domain.entity.PredictionResult;
import com.student.health.domain.entity.StudentInfo;
import com.student.health.dto.ml.MlPredictRequest;
import com.student.health.dto.ml.MlPredictResponse;
import com.student.health.dto.ml.MlRecommendRequest;
import com.student.health.dto.request.PredictionRunRequest;
import com.student.health.mapper.HealthRecordMapper;
import com.student.health.mapper.PredictionResultMapper;
import com.student.health.mapper.StudentInfoMapper;
import com.student.health.vo.PredictionHistoryBarVo;
import com.student.health.vo.PredictionHistoryRowVo;
import com.student.health.vo.PredictionResultVo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PredictionService {

    private static final DateTimeFormatter PERIOD_FMT = DateTimeFormatter.ofPattern("yyyy-MM");

    /** 与 {@link TrendPredictionService#MODEL_TREND_6M} 一致，历史柱只展示体质有氧预测，不含趋势模型行。 */
    private static final String EXCLUDE_TREND_MODEL = TrendPredictionService.MODEL_TREND_6M;

    private final HealthRecordMapper healthRecordMapper;
    private final PredictionResultMapper predictionResultMapper;
    private final StudentInfoMapper studentInfoMapper;
    private final MlBridgeService mlBridgeService;
    private final ObjectMapper objectMapper;

    /**
     * @param mlSnapshot ML 原始响应；非 ML 路径为 null。若存在实测 1000 米秒数，入库标签/指数按实测分档，与 ml 输出可能不同。
     */
    private record AerobicComputation(
            String label,
            BigDecimal score,
            String modelName,
            String modelVersion,
            Double predictedRunSec,
            boolean fromMl,
            MlPredictResponse mlSnapshot
    ) {
    }

    private static MlPredictRequest buildMlRequest(HealthRecord hr, StudentInfo student) {
        int gender = student.getGender() != null ? student.getGender().intValue() : 1;
        Double bmiVal = hr.getBmi() != null ? hr.getBmi().doubleValue() : null;
        return MlPredictRequest.builder()
                .gender(gender)
                .heightCm(hr.getHeightCm().doubleValue())
                .weightKg(hr.getWeightKg().doubleValue())
                .vitalCapacityMl(hr.getVitalCapacityMl())
                .flexStrengthScore(hr.getFlexStrengthScore().doubleValue())
                .speedAgilityScore(hr.getSpeedAgilityScore())
                .bmi(bmiVal)
                .build();
    }

    /**
     * 按单条体测记录计算有氧能力标签与指数（0～1），不写库。
     */
    private AerobicComputation computeAerobicForRecord(HealthRecord hr, StudentInfo student, String requestedModelName) {
        MlPredictRequest mlReq = buildMlRequest(hr, student);
        Optional<MlPredictResponse> mlOpt = mlBridgeService.predict(mlReq);

        String label;
        BigDecimal risk;
        String modelName;
        String modelVersion;
        Double predictedRunSec = null;
        boolean fromMl = mlOpt.isPresent();

        if (fromMl) {
            MlPredictResponse ml = mlOpt.get();
            modelName = ml.getModelName() != null ? ml.getModelName() : "health_model_primary";
            modelVersion = ml.getModelVersion() != null ? ml.getModelVersion() : "1.0.0";
            predictedRunSec = ml.getPredictedRun1000mSeconds();
            /*
             * 随机森林在相近体测特征下常给出相近的「预测 1000 米」，映射后三期全是 0.25。
             * 有实测 1000 米秒数时，入库标签/指数与启发式一致（按实测分档），便于与体测表、柱状图对齐；
             * ML 原始输出写入 probability_json.ml_model_output。
             */
            if (hr.getRun1000mSeconds() != null) {
                int m = hr.getRun1000mSeconds();
                if (m >= 300) {
                    label = "有氧能力_需加强";
                    risk = BigDecimal.valueOf(0.65);
                } else if (m >= 260) {
                    label = "有氧能力_一般";
                    risk = BigDecimal.valueOf(0.45);
                } else {
                    label = "有氧能力_良好";
                    risk = BigDecimal.valueOf(0.25);
                }
                risk = risk.setScale(4, RoundingMode.HALF_UP);
            } else {
                label = ml.getPredictedLabel() != null ? ml.getPredictedLabel() : "有氧能力_一般";
                risk = BigDecimal.valueOf(ml.getPredictedScore() != null ? ml.getPredictedScore() : 0.45)
                        .setScale(4, RoundingMode.HALF_UP);
            }
            return new AerobicComputation(label, risk, modelName, modelVersion, predictedRunSec, true, ml);
        }

        int sec = hr.getRun1000mSeconds() != null ? hr.getRun1000mSeconds() : 300;
        if (sec >= 300) {
            label = "有氧能力_需加强";
            risk = BigDecimal.valueOf(0.65);
        } else if (sec >= 260) {
            label = "有氧能力_一般";
            risk = BigDecimal.valueOf(0.45);
        } else {
            label = "有氧能力_良好";
            risk = BigDecimal.valueOf(0.25);
        }
        risk = risk.setScale(4, RoundingMode.HALF_UP);
        modelName = requestedModelName != null && !requestedModelName.isBlank()
                ? requestedModelName
                : "heuristic_v1";
        modelVersion = "1.0.0";

        return new AerobicComputation(label, risk, modelName, modelVersion, predictedRunSec, false, null);
    }

    /**
     * 优先调用 Python 随机森林预测 1000 米秒数并映射标签与指数；失败则按实测秒数规则；最后触发推荐写入。
     */
    @Transactional
    public PredictionResultVo runPrediction(PredictionRunRequest req) {
        HealthRecord hr;
        if (req.getHealthRecordId() != null) {
            HealthRecord found = healthRecordMapper.selectById(req.getHealthRecordId());
            if (found == null || !found.getStudentId().equals(req.getStudentId())) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "体测记录不存在");
            }
            hr = found;
        } else {
            hr = healthRecordMapper.selectFirstByStudentIdOrderDesc(req.getStudentId());
            if (hr == null) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "无体测记录");
            }
        }

        StudentInfo student = studentInfoMapper.findById(req.getStudentId())
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "学生不存在"));

        long startNs = System.nanoTime();
        AerobicComputation ac = computeAerobicForRecord(hr, student, req.getModelName());

        MlPredictRequest mlReq = buildMlRequest(hr, student);
        int gender = student.getGender() != null ? student.getGender().intValue() : 1;
        Double bmiVal = hr.getBmi() != null ? hr.getBmi().doubleValue() : null;

        String featureVectorJson;
        try {
            featureVectorJson = objectMapper.writeValueAsString(mlReq);
        } catch (Exception e) {
            featureVectorJson = null;
        }

        String probabilityJson;
        try {
            Map<String, Object> prob = new LinkedHashMap<>();
            prob.put("aerobic_index", ac.score().doubleValue());
            prob.put("source", ac.fromMl() ? "ml" : "heuristic");
            if (hr.getRun1000mSeconds() != null) {
                prob.put("measured_run_1000m_seconds", hr.getRun1000mSeconds());
            }
            if (ac.predictedRunSec() != null) {
                prob.put("predicted_run_1000m_seconds", ac.predictedRunSec());
            }
            if (ac.mlSnapshot() != null) {
                MlPredictResponse ml = ac.mlSnapshot();
                Map<String, Object> mlOut = new LinkedHashMap<>();
                mlOut.put("predicted_label", ml.getPredictedLabel());
                mlOut.put("predicted_score", ml.getPredictedScore());
                mlOut.put("predicted_run_1000m_seconds", ml.getPredictedRun1000mSeconds());
                prob.put("ml_model_output", mlOut);
                if (hr.getRun1000mSeconds() != null) {
                    prob.put("stored_label_score_from_measured_run1000m", true);
                }
            }
            probabilityJson = objectMapper.writeValueAsString(prob);
        } catch (Exception e) {
            probabilityJson = "{\"aerobic_index\":" + ac.score().toPlainString() + "}";
        }

        int ms = (int) Math.min((System.nanoTime() - startNs) / 1_000_000L, Integer.MAX_VALUE);

        PredictionResult toSave = PredictionResult.builder()
                .studentId(req.getStudentId())
                .healthRecordId(hr.getId())
                .modelName(ac.modelName())
                .modelVersion(ac.modelVersion())
                .predictedLabel(ac.label())
                .predictedScore(ac.score())
                .probabilityJson(probabilityJson)
                .featureVectorJson(featureVectorJson)
                .status((byte) 1)
                .inferenceMs(ms)
                .build();
        predictionResultMapper.insert(toSave);
        PredictionResult saved = toSave;

        PredictionResultVo vo = toVo(saved);

        Double runSecActual = hr.getRun1000mSeconds() != null ? hr.getRun1000mSeconds().doubleValue() : null;
        final MlRecommendRequest recReq = MlRecommendRequest.builder()
                .studentId(req.getStudentId())
                .predictionId(saved.getId())
                .predictedLabel(ac.label())
                .predictedScore(ac.score().doubleValue())
                .modelName(ac.modelName())
                .modelVersion(ac.modelVersion())
                .bmi(bmiVal)
                .run1000mSeconds(runSecActual)
                .predictedRun1000mSeconds(ac.predictedRunSec())
                .vitalCapacityMl(hr.getVitalCapacityMl())
                .flexStrengthScore(hr.getFlexStrengthScore().doubleValue())
                .speedAgilityScore(hr.getSpeedAgilityScore())
                .gender(gender)
                .saveToDb(true)
                .build();

        /*
         * 必须在事务提交后再调 Python 写 recommendation_results：否则预测行未提交时，
         * 另一连接做 FK 插入可能长时间等待/死锁；补全接口连续多次预测时尤其容易触发 500。
         */
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    mlBridgeService.recommend(recReq);
                }
            });
        } else {
            mlBridgeService.recommend(recReq);
        }

        return vo;
    }

    /**
     * 取该生最近若干条体测（按 measure_date 新→旧截取），按时间升序返回柱数据。
     * 优先用已保存的体质预测；若无且 fillMissing=true，则按当期体测即时推算（不写库）。
     */
    public List<PredictionHistoryBarVo> listHistoryBars(Long studentId, int limit, boolean fillMissing) {
        studentInfoMapper.findById(studentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "学生不存在"));

        List<HealthRecord> all = healthRecordMapper.selectByStudentIdOrderDesc(studentId);
        if (all.isEmpty()) {
            return List.of();
        }

        int n = Math.min(Math.max(limit, 1), 12);
        List<HealthRecord> newestFirst = all.size() <= n ? new ArrayList<>(all) : new ArrayList<>(all.subList(0, n));
        Collections.reverse(newestFirst);

        StudentInfo student = studentInfoMapper.findById(studentId).orElseThrow();

        List<PredictionHistoryBarVo> out = new ArrayList<>();
        for (HealthRecord hr : newestFirst) {
            Optional<PredictionResult> cached = Optional.ofNullable(predictionResultMapper
                    .selectFirstByStudentIdAndHealthRecordIdAndStatusAndModelNameNot(
                            studentId, hr.getId(), (byte) 1, EXCLUDE_TREND_MODEL));

            if (cached.isPresent()) {
                PredictionResult p = cached.get();
                out.add(PredictionHistoryBarVo.builder()
                        .periodLabel(hr.getMeasureDate() != null ? hr.getMeasureDate().format(PERIOD_FMT) : "—")
                        .measureDate(hr.getMeasureDate())
                        .indexValue(p.getPredictedScore() != null ? p.getPredictedScore().doubleValue() : null)
                        .predictedLabel(p.getPredictedLabel())
                        .predictionId(p.getId())
                        .healthRecordId(hr.getId())
                        .source("CACHED")
                        .build());
                continue;
            }

            if (fillMissing) {
                AerobicComputation ac = computeAerobicForRecord(hr, student, "heuristic_v1");
                out.add(PredictionHistoryBarVo.builder()
                        .periodLabel(hr.getMeasureDate() != null ? hr.getMeasureDate().format(PERIOD_FMT) : "—")
                        .measureDate(hr.getMeasureDate())
                        .indexValue(ac.score().doubleValue())
                        .predictedLabel(ac.label())
                        .predictionId(null)
                        .healthRecordId(hr.getId())
                        .source("COMPUTED")
                        .build());
            } else {
                out.add(PredictionHistoryBarVo.builder()
                        .periodLabel(hr.getMeasureDate() != null ? hr.getMeasureDate().format(PERIOD_FMT) : "—")
                        .measureDate(hr.getMeasureDate())
                        .indexValue(null)
                        .predictedLabel(null)
                        .predictionId(null)
                        .healthRecordId(hr.getId())
                        .source("NONE")
                        .build());
            }
        }
        return out;
    }

    /**
     * 最近若干期体测中，尚未有体质预测写入库（排除 trend_6m）的 health_record 主键，按 measure 新→旧。
     */
    public List<Long> listHealthRecordIdsMissingPrediction(Long studentId, int limit) {
        studentInfoMapper.findById(studentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "学生不存在"));
        List<HealthRecord> all = healthRecordMapper.selectByStudentIdOrderDesc(studentId);
        if (all.isEmpty()) {
            return List.of();
        }
        int n = Math.min(Math.max(limit, 1), 12);
        List<HealthRecord> newestFirst = all.size() <= n ? new ArrayList<>(all) : new ArrayList<>(all.subList(0, n));
        List<Long> missing = new ArrayList<>();
        for (HealthRecord hr : newestFirst) {
            Optional<PredictionResult> cached = Optional.ofNullable(predictionResultMapper
                    .selectFirstByStudentIdAndHealthRecordIdAndStatusAndModelNameNot(
                            studentId, hr.getId(), (byte) 1, EXCLUDE_TREND_MODEL));
            if (cached.isEmpty()) {
                missing.add(hr.getId());
            }
        }
        return missing;
    }

    /**
     * 该生已落库的预测记录流水（按创建时间新→旧），用于「预测与任务」总览。
     */
    @Transactional(readOnly = true)
    public List<PredictionHistoryRowVo> listPredictionHistoryRows(Long studentId, int limit) {
        studentInfoMapper.findById(studentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "学生不存在"));
        int cap = Math.min(Math.max(limit, 1), 100);
        List<PredictionResult> all = predictionResultMapper.selectByStudentIdOrderCreatedDesc(studentId);
        List<PredictionResult> slice = all.size() <= cap ? all : all.subList(0, cap);

        Set<Long> hrIds = slice.stream()
                .map(PredictionResult::getHealthRecordId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, HealthRecord> hrById = hrIds.isEmpty()
                ? Map.of()
                : healthRecordMapper.selectByIds(new ArrayList<>(hrIds)).stream()
                        .collect(Collectors.toMap(HealthRecord::getId, h -> h, (a, b) -> a));

        return slice.stream().map(p -> toHistoryRow(p, hrById.get(p.getHealthRecordId()))).toList();
    }

    private static PredictionHistoryRowVo toHistoryRow(PredictionResult p, HealthRecord hr) {
        String taskType;
        if (TrendPredictionService.MODEL_TREND_6M.equals(p.getModelName())) {
            taskType = "半年趋势";
        } else if (p.getModelName() != null && p.getModelName().contains("trend")) {
            taskType = "趋势相关";
        } else {
            taskType = "体质预测";
        }
        return PredictionHistoryRowVo.builder()
                .id(p.getId())
                .studentId(p.getStudentId())
                .healthRecordId(p.getHealthRecordId())
                .measureDate(hr != null ? hr.getMeasureDate() : null)
                .taskType(taskType)
                .modelName(p.getModelName())
                .modelVersion(p.getModelVersion())
                .predictedLabel(p.getPredictedLabel())
                .predictedScore(p.getPredictedScore())
                .status(p.getStatus() == null ? null : p.getStatus().intValue())
                .errorMessage(p.getErrorMessage())
                .createdAt(p.getCreatedAt())
                .build();
    }

    public PredictionResultVo getById(Long id, Long studentId) {
        PredictionResult p = predictionResultMapper.findByIdAndStudentId(id, studentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        return toVo(p);
    }

    private static PredictionResultVo toVo(PredictionResult p) {
        return PredictionResultVo.builder()
                .id(p.getId())
                .studentId(p.getStudentId())
                .healthRecordId(p.getHealthRecordId())
                .modelName(p.getModelName())
                .modelVersion(p.getModelVersion())
                .predictedLabel(p.getPredictedLabel())
                .predictedScore(p.getPredictedScore())
                .probabilityJson(p.getProbabilityJson())
                .status(p.getStatus() == null ? null : p.getStatus().intValue())
                .errorMessage(p.getErrorMessage())
                .createdAt(p.getCreatedAt())
                .build();
    }
}
