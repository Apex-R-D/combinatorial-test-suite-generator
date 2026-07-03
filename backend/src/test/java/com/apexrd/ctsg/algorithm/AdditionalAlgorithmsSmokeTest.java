package com.apexrd.ctsg.algorithm;

import com.apexrd.ctsg.domain.Constraint;
import com.apexrd.ctsg.domain.CoveringArrayProblem;
import com.apexrd.ctsg.domain.GenerationResult;
import com.apexrd.ctsg.engine.InteractionGenerator;
import com.apexrd.ctsg.engine.InteractionKey;
import com.apexrd.ctsg.model.api.OutputMode;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdditionalAlgorithmsSmokeTest {

    static Stream<CombinatorialAlgorithm> algorithms() {
        return Stream.of(
                new JayaAlgorithm(),
                new SineCosineAlgorithm(),
                new FlowerPollinationAlgorithm(),
                new CuckooSearchAlgorithm(),
                new LateAcceptanceHillClimbingAlgorithm(),
                new QwoaAlgorithm(),
                new QwoaEmcAlgorithm()
        );
    }

    @ParameterizedTest
    @MethodSource("algorithms")
    void generatesAValidConstrainedSuite(CombinatorialAlgorithm algorithm) {
        CoveringArrayProblem problem = new CoveringArrayProblem(
                new int[]{2, 2, 2},
                2,
                List.of(new Constraint(new int[]{Constraint.WILDCARD, 1, 1}))
        );

        GenerationContext context = new GenerationContext(problem, OutputMode.SIZE_AND_TEST_CASES, 20, 24);
        GenerationResult result = algorithm.generate(context);

        List<int[]> parameterCombinations = InteractionGenerator.generateParameterCombinations(
                problem.parameterCount(),
                problem.interactionStrength()
        );
        Set<InteractionKey> uncovered = InteractionGenerator.generateUncoveredInteractions(problem, parameterCombinations);

        assertFalse(result.testCases().isEmpty(), algorithm.metadata().name() + " returned an empty suite.");

        for (int[] testCase : result.testCases()) {
            for (Constraint constraint : problem.constraints()) {
                assertFalse(constraint.violates(testCase), algorithm.metadata().name() + " produced a forbidden test case.");
            }

            for (InteractionKey covered : InteractionGenerator.interactionsCoveredBy(testCase, parameterCombinations)) {
                uncovered.remove(covered);
            }
        }

        assertTrue(uncovered.isEmpty(), algorithm.metadata().name() + " did not cover all required interactions.");
    }
}
