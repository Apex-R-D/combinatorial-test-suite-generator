# Backend

Spring Boot backend for the combinatorial test suite generator.

## Current Focus

This first backend iteration is built around a performance-oriented internal model:

- test cases are represented as numeric arrays, not strings
- constraints are pre-parsed into typed objects
- interactions are tracked as structured keys
- the API is designed so more algorithms can be added later without breaking clients

## Current Endpoints

- `GET /api/algorithms`
- `POST /api/generation`

## Initial Algorithm

- `greedy-baseline`

This is a clean baseline implementation intended to establish the backend contract and numeric engine foundation before integrating more advanced search algorithms such as WOA and its variants.

## Notes

- Java 17
- Spring Boot
- Maven project structure
