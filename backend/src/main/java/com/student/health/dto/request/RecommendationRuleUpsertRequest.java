package com.student.health.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RecommendationRuleUpsertRequest {

    @NotBlank
    @Size(max = 32)
    private String recommendType;

    @NotBlank
    @Size(max = 128)
    private String title;

    private String content;

    @NotNull
    @Min(1)
    @Max(9)
    private Integer priority;

    @NotNull
    private Boolean enabled;

    @Size(max = 255)
    private String scenarioHint;

    @NotNull
    private Integer sortOrder;
}
