package com.student.health.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

/** 健康画像：学生 + 最近一条体测 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentProfileVo {

    private Long studentId;
    /** 学号（与列表、导入一致） */
    private String studentNo;
    private String fullName;
    private Integer classNo;
    /** 行政班/班级描述，可与班号并列展示 */
    private String classLabel;
    private String college;
    private Integer gender;

    private BigDecimal heightCm;
    private BigDecimal weightKg;
    private BigDecimal bmi;
    private Integer vitalCapacityMl;
    private String run1000mRaw;
    private Integer run1000mSeconds;
    private BigDecimal flexStrengthScore;
    private Integer speedAgilityScore;

    /** 最近体测的业务日期 */
    private LocalDate measureDate;
}
