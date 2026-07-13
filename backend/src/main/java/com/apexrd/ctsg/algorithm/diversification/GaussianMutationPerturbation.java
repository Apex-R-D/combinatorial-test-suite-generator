package com.apexrd.ctsg.algorithm.diversification;

import com.apexrd.ctsg.domain.CoveringArrayProblem;

import java.util.Arrays;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Picks 1..N random positions and steps each by a Gaussian deviate scaled
 * to a quarter of that parameter's domain size (so mutation strength
 * adapts to categorical domains of very different cardinality).
 */
public final class GaussianMutationPerturbation implements MovementPerturbation {

    @Override
    public int[] perturb(int[] candidate, CoveringArrayProblem problem) {
        int[] next = Arrays.copyOf(candidate, candidate.length);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int[] parameterSizes = problem.parameterSizes();
        int updates = Math.max(1, random.nextInt(Math.max(2, next.length)));

        for (int i = 0; i < updates; i++) {
            int index = random.nextInt(next.length);
            double sigma = Math.max(1.0, parameterSizes[index] / 4.0);
            int item = next[index] + (int) Math.round(random.nextGaussian() * sigma);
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
