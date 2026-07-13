package com.apexrd.ctsg.algorithm.diversification;

import com.apexrd.ctsg.domain.CoveringArrayProblem;
import com.apexrd.ctsg.engine.InteractionKey;

import java.util.List;
import java.util.Set;

/**
 * Produces a raw (possibly constraint-violating) candidate for population
 * initialization/refresh. The caller is responsible for constraint-repair
 * retries, same as the pre-existing random-candidate generators.
 */
public interface PopulationSeeder {

    int[] seed(CoveringArrayProblem problem, List<int[]> parameterCombinations, Set<InteractionKey> uncovered);
}
