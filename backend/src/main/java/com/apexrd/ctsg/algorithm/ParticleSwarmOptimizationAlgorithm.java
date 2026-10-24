package com.apexrd.ctsg.algorithm;

import com.apexrd.ctsg.algorithm.diversification.MovementPerturbation;
import com.apexrd.ctsg.algorithm.diversification.PopulationSeeder;
import com.apexrd.ctsg.domain.CandidateSolution;
import com.apexrd.ctsg.domain.CoveringArrayProblem;
import com.apexrd.ctsg.domain.GenerationResult;
import com.apexrd.ctsg.engine.InteractionKey;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Particle Swarm Optimization (PSO) for t-way covering-array generation.
 *
 * <p>Inertia-weighted PSO (Kennedy &amp; Eberhart, 1995; Shi &amp; Eberhart, 1998):
 * <pre>
 *   w = (wMax - wMin) * ((T - t) / T) + wMin                       // 0.9 -&gt; 0.4
 *   v = w*v + c1*r1*(pbest - x) + c2*r2*(gbest - x)
 *   v = clamp(v, -vMax, vMax)                                      // vMax = parameterSize * V_CLAMP_FACTOR
 *   x = round(x + v)
 * </pre>
 * Random numbers are drawn per dimension. Coordinates that land outside
 * {@code [0, parameterSize - 1]} are re-initialised uniformly at random
 * (random boundary handling, as in AO); the velocity is kept.
 *
 * <p>Each iteration is synchronous: every particle moves using the
 * personal/global bests frozen at the start of the iteration, then all new
 * positions are evaluated and pbest/gbest are updated tie-inclusively
 * ({@code >=}). There is no accept/reject test on individual moves.
 *
 * <p>Velocities and personal bests persist across suite-construction steps;
 * personal bests are re-scored after each step, falling back to the current
 * position when they no longer cover anything. The suite entry is the best
 * personal best. If the whole swarm has zero gain at the end of a step, the
 * best personal best is replaced by a candidate built around an uncovered
 * interaction, so no zero-gain row is ever added.
 *
 * <p>Constraint-violating moves are re-drawn (fresh r1/r2) up to the repair
 * limit, then replaced by a random valid candidate. {@code MovementPerturbation}
 * is applied as an extra jitter layer on top of the PSO move; pso-baseline
 * uses the identity perturbation, i.e. pure PSO.
 */
public class ParticleSwarmOptimizationAlgorithm extends AbstractPopulationSearchAlgorithm {

    private static final double C1 = 2.0;              // cognitive coefficient
    private static final double C2 = 2.0;              // social coefficient
    private static final double W_MAX = 0.9;           // initial inertia weight
    private static final double W_MIN = 0.4;           // final inertia weight
    private static final double V_CLAMP_FACTOR = 2.0;  // vMax = parameterSize * V_CLAMP_FACTOR

    private final AlgorithmMetadata metadata;
    private final MovementPerturbation movementPerturbation;

    /** Velocities and personal bests for the run executing on the current request thread. */
    private final ThreadLocal<SwarmMemory> swarmMemory = new ThreadLocal<>();

    public ParticleSwarmOptimizationAlgorithm(
            AlgorithmMetadata metadata,
            MovementPerturbation movementPerturbation,
            PopulationSeeder populationSeeder
    ) {
        super(populationSeeder);
        this.metadata = metadata;
        this.movementPerturbation = movementPerturbation;
    }

    @Override
    public AlgorithmMetadata metadata() {
        return metadata;
    }

    @Override
    public GenerationResult generate(GenerationContext context) {
        try {
            return generatePopulationBased(context);
        } finally {
            swarmMemory.remove();
        }
    }

    @Override
    protected List<CandidateSolution> initializePopulation(
            CoveringArrayProblem problem,
            List<int[]> parameterCombinations,
            Set<InteractionKey> uncovered,
            int populationSize
    ) {
        List<CandidateSolution> population =
                super.initializePopulation(problem, parameterCombinations, uncovered, populationSize);

        int[] parameterSizes = problem.parameterSizes();
        ThreadLocalRandom random = ThreadLocalRandom.current();
        double[][] velocity = new double[population.size()][problem.parameterCount()];
        for (int i = 0; i < velocity.length; i++) {
            for (int j = 0; j < parameterSizes.length; j++) {
                double vMax = parameterSizes[j] * V_CLAMP_FACTOR;
                velocity[i][j] = -vMax + 2.0 * vMax * random.nextDouble();
            }
        }

        swarmMemory.set(new SwarmMemory(velocity, new ArrayList<>(population)));
        return population;
    }

