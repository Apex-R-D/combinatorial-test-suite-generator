package com.apexrd.ctsg.algorithm.diversification;

import com.apexrd.ctsg.domain.CoveringArrayProblem;
import com.apexrd.ctsg.engine.InteractionKey;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Opposition-Based Learning seeder. Continuous-domain OBL mirrors a point
 * through its range midpoint ({@code opposite = lower + upper - x}); for a
 * categorical/index domain the domain-appropriate mirror is
 * {@code opposite = parameterSize - 1 - x}. Each call generates a fresh
 * random candidate and, with 50% probability, returns its opposite instead
 * - injecting oppositional diversity into the population without requiring
 * a fitness comparison inside the seeder itself.
 */
public final class OppositionBasedPopulationSeeder implements PopulationSeeder {

    @Override
    public int[] seed(CoveringArrayProblem problem, List<int[]> parameterCombinations, Set<InteractionKey> uncovered) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int[] parameterSizes = problem.parameterSizes();
        int[] candidate = new int[parameterSizes.length];

        for (int i = 0; i < parameterSizes.length; i++) {
            candidate[i] = random.nextInt(parameterSizes[i]);
        }

        if (random.nextBoolean()) {
            for (int i = 0; i < candidate.length; i++) {
                candidate[i] = parameterSizes[i] - 1 - candidate[i];
            }
        }

        return candidate;
    }
}
