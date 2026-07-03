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
    "id": "woa",
    "name": "Whale Optimization Algorithm",
    "supportsConstraints": true
  },
  {
    "id": "qwoa-mc",
    "name": "Q-Learning WOA with Monte Carlo Acceptance",
    "supportsConstraints": true
  }
]
```

### `POST /api/generate`

Generates a combinatorial test suite.

Example request:

```json
{
  "algorithmId": "woa",
  "parameters": [2, 2, 2, 2, 2, 2],
  "interactionStrength": 3,
  "constraints": [
    [1, 2, 4],
    [3, 5]
  ],
  "outputMode": "SIZE_AND_TEST_CASES"
}
```

## Request Fields

- `algorithmId`
  Selected algorithm identifier.
- `parameters`
  Number of values for each parameter in the CA definition.
- `interactionStrength`
  Target interaction strength `t`.
- `constraints`
  Optional forbidden tuples. The exact input format can evolve, but should be simple enough for UI entry and backend validation.
- `outputMode`
  One of:
  - `SIZE_ONLY`
  - `SIZE_AND_TEST_CASES`

## Example Response

```json
{
  "algorithmId": "woa",
  "interactionStrength": 3,
  "suiteSize": 17,
  "testCases": [
    [0, 1, 1, 0, 1],
    [1, 0, 1, 1, 0]
  ],
  "executionTimeMs": 428,
  "metadata": {
    "constraintsApplied": true
  }
}
```

## Notes

- When `outputMode` is `SIZE_ONLY`, `testCases` may be omitted or returned as an empty list.
- The final constraint format may be refined once the frontend form design is locked.
- A future version may support asynchronous generation for expensive runs.

