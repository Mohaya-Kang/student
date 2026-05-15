package com.student.health.controller;

import com.student.health.common.ApiResponse;
import com.student.health.service.AccessControlService;
import com.student.health.service.RecommendationQueryService;
import com.student.health.vo.RecommendationVo;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 查询推荐结果（由 Python 推荐引擎或定时任务写入 DB 后读取）。
 *
 * <p>成功示例:
 * <pre>
 * GET /api/v1/recommendations?studentId=1&amp;recommendType=exercise
 * ->
 * {"success":true,"data":[{"id":1,"title":"有氧耐力提升",...}]}
 * </pre>
 */
@RestController
@RequestMapping("/api/v1/recommendations")
@RequiredArgsConstructor
public class RecommendationController {

    private final RecommendationQueryService recommendationQueryService;
    private final AccessControlService accessControlService;

    @GetMapping
    public ApiResponse<List<RecommendationVo>> list(
            @RequestParam Long studentId,
            @RequestParam(required = false) String recommendType,
            @RequestParam(required = false) Integer limit
    ) {
        accessControlService.assertCanAccessStudent(studentId);
        return ApiResponse.ok(recommendationQueryService.listByStudent(studentId, recommendType, limit));
    }
}
