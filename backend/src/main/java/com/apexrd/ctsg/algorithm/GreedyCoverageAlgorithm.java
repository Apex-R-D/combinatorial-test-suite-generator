package com.apexrd.ctsg.algorithm;

import com.apexrd.ctsg.domain.Constraint;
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
public class GreedyCoverageAlgorithm implements CombinatorialAlgorithm {

    private static final int DEFAULT_REPAIR_ATTEMPTS = 64;

    @Override
    public AlgorithmMetadata metadata() {
        return new AlgorithmMetadata(
                "greedy-baseline",
                "Greedy Coverage Baseline",
                "Performance-oriented greedy generator built on numeric interaction tracking.",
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
        List<InteractionKey> interactionPool = new ArrayList<>(uncovered);
        int initialInteractionCount = uncovered.size();

        List<int[]> generatedSuite = new ArrayList<>();
        List<Integer> convergenceHistory = new ArrayList<>();
        convergenceHistory.add(initialInteractionCount);
        List<Integer> stepConvergenceIterations = new ArrayList<>();
        int safetyCounter = 0;

        while (!uncovered.isEmpty()) {
            CandidateOutcome outcome = findBestCandidate(problem, parameterCombinations, uncovered, interactionPool,
                    context.candidatePoolSize(), context.maxSearchIterations());

            generatedSuite.add(outcome.values());
            stepConvergenceIterations.add(outcome.convergenceIteration());
            removeCoveredInteractions(outcome.values(), parameterCombinations, uncovered);
            convergenceHistory.add(uncovered.size());
            safetyCounter++;

            if (safetyCounter > initialInteractionCount + 1_000) {
                throw new IllegalStateException("Generation exceeded a safe number of iterations.");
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
                convergenceHistory,
                averageOf(stepConvergenceIterations)
        );
    }

    private record CandidateOutcome(int[] values, int convergenceIteration) {
    }

    private static double averageOf(List<Integer> values) {
        if (values.isEmpty()) {
            return 0.0;
        }
        long sum = 0;
        for (int value : values) {
            sum += value;
        }
        return (double) sum / values.size();
    }

    private CandidateOutcome findBestCandidate(
            CoveringArrayProblem problem,
            List<int[]> parameterCombinations,
            Set<InteractionKey> uncovered,
            List<InteractionKey> interactionPool,
            int candidatePoolSize,
            int maxSearchIterations
    ) {
        int[] bestCandidate = null;
        int bestWeight = -1;
        int convergenceIteration = 0;
        int attempts = Math.max(candidatePoolSize, maxSearchIterations);

        for (int attempt = 0; attempt < attempts; attempt++) {
            InteractionKey seedInteraction = pickUncoveredInteraction(uncovered, interactionPool);
            int[] candidate = buildCandidate(problem, seedInteraction);
            int weight = scoreCandidate(candidate, parameterCombinations, uncovered);

            if (weight > bestWeight) {
                bestWeight = weight;
                bestCandidate = candidate;
                convergenceIteration = attempt + 1;
            }

            if (bestWeight == parameterCombinations.size()) {
                break;
            }
        }

        if (bestCandidate == null) {
            throw new IllegalStateException("Failed to build a valid candidate test case.");
        }

        return new CandidateOutcome(bestCandidate, convergenceIteration);
    }

    private InteractionKey pickUncoveredInteraction(Set<InteractionKey> uncovered, List<InteractionKey> interactionPool) {
        ThreadLocalRandom random = ThreadLocalRandom.current();

        for (int attempts = 0; attempts < interactionPool.size() * 2; attempts++) {
            InteractionKey candidate = interactionPool.get(random.nextInt(interactionPool.size()));
            if (uncovered.contains(candidate)) {
                return candidate;
            }
        }

        return uncovered.iterator().next();
    }

    private int[] buildCandidate(CoveringArrayProblem problem, InteractionKey seedInteraction) {
        int[] candidate = new int[problem.parameterCount()];
        Arrays.fill(candidate, Constraint.WILDCARD);

        int[] seedIndices = seedInteraction.parameterIndices();
        int[] seedValues = seedInteraction.values();
        for (int i = 0; i < seedIndices.length; i++) {
            candidate[seedIndices[i]] = seedValues[i];
        }

        ThreadLocalRandom random = ThreadLocalRandom.current();
        int[] parameterSizes = problem.parameterSizes();

        for (int attempt = 0; attempt < DEFAULT_REPAIR_ATTEMPTS; attempt++) {
            for (int i = 0; i < candidate.length; i++) {
                if (candidate[i] == Constraint.WILDCARD) {
                    candidate[i] = random.nextInt(parameterSizes[i]);
                }
            }

            if (!violatesConstraints(candidate, problem.constraints())) {
                return Arrays.copyOf(candidate, candidate.length);
            }

            for (int i = 0; i < candidate.length; i++) {
                if (isSeedPosition(seedIndices, i)) {
                    continue;
                }
                candidate[i] = random.nextInt(parameterSizes[i]);
            }
        }

        throw new IllegalStateException("Unable to satisfy constraints while building a candidate test case.");
    }

    private boolean isSeedPosition(int[] seedIndices, int index) {
        for (int seedIndex : seedIndices) {
            if (seedIndex == index) {
                return true;
            }
        }
        return false;
    }

    private boolean violatesConstraints(int[] candidate, List<Constraint> constraints) {
        for (Constraint constraint : constraints) {
            if (constraint.violates(candidate)) {
                return true;
            }
        }
        return false;
    }

    private int scoreCandidate(int[] candidate, List<int[]> parameterCombinations, Set<InteractionKey> uncovered) {
        int score = 0;
        for (InteractionKey covered : InteractionGenerator.interactionsCoveredBy(candidate, parameterCombinations)) {
            if (uncovered.contains(covered)) {
                score++;
            }
        }
        return score;
    }

    private void removeCoveredInteractions(int[] candidate, List<int[]> parameterCombinations, Set<InteractionKey> uncovered) {
        for (InteractionKey covered : InteractionGenerator.interactionsCoveredBy(candidate, parameterCombinations)) {
            uncovered.remove(covered);
        }
    }
}
