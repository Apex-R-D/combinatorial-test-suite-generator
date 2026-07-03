package com.apexrd.ctsg.algorithm;

import com.apexrd.ctsg.domain.Constraint;
import com.apexrd.ctsg.domain.CoveringArrayProblem;
import com.apexrd.ctsg.domain.GenerationResult;
import com.apexrd.ctsg.engine.InteractionGenerator;
import com.apexrd.ctsg.engine.InteractionKey;
import com.apexrd.ctsg.model.api.OutputMode;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WhaleOptimizationAlgorithmTest {

    private final WhaleOptimizationAlgorithm algorithm = new WhaleOptimizationAlgorithm();

    @Test
    void generatesAValidSuiteThatCoversRemainingInteractions() {
        CoveringArrayProblem problem = new CoveringArrayProblem(
                new int[]{2, 2, 2},
                2,
                List.of(new Constraint(new int[]{Constraint.WILDCARD, 1, 1}))
        );

        GenerationContext context = new GenerationContext(problem, OutputMode.SIZE_AND_TEST_CASES, 24, 32);

        GenerationResult result = algorithm.generate(context);

        List<int[]> parameterCombinations = InteractionGenerator.generateParameterCombinations(
                problem.parameterCount(),
                problem.interactionStrength()
        );
        Set<InteractionKey> uncovered = InteractionGenerator.generateUncoveredInteractions(problem, parameterCombinations);

        assertFalse(result.testCases().isEmpty());

        for (int[] testCase : result.testCases()) {
            for (Constraint constraint : problem.constraints()) {
                assertFalse(constraint.violates(testCase));
            }

            for (InteractionKey covered : InteractionGenerator.interactionsCoveredBy(testCase, parameterCombinations)) {
                uncovered.remove(covered);
            }
        }

        assertTrue(uncovered.isEmpty());
    }
}
