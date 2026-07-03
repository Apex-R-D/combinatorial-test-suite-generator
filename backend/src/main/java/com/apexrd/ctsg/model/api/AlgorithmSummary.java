package com.apexrd.ctsg.model.api;

public record AlgorithmSummary(
        String id,
        String name,
        String description,
        boolean supportsConstraints,
        boolean supportsHigherStrength
) {
}

