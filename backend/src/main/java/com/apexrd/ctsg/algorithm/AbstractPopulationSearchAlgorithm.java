package com.apexrd.ctsg.algorithm;

import com.apexrd.ctsg.algorithm.diversification.PopulationSeeder;
import com.apexrd.ctsg.algorithm.diversification.RandomPopulationSeeder;
import com.apexrd.ctsg.domain.CandidateSolution;
import com.apexrd.ctsg.domain.Constraint;
import com.apexrd.ctsg.domain.CoveringArrayProblem;
import com.apexrd.ctsg.domain.GenerationResult;
import com.apexrd.ctsg.engine.InteractionGenerator;
import com.apexrd.ctsg.engine.InteractionKey;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

abstract class AbstractPopulationSearchAlgorithm implements CombinatorialAlgorithm {

    protected static final int DEFAULT_REPAIR_ATTEMPTS = 128;

    private final PopulationSeeder populationSeeder;

    /**
     * HD-DWDM probe for the run executing on the current request thread, or
     * {@code null} when diversity analysis is disabled. Held per-thread so a
     * single (Spring-singleton) algorithm bean can serve concurrent requests
     * while {@link #runSearchIterations} records against the right probe via
     * {@link #recordDiversity(int, List)}.
     */
    private final ThreadLocal<DiversityProbe> activeProbe = new ThreadLocal<>();

    protected AbstractPopulationSearchAlgorithm() {
        this(new RandomPopulationSeeder());
    }

    protected AbstractPopulationSearchAlgorithm(PopulationSeeder populationSeeder) {
        this.populationSeeder = populationSeeder;
    }

    protected GenerationResult generatePopulationBased(GenerationContext context) {
        long startedAt = System.nanoTime();
        CoveringArrayProblem problem = context.problem();

        List<int[]> parameterCombinations = InteractionGenerator.generateParameterCombinations(
                problem.parameterCount(),
                problem.interactionStrength()
        );

        Set<InteractionKey> uncovered = InteractionGenerator.generateUncoveredInteractions(problem, parameterCombinations);
        int initialInteractionCount = uncovered.size();

        List<CandidateSolution> population = initializePopulation(
                problem,
                parameterCombinations,
                uncovered,
                context.candidatePoolSize()
        );

        List<int[]> generatedSuite = new ArrayList<>();
        List<Integer> convergenceHistory = new ArrayList<>();
        convergenceHistory.add(initialInteractionCount);
        List<Integer> stepConvergenceIterations = new ArrayList<>();
        int safetyCounter = 0;

        DiversityProbe probe = context.diversityProbe();
        if (probe != null) {
            probe.beginRun(context.maxSearchIterations());
            activeProbe.set(probe);
        }

        try {
            while (!uncovered.isEmpty()) {
                int stepConvergenceIteration =
                        runSearchIterations(problem, parameterCombinations, uncovered, population, context.maxSearchIterations());
                stepConvergenceIterations.add(stepConvergenceIteration);

                CandidateSolution best = selectSuiteCandidate(population);
                generatedSuite.add(best.values());
                removeCoveredInteractions(best.values(), parameterCombinations, uncovered);
                convergenceHistory.add(uncovered.size());
                refreshPopulation(problem, parameterCombinations, uncovered, population);

                safetyCounter++;
                if (safetyCounter > initialInteractionCount + 1_000) {
                    throw new IllegalStateException(metadata().name() + " exceeded a safe number of iterations.");
                }
            }
        } finally {
            activeProbe.remove();
        }

        long executionTimeMs = (System.nanoTime() - startedAt) / 1_000_000L;

        return new GenerationResult(
                metadata().id(),
                metadata().name(),
                generatedSuite,
                initialInteractionCount,
                executionTimeMs,
                context.candidatePoolSize(),
                context.maxSearchIterations(),
                convergenceHistory,
                averageOf(stepConvergenceIterations)
        );
    }

