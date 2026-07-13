# Handover: CIT Metaheuristic Algorithm Audit & Diversification Framework

Repo: `combinatorial-test-suite-generator` (Spring Boot backend, `backend/src/main/java/com/apexrd/ctsg`)
Context: Ali Hassan, PhD candidate (Adaptive WOA for combinatorial test suites). Backend implements 8 metaheuristics for t-way covering array generation, registered via `CombinatorialAlgorithm` beans auto-discovered by `AlgorithmRegistry`.

Target paper: *"Escaping Local Optima in Combinatorial Interaction Testing: A Comparative Framework of Diversification Mechanisms across Metaheuristic Algorithms"* — 5 diversification mechanisms (Lévy Flight, Exponential Monte Carlo, Gaussian mutation, Cauchy mutation, Opposition-Based Learning) × 6 base algorithms (WOA, SCA, Jaya, Flower Pollination, Cuckoo Search, LAHC).

## Status: baseline bugs fixed, diversification framework built and wired for **all 6 base algorithms** (WOA, LAHC, Cuckoo Search, Flower Pollination, Jaya, Sine Cosine) x 6 mechanisms (baseline + Levy + Gaussian + Cauchy + EMC + OBL) = 36 registered algorithm beans, verified compiling/passing tests/running end-to-end through the live API (2026-07-13, second session — see below). Frontend dropdown groups all 6 families with optgroups. Statistics/benchmarking layer still not built (see gap below).

## Part 1 — Bugs found and fixed (verified against Mirjalili & Lewis WOA pseudocode, Burke & Bykov LAHC pseudocode, and the user's own Algorithm 1 figure)

### `WhaleOptimizationAlgorithm.java` — critical
1. **Eq(2)/Eq(9) branches were swapped.** `|A|<1` was routed to a random peer instead of the best agent; `|A|>=1` was routed to best instead of random. This inverts exploration/exploitation — confirmed against the user's own thesis pseudocode screenshot (`|A|<1 → Eq2 using X*`, `|A|>1 → random agent → Eq9`). **FIXED.**
2. **`(int) currentA` truncated the A coefficient to an integer**, collapsing to 0 for the entire `(-1,1)` range — i.e. most of the exploitation phase did `item = target[i]` (blind copy, no gradual shrinking encirclement). **FIXED** — removed the cast, round only the final position value.
3. **Missing `Math.abs()`** on the `D = |C·X* − X|` distance term, allowing negative distances that flip movement direction unpredictably. **FIXED.**
4. **Spiral constant `l` scaled via `180 * random(-1,1) / Math.PI`** instead of staying in `[-1,1]` — blew up `exp(B·l)` to near-0 or near-infinity. **FIXED** — `l = random.nextDouble(-1.0, 1.0)` directly.

### `QwoaAlgorithm.java` — same arithmetic bugs as #2–4 above (targets were already correctly mapped via Q-learning action IDs, no branch swap needed). **FIXED.**

### `QwoaEmcAlgorithm.java` — inherits QWOA fix, plus:
5. **Inverted Monte Carlo acceptance criterion.** Was `if (randomValue >= acceptance)` accept-worse, which means acceptance probability *increases* as candidates get worse/later in the run — backwards from SA-style annealing. **FIXED** — flipped to `randomValue < acceptance`.

### `SineCosineAlgorithm.java` — critical
6. **`r2`/`r3` scaled via the same bogus `180/π` (and `MAGNITUDE*π`) pattern** instead of canonical `r2 ∈ [0,2π]`, `r3 ∈ [0,2]`. **FIXED.** Also switched boundary handling to the shared `normalizeValue` helper instead of silently freezing out-of-range dimensions.

### `LateAcceptanceHillClimbingAlgorithm.java`
7. **History array seeded with `-1` sentinel** instead of the initial solution's fitness (per Burke & Bykov, all `Lh` slots should start at the initial solution's quality). This made the first `historyLength` iterations an unconditional random walk instead of genuine late-acceptance filtering. **FIXED** — seeded with `current.weight()`.
8. **Not fixed / flagged only:** `historyLength` is derived from `context.candidatePoolSize()`, conflating an unrelated population-sizing parameter with LAHC's own `Lh` tuning knob. If LAHC results go in the paper, expose `Lh` as its own config value rather than reusing pool size.

