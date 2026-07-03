package com.apexrd.ctsg.engine;

import com.apexrd.ctsg.domain.CoveringArrayProblem;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class InteractionGeneratorTest {

    @Test
    void generatesExpectedPairwiseInteractionsForBinaryTriple() {
        CoveringArrayProblem problem = new CoveringArrayProblem(new int[]{2, 2, 2}, 2, List.of());
        List<int[]> combinations = InteractionGenerator.generateParameterCombinations(3, 2);
        Set<InteractionKey> uncovered = InteractionGenerator.generateUncoveredInteractions(problem, combinations);

        assertEquals(3, combinations.size());
        assertEquals(12, uncovered.size());
    }
}

