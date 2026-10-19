package com.apexrd.ctsg.algorithm;

import com.apexrd.ctsg.algorithm.diversification.AcceptanceStrategy;
import com.apexrd.ctsg.algorithm.diversification.MovementPerturbation;
import com.apexrd.ctsg.algorithm.diversification.PopulationSeeder;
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

public class WhaleOptimizationAlgorithm implements CombinatorialAlgorithm {

    private static final int DEFAULT_REPAIR_ATTEMPTS = 128;
    private static final int MAX_NO_IMPROVEMENT = 20;
    private static final double A_MAX = 2.0;
    private static final double B = 5.0;

    private final AlgorithmMetadata metadata;
    private final MovementPerturbation movementPerturbation;
    private final AcceptanceStrategy acceptanceStrategy;
    private final PopulationSeeder populationSeeder;

    public WhaleOptimizationAlgorithm(
            AlgorithmMetadata metadata,
            MovementPerturbation movementPerturbation,
            AcceptanceStrategy acceptanceStrategy,
            PopulationSeeder populationSeeder
    ) {
        this.metadata = metadata;
        this.movementPerturbation = movementPerturbation;
        this.acceptanceStrategy = acceptanceStrategy;
        this.populationSeeder = populationSeeder;
    }

    @Override
    public AlgorithmMetadata metadata() {
        return metadata;
    }

    @Override
    public GenerationResult generate(GenerationContext context) {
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
        }

