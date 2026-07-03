package com.apexrd.ctsg.domain;

import java.util.Arrays;

public final class CandidateSolution {

    private final int[] values;
    private final int weight;

    public CandidateSolution(int[] values, int weight) {
        this.values = Arrays.copyOf(values, values.length);
        this.weight = weight;
    }

    public int[] values() {
        return Arrays.copyOf(values, values.length);
    }

    public int weight() {
        return weight;
    }
}

