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
public class SineCosineAlgorithm extends AbstractPopulationSearchAlgorithm {

    private static final double MAGNITUDE = 10.0;

    @Override
    public AlgorithmMetadata metadata() {
        return new AlgorithmMetadata(
                "sine-cosine",
                "Sine Cosine Algorithm",
                "Numeric port of the legacy Sine Cosine search strategy.",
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
            double r1 = MAGNITUDE - ((double) iteration * MAGNITUDE / Math.max(1, maxIterations));
            CandidateSolution bestCandidate = findBestCandidate(population);

            for (int index = 0; index < population.size(); index++) {
                CandidateSolution current = population.get(index);
                int[] candidateValues = null;
                int candidateWeight = -1;

                for (int attempt = 0; attempt < DEFAULT_REPAIR_ATTEMPTS; attempt++) {
                    if (ThreadLocalRandom.current().nextDouble() < 0.5) {
                        candidateValues = generateSineCandidate(current.values(), bestCandidate.values(), problem, r1);
                    } else {
                        candidateValues = generateCosineCandidate(current.values(), bestCandidate.values(), problem, r1);
                    }

                    if (!violatesConstraints(candidateValues, problem.constraints())) {
                        candidateWeight = scoreCandidate(candidateValues, parameterCombinations, uncovered);
                        break;
                    }
                }

                if (candidateValues == null) {
                    throw new IllegalStateException("Sine Cosine failed to generate a valid candidate within retry limits.");
                }

                if (candidateWeight > current.weight()) {
                    population.set(index, new CandidateSolution(candidateValues, candidateWeight));
                }
            }
        }
    }

    private int[] generateSineCandidate(int[] current, int[] best, CoveringArrayProblem problem, double r1) {
        int[] next = Arrays.copyOf(current, current.length);
        ThreadLocalRandom random = ThreadLocalRandom.current();

        for (int i = 0; i < next.length; i++) {
            int item = next[i];
            double r2 = 180.0 * random.nextDouble() / Math.PI;
            double r3 = 180.0 * random.nextDouble() / Math.PI;
            item = item + (int) Math.floor(r1 * Math.sin(r2) * Math.abs((r3 * best[i]) - next[i]));

            if (item >= 0 && item < problem.parameterSizes()[i]) {
                next[i] = item;
            }
        }

        return next;
    }

    private int[] generateCosineCandidate(int[] current, int[] best, CoveringArrayProblem problem, double r1) {
        int[] next = Arrays.copyOf(current, current.length);
        ThreadLocalRandom random = ThreadLocalRandom.current();

        for (int i = 0; i < next.length; i++) {
            int item = next[i];
            double r2 = MAGNITUDE * Math.PI * random.nextDouble();
            double r3 = MAGNITUDE * random.nextDouble();
            item = item + (int) Math.floor(r1 * Math.cos(r2) * Math.abs((r3 * best[i]) - next[i]));

            if (item >= 0 && item < problem.parameterSizes()[i]) {
                next[i] = item;
            }
        }

        return next;
    }
}
