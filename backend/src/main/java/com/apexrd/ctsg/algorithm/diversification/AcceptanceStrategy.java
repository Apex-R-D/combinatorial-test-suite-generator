package com.apexrd.ctsg.algorithm.diversification;

/**
 * Decides whether a candidate replaces the current solution. Stateless by
 * design (safe to share as a singleton across concurrent generation runs) -
 * any run-scoped bookkeeping (e.g. a no-improvement streak) is owned by the
 * calling algorithm and passed in as {@code successiveNoImprovement}.
 */
public interface AcceptanceStrategy {

    boolean accept(int currentWeight, int candidateWeight, int iteration, int maxIterations, int successiveNoImprovement);
}
