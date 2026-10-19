package com.apexrd.ctsg.algorithm;

import com.apexrd.ctsg.domain.CandidateSolution;
import com.apexrd.ctsg.domain.CoveringArrayProblem;
import com.apexrd.ctsg.domain.GenerationResult;
import com.apexrd.ctsg.engine.InteractionKey;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

@Component
public class QwoaEmcAlgorithm extends QwoaAlgorithm {

    private static final int MAX_NO_IMPROVEMENT = 20;

    @Override
    public AlgorithmMetadata metadata() {
        return new AlgorithmMetadata(
                "qwoa-emc",
                "QWOA-EMC",
                "Numeric port of the legacy Q-learning WOA with enhanced Monte Carlo acceptance.",
                true,
                true
        );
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
        int noImprovement = 0;
        int successiveNoImprovement = 1;
        int bestEverWeight = findBestCandidate(population).weight();
        int convergenceIteration = 0;

        for (int iteration = 0; iteration < maxIterations; iteration++) {
            double a = 2.0 - ((double) iteration * 2.0 / Math.max(1, maxIterations));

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
                    throw new IllegalStateException("QWOA-EMC failed to generate a valid candidate within retry limits.");
                }

                if (candidateWeight > current.weight()) {
                    population.set(index, new CandidateSolution(candidateValues, candidateWeight));
                    reward = 1;
                    noImprovement = 0;
                    successiveNoImprovement = 1;
                } else {
                    int distance = current.weight() - candidateWeight;
                    double randomValue = ThreadLocalRandom.current().nextDouble();
                    double acceptance = Math.exp((-distance * Math.max(1, iteration + 1)) / (double) successiveNoImprovement);

                    if (randomValue < acceptance) {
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
}
