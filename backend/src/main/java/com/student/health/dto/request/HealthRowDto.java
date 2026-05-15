package com.student.health.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class HealthRowDto {

    @NotNull
    private Integer classNo;

    @NotNull
    private String fullName;

    /** 学号（校内唯一）；有则优先按学号匹配学生，无则按班号+姓名，新建时写入 */
    private String studentNo;

    /** 学院（新建学生时写入） */
    private String college;

    /** 行政班/班级描述（新建学生时写入） */
    private String classLabel;

    @NotNull
    private Integer gender;

    @NotNull
    private BigDecimal heightCm;

    @NotNull
    private BigDecimal weightKg;

    @NotNull
    private BigDecimal bmi;

    @NotNull
    private Integer vitalCapacityMl;

    private String run1000mRaw;

    private Integer run1000mSeconds;

    @NotNull
    private BigDecimal flexStrengthScore;

    @NotNull
    private Integer speedAgilityScore;

    /** 体测业务日期；不传则服务端按当天日期写入 */
    private LocalDate measureDate;

    private String sourceBatch;
}
