package com.apexrd.ctsg.controller;

import com.apexrd.ctsg.model.api.GenerateTestSuiteRequest;
import com.apexrd.ctsg.model.api.GenerateTestSuiteResponse;
import com.apexrd.ctsg.service.GenerationService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/generation")
public class GenerationController {

    private final GenerationService generationService;

    public GenerationController(GenerationService generationService) {
        this.generationService = generationService;
    }

    @PostMapping
    public GenerateTestSuiteResponse generate(@Valid @RequestBody GenerateTestSuiteRequest request) {
        return generationService.generate(request);
    }
}

