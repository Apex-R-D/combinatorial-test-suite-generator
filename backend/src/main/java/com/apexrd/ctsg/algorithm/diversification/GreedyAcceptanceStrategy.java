package com.apexrd.ctsg.algorithm.diversification;

/**
 * Baseline strategy: accept only strict improvements. Matches the
 * pre-diversification behaviour of WOA/LAHC.
 */
public final class GreedyAcceptanceStrategy implements AcceptanceStrategy {

    @Override
    public boolean accept(int currentWeight, int candidateWeight, int iteration, int maxIterations, int successiveNoImprovement) {
        return candidateWeight > currentWeight;
    }
}
