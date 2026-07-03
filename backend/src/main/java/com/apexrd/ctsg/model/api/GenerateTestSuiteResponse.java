package com.apexrd.ctsg.model.api;

import java.util.List;

public record GenerateTestSuiteResponse(
        String algorithmId,
        String algorithmName,
        int suiteSize,
        List<int[]> testCases,
        GenerationMetadataResponse metadata
) {
}

