package com.apexrd.ctsg.engine;

import java.util.Arrays;

public final class InteractionKey {

    private final int[] parameterIndices;
    private final int[] values;
    private final int hashCode;

    public InteractionKey(int[] parameterIndices, int[] values) {
        this.parameterIndices = Arrays.copyOf(parameterIndices, parameterIndices.length);
        this.values = Arrays.copyOf(values, values.length);
        this.hashCode = 31 * Arrays.hashCode(this.parameterIndices) + Arrays.hashCode(this.values);
    }

    public int[] parameterIndices() {
        return Arrays.copyOf(parameterIndices, parameterIndices.length);
    }

    public int[] values() {
        return Arrays.copyOf(values, values.length);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof InteractionKey that)) {
            return false;
        }
        return Arrays.equals(parameterIndices, that.parameterIndices)
                && Arrays.equals(values, that.values);
    }

    @Override
    public int hashCode() {
        return hashCode;
    }
}

