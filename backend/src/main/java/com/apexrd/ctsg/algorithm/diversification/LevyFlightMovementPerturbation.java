package com.apexrd.ctsg.algorithm.diversification;

import com.apexrd.ctsg.domain.CoveringArrayProblem;

import java.util.Arrays;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Picks 1..N random positions and steps each by a Mantegna-approximated
 * Levy-stable deviate, rounded to the nearest integer index and clamped
 * back into range by resampling uniformly on overflow (categorical domain,
 * no wrap-around semantics).
 */
public final class LevyFlightMovementPerturbation implements MovementPerturbation {

    private static final double BETA = 1.5;
    private static final double SIGMA = 0.6966;

    @Override
    public int[] perturb(int[] candidate, CoveringArrayProblem problem) {
        int[] next = Arrays.copyOf(candidate, candidate.length);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int[] parameterSizes = problem.parameterSizes();
        int updates = Math.max(1, random.nextInt(Math.max(2, next.length)));

        for (int i = 0; i < updates; i++) {
            int index = random.nextInt(next.length);
            int item = next[index] + step(random);
            next[index] = normalizeValue(item, parameterSizes[index], random);
        }

        return next;
    }

    private int step(ThreadLocalRandom random) {
        double u = random.nextGaussian() * SIGMA;
        double v = random.nextGaussian();
        double step = u / Math.pow(Math.max(1.0e-9, Math.abs(v)), 1.0 / BETA);
        return (int) Math.round(step);
    }

    private int normalizeValue(int candidateValue, int parameterSize, ThreadLocalRandom random) {
        if (candidateValue < 0 || candidateValue >= parameterSize) {
            return random.nextInt(parameterSize);
        }
        return candidateValue;
    }
}
