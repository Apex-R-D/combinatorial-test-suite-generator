package com.apexrd.ctsg.algorithm;

public record AlgorithmMetadata(
        String id,
        String name,
        String description,
        boolean supportsConstraints,
        boolean supportsHigherStrength
) {
}

