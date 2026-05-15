package com.student.health.dto.ml;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 与 ml_api.PredictIn 对齐（蛇形 JSON） */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MlPredictRequest {

    private int gender;

    @JsonProperty("height_cm")
    private double heightCm;

    @JsonProperty("weight_kg")
    private double weightKg;

    @JsonProperty("vital_capacity_ml")
    private int vitalCapacityMl;

    @JsonProperty("flex_strength_score")
    private double flexStrengthScore;

    @JsonProperty("speed_agility_score")
    private int speedAgilityScore;

    private Double bmi;
}
