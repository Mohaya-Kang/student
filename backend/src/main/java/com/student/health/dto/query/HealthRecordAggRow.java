package com.student.health.dto.query;

import lombok.Data;

import java.time.LocalDate;

@Data
public class HealthRecordAggRow {
    private Long studentId;
    private Long recordCount;
    private LocalDate lastMeasureDate;
}
