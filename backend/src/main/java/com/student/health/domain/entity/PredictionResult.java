package com.student.health.domain.entity;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PredictionResult {

    private Long id;
    private Long studentId;
    private Long healthRecordId;
    private String modelName;
    private String modelVersion;
    private String predictedLabel;
    private BigDecimal predictedScore;
    private String probabilityJson;
    private String featureVectorJson;
    /** 与库表 INT UNSIGNED 一致 */
    private Integer inferenceMs;
    /** 库表 TINYINT */
    private Byte status;
    private String errorMessage;
    private LocalDateTime createdAt;
}