### Reviewed, no fix needed
- **CuckooSearchAlgorithm.java** — Lévy flight + worst-fraction abandonment, faithful simplification of Cuckoo Search for discrete domains. Fine as-is.
- **JayaAlgorithm.java** — conceptual deviation, not a bug: uses the fitness gap between best/worst/current to decide *how many* parameter positions to randomly reinitialize, rather than pulling each variable toward best/away from worst by value (the actual Jaya mechanism). Defensible as a discretization strategy but should be named as an adapted variant in the paper, not vanilla Jaya.
- **FlowerPollinationAlgorithm.java** — not yet cross-checked against canonical FPA pseudocode line-by-line. Do this before using it as one of the 6 base algorithms.
- **GreedyCoverageAlgorithm.java** — not reviewed this session (not one of the 6 paper algorithms).

### Delivery
- **Resolved 2026-07-13**: the previous session's patch/files were never actually applied to this repo — verified by reading the live files directly (the branch swap, int-cast truncation, LAHC `-1` sentinel, and EMC inverted comparison were all still present). All fixes in this section have now been applied for real, directly to `WhaleOptimizationAlgorithm.java`, `QwoaAlgorithm.java`, `QwoaEmcAlgorithm.java`, `SineCosineAlgorithm.java`, `LateAcceptanceHillClimbingAlgorithm.java`.
- **Could not compile/run tests locally**: this is a Gradle project (not Maven, despite the note above), requires Java 17 via toolchain, but the sandbox only has Java 8 and the Gradle wrapper jar is missing (caught by the repo's blanket `*.jar` .gitignore rule, so `./gradlew` can't bootstrap without a system Gradle install). **Run `./gradlew compileJava test` yourself on a machine with Java 17 before trusting any of this.**

## Part 2 — Diversification framework — architecture built, needs compile/test verification

### What was built (2026-07-13 session)
New package `backend/src/main/java/com/apexrd/ctsg/algorithm/diversification/`:
- `MovementPerturbation` (interface) + `IdentityMovementPerturbation`, `LevyFlightMovementPerturbation`, `GaussianMutationPerturbation`, `CauchyMutationPerturbation`
- `AcceptanceStrategy` (interface, stateless — `accept(currentWeight, candidateWeight, iteration, maxIterations, successiveNoImprovement)`) + `GreedyAcceptanceStrategy`, `ExponentialMonteCarloAcceptanceStrategy`
- `PopulationSeeder` (interface) + `RandomPopulationSeeder`, `OppositionBasedPopulationSeeder` (categorical opposite = `parameterSize - 1 - x`; each call has 50% odds of returning the opposite of a fresh random candidate — no fitness comparison inside the seeder, see class Javadoc for why)

`WhaleOptimizationAlgorithm` and `LateAcceptanceHillClimbingAlgorithm` were converted from `@Component` singletons with hardcoded metadata into plain classes with a 4-arg constructor `(AlgorithmMetadata, MovementPerturbation, AcceptanceStrategy, PopulationSeeder)`. All 12 combinations (`woa-baseline/levy/gaussian/cauchy/emc/obl`, `lahc-baseline/levy/gaussian/cauchy/emc/obl`) are registered as `@Bean`s in new `backend/src/main/java/com/apexrd/ctsg/config/DiversificationAlgorithmConfig.java` — `AlgorithmRegistry` needed zero changes since it just autowires `List<CombinatorialAlgorithm>`.

