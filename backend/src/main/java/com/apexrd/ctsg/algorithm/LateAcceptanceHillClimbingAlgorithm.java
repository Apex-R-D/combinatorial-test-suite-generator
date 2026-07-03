package com.apexrd.ctsg.algorithm;

import com.apexrd.ctsg.domain.CandidateSolution;
import com.apexrd.ctsg.domain.CoveringArrayProblem;
import com.apexrd.ctsg.domain.GenerationResult;
import com.apexrd.ctsg.engine.InteractionGenerator;
import com.apexrd.ctsg.engine.InteractionKey;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

@Component
public class LateAcceptanceHillClimbingAlgorithm extends AbstractPopulationSearchAlgorithm {

    @Override
    public AlgorithmMetadata metadata() {
        return new AlgorithmMetadata(
                "lahc",
                "Late Acceptance Hill Climbing",
                "Numeric port of the legacy LAHC search strategy for constrained covering arrays.",
                true,
                true
        );
    }

    @Override
    public GenerationResult generate(GenerationContext context) {
        long startedAt = System.nanoTime();
        CoveringArrayProblem problem = context.problem();

        List<int[]> parameterCombinations = InteractionGenerator.generateParameterCombinations(
                problem.parameterCount(),
                problem.interactionStrength()
        );
        Set<InteractionKey> uncovered = InteractionGenerator.generateUncoveredInteractions(problem, parameterCombinations);
        int initialInteractionCount = uncovered.size();

        List<int[]> generatedSuite = new ArrayList<>();
        List<Integer> convergenceHistory = new ArrayList<>();
        convergenceHistory.add(initialInteractionCount);
        int safetyCounter = 0;

        while (!uncovered.isEmpty()) {
            CandidateSolution best = runLocalSearch(problem, parameterCombinations, uncovered, context);
            generatedSuite.add(best.values());
            removeCoveredInteractions(best.values(), parameterCombinations, uncovered);
            convergenceHistory.add(uncovered.size());

            safetyCounter++;
            if (safetyCounter > initialInteractionCount + 1_000) {
                throw new IllegalStateException("LAHC generation exceeded a safe number of iterations.");
            }
        }

        long executionTimeMs = (System.nanoTime() - startedAt) / 1_000_000L;
        return new GenerationResult(
                metadata().id(),
                metadata().name(),
                generatedSuite,
                initialInteractionCount,
                executionTimeMs,
                context.candidatePoolSize(),
                context.maxSearchIterations(),
                convergenceHistory
        );
    }

    private CandidateSolution runLocalSearch(
            CoveringArrayProblem problem,
            List<int[]> parameterCombinations,
            Set<InteractionKey> uncovered,
            GenerationContext context
    ) {
        int historyLength = Math.max(4, context.candidatePoolSize());
        int[] historyWeights = new int[historyLength];
        Arrays.fill(historyWeights, -1);

        CandidateSolution current = createSeededSolution(problem, parameterCombinations, uncovered);
        CandidateSolution best = current;

        for (int iteration = 0; iteration < context.maxSearchIterations(); iteration++) {
            int slot = iteration % historyLength;
            int[] candidateValues = null;
            int candidateWeight = -1;

            for (int attempt = 0; attempt < DEFAULT_REPAIR_ATTEMPTS; attempt++) {
                candidateValues = perturbSolution(current.values(), problem);
                if (!violatesConstraints(candidateValues, problem.constraints())) {
                    candidateWeight = scoreCandidate(candidateValues, parameterCombinations, uncovered);
                    break;
                }
            }

            if (candidateValues == null) {
                throw new IllegalStateException("LAHC failed to generate a valid neighbour within retry limits.");
            }

            if (candidateWeight >= current.weight() || candidateWeight >= historyWeights[slot]) {
                current = new CandidateSolution(candidateValues, candidateWeight);
            }

            historyWeights[slot] = current.weight();
            if (current.weight() > best.weight()) {
                best = current;
            }
        }

        return best;
    }

    private CandidateSolution createSeededSolution(
            CoveringArrayProblem problem,
            List<int[]> parameterCombinations,
            Set<InteractionKey> uncovered
    ) {
        InteractionKey seed = pickUncoveredInteraction(uncovered);
        int[] values = buildCandidateFromInteraction(problem, seed);
        return new CandidateSolution(values, scoreCandidate(values, parameterCombinations, uncovered));
    }

    private int[] perturbSolution(int[] current, CoveringArrayProblem problem) {
        int[] next = Arrays.copyOf(current, current.length);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int updates = Math.max(1, random.nextInt(Math.max(2, current.length)));

        for (int i = 0; i < updates; i++) {
            int index = random.nextInt(next.length);
            int item = next[index] + levyFlightStep();
            next[index] = normalizeValue(item, problem.parameterSizes()[index]);
        }

        return next;
    }

    @Override
    protected void runSearchIterations(
            CoveringArrayProblem problem,
            List<int[]> parameterCombinations,
            Set<InteractionKey> uncovered,
            List<CandidateSolution> population,
            int maxIterations
    ) {
        throw new UnsupportedOperationException("LAHC uses a dedicated local-search flow.");
    }
}
