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
 * Unlike Cuckoo/LAHC, FPA's own Levy usage lives inside the global
 * pollination branch only (canonical FPA: Levy-driven global pollination,
 * uniform local pollination) - so {@code MovementPerturbation} here is an
 * extra jitter layer applied on top of whichever branch fires, same role
 * it plays for WOA. flower-pollination-baseline uses the identity
 * perturbation and is therefore unchanged from the pre-diversification
 * implementation.
 */
public class FlowerPollinationAlgorithm extends AbstractPopulationSearchAlgorithm {

    private static final double GLOBAL_POLLINATION_RATE = 0.8;
    private static final int MAX_NO_IMPROVEMENT = 20;

    private final AlgorithmMetadata metadata;
    private final MovementPerturbation movementPerturbation;
    private final AcceptanceStrategy acceptanceStrategy;

    public FlowerPollinationAlgorithm(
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

            for (int index = 0; index < population.size(); index++) {
                CandidateSolution current = population.get(index);
                int[] candidateValues = null;
                int candidateWeight = -1;

                for (int attempt = 0; attempt < DEFAULT_REPAIR_ATTEMPTS; attempt++) {
                    int[] moved;
                    if (ThreadLocalRandom.current().nextDouble() < GLOBAL_POLLINATION_RATE) {
                        moved = generateGlobalPollination(current.values(), best.values(), problem);
                    } else {
                        CandidateSolution peer1 = pickRandomPeer(population, index);
                        CandidateSolution peer2 = pickRandomPeer(population, index);
                        moved = generateLocalPollination(current.values(), peer1.values(), peer2.values(), problem);
                    }

                    candidateValues = movementPerturbation.perturb(moved, problem);

                    if (!violatesConstraints(candidateValues, problem.constraints())) {
                        candidateWeight = scoreCandidate(candidateValues, parameterCombinations, uncovered);
                        break;
                    }
                }

                if (candidateValues == null) {
                    throw new IllegalStateException("Flower Pollination failed to generate a valid candidate within retry limits.");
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

    private int[] generateGlobalPollination(int[] current, int[] best, CoveringArrayProblem problem) {
        int[] next = Arrays.copyOf(current, current.length);
        for (int i = 0; i < next.length; i++) {
            int item = next[i] + (int) (levyFlightStep() * (best[i] - next[i]));
            next[i] = normalizeValue(item, problem.parameterSizes()[i]);
        }
        return next;
    }

    private int[] generateLocalPollination(int[] current, int[] peer1, int[] peer2, CoveringArrayProblem problem) {
        int[] next = Arrays.copyOf(current, current.length);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int i = 0; i < next.length; i++) {
            int item = next[i] + (int) (random.nextDouble() * (peer1[i] - peer2[i]));
            next[i] = normalizeValue(item, problem.parameterSizes()[i]);
        }
        return next;
    }
}
