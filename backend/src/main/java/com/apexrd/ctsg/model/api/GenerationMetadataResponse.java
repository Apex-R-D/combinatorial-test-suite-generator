package com.apexrd.ctsg.model.api;

public record GenerationMetadataResponse(
        int parametersCount,
        int interactionStrength,
        int uncoveredInteractionCount,
        long executionTimeMs,
        boolean constraintsApplied,
        int candidatePoolSize,
        int maxSearchIterations
) {
}

