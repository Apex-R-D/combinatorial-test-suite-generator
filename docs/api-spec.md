# API Draft

## Purpose

This document outlines the initial backend API contract for the web application.

## Endpoints

### `GET /api/algorithms`

Returns the list of supported algorithms.

Example response:

```json
[
  {
    "id": "greedy-baseline",
    "name": "Greedy Coverage Baseline",
    "description": "Performance-oriented greedy generator built on numeric interaction tracking.",
    "supportsConstraints": true,
    "supportsHigherStrength": true
  },
  {
    "id": "woa",
    "name": "Whale Optimization Algorithm",
    "description": "Numeric port of the legacy population-based WOA search strategy.",
    "supportsConstraints": true,
    "supportsHigherStrength": true
  }
]
```

### `POST /api/generation`

Generates a combinatorial test suite.

Example request:

```json
{
  "algorithmId": "greedy-baseline",
  "parameters": [2, 2, 2, 2],
  "interactionStrength": 2,
  "constraints": [
    [-1, -1, 0, 0],
    [1, 0, -1, -1]
  ],
  "outputMode": "SIZE_AND_TEST_CASES",
  "candidatePoolSize": 48,
  "maxSearchIterations": 96
}
```

## Constraint Format

The current backend accepts constraints as full-length parameter arrays using `-1` as a wildcard.

Example:

```json
[-1, -1, 0, 0]
```

This means:

- parameter 3 must be value `0`
- parameter 4 must be value `0`
- other parameters are ignored

## Request Fields

- `algorithmId`
  Selected algorithm identifier.
- `parameters`
  Number of values for each parameter in the CA definition.
- `interactionStrength`
  Target interaction strength `t`.
- `constraints`
  Optional forbidden tuples in full-length wildcard form.
- `outputMode`
  One of:
  - `SIZE_ONLY`
  - `SIZE_AND_TEST_CASES`
- `candidatePoolSize`
  Optional tuning value for candidate search breadth.
- `maxSearchIterations`
  Optional tuning value for the amount of search work done per generated test case.

## Example Response

```json
{
  "algorithmId": "greedy-baseline",
  "algorithmName": "Greedy Coverage Baseline",
  "suiteSize": 6,
  "testCases": [
    [0, 0, 1, 1],
    [1, 1, 0, 1]
  ],
  "metadata": {
    "parametersCount": 4,
    "interactionStrength": 2,
    "uncoveredInteractionCount": 20,
    "executionTimeMs": 12,
    "constraintsApplied": true,
    "candidatePoolSize": 48,
    "maxSearchIterations": 96
  }
}
```

## Notes

- When `outputMode` is `SIZE_ONLY`, `testCases` may be omitted or returned as an empty list.
- The current baseline backend is intentionally numeric-first to avoid the string-heavy costs from the legacy implementation.
- More algorithms can be added behind the same API contract later.
