package com.apexrd.ctsg.model.api;

public record GenerationMetadataResponse(
        int parametersCount,
        int interactionStrength,
        int uncoveredInteractionCount,
        long executionTimeMs,
        boolean constraintsApplied,
        int numberOfRuns,
        double averageSuiteSize,
        int candidatePoolSize,
        int maxSearchIterations
) {
}
