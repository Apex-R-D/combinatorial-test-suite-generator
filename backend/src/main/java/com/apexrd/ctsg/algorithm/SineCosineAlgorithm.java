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
 * of whichever sine/cosine move fires, same role it plays for WOA.
 * sine-cosine-baseline uses the identity perturbation and is therefore
 * unchanged from the pre-diversification implementation.
 */
public class SineCosineAlgorithm extends AbstractPopulationSearchAlgorithm {

    private static final double MAGNITUDE = 10.0;
    private static final int MAX_NO_IMPROVEMENT = 20;

    private final AlgorithmMetadata metadata;
    private final MovementPerturbation movementPerturbation;
    private final AcceptanceStrategy acceptanceStrategy;

    public SineCosineAlgorithm(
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
            double r1 = MAGNITUDE - ((double) iteration * MAGNITUDE / Math.max(1, maxIterations));
            CandidateSolution bestCandidate = findBestCandidate(population);

            for (int index = 0; index < population.size(); index++) {
                CandidateSolution current = population.get(index);
                int[] candidateValues = null;
                int candidateWeight = -1;

                for (int attempt = 0; attempt < DEFAULT_REPAIR_ATTEMPTS; attempt++) {
                    int[] moved;
                    if (ThreadLocalRandom.current().nextDouble() < 0.5) {
                        moved = generateSineCandidate(current.values(), bestCandidate.values(), problem, r1);
                    } else {
                        moved = generateCosineCandidate(current.values(), bestCandidate.values(), problem, r1);
                    }

                    candidateValues = movementPerturbation.perturb(moved, problem);

                    if (!violatesConstraints(candidateValues, problem.constraints())) {
                        candidateWeight = scoreCandidate(candidateValues, parameterCombinations, uncovered);
                        break;
                    }
                }

                if (candidateValues == null) {
                    throw new IllegalStateException("Sine Cosine failed to generate a valid candidate within retry limits.");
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

    private int[] generateSineCandidate(int[] current, int[] best, CoveringArrayProblem problem, double r1) {
        int[] next = Arrays.copyOf(current, current.length);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int[] parameterSizes = problem.parameterSizes();

        for (int i = 0; i < next.length; i++) {
            double r2 = random.nextDouble() * 2 * Math.PI;
            double r3 = random.nextDouble() * 2;
            int item = next[i] + (int) Math.round(r1 * Math.sin(r2) * Math.abs((r3 * best[i]) - next[i]));
            next[i] = normalizeValue(item, parameterSizes[i]);
        }

        return next;
    }

    private int[] generateCosineCandidate(int[] current, int[] best, CoveringArrayProblem problem, double r1) {
        int[] next = Arrays.copyOf(current, current.length);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int[] parameterSizes = problem.parameterSizes();

        for (int i = 0; i < next.length; i++) {
            double r2 = random.nextDouble() * 2 * Math.PI;
            double r3 = random.nextDouble() * 2;
            int item = next[i] + (int) Math.round(r1 * Math.cos(r2) * Math.abs((r3 * best[i]) - next[i]));
            next[i] = normalizeValue(item, parameterSizes[i]);
        }

        return next;
    }
}
