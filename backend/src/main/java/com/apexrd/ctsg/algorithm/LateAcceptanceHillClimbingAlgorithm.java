package com.apexrd.ctsg.algorithm;

import com.apexrd.ctsg.algorithm.diversification.AcceptanceStrategy;
import com.apexrd.ctsg.algorithm.diversification.MovementPerturbation;
import com.apexrd.ctsg.algorithm.diversification.PopulationSeeder;
import com.apexrd.ctsg.domain.CandidateSolution;
import com.apexrd.ctsg.domain.CoveringArrayProblem;
import com.apexrd.ctsg.domain.GenerationResult;
import com.apexrd.ctsg.engine.InteractionGenerator;
import com.apexrd.ctsg.engine.InteractionKey;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

public class LateAcceptanceHillClimbingAlgorithm extends AbstractPopulationSearchAlgorithm {

    private static final int MAX_NO_IMPROVEMENT = 20;

    private final AlgorithmMetadata metadata;
    private final MovementPerturbation movementPerturbation;
    private final AcceptanceStrategy acceptanceStrategy;
    private final PopulationSeeder populationSeeder;

    public LateAcceptanceHillClimbingAlgorithm(
            AlgorithmMetadata metadata,
            MovementPerturbation movementPerturbation,
            AcceptanceStrategy acceptanceStrategy,
            PopulationSeeder populationSeeder
    ) {
        this.metadata = metadata;
        this.movementPerturbation = movementPerturbation;
        this.acceptanceStrategy = acceptanceStrategy;
        this.populationSeeder = populationSeeder;
    }

    @Override
    public AlgorithmMetadata metadata() {
        return metadata;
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
        List<Integer> stepConvergenceIterations = new ArrayList<>();
        int safetyCounter = 0;

        while (!uncovered.isEmpty()) {
            LocalSearchOutcome outcome = runLocalSearch(problem, parameterCombinations, uncovered, context);
            stepConvergenceIterations.add(outcome.convergenceIteration());
            generatedSuite.add(outcome.best().values());
            removeCoveredInteractions(outcome.best().values(), parameterCombinations, uncovered);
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
                convergenceHistory,
                averageOf(stepConvergenceIterations)
        );
    }

    private record LocalSearchOutcome(CandidateSolution best, int convergenceIteration) {
    }

    private LocalSearchOutcome runLocalSearch(
            CoveringArrayProblem problem,
            List<int[]> parameterCombinations,
            Set<InteractionKey> uncovered,
            GenerationContext context
    ) {
        int historyLength = Math.max(4, context.candidatePoolSize());
        int[] historyWeights = new int[historyLength];

        CandidateSolution current = createSeededSolution(problem, parameterCombinations, uncovered);
        CandidateSolution best = current;
        Arrays.fill(historyWeights, current.weight());

        int noImprovement = 0;
        int successiveNoImprovement = 1;
        int convergenceIteration = 0;

        for (int iteration = 0; iteration < context.maxSearchIterations(); iteration++) {
            int slot = iteration % historyLength;
            int[] candidateValues = null;
            int candidateWeight = -1;

            for (int attempt = 0; attempt < DEFAULT_REPAIR_ATTEMPTS; attempt++) {
                candidateValues = movementPerturbation.perturb(current.values(), problem);
                if (!violatesConstraints(candidateValues, problem.constraints())) {
                    candidateWeight = scoreCandidate(candidateValues, parameterCombinations, uncovered);
                    break;
                }
            }

            if (candidateValues == null) {
                throw new IllegalStateException("LAHC failed to generate a valid neighbour within retry limits.");
            }

            // LAHC's own late-acceptance rule and the injected AcceptanceStrategy compose (OR),
            // per the diversification framework's scope decision: EMC augments rather than
            // replaces late-acceptance, and the history below is still tracked either way.
            boolean lahcAccepts = candidateWeight >= current.weight() || candidateWeight >= historyWeights[slot];
            boolean strategyAccepts = acceptanceStrategy.accept(
                    current.weight(), candidateWeight, iteration, context.maxSearchIterations(), successiveNoImprovement
            );
            boolean accepted = lahcAccepts || strategyAccepts;

            if (accepted) {
                current = new CandidateSolution(candidateValues, candidateWeight);
                noImprovement = 0;
                successiveNoImprovement = 1;
            } else {
                noImprovement++;
                if (noImprovement >= MAX_NO_IMPROVEMENT) {
                    successiveNoImprovement++;
                    noImprovement = 0;
                }
            }

            historyWeights[slot] = current.weight();
            if (current.weight() > best.weight()) {
                best = current;
                convergenceIteration = iteration + 1;
            }
        }

        return new LocalSearchOutcome(best, convergenceIteration);
    }

    private CandidateSolution createSeededSolution(
            CoveringArrayProblem problem,
            List<int[]> parameterCombinations,
            Set<InteractionKey> uncovered
    ) {
        InteractionKey seedInteraction = pickUncoveredInteraction(uncovered);
        int[] values = buildSeededCandidate(problem, parameterCombinations, uncovered, seedInteraction);
        return new CandidateSolution(values, scoreCandidate(values, parameterCombinations, uncovered));
    }

    private int[] buildSeededCandidate(
            CoveringArrayProblem problem,
            List<int[]> parameterCombinations,
            Set<InteractionKey> uncovered,
            InteractionKey seedInteraction
    ) {
        int[] anchorIndices = seedInteraction.parameterIndices();
        int[] anchorValues = seedInteraction.values();

        for (int attempt = 0; attempt < DEFAULT_REPAIR_ATTEMPTS; attempt++) {
            int[] candidate = populationSeeder.seed(problem, parameterCombinations, uncovered);
            for (int i = 0; i < anchorIndices.length; i++) {
                candidate[anchorIndices[i]] = anchorValues[i];
            }

            if (!violatesConstraints(candidate, problem.constraints())) {
                return candidate;
            }
        }

        throw new IllegalStateException("Unable to satisfy constraints while building a seeded candidate.");
    }

    @Override
    protected int runSearchIterations(
            CoveringArrayProblem problem,
            List<int[]> parameterCombinations,
            Set<InteractionKey> uncovered,
            List<CandidateSolution> population,
            int maxIterations
    ) {
        throw new UnsupportedOperationException("LAHC uses a dedicated local-search flow.");
    }
}
