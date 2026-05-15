package com.student.health.dto.ml;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 与 ml_api.RecommendIn 对齐 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MlRecommendRequest {

    @JsonProperty("student_id")
    private long studentId;

    @JsonProperty("prediction_id")
    private long predictionId;

    @JsonProperty("predicted_label")
    private String predictedLabel;

    @JsonProperty("predicted_score")
    private Double predictedScore;

    @JsonProperty("model_name")
    private String modelName;

    @JsonProperty("model_version")
    private String modelVersion;

    private Double bmi;

    @JsonProperty("run_1000m_seconds")
    private Double run1000mSeconds;

    @JsonProperty("predicted_run_1000m_seconds")
    private Double predictedRun1000mSeconds;

    @JsonProperty("vital_capacity_ml")
    private Integer vitalCapacityMl;

    @JsonProperty("flex_strength_score")
    private Double flexStrengthScore;

    @JsonProperty("speed_agility_score")
    private Integer speedAgilityScore;

    private Integer gender;

    @JsonProperty("save_to_db")
    private boolean saveToDb;
}
