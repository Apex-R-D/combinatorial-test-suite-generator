package com.apexrd.ctsg.service;

import com.apexrd.ctsg.exception.BadRequestException;
import com.apexrd.ctsg.model.api.GenerateTestSuiteRequest;
import org.springframework.stereotype.Component;

@Component
public class RequestValidationService {

    private static final int DEFAULT_CANDIDATE_POOL_SIZE = 48;
    private static final int DEFAULT_MAX_SEARCH_ITERATIONS = 96;
    private static final int DEFAULT_NUMBER_OF_RUNS = 1;
    private static final int MAX_POOL_SIZE = 500;
    private static final int MAX_SEARCH_ITERATIONS = 2_000;
    private static final int MAX_NUMBER_OF_RUNS = 100;

    public void validate(GenerateTestSuiteRequest request) {
        if (request.interactionStrength() > request.parameters().size()) {
            throw new BadRequestException("Interaction strength cannot be greater than the number of parameters.");
        }

        if (request.parameters().stream().anyMatch(value -> value == null || value <= 0)) {
            throw new BadRequestException("All parameters must be positive integers.");
        }

        if (request.constraints() != null && request.constraints().stream().anyMatch(constraint -> constraint == null || constraint.isEmpty())) {
            throw new BadRequestException("Constraints cannot contain empty tuples.");
        }

        if (resolveCandidatePoolSize(request) > MAX_POOL_SIZE) {
            throw new BadRequestException("Candidate pool size must not exceed " + MAX_POOL_SIZE + ".");
        }

        if (resolveMaxSearchIterations(request) > MAX_SEARCH_ITERATIONS) {
            throw new BadRequestException("Max search iterations must not exceed " + MAX_SEARCH_ITERATIONS + ".");
        }

        if (resolveNumberOfRuns(request) > MAX_NUMBER_OF_RUNS) {
            throw new BadRequestException("Number of runs must not exceed " + MAX_NUMBER_OF_RUNS + ".");
        }
    }

    public int resolveCandidatePoolSize(GenerateTestSuiteRequest request) {
        return request.candidatePoolSize() == null ? DEFAULT_CANDIDATE_POOL_SIZE : request.candidatePoolSize();
    }

    public int resolveMaxSearchIterations(GenerateTestSuiteRequest request) {
        return request.maxSearchIterations() == null ? DEFAULT_MAX_SEARCH_ITERATIONS : request.maxSearchIterations();
    }

    public int resolveNumberOfRuns(GenerateTestSuiteRequest request) {
        return request.numberOfRuns() == null ? DEFAULT_NUMBER_OF_RUNS : request.numberOfRuns();
    }
}
