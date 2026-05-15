package com.student.health.domain.entity;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HealthRecord {

    private Long id;
    private Long studentId;
    /** 体测业务日期：多期按此排序；与 created_at（入库时间）分离 */
    private LocalDate measureDate;
    private BigDecimal heightCm;
    private BigDecimal weightKg;
    private BigDecimal bmi;
    private Integer vitalCapacityMl;
    private String run1000mRaw;
    private Integer run1000mSeconds;
    private BigDecimal flexStrengthScore;
    private Integer speedAgilityScore;
    private String extraJson;
    private String sourceBatch;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
