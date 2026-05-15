package com.student.health.dto.ml;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class MlPredictResponse {

    @JsonProperty("predicted_run_1000m_seconds")
    private Double predictedRun1000mSeconds;

    @JsonProperty("predicted_label")
    private String predictedLabel;

    @JsonProperty("predicted_score")
    private Double predictedScore;

    @JsonProperty("model_name")
    private String modelName;

    @JsonProperty("model_version")
    private String modelVersion;
}
