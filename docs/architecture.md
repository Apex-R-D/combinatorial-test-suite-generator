# Architecture Overview

## Goal

Expose combinatorial test suite generation through a web application while preserving and gradually refactoring the existing Java implementation.

## High-Level Design

The repository is organized as a monorepo with separate frontend and backend applications.

```text
frontend  -> user-facing web application
backend   -> API and algorithm orchestration
docs      -> design and contributor documentation
```

## Backend Direction

The backend should own:

- input validation
- parsing covering array configurations
- constraint parsing and validation
- algorithm selection
- suite generation
- shaping API responses for the frontend

### Proposed Backend Layers

- `controller`
  HTTP endpoints
- `service`
  orchestration logic
- `model`
  request and response models
- `parser`
  transforms UI input into internal structures
- `algorithms`
  pluggable algorithm implementations

### Algorithm Contract

Each algorithm should implement a common interface so new algorithms can be added with minimal changes:

```java
public interface CombinatorialAlgorithm {
    GenerationResult generate(GenerationRequest request);
    String getName();
    boolean supportsConstraints();
}
```

This allows the frontend to request a named algorithm while the backend remains responsible for implementation details.

## Frontend Direction

The frontend should provide a responsive interface for:

- selecting an algorithm
- entering CA values
- entering interaction strength
- entering constraints
- selecting output mode
- viewing generation results

## Legacy Code Migration

The current `constraints_ieee/` directory should be treated as the legacy algorithm source.

Migration should happen in stages:

1. keep the original code unchanged for reference
2. extract reusable algorithm logic into backend services
3. define stable request and response models
4. progressively replace command-line assumptions with API-friendly input handling

## Extension Strategy

To support future algorithms, the backend should avoid hardcoded branching in controllers. Instead:

- register algorithms by interface
- expose an endpoint that lists available algorithms
- let the frontend render algorithm options dynamically

This keeps the system open for future enhancements such as:

- new metaheuristic strategies
- result export
- benchmark mode
- asynchronous long-running jobs

