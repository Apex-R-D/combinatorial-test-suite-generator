package com.apexrd.ctsg.model.api;

import java.util.List;

public record GenerationMetadataResponse(
        int parametersCount,
        int interactionStrength,
        int uncoveredInteractionCount,
        long executionTimeMs,
        boolean constraintsApplied,
        int numberOfRuns,
        double averageSuiteSize,
        int candidatePoolSize,
        int maxSearchIterations,
        List<Integer> convergenceHistory,
        double convergenceIteration,
        double averageConvergenceIteration,
        DiversityAnalysisResponse diversity
) {
}