    /**
     * Average, across every test-case-construction step in a single run, of the inner-search
     * iteration at which that step's best candidate stopped improving (I_conv). Empty runs
     * (already fully covered) report 0.
     */
    protected static double averageOf(List<Integer> values) {
        if (values.isEmpty()) {
            return 0.0;
        }
        long sum = 0;
        for (int value : values) {
            sum += value;
        }
        return (double) sum / values.size();
    }

    /**
     * HD-DWDM hook: records one post-update population snapshot for the current
     * inner-search iteration. No-op when diversity analysis is disabled.
     * Subclasses call this once per outer iteration, after the whole population
     * has been updated, so the measurement uses a single consistent snapshot.
     */
    protected void recordDiversity(int iteration, List<CandidateSolution> population) {
        DiversityProbe probe = activeProbe.get();
        if (probe != null) {
            probe.record(iteration, population);
        }
    }

    protected abstract int runSearchIterations(
            CoveringArrayProblem problem,
            List<int[]> parameterCombinations,
            Set<InteractionKey> uncovered,
            List<CandidateSolution> population,
            int maxIterations
    );

    protected List<CandidateSolution> initializePopulation(
            CoveringArrayProblem problem,
            List<int[]> parameterCombinations,
            Set<InteractionKey> uncovered,
            int populationSize
    ) {
        List<CandidateSolution> population = new ArrayList<>(populationSize);
        for (int i = 0; i < populationSize; i++) {
            int[] values = generateRandomValidCandidate(problem, parameterCombinations, uncovered);
            population.add(new CandidateSolution(values, scoreCandidate(values, parameterCombinations, uncovered)));
        }
        return population;
    }

    protected void refreshPopulation(
            CoveringArrayProblem problem,
            List<int[]> parameterCombinations,
            Set<InteractionKey> uncovered,
            List<CandidateSolution> population
    ) {
        for (int i = 0; i < population.size(); i++) {
            CandidateSolution candidate = population.get(i);
            int updatedWeight = scoreCandidate(candidate.values(), parameterCombinations, uncovered);

            if (updatedWeight == 0) {
                int[] regenerated = generateRandomValidCandidate(problem, parameterCombinations, uncovered);
                population.set(i, new CandidateSolution(
                        regenerated,
                        scoreCandidate(regenerated, parameterCombinations, uncovered)
                ));
            } else {
                population.set(i, new CandidateSolution(candidate.values(), updatedWeight));
            }
        }
    }

    /**
     * Picks the candidate appended to the suite after each inner search.
     * Defaults to the best current population member; algorithms that keep
     * a separate memory of best positions (e.g. PSO personal bests) override it.
     */
    protected CandidateSolution selectSuiteCandidate(List<CandidateSolution> population) {
        return findBestCandidate(population);
    }

    protected CandidateSolution findBestCandidate(List<CandidateSolution> population) {
        CandidateSolution best = population.get(0);
        for (int i = 1; i < population.size(); i++) {
            CandidateSolution candidate = population.get(i);
            if (candidate.weight() > best.weight()) {
                best = candidate;
            }
        }
        return best;
    }

    protected CandidateSolution findWorstCandidate(List<CandidateSolution> population) {
        CandidateSolution worst = population.get(0);
        for (int i = 1; i < population.size(); i++) {
            CandidateSolution candidate = population.get(i);
            if (candidate.weight() < worst.weight()) {
                worst = candidate;
            }
        }
        return worst;
    }

    protected CandidateSolution pickRandomPeer(List<CandidateSolution> population, int currentIndex) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int peerIndex = random.nextInt(population.size());

        while (peerIndex == currentIndex && population.size() > 1) {
            peerIndex = random.nextInt(population.size());
        }

