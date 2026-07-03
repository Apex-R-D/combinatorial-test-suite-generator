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
public class CuckooSearchAlgorithm extends AbstractPopulationSearchAlgorithm {

    private static final double ABANDON_RATE = 0.2;

    @Override
    public AlgorithmMetadata metadata() {
        return new AlgorithmMetadata(
                "cuckoo",
                "Cuckoo Search Algorithm",
                "Numeric port of the legacy Cuckoo Search strategy.",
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
            for (int index = 0; index < population.size(); index++) {
                CandidateSolution current = population.get(index);
                int[] candidateValues = null;
                int candidateWeight = -1;

                for (int attempt = 0; attempt < DEFAULT_REPAIR_ATTEMPTS; attempt++) {
                    candidateValues = generateCuckooCandidate(current.values(), problem);
                    if (!violatesConstraints(candidateValues, problem.constraints())) {
                        candidateWeight = scoreCandidate(candidateValues, parameterCombinations, uncovered);
                        break;
                    }
                }

                if (candidateValues == null) {
                    throw new IllegalStateException("Cuckoo Search failed to generate a valid candidate within retry limits.");
                }

                if (candidateWeight > current.weight()) {
                    population.set(index, new CandidateSolution(candidateValues, candidateWeight));
                }
            }

            int abandonCount = Math.max(1, (int) Math.ceil(population.size() * ABANDON_RATE));
            for (int i = 0; i < abandonCount; i++) {
                int worstIndex = indexOfWorstCandidate(population);
                int[] replacement = generateRandomValidCandidate(problem);
                int replacementWeight = scoreCandidate(replacement, parameterCombinations, uncovered);

                if (replacementWeight > population.get(worstIndex).weight()) {
                    population.set(worstIndex, new CandidateSolution(replacement, replacementWeight));
                }
            }
        }
    }

    private int[] generateCuckooCandidate(int[] current, CoveringArrayProblem problem) {
        int[] next = Arrays.copyOf(current, current.length);
        for (int i = 0; i < next.length; i++) {
            int item = next[i] + levyFlightStep();
            next[i] = normalizeValue(item, problem.parameterSizes()[i]);
        }
        return next;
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
