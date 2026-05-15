package com.student.health.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/** 按班号聚合：在册学生数、体测条数、全表最近体测日 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClassHealthStatVo {

    private Integer classNo;
    private long studentCount;
    private long healthRecordCount;
    private LocalDate lastMeasureDate;
}
