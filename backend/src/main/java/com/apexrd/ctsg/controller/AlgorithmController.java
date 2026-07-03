package com.apexrd.ctsg.controller;

import com.apexrd.ctsg.model.api.AlgorithmSummary;
import com.apexrd.ctsg.service.AlgorithmRegistry;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/algorithms")
public class AlgorithmController {

    private final AlgorithmRegistry algorithmRegistry;

    public AlgorithmController(AlgorithmRegistry algorithmRegistry) {
        this.algorithmRegistry = algorithmRegistry;
    }

    @GetMapping
    public List<AlgorithmSummary> listAlgorithms() {
        return algorithmRegistry.listAlgorithms();
    }
}

