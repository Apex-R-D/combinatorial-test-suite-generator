# Combinatorial Test Suite Generator

A collaborative monorepo for turning the existing combinatorial testing research prototype into a public, web-based test suite generator.

## Vision

This project aims to provide a mobile-friendly web application where users can:

- choose a combinatorial testing algorithm
- enter a covering array configuration
- optionally enter constraints
- choose the interaction strength
- choose whether to return only the test suite size or both the size and the generated test cases

The long-term design also leaves room for:

- supporting higher interaction strengths beyond the current prototype limits
- adding new algorithms without changing the whole application architecture
- enabling multiple contributors to work comfortably through GitHub

## Current Repository Layout

```text
.
|-- backend/
|-- docs/
|-- frontend/
|-- constraints_ieee/
```

## What Exists Today

- `constraints_ieee/`
  Contains the current Java research implementation for combinatorial test suite generation.

The IEEE publication used for local analysis is intentionally not committed by default.

## Planned Architecture

- `backend/`
  Spring Boot API that wraps and evolves the existing Java implementation into a reusable service layer.
- `frontend/`
  React and TypeScript web UI for configuration input and result visualization.
- `docs/`
  Architecture notes, API contract, and migration planning.

## First Development Goals

1. Create a stable backend API for test suite generation.
2. Design a responsive frontend form for CA input and algorithm selection.
3. Refactor the existing algorithm code behind a shared algorithm interface.
4. Support constraints and prepare for higher interaction strengths.
5. Make algorithm onboarding simple for future contributors.

## Proposed Stack

- Backend: Java, Spring Boot
- Frontend: React, TypeScript
- Version control: GitHub

## Run Locally

### Prerequisites

- Java 17
- Node.js 16 or newer

### Backend

From the `backend/` folder:

```bash
./gradlew bootRun
```

On Windows:

```powershell
.\gradlew.bat bootRun
```

The backend starts on `http://localhost:8080`.

### Frontend

From the `frontend/` folder:

```bash
npm install
npm run dev
```

The frontend starts on `http://localhost:5173`.

By default, the frontend calls the backend at `http://localhost:8080`.

### Optional Production Build Checks

Frontend:

```bash
npm run build
```

Backend tests:

```bash
./gradlew test
```

On Windows:

```powershell
.\gradlew.bat test
```

## Deploy on Render

This repository is prepared for Render auto-deployment from `main` with the root-level [render.yaml](render.yaml).

### What gets deployed

- `combinatorial-test-suite-generator-api`
  Spring Boot backend as a Render Web Service
- `combinatorial-test-suite-generator-web`
  React frontend as a Render Static Site

### Auto-deploy behavior

Both services are configured to deploy automatically on each push or merge to `main`.

### First-time setup in Render

1. Push this repository to GitHub with the latest `render.yaml`.
2. In Render, choose `New +` and then `Blueprint`.
3. Select this GitHub repository.
4. Render will detect the two services from `render.yaml`.
5. Set the required environment variables when prompted:

- Backend `CORS_ALLOWED_ORIGINS`
  Set this to your frontend Render URL after the static site is created.
  Example: `https://combinatorial-test-suite-generator-web.onrender.com`
- Frontend `VITE_API_BASE_URL`
  Set this to your backend Render URL.
  Example: `https://combinatorial-test-suite-generator-api.onrender.com`

6. Complete the first deployment.
7. After deployment, every commit to `main` will trigger an automatic redeploy.

### Render service details

- Backend deployment: Docker image built from [backend/Dockerfile](backend/Dockerfile)
- Backend health check: `/api/health`
- Frontend build command: `npm install && npm run build`
- Frontend publish directory: `frontend/dist`

### Notes

- The frontend uses `VITE_API_BASE_URL` in production and defaults to `http://localhost:8080` locally.
- The frontend service includes a rewrite rule so direct navigation to client-side routes works correctly.
- The backend already reads the cloud-provided `PORT` environment variable automatically.

## Next Steps

- extend the backend with additional generation algorithms
- scaffold the frontend React application
- define the CA input experience and constraint editor
- connect the frontend to the Spring Boot API
- build the first end-to-end workflow for public use
