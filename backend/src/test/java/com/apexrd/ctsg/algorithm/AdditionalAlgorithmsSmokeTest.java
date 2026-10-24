package com.apexrd.ctsg.algorithm;

import com.apexrd.ctsg.algorithm.diversification.GreedyAcceptanceStrategy;
import com.apexrd.ctsg.algorithm.diversification.IdentityMovementPerturbation;
import com.apexrd.ctsg.algorithm.diversification.LevyFlightMovementPerturbation;
import com.apexrd.ctsg.algorithm.diversification.RandomPopulationSeeder;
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
                new JayaAlgorithm(
                        new AlgorithmMetadata("jaya", "Jaya Algorithm",
                                "Numeric port of the legacy Jaya search strategy for constrained covering arrays.", true, true),
                        new IdentityMovementPerturbation(),
                        new GreedyAcceptanceStrategy(),
                        new RandomPopulationSeeder()
                ),
                new SineCosineAlgorithm(
                        new AlgorithmMetadata("sine-cosine", "Sine Cosine Algorithm",
                                "Numeric port of the legacy Sine Cosine search strategy.", true, true),
                        new IdentityMovementPerturbation(),
                        new GreedyAcceptanceStrategy(),
                        new RandomPopulationSeeder()
                ),
                new FlowerPollinationAlgorithm(
                        new AlgorithmMetadata("flower-pollination", "Flower Pollination Algorithm",
                                "Numeric port of the legacy Flower Pollination search strategy.", true, true),
                        new IdentityMovementPerturbation(),
                        new GreedyAcceptanceStrategy(),
                        new RandomPopulationSeeder()
                ),
                new CuckooSearchAlgorithm(
                        new AlgorithmMetadata("cuckoo", "Cuckoo Search Algorithm",
                                "Numeric port of the legacy Cuckoo Search strategy.", true, true),
                        new LevyFlightMovementPerturbation(),
                        new GreedyAcceptanceStrategy(),
                        new RandomPopulationSeeder()
                ),
                new LateAcceptanceHillClimbingAlgorithm(
                        new AlgorithmMetadata("lahc", "Late Acceptance Hill Climbing",
                                "Numeric port of the legacy LAHC search strategy for constrained covering arrays.", true, true),
                        new LevyFlightMovementPerturbation(),
                        new GreedyAcceptanceStrategy(),
                        new RandomPopulationSeeder()
                ),
                new AquilaOptimizerAlgorithm(
                        new AlgorithmMetadata("ao", "Aquila Optimizer (AO)",
                                "Swarm-intelligence metaheuristic inspired by Aquila eagle hunting strategies.", true, true),
                        new IdentityMovementPerturbation(),
                        new GreedyAcceptanceStrategy(),
                        new RandomPopulationSeeder()
                ),
                new ParticleSwarmOptimizationAlgorithm(
                        new AlgorithmMetadata("pso", "Particle Swarm Optimization (PSO)",
                                "Inertia-weighted PSO with velocity clamping and personal/global best memory.", true, true),
                        new IdentityMovementPerturbation(),
                        new RandomPopulationSeeder()
                ),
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
