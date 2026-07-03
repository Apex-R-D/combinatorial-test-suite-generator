package com.apexrd.ctsg.algorithm;

import com.apexrd.ctsg.domain.CandidateSolution;
import com.apexrd.ctsg.domain.Constraint;
import com.apexrd.ctsg.domain.CoveringArrayProblem;
import com.apexrd.ctsg.domain.GenerationResult;
import com.apexrd.ctsg.engine.InteractionGenerator;
import com.apexrd.ctsg.engine.InteractionKey;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

@Component
public class WhaleOptimizationAlgorithm implements CombinatorialAlgorithm {

    private static final int DEFAULT_REPAIR_ATTEMPTS = 128;
    private static final double A_MAX = 2.0;
    private static final double B = 5.0;

    @Override
    public AlgorithmMetadata metadata() {
        return new AlgorithmMetadata(
                "woa",
                "Whale Optimization Algorithm",
                "Numeric port of the legacy population-based WOA search strategy.",
                true,
                true
        );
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
        int safetyCounter = 0;

        while (!uncovered.isEmpty()) {
            runWoaIterations(problem, parameterCombinations, uncovered, population, context.maxSearchIterations());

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
                convergenceHistory
        );
    }

    private List<CandidateSolution> initializePopulation(
            CoveringArrayProblem problem,
            List<int[]> parameterCombinations,
            Set<InteractionKey> uncovered,
            int populationSize
    ) {
        List<CandidateSolution> population = new ArrayList<>(populationSize);
        for (int i = 0; i < populationSize; i++) {
            int[] values = generateRandomValidCandidate(problem);
            population.add(new CandidateSolution(values, scoreCandidate(values, parameterCombinations, uncovered)));
        }
        return population;
    }

    private void runWoaIterations(
            CoveringArrayProblem problem,
            List<int[]> parameterCombinations,
            Set<InteractionKey> uncovered,
            List<CandidateSolution> population,
            int maxIterations
    ) {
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

                    if (p < 0.5) {
                        if (Math.abs(aCoefficient) < 1.0) {
                            CandidateSolution peer = pickRandomPeer(population, index);
                            candidateValues = generateEncirclePrey1(current.values(), peer.values(), problem, a);
                        } else {
                            candidateValues = generateEncirclePrey2(current.values(), bestCandidate.values(), problem, a);
                        }
                    } else {
                        candidateValues = generateBubbleNet(current.values(), bestCandidate.values(), problem);
                    }

                    if (!violatesConstraints(candidateValues, problem.constraints())) {
                        candidateWeight = scoreCandidate(candidateValues, parameterCombinations, uncovered);
                        break;
                    }
                }

                if (candidateValues == null) {
                    throw new IllegalStateException("WOA failed to generate a valid candidate within retry limits.");
                }

                if (candidateWeight > current.weight()) {
                    population.set(index, new CandidateSolution(candidateValues, candidateWeight));
                }
            }
        }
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
            int d = (int) Math.ceil((c * randomPeer[i]) - next[i]);
            int item = randomPeer[i] - (((int) currentA) * d);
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
            int d = (int) Math.ceil((c * best[i]) - next[i]);
            int item = best[i] - (((int) currentA) * d);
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
            double k = 180 * random.nextDouble(-1.0, 1.0) / Math.PI;
            int distance = (int) Math.ceil((c * best[i]) - next[i]);
            int item = best[i] + (int) (distance * Math.exp(B * k) * Math.cos(2 * Math.PI * k));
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
                int[] regenerated = generateRandomValidCandidate(problem);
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

    private int[] generateRandomValidCandidate(CoveringArrayProblem problem) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int[] parameterSizes = problem.parameterSizes();

        for (int attempt = 0; attempt < DEFAULT_REPAIR_ATTEMPTS; attempt++) {
            int[] candidate = new int[parameterSizes.length];
            for (int i = 0; i < parameterSizes.length; i++) {
                candidate[i] = random.nextInt(parameterSizes[i]);
            }

            if (!violatesConstraints(candidate, problem.constraints())) {
                return candidate;
            }
        }

        throw new IllegalStateException("Unable to generate a valid random candidate that satisfies the constraints.");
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