        return population.get(peerIndex);
    }

    protected int[] generateRandomValidCandidate(
            CoveringArrayProblem problem,
            List<int[]> parameterCombinations,
            Set<InteractionKey> uncovered
    ) {
        for (int attempt = 0; attempt < DEFAULT_REPAIR_ATTEMPTS; attempt++) {
            int[] candidate = populationSeeder.seed(problem, parameterCombinations, uncovered);

            if (!violatesConstraints(candidate, problem.constraints())) {
                return candidate;
            }
        }

        throw new IllegalStateException("Unable to generate a valid seeded candidate that satisfies the constraints.");
    }

    protected int[] buildCandidateFromInteraction(CoveringArrayProblem problem, InteractionKey seedInteraction) {
        int[] candidate = new int[problem.parameterCount()];
        Arrays.fill(candidate, Constraint.WILDCARD);

        int[] indices = seedInteraction.parameterIndices();
        int[] values = seedInteraction.values();
        for (int i = 0; i < indices.length; i++) {
            candidate[indices[i]] = values[i];
        }

        ThreadLocalRandom random = ThreadLocalRandom.current();
        int[] parameterSizes = problem.parameterSizes();

        for (int attempt = 0; attempt < DEFAULT_REPAIR_ATTEMPTS; attempt++) {
            for (int i = 0; i < candidate.length; i++) {
                if (candidate[i] == Constraint.WILDCARD) {
                    candidate[i] = random.nextInt(parameterSizes[i]);
                }
            }

            if (!violatesConstraints(candidate, problem.constraints())) {
                return Arrays.copyOf(candidate, candidate.length);
            }

            for (int i = 0; i < candidate.length; i++) {
                if (!isSeedPosition(indices, i)) {
                    candidate[i] = Constraint.WILDCARD;
                }
            }
        }

        throw new IllegalStateException("Unable to satisfy constraints while building a seeded candidate.");
    }

    private boolean isSeedPosition(int[] seedIndices, int index) {
        for (int seedIndex : seedIndices) {
            if (seedIndex == index) {
                return true;
            }
        }
        return false;
    }

    protected InteractionKey pickUncoveredInteraction(Set<InteractionKey> uncovered) {
        int targetIndex = ThreadLocalRandom.current().nextInt(uncovered.size());
        int currentIndex = 0;
        for (InteractionKey interaction : uncovered) {
            if (currentIndex == targetIndex) {
                return interaction;
            }
            currentIndex++;
        }
        return uncovered.iterator().next();
    }

    protected boolean violatesConstraints(int[] candidate, List<Constraint> constraints) {
        for (Constraint constraint : constraints) {
            if (constraint.violates(candidate)) {
                return true;
            }
        }
        return false;
    }

    protected int scoreCandidate(int[] candidate, List<int[]> parameterCombinations, Set<InteractionKey> uncovered) {
        int score = 0;
        for (InteractionKey covered : InteractionGenerator.interactionsCoveredBy(candidate, parameterCombinations)) {
            if (uncovered.contains(covered)) {
                score++;
            }
        }
        return score;
    }

    protected void removeCoveredInteractions(int[] candidate, List<int[]> parameterCombinations, Set<InteractionKey> uncovered) {
        for (InteractionKey covered : InteractionGenerator.interactionsCoveredBy(candidate, parameterCombinations)) {
            uncovered.remove(covered);
        }
    }

    protected int normalizeValue(int candidateValue, int parameterSize) {
        if (candidateValue < 0 || candidateValue >= parameterSize) {
            return ThreadLocalRandom.current().nextInt(parameterSize);
        }
        return candidateValue;
    }

    protected int[] shuffledIndices(int length) {
        int[] indices = new int[length];
        for (int i = 0; i < length; i++) {
            indices[i] = i;
        }

        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int i = length - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            int tmp = indices[i];
            indices[i] = indices[j];
            indices[j] = tmp;
        }
        return indices;
    }

    protected int levyFlightStep() {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        double beta = 1.5;
        double sigma = 0.6966;
        double u = random.nextGaussian() * sigma;
        double v = random.nextGaussian();
        double step = u / Math.pow(Math.max(1.0e-9, Math.abs(v)), 1.0 / beta);
        return (int) Math.round(step);
    }
}
