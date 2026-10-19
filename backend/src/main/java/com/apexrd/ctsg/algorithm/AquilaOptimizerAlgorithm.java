package com.apexrd.ctsg.algorithm;

import com.apexrd.ctsg.algorithm.diversification.AcceptanceStrategy;
import com.apexrd.ctsg.algorithm.diversification.MovementPerturbation;
import com.apexrd.ctsg.algorithm.diversification.PopulationSeeder;
import com.apexrd.ctsg.domain.CandidateSolution;
import com.apexrd.ctsg.domain.CoveringArrayProblem;
import com.apexrd.ctsg.domain.GenerationResult;
import com.apexrd.ctsg.engine.InteractionKey;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Aquila Optimizer (AO) for t-way covering-array generation.
 *
 * <p>Swarm-intelligence metaheuristic inspired by the hunting strategies of
 * Aquila eagles (Abualigah et al., 2021). Each inner search runs four
 * phase-specific operators, selected by iteration progress and a 0.5 coin
 * flip:
 * <ul>
 *   <li>iteration &le; 2/3 &middot; maxIter (exploration):
 *       <ul>
 *         <li>X1 expanded exploration &mdash; Eq. (6):
 *             {@code Xbest*(1 - t/T) + (Xmean - Xbest*rand)}</li>
 *         <li>X2 narrowed exploration &mdash; Eq. (8), Levy flight + spiral:
 *             {@code Xbest*levy + Xrand + (y - x)*rand}</li>
 *       </ul></li>
 *   <li>iteration &gt; 2/3 &middot; maxIter (exploitation):
 *       <ul>
 *         <li>X3 expanded exploitation &mdash; Eq. (16):
 *             {@code (Xbest - Xmean)*alpha - rand + ((UB-LB)*rand + LB)*delta}</li>
 *         <li>X4 narrowed exploitation &mdash; Eq. (17), quality function + Levy:
 *             {@code QF*Xbest - (G1*Xcurrent*rand) - G2*levy + rand*G1}</li>
 *       </ul></li>
 * </ul>
 *
 * <p>Operator forms follow the manuscript (and its verified reference code),
 * which agrees with the original AO paper. Per-parameter bounds are
 * {@code [0, parameterSize - 1]}; values that fall outside the bound use
 * random boundary handling, as in the reference implementation.
 *
 * <p>{@code MovementPerturbation} is applied as an extra jitter layer on top
 * of AO's own move, the same role it plays for WOA/Jaya; ao-baseline uses the
 * identity perturbation, greedy acceptance, and random seeding, i.e. pure AO.
 */
public class AquilaOptimizerAlgorithm extends AbstractPopulationSearchAlgorithm {

    private static final int MAX_NO_IMPROVEMENT = 20;

    private static final double ALPHA = 0.1;                 // exploitation control (paper)
    private static final double DELTA = 0.1;                 // exploitation control (paper)
    private static final double U_CONST = 0.00565;           // spiral radius constant, Eq. (13)
    private static final double OMEGA = 0.005;               // spiral angle constant, Eq. (14)
    private static final double PHI0 = 3.0 * Math.PI / 2.0;  // spiral base angle, Eq. (15)
    private static final double BETA = 1.5;                  // Levy exponent, Eq. (9)/(10)
    private static final double LEVY_SCALE = 0.01;           // Levy constant C, Eq. (9)
    private static final double EXPLORATION_FRACTION = 2.0 / 3.0;

    private final AlgorithmMetadata metadata;
    private final MovementPerturbation movementPerturbation;
    private final AcceptanceStrategy acceptanceStrategy;

    public AquilaOptimizerAlgorithm(
            AlgorithmMetadata metadata,
            MovementPerturbation movementPerturbation,
            AcceptanceStrategy acceptanceStrategy,
            PopulationSeeder populationSeeder
    ) {
        super(populationSeeder);
        this.metadata = metadata;
        this.movementPerturbation = movementPerturbation;
        this.acceptanceStrategy = acceptanceStrategy;
    }

    @Override
    public AlgorithmMetadata metadata() {
        return metadata;
    }

    @Override
    public GenerationResult generate(GenerationContext context) {
        return generatePopulationBased(context);
    }

