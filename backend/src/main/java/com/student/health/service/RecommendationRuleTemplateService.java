package com.student.health.service;

import com.student.health.common.BusinessException;
import com.student.health.common.ErrorCode;
import com.student.health.domain.entity.RecommendationRuleTemplate;
import com.student.health.dto.request.RecommendationRuleUpsertRequest;
import com.student.health.mapper.RecommendationRuleTemplateMapper;
import com.student.health.vo.RecommendationRuleTemplateVo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RecommendationRuleTemplateService {

    private final RecommendationRuleTemplateMapper recommendationRuleTemplateMapper;

    public List<RecommendationRuleTemplateVo> listEnabled() {
        return recommendationRuleTemplateMapper.selectEnabledOrdered().stream()
                .map(this::toVo)
                .toList();
    }

    /** 管理员：含已禁用项，便于维护 */
    public List<RecommendationRuleTemplateVo> listAll() {
        return recommendationRuleTemplateMapper.selectAllOrdered().stream()
                .map(this::toVo)
                .toList();
    }

    @Transactional
    public RecommendationRuleTemplateVo create(RecommendationRuleUpsertRequest req) {
        RecommendationRuleTemplate e = RecommendationRuleTemplate.builder()
                .recommendType(trim(req.getRecommendType()))
                .title(trim(req.getTitle()))
                .content(blankToNull(req.getContent()))
                .priority(toByte(req.getPriority()))
                .enabled(Boolean.TRUE.equals(req.getEnabled()))
                .scenarioHint(blankToNull(req.getScenarioHint()))
                .sortOrder(req.getSortOrder() != null ? req.getSortOrder() : 0)
                .build();
        recommendationRuleTemplateMapper.insert(e);
        return toVo(e);
    }

    @Transactional
    public RecommendationRuleTemplateVo update(Long id, RecommendationRuleUpsertRequest req) {
        RecommendationRuleTemplate e = recommendationRuleTemplateMapper.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "规则不存在"));
        e.setRecommendType(trim(req.getRecommendType()));
        e.setTitle(trim(req.getTitle()));
        e.setContent(blankToNull(req.getContent()));
        e.setPriority(toByte(req.getPriority()));
        e.setEnabled(Boolean.TRUE.equals(req.getEnabled()));
        e.setScenarioHint(blankToNull(req.getScenarioHint()));
        e.setSortOrder(req.getSortOrder() != null ? req.getSortOrder() : 0);
        recommendationRuleTemplateMapper.update(e);
        return toVo(e);
    }

    @Transactional
    public void delete(Long id) {
        if (!recommendationRuleTemplateMapper.existsById(id)) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "规则不存在");
        }
        recommendationRuleTemplateMapper.deleteById(id);
    }

    private static String trim(String s) {
        return s == null ? "" : s.trim();
    }

    private static String blankToNull(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private static byte toByte(Integer p) {
        int v = p == null ? 5 : p;
        return (byte) Math.max(1, Math.min(9, v));
    }

    private RecommendationRuleTemplateVo toVo(RecommendationRuleTemplate e) {
        int pr = e.getPriority() != null ? e.getPriority().intValue() : 0;
        return RecommendationRuleTemplateVo.builder()
                .id(e.getId())
                .recommendType(e.getRecommendType())
                .title(e.getTitle())
                .content(e.getContent())
                .priority(pr)
                .enabled(e.getEnabled())
                .scenarioHint(e.getScenarioHint())
                .sortOrder(e.getSortOrder())
                .build();
    }
}
