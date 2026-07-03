package com.apexrd.ctsg.service;

import com.apexrd.ctsg.algorithm.CombinatorialAlgorithm;
import com.apexrd.ctsg.algorithm.GenerationContext;
import com.apexrd.ctsg.domain.GenerationResult;
import com.apexrd.ctsg.exception.NotFoundException;
import com.apexrd.ctsg.model.api.AlgorithmSummary;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AlgorithmRegistry {

    private final Map<String, CombinatorialAlgorithm> algorithmsById;

    public AlgorithmRegistry(List<CombinatorialAlgorithm> algorithms) {
        this.algorithmsById = algorithms.stream()
                .collect(Collectors.toUnmodifiableMap(
                        algorithm -> algorithm.metadata().id(),
                        Function.identity()
                ));
    }

    public List<AlgorithmSummary> listAlgorithms() {
        return algorithmsById.values().stream()
                .map(algorithm -> new AlgorithmSummary(
                        algorithm.metadata().id(),
                        algorithm.metadata().name(),
                        algorithm.metadata().description(),
                        algorithm.metadata().supportsConstraints(),
                        algorithm.metadata().supportsHigherStrength()
                ))
                .sorted(Comparator.comparing(AlgorithmSummary::name))
                .toList();
    }

    public GenerationResult generate(String algorithmId, GenerationContext context) {
        CombinatorialAlgorithm algorithm = algorithmsById.get(algorithmId);
        if (algorithm == null) {
            throw new NotFoundException("Unknown algorithm: " + algorithmId);
        }
        return algorithm.generate(context);
    }
}

