package com.apexrd.ctsg.algorithm;

import com.apexrd.ctsg.domain.CandidateSolution;
import com.apexrd.ctsg.domain.DiversitySummary;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Hamming-Distance Dimension-Wise Diversity Measurement (HD-DWDM).
 *
 * <p>Quantifies the exploration/exploitation balance of a population
 * metaheuristic by tracking population diversity at each inner-search
 * iteration. One probe instance is created per generation request and shared
 * across all runs; {@link #beginRun(int)} opens a fresh per-run accumulator and
 * {@link #record(int, List)} folds one post-update population snapshot into the
 * current run.
 *
 * <p><b>Snapshot semantics.</b> {@code record} must be called once per
 * iteration, <em>after</em> every individual in the population has finished
 * being updated for that iteration. Measuring diversity mid-update — while some
 * individuals are already advanced and others are not — inflates the reading;
 * recording against one consistent post-update snapshot is the corrected
 * HD-DWDM procedure.
 *
 * <p><b>Diversity definition.</b> For a snapshot of {@code n} individuals over
 * {@code D} dimensions, the per-dimension diversity is the expected Hamming
 * distance between two individuals drawn at random in that dimension:
 * <pre>{@code Div_j = 1 - Σ_v (count_v / n)^2}</pre>
 * where {@code count_v} is the number of individuals taking value {@code v} in
 * dimension {@code j} (Gini-Simpson form of the Hamming distance for
 * categorical covering-array values). The scalar diversity is the dimensional
 * mean {@code Div = (1/D) Σ_j Div_j} (Eq. 2). Normalising a run's curve by its
 * own peak diversity {@code maxDiv} gives
 * {@code Exploration%(t) = Div(t)/maxDiv · 100} (Eq. 3) and
 * {@code Exploitation%(t) = (maxDiv - Div(t))/maxDiv · 100} (Eq. 4), which sum
 * to 100.
 *
 * <p>Within a single run the metaheuristic performs several one-test-at-a-time
 * construction steps, each running up to {@code maxIterations} inner iterations;
 * samples at the same iteration index are averaged across those steps before a
 * run's curve is formed.
 *
 * <p>Complexity: {@code record} is O(n · D) per call via the closed-form
 * Gini-Simpson expression (no O(n^2) pairwise comparison).
 *
 * <p>Not thread-safe; each request uses its own instance driven from a single
 * request thread.
 */
public final class DiversityProbe {

    private static final class RunAccumulator {
        private final double[] divSum;
        private final int[] sampleCount;

        private RunAccumulator(int maxIterations) {
            this.divSum = new double[Math.max(1, maxIterations)];
            this.sampleCount = new int[Math.max(1, maxIterations)];
        }
    }

    private final List<RunAccumulator> runs = new ArrayList<>();
    private RunAccumulator current;

    /** Opens a new per-run accumulator sized to the run's inner-iteration budget. */
    public void beginRun(int maxIterations) {
        current = new RunAccumulator(maxIterations);
        runs.add(current);
    }

    /** Folds one post-update population snapshot into the current run at {@code iteration}. */
    public void record(int iteration, List<CandidateSolution> population) {
        if (current == null || iteration < 0 || iteration >= current.divSum.length) {
            return;
        }
        current.divSum[iteration] += diversity(population);
        current.sampleCount[iteration]++;
    }

    private static double diversity(List<CandidateSolution> population) {
        int n = population.size();
        if (n == 0) {
            return 0.0;
        }
        int dimension = population.get(0).values().length;
        if (dimension == 0) {
            return 0.0;
        }

        double dimensionalSum = 0.0;
        for (int j = 0; j < dimension; j++) {
            Map<Integer, Integer> valueCounts = new HashMap<>();
            for (CandidateSolution candidate : population) {
                valueCounts.merge(candidate.values()[j], 1, Integer::sum);
            }

            double concentration = 0.0; // Σ_v (count_v / n)^2
            for (int count : valueCounts.values()) {
                double proportion = (double) count / n;
                concentration += proportion * proportion;
            }
            dimensionalSum += 1.0 - concentration; // Div_j
        }
        return dimensionalSum / dimension; // Div (Eq. 2)
    }

    /**
     * Collapses every recorded run into averaged exploration/exploitation
     * curves (plus per-run curves for overlays). Returns {@code null} when no
     * run produced any sample, e.g. for non-population algorithms that never
     * call {@link #record}.
     */
    public DiversitySummary summarize() {
        List<List<Double>> perRunExploration = new ArrayList<>();
        for (RunAccumulator run : runs) {
            List<Double> curve = explorationCurve(run);
            if (curve != null) {
                perRunExploration.add(curve);
            }
        }

        if (perRunExploration.isEmpty()) {
            return null;
        }

        int length = perRunExploration.stream().mapToInt(List::size).max().orElse(0);
        List<Double> averageExploration = new ArrayList<>(length);
        List<Double> averageExploitation = new ArrayList<>(length);
        double explorationAccumulator = 0.0;

        for (int t = 0; t < length; t++) {
            double sum = 0.0;
            int contributors = 0;
            for (List<Double> curve : perRunExploration) {
                if (t < curve.size()) {
                    sum += curve.get(t);
                    contributors++;
                }
            }
            double exploration = contributors == 0 ? 0.0 : sum / contributors;
            averageExploration.add(exploration);
            averageExploitation.add(100.0 - exploration);
            explorationAccumulator += exploration;
        }

        double averageExplorationPercent = length == 0 ? 0.0 : explorationAccumulator / length;

        return new DiversitySummary(
                averageExploration,
                averageExploitation,
                perRunExploration,
                averageExplorationPercent,
                100.0 - averageExplorationPercent,
                perRunExploration.size()
        );
    }

    /**
     * Mean diversity per iteration for one run, normalised by that run's peak
     * diversity into an exploration percentage. Returns {@code null} when the
     * run recorded no samples. A fully converged run (peak diversity 0) yields
     * an all-zero exploration curve (i.e. 100% exploitation).
     */
    private static List<Double> explorationCurve(RunAccumulator run) {
        double[] meanDiv = new double[run.divSum.length];
        double maxDiv = 0.0;
        boolean sampled = false;

        for (int t = 0; t < run.divSum.length; t++) {
            if (run.sampleCount[t] > 0) {
                meanDiv[t] = run.divSum[t] / run.sampleCount[t];
                sampled = true;
                maxDiv = Math.max(maxDiv, meanDiv[t]);
            }
        }

        if (!sampled) {
            return null;
        }

        List<Double> exploration = new ArrayList<>(meanDiv.length);
        for (double div : meanDiv) {
            exploration.add(maxDiv > 0.0 ? div / maxDiv * 100.0 : 0.0);
        }
        return exploration;
    }
}