    @Override
    protected int runSearchIterations(
            CoveringArrayProblem problem,
            List<int[]> parameterCombinations,
            Set<InteractionKey> uncovered,
            List<CandidateSolution> population,
            int maxIterations
    ) {
        SwarmMemory memory = swarmMemory.get();
        List<CandidateSolution> personalBests = memory.personalBests;
        CandidateSolution globalBest = findGlobalBest(personalBests);
        int bestEverWeight = globalBest.weight();
        int convergenceIteration = 0;

        for (int iteration = 0; iteration < maxIterations; iteration++) {
            double inertia = (W_MAX - W_MIN) * ((double) (maxIterations - iteration) / maxIterations) + W_MIN;

            // Move every particle using the pbest/gbest frozen for this iteration.
            for (int index = 0; index < population.size(); index++) {
                int[] moved = moveParticle(
                        problem, parameterCombinations, uncovered, population.get(index).values(), personalBests.get(index).values(),
                        globalBest.values(), memory.velocity[index], inertia);
                population.set(index, new CandidateSolution(
                        moved, scoreCandidate(moved, parameterCombinations, uncovered)));
            }

            recordDiversity(iteration, population);

            // Evaluate the new positions: update pbest/gbest tie-inclusively.
            for (int index = 0; index < population.size(); index++) {
                CandidateSolution current = population.get(index);
                if (current.weight() >= personalBests.get(index).weight()) {
                    personalBests.set(index, current);
                }
            }
            globalBest = findGlobalBest(personalBests);

            if (globalBest.weight() > bestEverWeight) {
                bestEverWeight = globalBest.weight();
                convergenceIteration = iteration + 1;
            }
        }

        if (globalBest.weight() == 0 && !uncovered.isEmpty()) {
            int[] seeded = buildCandidateFromInteraction(problem, pickUncoveredInteraction(uncovered));
            personalBests.set(personalBests.indexOf(globalBest), new CandidateSolution(
                    seeded, scoreCandidate(seeded, parameterCombinations, uncovered)));
        }

        return convergenceIteration;
    }

    @Override
    protected CandidateSolution selectSuiteCandidate(List<CandidateSolution> population) {
        return findBestCandidate(swarmMemory.get().personalBests);
    }

    @Override
    protected void refreshPopulation(
            CoveringArrayProblem problem,
            List<int[]> parameterCombinations,
            Set<InteractionKey> uncovered,
            List<CandidateSolution> population
    ) {
        super.refreshPopulation(problem, parameterCombinations, uncovered, population);

        List<CandidateSolution> personalBests = swarmMemory.get().personalBests;
        for (int i = 0; i < personalBests.size(); i++) {
            int[] values = personalBests.get(i).values();
            int updatedWeight = scoreCandidate(values, parameterCombinations, uncovered);
            personalBests.set(i, updatedWeight == 0
                    ? population.get(i)
                    : new CandidateSolution(values, updatedWeight));
        }
    }

    private int[] moveParticle(
            CoveringArrayProblem problem,
            List<int[]> parameterCombinations,
            Set<InteractionKey> uncovered,
            int[] position,
            int[] personalBest,
            int[] globalBest,
            double[] velocity,
            double inertia
    ) {
        int[] parameterSizes = problem.parameterSizes();
        ThreadLocalRandom random = ThreadLocalRandom.current();
        double[] nextVelocity = new double[velocity.length];

        for (int attempt = 0; attempt < DEFAULT_REPAIR_ATTEMPTS; attempt++) {
            int[] next = new int[position.length];
            for (int j = 0; j < position.length; j++) {
                double v = inertia * velocity[j]
                        + C1 * random.nextDouble() * (personalBest[j] - position[j])
                        + C2 * random.nextDouble() * (globalBest[j] - position[j]);

                double vMax = parameterSizes[j] * V_CLAMP_FACTOR;
                nextVelocity[j] = Math.max(-vMax, Math.min(vMax, v));
                next[j] = normalizeValue((int) Math.round(position[j] + nextVelocity[j]), parameterSizes[j]);
            }

            int[] candidate = movementPerturbation.perturb(next, problem);
            if (!violatesConstraints(candidate, problem.constraints())) {
                System.arraycopy(nextVelocity, 0, velocity, 0, velocity.length);
                return candidate;
            }
        }

        return generateRandomValidCandidate(problem, parameterCombinations, uncovered);
    }

    /** Last personal best with the maximum weight (tie-inclusive, matching the reference). */
    private CandidateSolution findGlobalBest(List<CandidateSolution> personalBests) {
        CandidateSolution best = personalBests.get(0);
        for (CandidateSolution candidate : personalBests) {
            if (candidate.weight() >= best.weight()) {
                best = candidate;
            }
        }
        return best;
    }

    private static final class SwarmMemory {
        private final double[][] velocity;
        private final List<CandidateSolution> personalBests;

        private SwarmMemory(double[][] velocity, List<CandidateSolution> personalBests) {
            this.velocity = velocity;
            this.personalBests = personalBests;
        }
    }
}
