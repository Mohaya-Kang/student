package com.student.health.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class TrendRunRequest {

    @NotNull
    private Long studentId;

    /** 为空则使用该学生最近一条体测 */
    private Long healthRecordId;
}
