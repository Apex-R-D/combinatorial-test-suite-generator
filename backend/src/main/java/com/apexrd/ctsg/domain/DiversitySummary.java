package com.apexrd.ctsg.domain;

import java.util.List;

/**
 * Aggregated result of a Hamming-Distance Dimension-Wise Diversity Measurement
 * (HD-DWDM) across one or more runs of a population metaheuristic.
 *
 * <p>Curves are indexed by inner-search iteration (0 .. maxIterations - 1).
 * For every iteration {@code t}, {@code averageExploration[t]} and
 * {@code averageExploitation[t]} sum to 100 and express, as a percentage of the
 * run's peak diversity, how much the population was still spreading out
 * (exploration) versus converging (exploitation) at that iteration.
 *
 * @param averageExploration       per-iteration mean exploration %, averaged over runs
 * @param averageExploitation      per-iteration mean exploitation % (= 100 - exploration)
 * @param perRunExploration        one exploration curve per run (faint overlay in the UI)
 * @param averageExplorationPercent single-number KPI: mean exploration across all iterations/runs
 * @param averageExploitationPercent single-number KPI: mean exploitation (= 100 - exploration)
 * @param runCount                 number of runs that contributed diversity samples
 */
public record DiversitySummary(
        List<Double> averageExploration,
        List<Double> averageExploitation,
        List<List<Double>> perRunExploration,
        double averageExplorationPercent,
        double averageExploitationPercent,
        int runCount
) {
}
