package com.apexrd.ctsg.algorithm;

import com.apexrd.ctsg.domain.CandidateSolution;
import com.apexrd.ctsg.domain.CoveringArrayProblem;
import com.apexrd.ctsg.domain.GenerationResult;
import com.apexrd.ctsg.engine.InteractionKey;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

@Component
public class QwoaAlgorithm extends AbstractPopulationSearchAlgorithm {

    private static final double A_MAX = 2.0;
    private static final double B = 5.0;

    @Override
    public AlgorithmMetadata metadata() {
        return new AlgorithmMetadata(
                "qwoa",
                "QWOA",
                "Numeric port of the legacy Q-learning Whale Optimization Algorithm.",
                true,
                true
        );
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
        double[][] qTable = new double[3][3];
        int currentStateId = ThreadLocalRandom.current().nextInt(3);
        int currentActionId = ThreadLocalRandom.current().nextInt(3);
        int bestEverWeight = findBestCandidate(population).weight();
        int convergenceIteration = 0;

        for (int iteration = 0; iteration < maxIterations; iteration++) {
            double a = A_MAX - ((double) iteration * A_MAX / Math.max(1, maxIterations));

            for (int index = 0; index < population.size(); index++) {
                CandidateSolution current = population.get(index);
                int[] candidateValues = null;
                int candidateWeight = -1;
                int reward = -1;

                for (int attempt = 0; attempt < DEFAULT_REPAIR_ATTEMPTS; attempt++) {
                    candidateValues = generateQwoaCandidate(
                            population,
                            index,
                            current.values(),
                            findBestCandidate(population).values(),
                            problem,
                            a,
                            currentActionId
                    );

                    if (!violatesConstraints(candidateValues, problem.constraints())) {
                        candidateWeight = scoreCandidate(candidateValues, parameterCombinations, uncovered);
                        break;
                    }
                }

                if (candidateValues == null) {
                    throw new IllegalStateException("QWOA failed to generate a valid candidate within retry limits.");
                }

                if (candidateWeight > current.weight()) {
                    population.set(index, new CandidateSolution(candidateValues, candidateWeight));
                    reward = 1;
                }

                int nextStateId = currentActionId;
                int nextActionId = bestAction(qTable[nextStateId]);
                double maxValue = qTable[nextStateId][nextActionId];
                double currentStateValue = qTable[currentStateId][currentActionId];
                double alpha = 1.0 - (0.9 * (((double) index + 1) / Math.max(1, population.size())));
                double gamma = 0.85;

                qTable[currentStateId][currentActionId] =
                        currentStateValue + alpha * (reward + (gamma * maxValue) - currentStateValue);

                currentStateId = nextStateId;
                currentActionId = nextActionId;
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

    protected int[] generateQwoaCandidate(
            List<CandidateSolution> population,
            int currentIndex,
            int[] current,
            int[] best,
            CoveringArrayProblem problem,
            double a,
            int actionId
    ) {
        return switch (actionId) {
            case 0 -> generateEncirclePrey2(current, best, problem, a);
            case 1 -> generateBubbleNet(current, best, problem);
            case 2 -> {
                CandidateSolution peer = pickRandomPeer(population, currentIndex);
                yield generateEncirclePrey1(current, peer.values(), problem, a);
            }
            default -> throw new IllegalStateException("Unsupported QWOA action: " + actionId);
        };
    }

    protected int[] generateEncirclePrey1(int[] current, int[] peer, CoveringArrayProblem problem, double a) {
        int[] next = Arrays.copyOf(current, current.length);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int[] parameterSizes = problem.parameterSizes();

        for (int i = 0; i < next.length; i++) {
            double r = random.nextDouble();
            double currentA = (2 * a * r) - a;
            double c = 2 * r;
            double d = Math.abs((c * peer[i]) - next[i]);
            int item = (int) Math.round(peer[i] - (currentA * d));
            next[i] = normalizeValue(item, parameterSizes[i]);
        }

        return next;
    }

    protected int[] generateEncirclePrey2(int[] current, int[] best, CoveringArrayProblem problem, double a) {
        int[] next = Arrays.copyOf(current, current.length);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int[] parameterSizes = problem.parameterSizes();

        for (int i = 0; i < next.length; i++) {
            double r = random.nextDouble();
            double currentA = (2 * a * r) - a;
            double c = 2 * r;
            double d = Math.abs((c * best[i]) - next[i]);
            int item = (int) Math.round(best[i] - (currentA * d));
            next[i] = normalizeValue(item, parameterSizes[i]);
        }

        return next;
    }

    protected int[] generateBubbleNet(int[] current, int[] best, CoveringArrayProblem problem) {
        int[] next = Arrays.copyOf(current, current.length);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int[] parameterSizes = problem.parameterSizes();

        for (int i = 0; i < next.length; i++) {
            double r = random.nextDouble();
            double c = 2 * r;
            double k = random.nextDouble(-1.0, 1.0);
            double distance = Math.abs((c * best[i]) - next[i]);
            int item = (int) Math.round(best[i] + (distance * Math.exp(B * k) * Math.cos(2 * Math.PI * k)));
            next[i] = normalizeValue(item, parameterSizes[i]);
        }

        return next;
    }

    protected int bestAction(double[] stateValues) {
        int bestAction = 0;
        double bestValue = stateValues[0];

        for (int i = 1; i < stateValues.length; i++) {
            if (stateValues[i] > bestValue) {
                bestValue = stateValues[i];
                bestAction = i;
            }
        }

        return bestAction;
    }
}
