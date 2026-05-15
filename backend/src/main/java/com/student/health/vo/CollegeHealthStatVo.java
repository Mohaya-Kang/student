package com.student.health.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/** 按学院聚合 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CollegeHealthStatVo {

    private String college;
    private long studentCount;
    private long healthRecordCount;
    private LocalDate lastMeasureDate;
}