    @Override
    protected int runSearchIterations(
            CoveringArrayProblem problem,
            List<int[]> parameterCombinations,
            Set<InteractionKey> uncovered,
            List<CandidateSolution> population,
            int maxIterations
    ) {
        int noImprovement = 0;
        int successiveNoImprovement = 1;
        int bestEverWeight = findBestCandidate(population).weight();
        int convergenceIteration = 0;

        int dimension = problem.parameterCount();
        double[] d1 = new double[dimension];
        for (int j = 0; j < dimension; j++) {
            d1[j] = j + 1;
        }

        double explorationCutoff = EXPLORATION_FRACTION * maxIterations;

        for (int iteration = 0; iteration < maxIterations; iteration++) {
            boolean exploration = iteration <= explorationCutoff;

            for (int index = 0; index < population.size(); index++) {
                CandidateSolution current = population.get(index);
                CandidateSolution best = findBestCandidate(population);
                int[] meanPosition = meanPosition(population, dimension);

                int[] candidateValues = null;
                int candidateWeight = -1;

                for (int attempt = 0; attempt < DEFAULT_REPAIR_ATTEMPTS; attempt++) {
                    ThreadLocalRandom random = ThreadLocalRandom.current();
                    int[] moved;

                    if (exploration) {
                        if (random.nextDouble() <= 0.5) {
                            moved = expandedExploration(best.values(), meanPosition, iteration, maxIterations, problem);
                        } else {
                            int[] peer = pickRandomPeer(population, index).values();
                            moved = narrowedExploration(best.values(), peer, d1, problem);
                        }
                    } else {
                        if (random.nextDouble() <= 0.5) {
                            moved = expandedExploitation(best.values(), meanPosition, problem);
                        } else {
                            moved = narrowedExploitation(best.values(), current.values(), iteration, maxIterations, problem);
                        }
                    }

                    candidateValues = movementPerturbation.perturb(moved, problem);

                    if (!violatesConstraints(candidateValues, problem.constraints())) {
                        candidateWeight = scoreCandidate(candidateValues, parameterCombinations, uncovered);
                        break;
                    }
                }

                if (candidateValues == null) {
                    throw new IllegalStateException("Aquila Optimizer failed to generate a valid candidate within retry limits.");
                }

                boolean accepted = acceptanceStrategy.accept(
                        current.weight(), candidateWeight, iteration, maxIterations, successiveNoImprovement
                );

                if (accepted) {
                    population.set(index, new CandidateSolution(candidateValues, candidateWeight));
                    noImprovement = 0;
                    successiveNoImprovement = 1;
                } else {
                    noImprovement++;
                    if (noImprovement >= MAX_NO_IMPROVEMENT) {
                        successiveNoImprovement++;
                        noImprovement = 0;
                    }
                }
            }

            recordDiversity(iteration, population);

            int iterationBestWeight = findBestCandidate(population).weight();
            if (iterationBestWeight > bestEverWeight) {
                bestEverWeight = iterationBestWeight;
                convergenceIteration = iteration + 1;
            }
        }

        return convergenceIteration;
    }

    /** X1 expanded exploration, Eq. (6): {@code Xbest*(1 - t/T) + (Xmean - Xbest*rand)}. */
    private int[] expandedExploration(
            int[] best, int[] mean, int iteration, int maxIterations, CoveringArrayProblem problem) {
        int[] parameterSizes = problem.parameterSizes();
        int[] next = new int[best.length];
        ThreadLocalRandom random = ThreadLocalRandom.current();
        double progress = 1.0 - ((double) iteration / Math.max(1, maxIterations));

        for (int i = 0; i < next.length; i++) {
            double raw = best[i] * progress + (mean[i] - best[i] * random.nextDouble());
            next[i] = boundOrRandom(raw, parameterSizes[i], random);
        }
        return next;
    }

    /** X2 narrowed exploration, Eq. (8): {@code Xbest*levy + Xrand + (y - x)*rand}. */
    private int[] narrowedExploration(int[] best, int[] peer, double[] d1, CoveringArrayProblem problem) {
        int[] parameterSizes = problem.parameterSizes();
        int[] next = new int[best.length];
        ThreadLocalRandom random = ThreadLocalRandom.current();
        double[] levy = levyVector(best.length);
        double r1 = Math.ceil(random.nextDouble() * 20.0);  // r1 in [1, 20], Eq. (13)

        for (int i = 0; i < next.length; i++) {
            double r = r1 + U_CONST * d1[i];
            double theta = -OMEGA * d1[i] + PHI0;
            double y = r * Math.cos(theta);                 // Eq. (11)
            double x = r * Math.sin(theta);                 // Eq. (12)
            double raw = best[i] * levy[i] + peer[i] + (y - x) * random.nextDouble();
            next[i] = boundOrRandom(raw, parameterSizes[i], random);
        }
        return next;
    }

