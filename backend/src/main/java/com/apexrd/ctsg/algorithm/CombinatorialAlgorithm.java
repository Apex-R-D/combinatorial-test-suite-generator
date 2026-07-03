package com.apexrd.ctsg.algorithm;

import com.apexrd.ctsg.domain.GenerationResult;

public interface CombinatorialAlgorithm {

    AlgorithmMetadata metadata();

    GenerationResult generate(GenerationContext context);
}

