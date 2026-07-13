package com.apexrd.ctsg.algorithm.diversification;

import com.apexrd.ctsg.domain.CoveringArrayProblem;

/**
 * Perturbs a freshly generated candidate before constraint-repair.
 * Implementations own their own "how many positions, how big a step" logic
 * so a single implementation can be reused as an algorithm's core neighbour
 * move (LAHC) or as an optional jitter layered on top of another move (WOA).
 */
public interface MovementPerturbation {

    int[] perturb(int[] candidate, CoveringArrayProblem problem);
}
