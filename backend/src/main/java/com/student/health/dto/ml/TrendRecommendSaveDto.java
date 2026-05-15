package com.student.health.dto.ml;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TrendRecommendSaveDto {

    @JsonProperty("student_id")
    private long studentId;

    @JsonProperty("prediction_id")
    private long predictionId;

    private TrendFeatureDto current;

    private TrendPredictResponse trend;

    @JsonProperty("save_to_db")
    private boolean saveToDb;
}
