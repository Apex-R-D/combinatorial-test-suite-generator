package com.apexrd.ctsg.algorithm.diversification;

import com.apexrd.ctsg.domain.CoveringArrayProblem;

/**
 * No-op perturbation. Used by *-baseline variants that rely solely on the
 * host algorithm's own move formula.
 */
public final class IdentityMovementPerturbation implements MovementPerturbation {

    @Override
    public int[] perturb(int[] candidate, CoveringArrayProblem problem) {
        return candidate;
    }
}
