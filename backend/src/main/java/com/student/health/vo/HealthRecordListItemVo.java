package com.student.health.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HealthRecordListItemVo {

    private Long id;
    private LocalDate measureDate;
    private BigDecimal heightCm;
    private BigDecimal weightKg;
    private BigDecimal bmi;
    private Integer vitalCapacityMl;
    private String run1000mRaw;
    private Integer run1000mSeconds;
    private BigDecimal flexStrengthScore;
    private Integer speedAgilityScore;
    private String sourceBatch;
}
