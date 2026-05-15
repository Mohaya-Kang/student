package com.student.health.controller;

import com.student.health.common.ApiResponse;
import com.student.health.dto.request.PredictionRunRequest;
import com.student.health.audit.Audited;
import com.student.health.service.AccessControlService;
import com.student.health.service.PredictionService;
import com.student.health.vo.PredictionHistoryBarVo;
import com.student.health.vo.PredictionHistoryRowVo;
import com.student.health.vo.PredictionResultVo;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

/**
 * 触发预测与查询预测结果。
 *
 * <p>成功示例:
 * <pre>
 * POST /api/v1/predictions/run
 * {"studentId":1,"healthRecordId":null,"modelName":"heuristic_v1"}
 * ->
 * {"success":true,"data":{"id":10,"predictedLabel":"有氧能力_良好",...}}
 * </pre>
 */
@RestController
@RequestMapping("/api/v1/predictions")
@RequiredArgsConstructor
public class PredictionController {

    private final PredictionService predictionService;
    private final AccessControlService accessControlService;

    @PostMapping("/run")
    @Audited("PREDICTION_RUN")
    public ApiResponse<PredictionResultVo> run(@Valid @RequestBody PredictionRunRequest request) {
        accessControlService.assertCanAccessStudent(request.getStudentId());
        return ApiResponse.ok(predictionService.runPrediction(request));
    }

    /**
     * 该生已落库的预测流水（按创建时间新→旧），含体质预测与半年趋势等，用于「预测与任务」页。
     */
    @GetMapping("/history")
    public ApiResponse<List<PredictionHistoryRowVo>> predictionHistory(
            @RequestParam Long studentId,
            @RequestParam(defaultValue = "50") int limit
    ) {
        accessControlService.assertCanAccessStudent(studentId);
        return ApiResponse.ok(predictionService.listPredictionHistoryRows(studentId, limit));
    }

    /**
     * 历史柱状图：按体测日期取最近若干期，每期对应一条体质预测（排除 trend_6m）。
     * fillMissing=true 时，若该期尚无保存结果，则按当期体测即时推算（不写库）。
     */
    @GetMapping("/history-bars")
    public ApiResponse<List<PredictionHistoryBarVo>> historyBars(
            @RequestParam Long studentId,
            @RequestParam(defaultValue = "3") int limit,
            @RequestParam(defaultValue = "true") boolean fillMissing
    ) {
        accessControlService.assertCanAccessStudent(studentId);
        return ApiResponse.ok(predictionService.listHistoryBars(studentId, limit, fillMissing));
    }

    /**
     * 为最近若干期体测逐条补跑预测并写入库（仅缺体质预测记录的期）。解决「只点调用预测且未指定体测 id」时仅最新一期落库、历史柱显示「未写入数据库」的问题。
     */
    @PostMapping("/backfill-recent")
    @Audited("PREDICTION_BACKFILL")
    public ApiResponse<List<PredictionResultVo>> backfillRecent(
            @RequestParam Long studentId,
            @RequestParam(defaultValue = "12") int limit
    ) {
        accessControlService.assertCanAccessStudent(studentId);
        List<Long> missing = predictionService.listHealthRecordIdsMissingPrediction(studentId, limit);
        List<PredictionResultVo> results = new ArrayList<>();
        for (Long healthRecordId : missing) {
            PredictionRunRequest req = new PredictionRunRequest();
            req.setStudentId(studentId);
            req.setHealthRecordId(healthRecordId);
            req.setModelName("heuristic_v1");
            results.add(predictionService.runPrediction(req));
        }
        return ApiResponse.ok(results);
    }

    @GetMapping("/{id}")
    public ApiResponse<PredictionResultVo> get(
            @PathVariable Long id,
            @RequestParam Long studentId
    ) {
        accessControlService.assertCanAccessStudent(studentId);
        return ApiResponse.ok(predictionService.getById(id, studentId));
    }
}
