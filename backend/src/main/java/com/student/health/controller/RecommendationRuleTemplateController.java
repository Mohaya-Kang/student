package com.student.health.controller;

import com.student.health.common.ApiResponse;
import com.student.health.dto.request.RecommendationRuleUpsertRequest;
import com.student.health.audit.Audited;
import com.student.health.service.RecommendationRuleTemplateService;
import com.student.health.vo.RecommendationRuleTemplateVo;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 推荐规则模板库。GET：普通用户仅见已启用；ADMIN 见全部。写操作仅 ADMIN。
 */
@RestController
@RequestMapping("/api/v1/recommendation-rules")
@RequiredArgsConstructor
public class RecommendationRuleTemplateController {

    private final RecommendationRuleTemplateService recommendationRuleTemplateService;

    @GetMapping
    public ApiResponse<List<RecommendationRuleTemplateVo>> list(Authentication authentication) {
        if (isAdmin(authentication)) {
            return ApiResponse.ok(recommendationRuleTemplateService.listAll());
        }
        return ApiResponse.ok(recommendationRuleTemplateService.listEnabled());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Audited("RULE_CREATE")
    public ApiResponse<RecommendationRuleTemplateVo> create(@Valid @RequestBody RecommendationRuleUpsertRequest body) {
        return ApiResponse.ok(recommendationRuleTemplateService.create(body));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Audited("RULE_UPDATE")
    public ApiResponse<RecommendationRuleTemplateVo> update(
            @PathVariable Long id,
            @Valid @RequestBody RecommendationRuleUpsertRequest body
    ) {
        return ApiResponse.ok(recommendationRuleTemplateService.update(id, body));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Audited("RULE_DELETE")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        recommendationRuleTemplateService.delete(id);
        return ApiResponse.okMessage("已删除");
    }

    private static boolean isAdmin(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }
        for (GrantedAuthority a : authentication.getAuthorities()) {
            if ("ROLE_ADMIN".equals(a.getAuthority())) {
                return true;
            }
        }
        return false;
    }
}
