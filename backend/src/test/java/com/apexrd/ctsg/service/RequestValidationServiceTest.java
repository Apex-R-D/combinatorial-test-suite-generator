package com.apexrd.ctsg.service;

import com.apexrd.ctsg.exception.BadRequestException;
import com.apexrd.ctsg.model.api.GenerateTestSuiteRequest;
import com.apexrd.ctsg.model.api.OutputMode;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;

class RequestValidationServiceTest {

    private final RequestValidationService validationService = new RequestValidationService();

    @Test
    void rejectsInteractionStrengthGreaterThanParameterCount() {
        GenerateTestSuiteRequest request = new GenerateTestSuiteRequest(
                "greedy-baseline",
                List.of(2, 2, 2),
                4,
                List.of(),
                OutputMode.SIZE_ONLY,
                null,
                null,
                null,
                null
        );

        assertThrows(BadRequestException.class, () -> validationService.validate(request));
    }
}
