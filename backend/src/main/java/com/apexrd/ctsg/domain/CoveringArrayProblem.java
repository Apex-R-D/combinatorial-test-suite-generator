package com.apexrd.ctsg.domain;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class CoveringArrayProblem {

    private final int[] parameterSizes;
    private final int interactionStrength;
    private final List<Constraint> constraints;

    public CoveringArrayProblem(int[] parameterSizes, int interactionStrength, List<Constraint> constraints) {
        this.parameterSizes = Arrays.copyOf(parameterSizes, parameterSizes.length);
        this.interactionStrength = interactionStrength;
        this.constraints = Collections.unmodifiableList(new ArrayList<>(constraints));
    }

    public int[] parameterSizes() {
        return Arrays.copyOf(parameterSizes, parameterSizes.length);
    }

    public int parameterCount() {
        return parameterSizes.length;
    }

    public int interactionStrength() {
        return interactionStrength;
    }

    public List<Constraint> constraints() {
        return constraints;
    }

    public boolean hasConstraints() {
        return !constraints.isEmpty();
    }
}