        while (!uncovered.isEmpty()) {
            int stepConvergenceIteration =
                    runWoaIterations(problem, parameterCombinations, uncovered, population, context.maxSearchIterations(), probe);
            stepConvergenceIterations.add(stepConvergenceIteration);

            CandidateSolution best = findBestCandidate(population);
            generatedSuite.add(best.values());
            removeCoveredInteractions(best.values(), parameterCombinations, uncovered);
            convergenceHistory.add(uncovered.size());
            refreshPopulation(problem, parameterCombinations, uncovered, population);

            safetyCounter++;
            if (safetyCounter > initialInteractionCount + 1_000) {
                throw new IllegalStateException("WOA generation exceeded a safe number of iterations.");
            }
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

    private static double averageOf(List<Integer> values) {
        if (values.isEmpty()) {
            return 0.0;
        }
        long sum = 0;
        for (int value : values) {
            sum += value;
        }
        return (double) sum / values.size();
    }

    private List<CandidateSolution> initializePopulation(
            CoveringArrayProblem problem,
            List<int[]> parameterCombinations,
            Set<InteractionKey> uncovered,
            int populationSize
    ) {
        List<CandidateSolution> population = new ArrayList<>(populationSize);
        for (int i = 0; i < populationSize; i++) {
            int[] values = generateSeededValidCandidate(problem, parameterCombinations, uncovered);
            population.add(new CandidateSolution(values, scoreCandidate(values, parameterCombinations, uncovered)));
        }
        return population;
    }

    private int runWoaIterations(
            CoveringArrayProblem problem,
            List<int[]> parameterCombinations,
            Set<InteractionKey> uncovered,
            List<CandidateSolution> population,
            int maxIterations,
            DiversityProbe probe
    ) {
        int noImprovement = 0;
        int successiveNoImprovement = 1;
        int bestEverWeight = findBestCandidate(population).weight();
        int convergenceIteration = 0;

        for (int iteration = 0; iteration < maxIterations; iteration++) {
            double a = A_MAX - ((double) iteration * A_MAX / Math.max(1, maxIterations));

            for (int index = 0; index < population.size(); index++) {
                CandidateSolution current = population.get(index);
                CandidateSolution bestCandidate = findBestCandidate(population);

                int[] candidateValues = null;
                int candidateWeight = -1;

                for (int attempt = 0; attempt < DEFAULT_REPAIR_ATTEMPTS; attempt++) {
                    ThreadLocalRandom random = ThreadLocalRandom.current();
                    double p = random.nextDouble();
                    double aCoefficient = (2 * a * random.nextDouble()) - a;

                    int[] moved;
                    if (p < 0.5) {
                        if (Math.abs(aCoefficient) < 1.0) {
                            moved = generateEncirclePrey2(current.values(), bestCandidate.values(), problem, a);
                        } else {
                            CandidateSolution peer = pickRandomPeer(population, index);
                            moved = generateEncirclePrey1(current.values(), peer.values(), problem, a);
                        }
                    } else {
                        moved = generateBubbleNet(current.values(), bestCandidate.values(), problem);
                    }

                    candidateValues = movementPerturbation.perturb(moved, problem);

                    if (!violatesConstraints(candidateValues, problem.constraints())) {
                        candidateWeight = scoreCandidate(candidateValues, parameterCombinations, uncovered);
                        break;
                    }
                }

                if (candidateValues == null) {
                    throw new IllegalStateException("WOA failed to generate a valid candidate within retry limits.");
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

            if (probe != null) {
                probe.record(iteration, population);
            }

            int iterationBestWeight = findBestCandidate(population).weight();
            if (iterationBestWeight > bestEverWeight) {
                bestEverWeight = iterationBestWeight;
                convergenceIteration = iteration + 1;
            }
        }

        return convergenceIteration;
    }

    private CandidateSolution pickRandomPeer(List<CandidateSolution> population, int currentIndex) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int peerIndex = random.nextInt(population.size());

        while (peerIndex == currentIndex && population.size() > 1) {
            peerIndex = random.nextInt(population.size());
        }

        return population.get(peerIndex);
    }

    private int[] generateEncirclePrey1(int[] current, int[] randomPeer, CoveringArrayProblem problem, double a) {
        int[] next = Arrays.copyOf(current, current.length);
        int[] parameterSizes = problem.parameterSizes();
        ThreadLocalRandom random = ThreadLocalRandom.current();

        for (int i = 0; i < next.length; i++) {
            double r = random.nextDouble();
            double currentA = (2 * a * r) - a;
            double c = 2 * r;
            double d = Math.abs((c * randomPeer[i]) - next[i]);
            int item = (int) Math.round(randomPeer[i] - (currentA * d));
            next[i] = normalizeValue(item, parameterSizes[i], random);
        }

        return next;
    }

    private int[] generateEncirclePrey2(int[] current, int[] best, CoveringArrayProblem problem, double a) {
        int[] next = Arrays.copyOf(current, current.length);
        int[] parameterSizes = problem.parameterSizes();
        ThreadLocalRandom random = ThreadLocalRandom.current();

        for (int i = 0; i < next.length; i++) {
            double r = random.nextDouble();
            double currentA = (2 * a * r) - a;
            double c = 2 * r;
            double d = Math.abs((c * best[i]) - next[i]);
            int item = (int) Math.round(best[i] - (currentA * d));
            next[i] = normalizeValue(item, parameterSizes[i], random);
        }

        return next;
    }

    private int[] generateBubbleNet(int[] current, int[] best, CoveringArrayProblem problem) {
        int[] next = Arrays.copyOf(current, current.length);
        int[] parameterSizes = problem.parameterSizes();
        ThreadLocalRandom random = ThreadLocalRandom.current();

        for (int i = 0; i < next.length; i++) {
            double r = random.nextDouble();
            double c = 2 * r;
            double k = random.nextDouble(-1.0, 1.0);
            double distance = Math.abs((c * best[i]) - next[i]);
            int item = (int) Math.round(best[i] + (distance * Math.exp(B * k) * Math.cos(2 * Math.PI * k)));
            next[i] = normalizeValue(item, parameterSizes[i], random);
        }

        return next;
    }

    private int normalizeValue(int candidateValue, int parameterSize, ThreadLocalRandom random) {
        if (candidateValue < 0 || candidateValue >= parameterSize) {
            return random.nextInt(parameterSize);
        }
        return candidateValue;
    }

    private void refreshPopulation(
            CoveringArrayProblem problem,
            List<int[]> parameterCombinations,
            Set<InteractionKey> uncovered,
            List<CandidateSolution> population
    ) {
        for (int i = 0; i < population.size(); i++) {
            CandidateSolution candidate = population.get(i);
            int updatedWeight = scoreCandidate(candidate.values(), parameterCombinations, uncovered);

            if (updatedWeight == 0) {
                int[] regenerated = generateSeededValidCandidate(problem, parameterCombinations, uncovered);
                population.set(i, new CandidateSolution(
                        regenerated,
                        scoreCandidate(regenerated, parameterCombinations, uncovered)
                ));
            } else {
                population.set(i, new CandidateSolution(candidate.values(), updatedWeight));
            }
        }
    }

    private CandidateSolution findBestCandidate(List<CandidateSolution> population) {
        CandidateSolution best = population.get(0);

        for (int i = 1; i < population.size(); i++) {
            CandidateSolution candidate = population.get(i);
            if (candidate.weight() > best.weight()) {
                best = candidate;
            }
        }

        return best;
    }

    private int[] generateSeededValidCandidate(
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

    private boolean violatesConstraints(int[] candidate, List<Constraint> constraints) {
        for (Constraint constraint : constraints) {
            if (constraint.violates(candidate)) {
                return true;
            }
        }
        return false;
    }

    private int scoreCandidate(int[] candidate, List<int[]> parameterCombinations, Set<InteractionKey> uncovered) {
        int score = 0;
        for (InteractionKey covered : InteractionGenerator.interactionsCoveredBy(candidate, parameterCombinations)) {
            if (uncovered.contains(covered)) {
                score++;
            }
        }
        return score;
    }

    private void removeCoveredInteractions(int[] candidate, List<int[]> parameterCombinations, Set<InteractionKey> uncovered) {
        for (InteractionKey covered : InteractionGenerator.interactionsCoveredBy(candidate, parameterCombinations)) {
            uncovered.remove(covered);
        }
    }
}
