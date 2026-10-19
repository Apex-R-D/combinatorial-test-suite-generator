package com.apexrd.ctsg.model.api;

import java.util.List;

/**
 * HD-DWDM exploration/exploitation analysis returned to the client when
 * diversity analysis is requested. Curves are indexed by inner-search
 * iteration; {@code averageExploration[t] + averageExploitation[t] == 100}.
 *
 * @param averageExploration        per-iteration mean exploration %, averaged over runs
 * @param averageExploitation       per-iteration mean exploitation %
 * @param perRunExploration         one exploration curve per run, for faint overlays
 * @param averageExplorationPercent single-number KPI across all iterations/runs
 * @param averageExploitationPercent single-number KPI (= 100 - exploration)
 * @param runCount                  number of runs that contributed samples
 */
public record DiversityAnalysisResponse(
        List<Double> averageExploration,
        List<Double> averageExploitation,
        List<List<Double>> perRunExploration,
        double averageExplorationPercent,
        double averageExploitationPercent,
        int runCount
) {
}
