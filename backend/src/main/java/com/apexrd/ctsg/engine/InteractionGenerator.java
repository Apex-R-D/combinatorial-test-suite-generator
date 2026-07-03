package com.apexrd.ctsg.engine;

import com.apexrd.ctsg.domain.Constraint;
import com.apexrd.ctsg.domain.CoveringArrayProblem;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class InteractionGenerator {

    private InteractionGenerator() {
    }

    public static List<int[]> generateParameterCombinations(int parameterCount, int interactionStrength) {
        List<int[]> combinations = new ArrayList<>();
        buildCombinations(0, 0, interactionStrength, new int[interactionStrength], parameterCount, combinations);
        return combinations;
    }

    public static Set<InteractionKey> generateUncoveredInteractions(
            CoveringArrayProblem problem,
            List<int[]> parameterCombinations
    ) {
        Set<InteractionKey> uncovered = new HashSet<>();
        int[] parameterSizes = problem.parameterSizes();

        for (int[] parameterCombination : parameterCombinations) {
            enumerateValues(problem.constraints(), parameterSizes, parameterCombination, 0,
                    new int[parameterCombination.length], uncovered);
        }

        return uncovered;
    }

    public static List<InteractionKey> interactionsCoveredBy(int[] testCase, List<int[]> parameterCombinations) {
        List<InteractionKey> interactions = new ArrayList<>(parameterCombinations.size());
        for (int[] parameterCombination : parameterCombinations) {
            int[] values = new int[parameterCombination.length];
            for (int i = 0; i < parameterCombination.length; i++) {
                values[i] = testCase[parameterCombination[i]];
            }
            interactions.add(new InteractionKey(parameterCombination, values));
        }
        return interactions;
    }

    private static void buildCombinations(
            int start,
            int depth,
            int interactionStrength,
            int[] current,
            int parameterCount,
            List<int[]> combinations
    ) {
        if (depth == interactionStrength) {
            combinations.add(Arrays.copyOf(current, current.length));
            return;
        }

        for (int i = start; i <= parameterCount - (interactionStrength - depth); i++) {
            current[depth] = i;
            buildCombinations(i + 1, depth + 1, interactionStrength, current, parameterCount, combinations);
        }
    }

    private static void enumerateValues(
            List<Constraint> constraints,
            int[] parameterSizes,
            int[] parameterCombination,
            int depth,
            int[] values,
            Set<InteractionKey> uncovered
    ) {
        if (depth == parameterCombination.length) {
            if (!isForbidden(constraints, parameterCombination, values)) {
                uncovered.add(new InteractionKey(parameterCombination, values));
            }
            return;
        }

        int parameterIndex = parameterCombination[depth];
        for (int value = 0; value < parameterSizes[parameterIndex]; value++) {
            values[depth] = value;
            enumerateValues(constraints, parameterSizes, parameterCombination, depth + 1, values, uncovered);
        }
    }

    private static boolean isForbidden(List<Constraint> constraints, int[] parameterCombination, int[] values) {
        for (Constraint constraint : constraints) {
            if (constraint.forbidsInteraction(parameterCombination, values)) {
                return true;
            }
        }
        return false;
    }
}

