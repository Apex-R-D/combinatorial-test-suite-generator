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
public class JayaAlgorithm extends AbstractPopulationSearchAlgorithm {

    @Override
    public AlgorithmMetadata metadata() {
        return new AlgorithmMetadata(
                "jaya",
                "Jaya Algorithm",
                "Numeric port of the legacy Jaya search strategy for constrained covering arrays.",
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
            CandidateSolution worst = findWorstCandidate(population);

            for (int index = 0; index < population.size(); index++) {
                CandidateSolution current = population.get(index);
                int[] candidateValues = null;
                int candidateWeight = -1;

                for (int attempt = 0; attempt < DEFAULT_REPAIR_ATTEMPTS; attempt++) {
                    candidateValues = generateJayaCandidate(current, best, worst, problem);
                    if (!violatesConstraints(candidateValues, problem.constraints())) {
                        candidateWeight = scoreCandidate(candidateValues, parameterCombinations, uncovered);
                        break;
                    }
                }

                if (candidateValues == null) {
                    throw new IllegalStateException("Jaya failed to generate a valid candidate within retry limits.");
                }

                if (candidateWeight > current.weight()) {
                    population.set(index, new CandidateSolution(candidateValues, candidateWeight));
                }
            }
        }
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