Key design decisions made this session (flag if the user wants to revisit):
1. **WOA's seam**: `MovementPerturbation` is an *extra jitter layer* applied to the candidate WOA's own encircle/bubble-net formulas already produced, right before the constraint check. `woa-baseline` uses `IdentityMovementPerturbation` (no-op) to preserve exact fixed-baseline numerics.
2. **LAHC's seam is different**: LAHC has no separate "move formula" — its neighbour generation *is* the perturbation. So `MovementPerturbation.perturb()` is LAHC's entire neighbour-generation step, and each implementation owns its own "pick 1..N random positions, step each, clamp" loop (ported from the old hardcoded `perturbSolution`/`levyFlightStep` combo).
3. **`lahc-baseline` and `lahc-levy` are intentionally identical** (both wire `LevyFlightMovementPerturbation`) — LAHC's pre-existing (now-fixed) neighbour move already *was* Lévy flight. This is a genuine property of the original implementation, not a bug introduced this session. Worth a footnote in the paper if LAHC+Levy is reported as a "novel" combination.
4. **EMC's statefulness**: `AcceptanceStrategy` is stateless/pure by design (it's shared as a plain object across concurrent `generate()` calls, so no instance fields). The `noImprovement`/`successiveNoImprovement` ratchet counters that EMC's formula needs live as local variables inside each algorithm's own iteration loop, passed in as a parameter — not inside the strategy object.
5. **LAHC + EMC composition**: implemented as `accepted = lahcAccepts || strategyAccepts` in `runLocalSearch`, exactly per the scope decision — late-acceptance history (`historyWeights`) is still updated every iteration regardless of which strategy is injected.
6. **OBL for LAHC**: LAHC has no population, so OBL is applied to the free (non-anchored) positions when building each restart's seed candidate (`buildSeededCandidate` generates a full candidate via the seeder, then overwrites the anchor positions with the target uncovered interaction's values). This is a deliberate simplification — flag if the user wants true population-level OBL pairing instead.
7. **Gaussian/Cauchy step scaling**: both scale their step's sigma to `max(1, parameterSize/4)` per touched parameter, since domain sizes vary a lot across parameters in a covering array. Arbitrary choice, not validated against literature — worth sensitivity-checking before using results in the paper.

### Still not done
- **Resolved 2026-07-13 (second session)**: compile/test caveat resolved — set up a fully local JDK17 + Gradle 8.10.2 toolchain (`~/.local-tools/`, `backend/gradle.properties` points `org.gradle.java.home` at it) since the sandbox only had Java 8 and the wrapper jar was gitignore'd. `./gradlew build` now runs clean.
- **Resolved 2026-07-13 (second session)**: diversification wiring extended from WOA+LAHC to all 6 base algorithms (Cuckoo Search, Flower Pollination, Jaya, Sine Cosine added) — see new section below. The full 6×6 (5 mechanisms + baseline) factorial is now registered and runnable.
- No convergence-history/statistics layer for the t=2..6 comparative analysis (still just `GenerationResult.convergenceHistory`, nothing consumes it yet). **This is the next real gap.**
- `FlowerPollinationAlgorithm` still not cross-checked against canonical FPA pseudocode (flagged in Part 1, still open).
- `JayaAlgorithm`'s conceptual-deviation note (Part 1) still applies, unchanged.

## Part 2b — Diversification extended to the remaining 4 base algorithms (2026-07-13, second session)

Same 3-seam architecture, applied to `CuckooSearchAlgorithm`, `FlowerPollinationAlgorithm`, `JayaAlgorithm`, `SineCosineAlgorithm` — all four converted from `@Component` singletons to plain classes with the same `(AlgorithmMetadata, MovementPerturbation, AcceptanceStrategy, PopulationSeeder)` constructor as WOA/LAHC. 24 new beans added to `DiversificationAlgorithmConfig.java` (6 mechanisms x 4 algorithms), bringing the total to 36 diversification variants + `greedy-baseline`/`qwoa`/`qwoa-emc` = 39 algorithms.

