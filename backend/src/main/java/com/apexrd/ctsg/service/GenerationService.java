package com.apexrd.ctsg.service;

import com.apexrd.ctsg.algorithm.GenerationContext;
import com.apexrd.ctsg.domain.CoveringArrayProblem;
import com.apexrd.ctsg.domain.GenerationResult;
import com.apexrd.ctsg.model.api.GenerateTestSuiteRequest;
import com.apexrd.ctsg.model.api.GenerateTestSuiteResponse;
import com.apexrd.ctsg.model.api.GenerationMetadataResponse;
import com.apexrd.ctsg.model.api.OutputMode;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

@Service
public class GenerationService {

    private final RequestValidationService requestValidationService;
    private final ProblemMapper problemMapper;
    private final AlgorithmRegistry algorithmRegistry;

    public GenerationService(
            RequestValidationService requestValidationService,
            ProblemMapper problemMapper,
            AlgorithmRegistry algorithmRegistry
    ) {
        this.requestValidationService = requestValidationService;
        this.problemMapper = problemMapper;
        this.algorithmRegistry = algorithmRegistry;
    }

    public GenerateTestSuiteResponse generate(GenerateTestSuiteRequest request) {
        requestValidationService.validate(request);

        CoveringArrayProblem problem = problemMapper.toProblem(request);
        int candidatePoolSize = requestValidationService.resolveCandidatePoolSize(request);
        int maxSearchIterations = requestValidationService.resolveMaxSearchIterations(request);

        GenerationContext context = new GenerationContext(
                problem,
                request.outputMode(),
                candidatePoolSize,
                maxSearchIterations
        );

        GenerationResult result = algorithmRegistry.generate(request.algorithmId(), context);

        List<int[]> testCases = request.outputMode() == OutputMode.SIZE_ONLY
                ? Collections.emptyList()
                : result.testCases();

        return new GenerateTestSuiteResponse(
                result.algorithmId(),
                result.algorithmName(),
                result.testCases().size(),
                testCases,
                new GenerationMetadataResponse(
                        problem.parameterCount(),
                        problem.interactionStrength(),
                        result.initialInteractionCount(),
                        result.executionTimeMs(),
                        problem.hasConstraints(),
                        result.candidatePoolSize(),
                        result.maxSearchIterations()
                )
        );
    }
}

