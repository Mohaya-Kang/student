package com.student.health.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 推荐规则模板（只读展示） */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecommendationRuleTemplateVo {

    private Long id;
    private String recommendType;
    private String title;
    private String content;
    private Integer priority;
    /** 是否启用；非管理员列表接口不返回禁用项 */
    private Boolean enabled;
    private String scenarioHint;
    private Integer sortOrder;
}
