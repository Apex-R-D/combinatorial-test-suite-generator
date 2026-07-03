package com.apexrd.ctsg.domain;

import java.util.Arrays;

public final class Constraint {

    public static final int WILDCARD = -1;

    private final int[] values;

    public Constraint(int[] values) {
        this.values = Arrays.copyOf(values, values.length);
    }

    public boolean violates(int[] testCase) {
        for (int i = 0; i < values.length; i++) {
            if (values[i] != WILDCARD && values[i] != testCase[i]) {
                return false;
            }
        }
        return true;
    }

    public boolean forbidsInteraction(int[] parameterIndices, int[] interactionValues) {
        int matchedSpecifiedValues = 0;

        for (int i = 0; i < values.length; i++) {
            if (values[i] == WILDCARD) {
                continue;
            }

            boolean found = false;
            for (int j = 0; j < parameterIndices.length; j++) {
                if (parameterIndices[j] == i && interactionValues[j] == values[i]) {
                    found = true;
                    matchedSpecifiedValues++;
                    break;
                }
            }

            if (!found) {
                return false;
            }
        }

        return matchedSpecifiedValues > 0;
    }

    public int[] values() {
        return Arrays.copyOf(values, values.length);
    }
}

