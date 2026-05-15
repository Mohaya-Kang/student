package com.student.health.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

/** 统计报表总览：班号维度 + 学院维度 + 全校汇总 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReportOverviewVo {

    /** 是否按体测业务日筛选；为 true 时下方两个总数为「本期」口径 */
    private boolean dateFilterActive;
    /** 请求中的起始日（含），可为 null */
    private LocalDate rangeFrom;
    /** 请求中的结束日（含），可为 null */
    private LocalDate rangeTo;

    /** 是否按学院关键字 / 班号筛选 */
    private boolean orgFilterActive;
    /** 回显：学院筛选关键字（可为 null） */
    private String filterCollege;
    /** 回显：班号（可为 null） */
    private Integer filterClassNo;

    /**
     * 未筛选：在册未删除学生总数。已筛选：该时间段内至少有一条体测记录的去重学生数。
     */
    private long totalActiveStudents;
    /** 未筛选：在册学生名下全部体测条数。已筛选：时间段内体测条数。 */
    private long totalHealthRecords;
    private List<ClassHealthStatVo> byClass;
    private List<CollegeHealthStatVo> byCollege;
}
