package com.student.health.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class PredictionRunRequest {

    @NotNull
    private Long studentId;

    /** 可选：指定体测记录；不传则取该学生最新一条 */
    private Long healthRecordId;

    private String modelName;
}
