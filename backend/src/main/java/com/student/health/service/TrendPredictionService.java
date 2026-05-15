package com.student.health.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.student.health.common.BusinessException;
import com.student.health.common.ErrorCode;
import com.student.health.domain.entity.HealthRecord;
import com.student.health.domain.entity.PredictionResult;
import com.student.health.dto.ml.TrendFeatureDto;
import com.student.health.dto.ml.TrendPredictResponse;
import com.student.health.dto.ml.TrendRecommendSaveDto;
import com.student.health.dto.request.TrendRunRequest;
import com.student.health.mapper.HealthRecordMapper;
import com.student.health.mapper.PredictionResultMapper;
import com.student.health.vo.TrendRunResultVo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
@RequiredArgsConstructor
public class TrendPredictionService {

    public static final String MODEL_TREND_6M = "trend_6m_v1";

    private final HealthRecordMapper healthRecordMapper;
    private final PredictionResultMapper predictionResultMapper;
    private final TrendPredictionTxnService trendPredictionTxnService;
    private final MlBridgeService mlBridgeService;
    private final ObjectMapper objectMapper;

    public TrendRunResultVo runTrend(TrendRunRequest req) {
        if (!mlBridgeService.isMlServiceConfigured()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "未配置 app.ml.base-url，无法调用趋势预测服务");
        }
        HealthRecord hr = resolveHealthRecord(req.getStudentId(), req.getHealthRecordId());
        TrendFeatureDto feat = buildTrendFeatures(hr);

        TrendPredictResponse trend = mlBridgeService.trendPredict(feat)
                .orElseThrow(() -> new BusinessException(ErrorCode.ML_ERROR,
                        "趋势预测失败：请确认已执行 ml/train_health_trend_6m.py 且 Python 服务可用"));

        String trendJson;
        try {
            trendJson = objectMapper.writeValueAsString(trend);
        } catch (JsonProcessingException e) {
            trendJson = "{}";
        }

        BigDecimal score = computeTrendRisk(trend);
        String label = buildSummaryLabel(trend);

        long start = System.nanoTime();
        PredictionResult toSave = PredictionResult.builder()
                .studentId(req.getStudentId())
                .healthRecordId(hr.getId())
                .modelName(MODEL_TREND_6M)
                .modelVersion("1.0.0")
                .predictedLabel(label)
                .predictedScore(score)
                .probabilityJson(trendJson)
                .status((byte) 1)
                .inferenceMs((int) Math.min((System.nanoTime() - start) / 1_000_000L, Integer.MAX_VALUE))
                .build();
        PredictionResult saved = trendPredictionTxnService.save(toSave);

        mlBridgeService.trendRecommendSave(TrendRecommendSaveDto.builder()
                .studentId(req.getStudentId())
                .predictionId(saved.getId())
                .current(feat)
                .trend(trend)
                .saveToDb(true)
                .build());

        return TrendRunResultVo.builder()
                .predictionId(saved.getId())
                .predictedLabel(label)
                .predictedScore(score)
                .trendJson(trendJson)
                .recommendationsSaved(true)
                .build();
    }

    public TrendPredictResponse getLatestTrend(Long studentId) {
        PredictionResult p = predictionResultMapper
                .selectFirstByStudentIdAndModelNameOrderCreatedDesc(studentId, MODEL_TREND_6M);
        if (p == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "暂无趋势预测记录，请先运行趋势预测");
        }
        try {
            return objectMapper.readValue(p.getProbabilityJson(), TrendPredictResponse.class);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.INTERNAL, "解析趋势结果失败");
        }
    }

    private HealthRecord resolveHealthRecord(Long studentId, Long healthRecordId) {
        if (healthRecordId != null) {
            HealthRecord h = healthRecordMapper.selectById(healthRecordId);
            if (h == null || !h.getStudentId().equals(studentId)) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "体测记录不存在");
            }
            return h;
        }
        HealthRecord latest = healthRecordMapper.selectFirstByStudentIdOrderDesc(studentId);
        if (latest == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "无体测记录");
        }
        return latest;
    }

    private TrendFeatureDto buildTrendFeatures(HealthRecord hr) {
        int sec = hr.getRun1000mSeconds() != null ? hr.getRun1000mSeconds() : 270;
        int grade = 3;
        if (hr.getExtraJson() != null && !hr.getExtraJson().isBlank()) {
            try {
                JsonNode n = objectMapper.readTree(hr.getExtraJson());
                if (n.has("score_grade")) {
                    grade = n.get("score_grade").asInt(3);
                }
            } catch (Exception ignored) {
                // keep default
            }
        }
        return TrendFeatureDto.builder()
                .heightCm(hr.getHeightCm().doubleValue())
                .weightKg(hr.getWeightKg().doubleValue())
                .bmi(hr.getBmi().doubleValue())
                .vitalCapacityMl(hr.getVitalCapacityMl())
                .speedAgilityScore(hr.getSpeedAgilityScore())
                .flexStrengthScore(hr.getFlexStrengthScore().doubleValue())
                .run1000mSeconds(sec)
                .scoreGrade(grade)
                .build();
    }

    private static BigDecimal computeTrendRisk(TrendPredictResponse t) {
        double db = t.getDeltaBmi6m() != null ? Math.abs(t.getDeltaBmi6m()) : 0;
        double risk = 0.2 + db * 1.5;
        if ("变差".equals(t.getEnduranceTrendText())) {
            risk += 0.15;
        }
        if ("变差".equals(t.getStrengthTrendText())) {
            risk += 0.1;
        }
        if (t.getBmiTrendText() != null && t.getBmiTrendText().contains("上升")) {
            risk += 0.1;
        }
        risk = Math.min(1.0, risk);
        return BigDecimal.valueOf(risk).setScale(4, RoundingMode.HALF_UP);
    }

    private static String buildSummaryLabel(TrendPredictResponse t) {
        String bmi = t.getBmiTrendText() != null ? t.getBmiTrendText() : "BMI趋势未知";
        String e = t.getEnduranceTrendText() != null ? t.getEnduranceTrendText() : "?";
        String s = t.getStrengthTrendText() != null ? t.getStrengthTrendText() : "?";
        return "6月趋势 | BMI:" + bmi + " | 耐力:" + e + " | 力量:" + s;
    }
}
