package com.student.health.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/** 学生目录列表一行（含体测条数与最近体测日，便于列表展示） */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentListRowVo {

    private Long id;
    private String studentNo;
    private Integer classNo;
    /** 行政班/班级描述 */
    private String classLabel;
    private String fullName;
    private Integer gender;
    private String college;
    private long healthRecordCount;
    private LocalDate lastMeasureDate;
}
