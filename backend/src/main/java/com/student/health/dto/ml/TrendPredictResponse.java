package com.student.health.dto.ml;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/** 与 predict_trend_6m.predict_row 返回 JSON 对齐 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class TrendPredictResponse {

    @JsonProperty("delta_bmi_6m")
    private Double deltaBmi6m;

    @JsonProperty("predicted_bmi_6m")
    private Double predictedBmi6m;

    @JsonProperty("delta_endurance_sec_6m")
    private Double deltaEnduranceSec6m;

    @JsonProperty("predicted_run_1000m_seconds_6m")
    private Double predictedRun1000mSeconds6m;

    @JsonProperty("endurance_trend_text")
    private String enduranceTrendText;

    @JsonProperty("delta_strength_6m")
    private Double deltaStrength6m;

    @JsonProperty("predicted_flex_strength_6m")
    private Double predictedFlexStrength6m;

    @JsonProperty("strength_trend_text")
    private String strengthTrendText;

    @JsonProperty("bmi_trend_text")
    private String bmiTrendText;

    @JsonProperty("horizon_months")
    private Integer horizonMonths;
}
