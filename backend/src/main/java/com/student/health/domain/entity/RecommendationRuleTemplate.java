package com.student.health.domain.entity;

import lombok.*;

import java.time.LocalDateTime;

/**
 * 推荐规则模板库：供展示与后续「可配置推荐」扩展；学生端写入的 {@code recommendation_results}
 * 仍由预测/趋势流程在运行时生成，可与本表标题/类型对齐以便解释。
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RecommendationRuleTemplate {

    private Long id;
    private String recommendType;
    private String title;
    private String content;
    private Byte priority;
    private Boolean enabled;
    private String scenarioHint;
    private Integer sortOrder;
    private LocalDateTime createdAt;
}
