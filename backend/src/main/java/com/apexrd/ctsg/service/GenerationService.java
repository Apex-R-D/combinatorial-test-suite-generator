package com.apexrd.ctsg.service;

import com.apexrd.ctsg.algorithm.DiversityProbe;
import com.apexrd.ctsg.algorithm.GenerationContext;
import com.apexrd.ctsg.domain.CoveringArrayProblem;
import com.apexrd.ctsg.domain.DiversitySummary;
import com.apexrd.ctsg.domain.GenerationResult;
import com.apexrd.ctsg.model.api.DiversityAnalysisResponse;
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
        int numberOfRuns = requestValidationService.resolveNumberOfRuns(request);
        int candidatePoolSize = requestValidationService.resolveCandidatePoolSize(request);
        int maxSearchIterations = requestValidationService.resolveMaxSearchIterations(request);

        boolean collectDiversity = Boolean.TRUE.equals(request.includeDiversityAnalysis());
        DiversityProbe diversityProbe = collectDiversity ? new DiversityProbe() : null;

        GenerationContext context = new GenerationContext(
                problem,
                request.outputMode(),
                candidatePoolSize,
                maxSearchIterations,
                diversityProbe
        );

        GenerationResult bestResult = null;
        long totalExecutionTimeMs = 0L;
        long totalSuiteSize = 0L;
        double totalConvergenceIteration = 0.0;

        for (int runIndex = 0; runIndex < numberOfRuns; runIndex++) {
            GenerationResult currentResult = algorithmRegistry.generate(request.algorithmId(), context);
            totalExecutionTimeMs += currentResult.executionTimeMs();
            totalSuiteSize += currentResult.testCases().size();
            totalConvergenceIteration += currentResult.convergenceIteration();

            if (bestResult == null || isBetterResult(currentResult, bestResult)) {
                bestResult = currentResult;
            }
        }

        if (bestResult == null) {
            throw new IllegalStateException("Generation did not produce any result.");
        }

        List<int[]> testCases = request.outputMode() == OutputMode.SIZE_ONLY
                ? Collections.emptyList()
                : bestResult.testCases();

        double averageSuiteSize = (double) totalSuiteSize / numberOfRuns;
        double averageConvergenceIteration = totalConvergenceIteration / numberOfRuns;
        DiversityAnalysisResponse diversity = toDiversityResponse(diversityProbe);

        return new GenerateTestSuiteResponse(
                bestResult.algorithmId(),
                bestResult.algorithmName(),
                bestResult.testCases().size(),
                testCases,
                new GenerationMetadataResponse(
                        problem.parameterCount(),
                        problem.interactionStrength(),
                        bestResult.initialInteractionCount(),
                        totalExecutionTimeMs,
                        problem.hasConstraints(),
                        numberOfRuns,
                        averageSuiteSize,
                        bestResult.candidatePoolSize(),
                        bestResult.maxSearchIterations(),
                        bestResult.convergenceHistory(),
                        bestResult.convergenceIteration(),
                        averageConvergenceIteration,
                        diversity
                )
        );
    }

    private DiversityAnalysisResponse toDiversityResponse(DiversityProbe probe) {
        if (probe == null) {
            return null;
        }
        DiversitySummary summary = probe.summarize();
        if (summary == null || summary.runCount() == 0) {
            return null;
        }
        return new DiversityAnalysisResponse(
                summary.averageExploration(),
                summary.averageExploitation(),
                summary.perRunExploration(),
                summary.averageExplorationPercent(),
                summary.averageExploitationPercent(),
                summary.runCount()
        );
    }

    private boolean isBetterResult(GenerationResult candidate, GenerationResult currentBest) {
        int candidateSuiteSize = candidate.testCases().size();
        int currentBestSuiteSize = currentBest.testCases().size();

        if (candidateSuiteSize != currentBestSuiteSize) {
            return candidateSuiteSize < currentBestSuiteSize;
        }

        return candidate.executionTimeMs() < currentBest.executionTimeMs();
    }
}
