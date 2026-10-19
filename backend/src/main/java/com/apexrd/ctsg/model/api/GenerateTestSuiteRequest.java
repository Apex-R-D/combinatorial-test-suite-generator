package com.apexrd.ctsg.model.api;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record GenerateTestSuiteRequest(
        @NotBlank String algorithmId,
        @NotEmpty List<@NotNull @Min(1) Integer> parameters,
        @NotNull @Min(1) Integer interactionStrength,
        List<List<Integer>> constraints,
        @NotNull OutputMode outputMode,
        @Min(1) Integer numberOfRuns,
        @Min(1) Integer maxSearchIterations,
        @Min(1) Integer candidatePoolSize,
        Boolean includeDiversityAnalysis
) {
}
