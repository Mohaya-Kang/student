package com.student.health.service;

import com.student.health.domain.entity.RecommendationResult;
import com.student.health.mapper.RecommendationResultMapper;
import com.student.health.vo.RecommendationVo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class RecommendationQueryService {

    /** 返回给前端的最多条数（去重后） */
    private static final int DEFAULT_LIMIT = 12;
    private static final int MAX_LIMIT = 40;
    /** 从库中多取一些再按「类型+标题」去重，避免旧记录把新记录挤掉 */
    private static final int FETCH_WINDOW = 150;

    private final RecommendationResultMapper recommendationResultMapper;

    /**
     * 按创建时间倒序拉取，再对相同 recommend_type + title 只保留最新一条，最后截断为 limit 条。
     */
    public List<RecommendationVo> listByStudent(Long studentId, String recommendType, Integer limit) {
        int lim = limit == null || limit < 1 ? DEFAULT_LIMIT : Math.min(limit, MAX_LIMIT);

        List<RecommendationResult> rows;
        if (recommendType != null && !recommendType.isBlank()) {
            rows = recommendationResultMapper.selectByStudentIdAndTypePage(
                    studentId, recommendType.trim(), 0, FETCH_WINDOW);
        } else {
            rows = recommendationResultMapper.selectByStudentIdPage(studentId, 0, FETCH_WINDOW);
        }

        Map<String, RecommendationResult> dedup = new LinkedHashMap<>();
        for (RecommendationResult r : rows) {
            String type = r.getRecommendType() != null ? r.getRecommendType() : "";
            String title = r.getTitle() != null ? r.getTitle().trim() : "";
            String key = type + "\0" + title;
            dedup.putIfAbsent(key, r);
        }

        return dedup.values().stream().limit(lim).map(this::toVo).toList();
    }

    private RecommendationVo toVo(RecommendationResult r) {
        return RecommendationVo.builder()
                .id(r.getId())
                .studentId(r.getStudentId())
                .predictionId(r.getPredictionId())
                .recommendType(r.getRecommendType())
                .title(r.getTitle())
                .content(r.getContent())
                .priority(r.getPriority() == null ? null : r.getPriority().intValue())
                .score(r.getScore())
                .metaJson(r.getMetaJson())
                .isApplied(r.getIsApplied() == null ? null : r.getIsApplied().intValue())
                .createdAt(r.getCreatedAt())
                .build();
    }
}