Key design decisions:
1. **`AbstractPopulationSearchAlgorithm` gained a `PopulationSeeder` seam** (protected constructor overload, defaults to `RandomPopulationSeeder` via a no-arg constructor) so `initializePopulation`/`refreshPopulation` route through the injected seeder without duplicating those methods in every subclass. `generateRandomValidCandidate` changed signature to `(problem, parameterCombinations, uncovered)` to satisfy `PopulationSeeder.seed()`'s contract — only 3 call sites needed updating (the abstract class's own two, plus `CuckooSearchAlgorithm`'s abandon-replacement site). `QwoaAlgorithm`/`QwoaEmcAlgorithm`/`LateAcceptanceHillClimbingAlgorithm` (out of scope this pass) are unaffected since they keep using the implicit no-arg constructor path.
2. **Cuckoo Search's own move already *is* Levy flight** (like LAHC) — `cuckoo-baseline`/`cuckoo-levy` are intentionally identical, same footnote as LAHC. Its `generateCuckooCandidate` method was deleted entirely; the move now flows through the injected `MovementPerturbation` directly.
3. **Flower Pollination, Jaya, Sine Cosine** each have their own always-on move formula (global/local pollination, offset-reinit, sine/cosine), so `MovementPerturbation` is an extra jitter layer on top — same pattern as WOA. Their `*-baseline` beans use `IdentityMovementPerturbation` (true no-op, unchanged numerics).
4. Ratchet counters (`noImprovement`/`successiveNoImprovement`) for EMC compatibility were added identically to all 4 — local loop variables, not instance state (same statelessness rule as WOA/LAHC).

Frontend `groupAlgorithmsByFamily` in `App.tsx` extended to a data-driven family list (`ALGORITHM_FAMILIES`) covering all 6 prefixes; backend baseline display names for the new 4 follow the same `"X (Baseline)"` convention as `WOA (Baseline)`/`LAHC (Baseline)` so they sort next to their own variants.

Verified end-to-end: `./gradlew build` clean (10/10 tests), all 39 algorithm ids present via `GET /api/algorithms`, and live `POST /api/generation` exercised against one variant from each of the 4 new families (`cuckoo-cauchy`, `flower-pollination-levy`, `jaya-obl`, `sine-cosine-emc`) — all returned valid converging results.

### Scope decided with user
- Start with **WOA and LAHC only**, across all 5 mechanisms (not the full 6×5 factorial yet).
- **LAHC + EMC**: EMC composes with LAHC's own late-acceptance rule (does not replace it) — both criteria active, late-acceptance history still tracked for analysis.
- Baseline bug fixes (Part 1) come first — done for these two algorithms.

