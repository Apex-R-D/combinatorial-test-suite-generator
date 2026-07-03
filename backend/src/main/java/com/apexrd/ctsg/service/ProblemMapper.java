package com.apexrd.ctsg.service;

import com.apexrd.ctsg.domain.Constraint;
import com.apexrd.ctsg.domain.CoveringArrayProblem;
import com.apexrd.ctsg.exception.BadRequestException;
import com.apexrd.ctsg.model.api.GenerateTestSuiteRequest;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class ProblemMapper {

    public CoveringArrayProblem toProblem(GenerateTestSuiteRequest request) {
        int[] parameterSizes = request.parameters().stream()
                .mapToInt(Integer::intValue)
                .toArray();

        List<Constraint> constraints = new ArrayList<>();
        if (request.constraints() != null) {
            for (List<Integer> rawConstraint : request.constraints()) {
                constraints.add(mapConstraint(rawConstraint, parameterSizes));
            }
        }

        return new CoveringArrayProblem(parameterSizes, request.interactionStrength(), constraints);
    }

    private Constraint mapConstraint(List<Integer> rawConstraint, int[] parameterSizes) {
        if (rawConstraint.size() != parameterSizes.length) {
            throw new BadRequestException("Each constraint must have the same length as the parameters list.");
        }

        int[] values = new int[rawConstraint.size()];
        for (int i = 0; i < rawConstraint.size(); i++) {
            int value = rawConstraint.get(i);
            if (value < Constraint.WILDCARD) {
                throw new BadRequestException("Constraint values must be -1 or a valid zero-based value index.");
            }
            if (value >= parameterSizes[i]) {
                throw new BadRequestException("Constraint value " + value + " is out of range for parameter index " + i + ".");
            }
            values[i] = value;
        }

        return new Constraint(values);
    }
}

