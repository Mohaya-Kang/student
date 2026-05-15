package com.student.health.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecommendationVo {

    private Long id;
    private Long studentId;
    private Long predictionId;
    private String recommendType;
    private String title;
    private String content;
    private Integer priority;
    private BigDecimal score;
    private String metaJson;
    private Integer isApplied;
    private LocalDateTime createdAt;
}