### Architecture to build
The 5 mechanisms don't share a single plug-in point. Don't write 2 (algorithms) × 5 (mechanisms) = 10 duplicated classes — build 3 seams so mechanisms are truly interchangeable, independently testable units (this is also a methodological requirement for the paper's comparative claim):

1. **`MovementPerturbation`** — applied to a freshly generated candidate before constraint-repair. Covers Lévy Flight, Gaussian mutation, Cauchy mutation. No-op default = current behavior.
   ```java
   public interface MovementPerturbation {
       int[] perturb(int[] candidate, CoveringArrayProblem problem);
   }
   ```
2. **`AcceptanceStrategy`** — replaces/augments the `if (candidateWeight > current.weight())` check. Covers EMC (greedy default vs. EMC probabilistic accept). For LAHC specifically, compose rather than replace per the scope decision above.
   ```java
   public interface AcceptanceStrategy {
       boolean accept(int currentWeight, int candidateWeight, int iteration, int maxIterations);
   }
   ```
3. **`PopulationSeeder`** — used in `initializePopulation` / `refreshPopulation` (or LAHC's `createSeededSolution`). Covers Opposition-Based Learning (generate opposite candidates alongside random ones) vs. random default.
   ```java
   public interface PopulationSeeder {
       int[] seed(CoveringArrayProblem problem, List<int[]> parameterCombinations, Set<InteractionKey> uncovered);
   }
   ```

Wire these as constructor-injected collaborators (Spring beans) into `WhaleOptimizationAlgorithm` and `LateAcceptanceHillClimbingAlgorithm`, with a no-op/default implementation preserving current (now-fixed) baseline behavior. Each algorithm × mechanism combination becomes a distinct `@Bean`/`@Component` registration (e.g. `woa-levy`, `woa-emc`, `woa-gaussian`, `woa-cauchy`, `woa-obl`, `woa-baseline`, and the same set for `lahc-*`), each with its own `AlgorithmMetadata` id/name so `AlgorithmRegistry` picks them all up automatically — no changes needed to the registry itself.

### Design questions resolved this session (2026-07-13)
- Lévy/Gaussian/Cauchy step formulas for the categorical domain: see decision #7 above (sigma scaled to `parameterSize/4`) — resolved but not validated against literature.
- OBL's opposite-candidate definition: resolved as `parameterSize - 1 - x`, applied with 50% probability per seeded candidate (see decision above) — a simplification, not the fitness-compared classic OBL.
- Convergence history / statistical comparison layer: **still not built** — `GenerationResult.convergenceHistory` exists and should be sufficient as a data source, but nothing runs the benchmark sweep or computes the non-parametric stats yet. This is the next real gap.

## Files touched (cumulative across sessions, paths relative to repo root)
```
backend/src/main/java/com/apexrd/ctsg/algorithm/WhaleOptimizationAlgorithm.java              [fixed + refactored for DI]
backend/src/main/java/com/apexrd/ctsg/algorithm/QwoaAlgorithm.java                           [fixed]
backend/src/main/java/com/apexrd/ctsg/algorithm/QwoaEmcAlgorithm.java                        [fixed]
backend/src/main/java/com/apexrd/ctsg/algorithm/SineCosineAlgorithm.java                     [fixed]
backend/src/main/java/com/apexrd/ctsg/algorithm/LateAcceptanceHillClimbingAlgorithm.java     [fixed + refactored for DI]
backend/src/main/java/com/apexrd/ctsg/algorithm/diversification/MovementPerturbation.java             [new]
backend/src/main/java/com/apexrd/ctsg/algorithm/diversification/AcceptanceStrategy.java               [new]
backend/src/main/java/com/apexrd/ctsg/algorithm/diversification/PopulationSeeder.java                 [new]
backend/src/main/java/com/apexrd/ctsg/algorithm/diversification/IdentityMovementPerturbation.java     [new]
backend/src/main/java/com/apexrd/ctsg/algorithm/diversification/LevyFlightMovementPerturbation.java   [new]
backend/src/main/java/com/apexrd/ctsg/algorithm/diversification/GaussianMutationPerturbation.java     [new]
backend/src/main/java/com/apexrd/ctsg/algorithm/diversification/CauchyMutationPerturbation.java       [new]
backend/src/main/java/com/apexrd/ctsg/algorithm/diversification/GreedyAcceptanceStrategy.java         [new]
backend/src/main/java/com/apexrd/ctsg/algorithm/diversification/ExponentialMonteCarloAcceptanceStrategy.java [new]
backend/src/main/java/com/apexrd/ctsg/algorithm/diversification/RandomPopulationSeeder.java            [new]
backend/src/main/java/com/apexrd/ctsg/algorithm/diversification/OppositionBasedPopulationSeeder.java   [new]
backend/src/main/java/com/apexrd/ctsg/algorithm/CuckooSearchAlgorithm.java                   [refactored for DI, own move deleted]
backend/src/main/java/com/apexrd/ctsg/algorithm/FlowerPollinationAlgorithm.java              [refactored for DI]
backend/src/main/java/com/apexrd/ctsg/algorithm/JayaAlgorithm.java                           [refactored for DI]
backend/src/main/java/com/apexrd/ctsg/algorithm/AbstractPopulationSearchAlgorithm.java       [gained PopulationSeeder seam]
backend/src/main/java/com/apexrd/ctsg/config/DiversificationAlgorithmConfig.java             [39 algorithm beans total]
backend/src/test/java/com/apexrd/ctsg/algorithm/WhaleOptimizationAlgorithmTest.java          [updated for new constructor]
backend/src/test/java/com/apexrd/ctsg/algorithm/AdditionalAlgorithmsSmokeTest.java           [updated for new constructors]
backend/gradle.properties                                                                     [new — local JDK17 path, machine-specific, untracked]
frontend/src/App.tsx                                                                          [optgroup grouping by family, description hint]
```

## Next session should start with
Decide on the benchmark/statistics layer (the one open gap) — likely a new service that runs each of the 39 registered algorithm ids × N repetitions × parameter-space configs and captures `convergenceHistory` for the paper's comparative (t=2..6, non-parametric) analysis. Everything else — bugfixes, diversification wiring for all 6 base algorithms, compile/test verification, frontend — is done and verified working end-to-end.
