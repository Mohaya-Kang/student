package com.student.health.controller;

import com.student.health.common.ApiResponse;
import com.student.health.dto.ml.TrendPredictResponse;
import com.student.health.dto.request.TrendRunRequest;
import com.student.health.audit.Audited;
import com.student.health.service.AccessControlService;
import com.student.health.service.TrendPredictionService;
import com.student.health.vo.TrendRunResultVo;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 约 6 个月健康趋势预测（BMI / 耐力 / 力量）及趋势推荐写入。
 */
@RestController
@RequestMapping("/api/v1/trends")
@RequiredArgsConstructor
public class TrendController {

    private final TrendPredictionService trendPredictionService;
    private final AccessControlService accessControlService;

    @PostMapping("/run")
    @Audited("TREND_RUN")
    public ApiResponse<TrendRunResultVo> run(@Valid @RequestBody TrendRunRequest request) {
        accessControlService.assertCanAccessStudent(request.getStudentId());
        return ApiResponse.ok(trendPredictionService.runTrend(request));
    }

    @GetMapping("/latest")
    public ApiResponse<TrendPredictResponse> latest(@RequestParam Long studentId) {
        accessControlService.assertCanAccessStudent(studentId);
        return ApiResponse.ok(trendPredictionService.getLatestTrend(studentId));
    }
}
