package com.student.health.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PredictionResultVo {

    private Long id;
    private Long studentId;
    private Long healthRecordId;
    private String modelName;
    private String modelVersion;
    private String predictedLabel;
    private BigDecimal predictedScore;
    private String probabilityJson;
    private Integer status;
    private String errorMessage;
    private LocalDateTime createdAt;
}
