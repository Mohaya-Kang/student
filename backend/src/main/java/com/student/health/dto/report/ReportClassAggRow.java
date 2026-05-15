package com.student.health.dto.report;

import lombok.Data;

import java.time.LocalDate;

@Data
public class ReportClassAggRow {
    private Integer classNo;
    private Long studentCount;
    private Long healthRecordCount;
    private LocalDate lastMeasureDate;
}
