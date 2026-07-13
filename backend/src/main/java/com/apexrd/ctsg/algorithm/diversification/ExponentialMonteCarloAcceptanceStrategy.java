package com.apexrd.ctsg.algorithm.diversification;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Exponential Monte Carlo (EMC) acceptance: always accept improvements;
 * accept worse candidates with probability that decays as the fitness gap,
 * the iteration count, and the no-improvement streak grow. Ported from the
 * fixed QwoaEmcAlgorithm formula (see Part 1 bugfix: the comparison must be
 * randomValue &lt; acceptance, not &gt;=, or acceptance probability rises
 * over the run instead of falling).
 */
public final class ExponentialMonteCarloAcceptanceStrategy implements AcceptanceStrategy {

    @Override
    public boolean accept(int currentWeight, int candidateWeight, int iteration, int maxIterations, int successiveNoImprovement) {
        if (candidateWeight > currentWeight) {
            return true;
        }

        int distance = currentWeight - candidateWeight;
        double acceptance = Math.exp((-distance * Math.max(1, iteration + 1)) / (double) Math.max(1, successiveNoImprovement));
        return ThreadLocalRandom.current().nextDouble() < acceptance;
    }
}
