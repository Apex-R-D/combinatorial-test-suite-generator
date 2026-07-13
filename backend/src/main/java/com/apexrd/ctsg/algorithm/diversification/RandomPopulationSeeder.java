package com.apexrd.ctsg.algorithm.diversification;

import com.apexrd.ctsg.domain.CoveringArrayProblem;
import com.apexrd.ctsg.engine.InteractionKey;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Baseline seeder: a uniformly random value per parameter. Matches the
 * pre-diversification population initialization/refresh behaviour.
 */
public final class RandomPopulationSeeder implements PopulationSeeder {

    @Override
    public int[] seed(CoveringArrayProblem problem, List<int[]> parameterCombinations, Set<InteractionKey> uncovered) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int[] parameterSizes = problem.parameterSizes();
        int[] candidate = new int[parameterSizes.length];

        for (int i = 0; i < parameterSizes.length; i++) {
            candidate[i] = random.nextInt(parameterSizes[i]);
        }

        return candidate;
    }
}