    /**
     * X3 expanded exploitation, Eq. (16):
     * {@code (Xbest - Xmean)*alpha - rand + ((UB-LB)*rand + LB)*delta}.
     * Per-parameter lower bound LB = 0, so the trailing {@code + LB} term vanishes.
     */
    private int[] expandedExploitation(int[] best, int[] mean, CoveringArrayProblem problem) {
        int[] parameterSizes = problem.parameterSizes();
        int[] next = new int[best.length];
        ThreadLocalRandom random = ThreadLocalRandom.current();

        for (int i = 0; i < next.length; i++) {
            int upperBound = parameterSizes[i] - 1;         // per-parameter UB, LB = 0
            double raw = (best[i] - mean[i]) * ALPHA - random.nextDouble()
                    + (upperBound * random.nextDouble()) * DELTA;
            next[i] = boundOrRandom(raw, parameterSizes[i], random);
        }
        return next;
    }

    /**
     * X4 narrowed exploitation, Eq. (17):
     * {@code QF*Xbest - (G1*Xcurrent*rand) - G2*levy + rand*G1}.
     */
    private int[] narrowedExploitation(
            int[] best, int[] current, int iteration, int maxIterations, CoveringArrayProblem problem) {
        int[] parameterSizes = problem.parameterSizes();
        int[] next = new int[best.length];
        ThreadLocalRandom random = ThreadLocalRandom.current();
        double[] levy = levyVector(best.length);
        double g1 = 2.0 * random.nextDouble() - 1.0;                                   // Eq. (19)
        double g2 = 2.0 * (1.0 - ((double) iteration / Math.max(1, maxIterations)));   // Eq. (20)
        double qf = qualityFunction(iteration, maxIterations);                         // Eq. (18)

        for (int i = 0; i < next.length; i++) {
            double raw = qf * best[i] - (g1 * current[i] * random.nextDouble())
                    - g2 * levy[i] + random.nextDouble() * g1;
            next[i] = boundOrRandom(raw, parameterSizes[i], random);
        }
        return next;
    }

    /**
     * Quality function, Eq. (18): {@code QF(t) = t^((2*rand - 1) / (1 - T)^2)}.
     * A 1-based iteration index (t = iteration + 1) is used to match the
     * paper's Algorithm 1 (t = 1..T) and to avoid the {@code 0^x} degeneracy.
     */
    private double qualityFunction(int iteration, int maxIterations) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        double t = iteration + 1.0;
        double denom = (1.0 - maxIterations) * (1.0 - maxIterations);
        if (denom == 0.0) {
            denom = 1.0;
        }
        return Math.pow(t, (2.0 * random.nextDouble() - 1.0) / denom);
    }

    /** Column-wise integer mean of the population, Xmean in Eq. (7). */
    private int[] meanPosition(List<CandidateSolution> population, int dimension) {
        int[] mean = new int[dimension];
        int n = population.size();
        for (int i = 0; i < dimension; i++) {
            long sum = 0;
            for (CandidateSolution candidate : population) {
                sum += candidate.values()[i];
            }
            mean[i] = Math.round((float) sum / n);
        }
        return mean;
    }

    /**
     * Dimension-wise Levy-flight vector via Mantegna's algorithm, Eq. (9)/(10),
     * with {@code beta = 1.5} and scale {@code C = 0.01}.
     */
    private double[] levyVector(int dimension) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        double sigma = Math.pow(
                gamma(1 + BETA) * Math.sin(Math.PI * BETA / 2.0)
                        / (gamma((1 + BETA) / 2.0) * BETA * Math.pow(2.0, (BETA - 1) / 2.0)),
                1.0 / BETA);

        double[] steps = new double[dimension];
        for (int j = 0; j < dimension; j++) {
            double u = random.nextGaussian() * sigma;
            double v = random.nextGaussian();
            steps[j] = LEVY_SCALE * (u / Math.pow(Math.abs(v), 1.0 / BETA));
        }
        return steps;
    }

    /**
     * Random boundary handling: round to the nearest integer, and if the result
     * falls outside {@code [0, parameterSize - 1]} (or is non-finite, e.g. from
     * an extreme quality-function value), resample uniformly within the bound.
     */
    private int boundOrRandom(double raw, int parameterSize, ThreadLocalRandom random) {
        if (!Double.isFinite(raw)) {
            return random.nextInt(parameterSize);
        }
        long rounded = Math.round(raw);
        if (rounded < 0 || rounded >= parameterSize) {
            return random.nextInt(parameterSize);
        }
        return (int) rounded;
    }

    private static double gamma(double x) {
        return Math.exp(logGamma(x));
    }

    private static double logGamma(double x) {
        double tmp = (x - 0.5) * Math.log(x + 4.5) - (x + 4.5);
        double ser = 1.0 + 76.18009173 / (x + 0)
                - 86.50532033 / (x + 1)
                + 24.01409822 / (x + 2)
                - 1.231739516 / (x + 3)
                + 0.00120858003 / (x + 4)
                - 0.00000536382 / (x + 5);
        return tmp + Math.log(ser * Math.sqrt(2 * Math.PI));
    }
}
