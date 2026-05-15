package com.student.health.dto.report;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class ReportHealthExportRow {
    private String studentNo;
    private String fullName;
    private Integer classNo;
    private String classLabel;
    private String college;
    private Byte gender;
    private LocalDate measureDate;
    private BigDecimal bmi;
    private BigDecimal heightCm;
    private BigDecimal weightKg;
    private Integer vitalCapacityMl;
    private String run1000mRaw;
    private Integer run1000mSeconds;
    private BigDecimal flexStrengthScore;
    private Integer speedAgilityScore;
    private String sourceBatch;
}
