package com.student.health.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TrendRunResultVo {

    private Long predictionId;
    private String predictedLabel;
    private java.math.BigDecimal predictedScore;
    /** 完整趋势 JSON（与 probability_json 一致，便于前端） */
    private String trendJson;
    private Boolean recommendationsSaved;
}
