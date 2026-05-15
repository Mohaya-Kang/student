package com.student.health.dto.ml;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 与 ml_api.TrendFeatureIn 一致（蛇形 JSON） */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TrendFeatureDto {

    @JsonProperty("height_cm")
    private double heightCm;

    @JsonProperty("weight_kg")
    private double weightKg;

    private double bmi;

    @JsonProperty("vital_capacity_ml")
    private int vitalCapacityMl;

    @JsonProperty("speed_agility_score")
    private int speedAgilityScore;

    @JsonProperty("flex_strength_score")
    private double flexStrengthScore;

    @JsonProperty("run_1000m_seconds")
    private double run1000mSeconds;

    @JsonProperty("score_grade")
    private int scoreGrade;
}
