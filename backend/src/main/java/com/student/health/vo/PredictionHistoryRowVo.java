package com.student.health.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 某学生预测任务流水表一行：库中已写入的 prediction_results（含体质与半年趋势等）。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PredictionHistoryRowVo {

    private Long id;
    private Long studentId;
    private Long healthRecordId;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate measureDate;

    /** 体质预测 / 半年趋势 / 其它 */
    private String taskType;

    private String modelName;
    private String modelVersion;
    private String predictedLabel;
    private BigDecimal predictedScore;

    /** 1=成功，其它为失败 */
    private Integer status;

    private String errorMessage;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime createdAt;
}
