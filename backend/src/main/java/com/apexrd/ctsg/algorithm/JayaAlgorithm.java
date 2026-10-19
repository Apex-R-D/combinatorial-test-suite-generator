package com.apexrd.ctsg.algorithm;

import com.apexrd.ctsg.algorithm.diversification.AcceptanceStrategy;
import com.apexrd.ctsg.algorithm.diversification.MovementPerturbation;
import com.apexrd.ctsg.algorithm.diversification.PopulationSeeder;
import com.apexrd.ctsg.domain.CandidateSolution;
import com.apexrd.ctsg.domain.CoveringArrayProblem;
import com.apexrd.ctsg.domain.GenerationResult;
import com.apexrd.ctsg.engine.InteractionKey;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * {@code MovementPerturbation} is applied as an extra jitter layer on top
 * of Jaya's own offset-based reinitialization move, same role it plays for
 * WOA. jaya-baseline uses the identity perturbation and is therefore
 * unchanged from the pre-diversification implementation.
 */
public class JayaAlgorithm extends AbstractPopulationSearchAlgorithm {

    private static final int MAX_NO_IMPROVEMENT = 20;

    private final AlgorithmMetadata metadata;
    private final MovementPerturbation movementPerturbation;
    private final AcceptanceStrategy acceptanceStrategy;

    public JayaAlgorithm(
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
            CandidateSolution best = findBestCandidate(population);
            CandidateSolution worst = findWorstCandidate(population);

            for (int index = 0; index < population.size(); index++) {
                CandidateSolution current = population.get(index);
                int[] candidateValues = null;
                int candidateWeight = -1;

                for (int attempt = 0; attempt < DEFAULT_REPAIR_ATTEMPTS; attempt++) {
                    int[] moved = generateJayaCandidate(current, best, worst, problem);
                    candidateValues = movementPerturbation.perturb(moved, problem);

                    if (!violatesConstraints(candidateValues, problem.constraints())) {
                        candidateWeight = scoreCandidate(candidateValues, parameterCombinations, uncovered);
                        break;
                    }
                }

                if (candidateValues == null) {
                    throw new IllegalStateException("Jaya failed to generate a valid candidate within retry limits.");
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

            recordDiversity(iteration, population);

            int iterationBestWeight = findBestCandidate(population).weight();
            if (iterationBestWeight > bestEverWeight) {
                bestEverWeight = iterationBestWeight;
                convergenceIteration = iteration + 1;
            }
        }

        return convergenceIteration;
    }

    private int[] generateJayaCandidate(
            CandidateSolution current,
            CandidateSolution best,
            CandidateSolution worst,
            CoveringArrayProblem problem
    ) {
        int[] next = Arrays.copyOf(current.values(), problem.parameterCount());
        int[] parameterSizes = problem.parameterSizes();
        ThreadLocalRandom random = ThreadLocalRandom.current();

        int offset = (int) Math.ceil(
                (random.nextDouble() * (best.weight() - current.weight()))
                        - (random.nextDouble() * (current.weight() - worst.weight()))
        );

        if (offset <= 0) {
            offset = random.nextInt(problem.parameterCount()) + 1;
        } else if (offset > problem.parameterCount()) {
            offset = problem.parameterCount();
        }

        int[] shuffledIndices = shuffledIndices(problem.parameterCount());
        for (int i = 0; i < offset; i++) {
            int parameterIndex = shuffledIndices[i];
            next[parameterIndex] = random.nextInt(parameterSizes[parameterIndex]);
        }

        return next;
    }
}
