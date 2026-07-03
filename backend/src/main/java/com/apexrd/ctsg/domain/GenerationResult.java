package com.apexrd.ctsg.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class GenerationResult {

    private final String algorithmId;
    private final String algorithmName;
    private final List<int[]> testCases;
    private final int initialInteractionCount;
    private final long executionTimeMs;
    private final int candidatePoolSize;
    private final int maxSearchIterations;

    public GenerationResult(
            String algorithmId,
            String algorithmName,
            List<int[]> testCases,
            int initialInteractionCount,
            long executionTimeMs,
            int candidatePoolSize,
            int maxSearchIterations
    ) {
        this.algorithmId = algorithmId;
        this.algorithmName = algorithmName;
        this.testCases = Collections.unmodifiableList(new ArrayList<>(testCases));
        this.initialInteractionCount = initialInteractionCount;
        this.executionTimeMs = executionTimeMs;
        this.candidatePoolSize = candidatePoolSize;
        this.maxSearchIterations = maxSearchIterations;
    }

    public String algorithmId() {
        return algorithmId;
    }

    public String algorithmName() {
        return algorithmName;
    }

    public List<int[]> testCases() {
        return testCases;
    }

    public int initialInteractionCount() {
        return initialInteractionCount;
    }

    public long executionTimeMs() {
        return executionTimeMs;
    }

    public int candidatePoolSize() {
        return candidatePoolSize;
    }

    public int maxSearchIterations() {
        return maxSearchIterations;
    }
}

