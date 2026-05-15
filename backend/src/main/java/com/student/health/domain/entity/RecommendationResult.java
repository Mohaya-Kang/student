package com.student.health.domain.entity;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RecommendationResult {

    private Long id;
    private Long studentId;
    private Long predictionId;
    private String recommendType;
    private String title;
    private String content;
    private Byte priority;
    private BigDecimal score;
    private String metaJson;
    private Byte isApplied;
    private LocalDateTime createdAt;
}
