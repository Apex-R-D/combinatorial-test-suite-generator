package com.apexrd.ctsg.algorithm.diversification;

import com.apexrd.ctsg.domain.CoveringArrayProblem;

import java.util.Arrays;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Picks 1..N random positions and steps each by a Cauchy deviate (heavier
 * tail than Gaussian, occasional long jumps) sampled via the inverse-CDF
 * method and scaled the same way as {@link GaussianMutationPerturbation}.
 */
public final class CauchyMutationPerturbation implements MovementPerturbation {

    @Override
    public int[] perturb(int[] candidate, CoveringArrayProblem problem) {
        int[] next = Arrays.copyOf(candidate, candidate.length);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int[] parameterSizes = problem.parameterSizes();
        int updates = Math.max(1, random.nextInt(Math.max(2, next.length)));

        for (int i = 0; i < updates; i++) {
            int index = random.nextInt(next.length);
            double sigma = Math.max(1.0, parameterSizes[index] / 4.0);
            double deviate = sigma * Math.tan(Math.PI * (random.nextDouble() - 0.5));
            int item = next[index] + (int) Math.round(deviate);
            next[index] = normalizeValue(item, parameterSizes[index], random);
        }

        return next;
    }

    private int normalizeValue(int candidateValue, int parameterSize, ThreadLocalRandom random) {
        if (candidateValue < 0 || candidateValue >= parameterSize) {
            return random.nextInt(parameterSize);
        }
        return candidateValue;
    }
}
