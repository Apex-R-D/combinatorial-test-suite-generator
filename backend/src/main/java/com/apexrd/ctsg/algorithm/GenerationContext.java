package com.apexrd.ctsg.algorithm;

import com.apexrd.ctsg.domain.CoveringArrayProblem;
import com.apexrd.ctsg.model.api.OutputMode;

public record GenerationContext(
        CoveringArrayProblem problem,
        OutputMode outputMode,
        int candidatePoolSize,
        int maxSearchIterations,
        DiversityProbe diversityProbe
) {
    /** Convenience constructor for callers that do not collect HD-DWDM diversity. */
    public GenerationContext(
            CoveringArrayProblem problem,
            OutputMode outputMode,
            int candidatePoolSize,
            int maxSearchIterations
    ) {
        this(problem, outputMode, candidatePoolSize, maxSearchIterations, null);
    }
}
