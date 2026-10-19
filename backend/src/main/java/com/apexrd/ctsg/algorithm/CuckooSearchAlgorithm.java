package com.apexrd.ctsg.algorithm;

import com.apexrd.ctsg.algorithm.diversification.AcceptanceStrategy;
import com.apexrd.ctsg.algorithm.diversification.MovementPerturbation;
import com.apexrd.ctsg.algorithm.diversification.PopulationSeeder;
import com.apexrd.ctsg.domain.CandidateSolution;
import com.apexrd.ctsg.domain.CoveringArrayProblem;
import com.apexrd.ctsg.domain.GenerationResult;
import com.apexrd.ctsg.engine.InteractionKey;

import java.util.List;
import java.util.Set;

/**
 * Cuckoo Search's entire neighbour move already is a Levy-flight step (see
 * {@code generateCuckooCandidate}), so {@code MovementPerturbation} plays
 * the same role here as it does for LAHC: cuckoo-baseline and cuckoo-levy
 * are intentionally wired to the same mechanism, not a copy-paste bug.
 */
public class CuckooSearchAlgorithm extends AbstractPopulationSearchAlgorithm {

    private static final double ABANDON_RATE = 0.2;
    private static final int MAX_NO_IMPROVEMENT = 20;

    private final AlgorithmMetadata metadata;
    private final MovementPerturbation movementPerturbation;
    private final AcceptanceStrategy acceptanceStrategy;

    public CuckooSearchAlgorithm(
            AlgorithmMetadata metadata,
            MovementPerturbation movementPerturbation,
            AcceptanceStrategy acceptanceStrategy,
            PopulationSeeder populationSeeder
    ) {
        super(populationSeeder);
        this.metadata = metadata;
        this.movementPerturbation = movementPerturbation;
        this.acceptanceStrategy = acceptanceStrategy;
    }

    @Override
    public AlgorithmMetadata metadata() {
        return metadata;
    }

    @Override
    public GenerationResult generate(GenerationContext context) {
        return generatePopulationBased(context);
    }

    @Override
    protected int runSearchIterations(
            CoveringArrayProblem problem,
            List<int[]> parameterCombinations,
            Set<InteractionKey> uncovered,
            List<CandidateSolution> population,
            int maxIterations
    ) {
        int noImprovement = 0;
        int successiveNoImprovement = 1;
        int bestEverWeight = findBestCandidate(population).weight();
        int convergenceIteration = 0;

        for (int iteration = 0; iteration < maxIterations; iteration++) {
            for (int index = 0; index < population.size(); index++) {
                CandidateSolution current = population.get(index);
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
                    throw new IllegalStateException("Cuckoo Search failed to generate a valid candidate within retry limits.");
                }

                boolean accepted = acceptanceStrategy.accept(
                        current.weight(), candidateWeight, iteration, maxIterations, successiveNoImprovement
                );

                if (accepted) {
                    population.set(index, new CandidateSolution(candidateValues, candidateWeight));
                    noImprovement = 0;
                    successiveNoImprovement = 1;
                } else {
                    noImprovement++;
                    if (noImprovement >= MAX_NO_IMPROVEMENT) {
                        successiveNoImprovement++;
                        noImprovement = 0;
                    }
                }
            }

            int abandonCount = Math.max(1, (int) Math.ceil(population.size() * ABANDON_RATE));
            for (int i = 0; i < abandonCount; i++) {
                int worstIndex = indexOfWorstCandidate(population);
                int[] replacement = generateRandomValidCandidate(problem, parameterCombinations, uncovered);
                int replacementWeight = scoreCandidate(replacement, parameterCombinations, uncovered);

                if (replacementWeight > population.get(worstIndex).weight()) {
                    population.set(worstIndex, new CandidateSolution(replacement, replacementWeight));
                }
            }

            recordDiversity(iteration, population);

            int iterationBestWeight = findBestCandidate(population).weight();
            if (iterationBestWeight > bestEverWeight) {
                bestEverWeight = iterationBestWeight;
                convergenceIteration = iteration + 1;
            }
        }

        return convergenceIteration;
    }

    private int indexOfWorstCandidate(List<CandidateSolution> population) {
        int worstIndex = 0;
        int worstWeight = population.get(0).weight();
        for (int i = 1; i < population.size(); i++) {
            if (population.get(i).weight() < worstWeight) {
                worstIndex = i;
                worstWeight = population.get(i).weight();
            }
        }
        return worstIndex;
    }
}
