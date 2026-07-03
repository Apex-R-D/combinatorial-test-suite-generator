package com.apexrd.ctsg.algorithm;

import com.apexrd.ctsg.domain.CoveringArrayProblem;
import com.apexrd.ctsg.model.api.OutputMode;

public record GenerationContext(
        CoveringArrayProblem problem,
        OutputMode outputMode,
        int candidatePoolSize,
        int maxSearchIterations
) {
}

