package com.apexrd.ctsg.algorithm;

import com.apexrd.ctsg.domain.CandidateSolution;
import com.apexrd.ctsg.domain.CoveringArrayProblem;
import com.apexrd.ctsg.domain.GenerationResult;
import com.apexrd.ctsg.engine.InteractionKey;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

@Component
public class FlowerPollinationAlgorithm extends AbstractPopulationSearchAlgorithm {

    private static final double GLOBAL_POLLINATION_RATE = 0.8;

    @Override
    public AlgorithmMetadata metadata() {
        return new AlgorithmMetadata(
                "flower-pollination",
                "Flower Pollination Algorithm",
                "Numeric port of the legacy Flower Pollination search strategy.",
                true,
                true
        );
    }

    @Override
    public GenerationResult generate(GenerationContext context) {
        return generatePopulationBased(context);
    }

    @Override
    protected void runSearchIterations(
            CoveringArrayProblem problem,
            List<int[]> parameterCombinations,
            Set<InteractionKey> uncovered,
            List<CandidateSolution> population,
            int maxIterations
    ) {
        for (int iteration = 0; iteration < maxIterations; iteration++) {
            CandidateSolution best = findBestCandidate(population);

            for (int index = 0; index < population.size(); index++) {
                CandidateSolution current = population.get(index);
                int[] candidateValues = null;
                int candidateWeight = -1;

                for (int attempt = 0; attempt < DEFAULT_REPAIR_ATTEMPTS; attempt++) {
                    if (ThreadLocalRandom.current().nextDouble() < GLOBAL_POLLINATION_RATE) {
                        candidateValues = generateGlobalPollination(current.values(), best.values(), problem);
                    } else {
                        CandidateSolution peer1 = pickRandomPeer(population, index);
                        CandidateSolution peer2 = pickRandomPeer(population, index);
                        candidateValues = generateLocalPollination(current.values(), peer1.values(), peer2.values(), problem);
                    }

                    if (!violatesConstraints(candidateValues, problem.constraints())) {
                        candidateWeight = scoreCandidate(candidateValues, parameterCombinations, uncovered);
                        break;
                    }
                }

                if (candidateValues == null) {
                    throw new IllegalStateException("Flower Pollination failed to generate a valid candidate within retry limits.");
                }

                if (candidateWeight > current.weight()) {
                    population.set(index, new CandidateSolution(candidateValues, candidateWeight));
                }
            }
        }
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
