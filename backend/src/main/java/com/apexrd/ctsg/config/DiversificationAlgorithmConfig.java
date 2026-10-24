package com.apexrd.ctsg.config;

import com.apexrd.ctsg.algorithm.AlgorithmMetadata;
import com.apexrd.ctsg.algorithm.AquilaOptimizerAlgorithm;
import com.apexrd.ctsg.algorithm.CuckooSearchAlgorithm;
import com.apexrd.ctsg.algorithm.FlowerPollinationAlgorithm;
import com.apexrd.ctsg.algorithm.JayaAlgorithm;
import com.apexrd.ctsg.algorithm.LateAcceptanceHillClimbingAlgorithm;
import com.apexrd.ctsg.algorithm.ParticleSwarmOptimizationAlgorithm;
import com.apexrd.ctsg.algorithm.SineCosineAlgorithm;
import com.apexrd.ctsg.algorithm.WhaleOptimizationAlgorithm;
import com.apexrd.ctsg.algorithm.diversification.CauchyMutationPerturbation;
import com.apexrd.ctsg.algorithm.diversification.ExponentialMonteCarloAcceptanceStrategy;
import com.apexrd.ctsg.algorithm.diversification.GaussianMutationPerturbation;
import com.apexrd.ctsg.algorithm.diversification.GreedyAcceptanceStrategy;
import com.apexrd.ctsg.algorithm.diversification.IdentityMovementPerturbation;
import com.apexrd.ctsg.algorithm.diversification.LevyFlightMovementPerturbation;
import com.apexrd.ctsg.algorithm.diversification.OppositionBasedPopulationSeeder;
import com.apexrd.ctsg.algorithm.diversification.RandomPopulationSeeder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Registers one {@code CombinatorialAlgorithm} bean per (base algorithm x
 * diversification mechanism) combination: WOA, LAHC, Cuckoo Search, Flower
 * Pollination, Jaya, and Sine Cosine, each x {baseline, Levy flight,
 * Gaussian mutation, Cauchy mutation, EMC acceptance, opposition-based
 * seeding}.
 *
 * Each combination only swaps in the collaborator its mechanism actually
 * targets and leaves the other two seams at their baseline implementation,
 * so every variant is a single-factor change from *-baseline.
 *
 * Note on Levy-flight baselines: LAHC's and Cuckoo Search's pre-existing
 * (Part 1 bugfixed) neighbour moves already *are* Levy-flight steps, so
 * lahc-baseline/lahc-levy and cuckoo-baseline/cuckoo-levy are intentionally
 * wired to the same {@link LevyFlightMovementPerturbation} - this is a
 * property of the original implementations, not a copy-paste bug. WOA,
 * Flower Pollination, Jaya, and Sine Cosine each have their own always-on
 * move formula, so for those four families the perturbation is an extra
 * jitter layer on top, and their baseline uses
 * {@link IdentityMovementPerturbation} (a true no-op).
 */
@Configuration
public class DiversificationAlgorithmConfig {

    // --- Whale Optimization Algorithm ---

    @Bean
    public WhaleOptimizationAlgorithm woaBaseline() {
        return new WhaleOptimizationAlgorithm(
                new AlgorithmMetadata("woa", "WOA (Baseline)",
                        "Numeric port of the legacy population-based WOA search strategy.", true, true),
                new IdentityMovementPerturbation(),
                new GreedyAcceptanceStrategy(),
                new RandomPopulationSeeder()
        );
    }

    @Bean
    public WhaleOptimizationAlgorithm woaLevy() {
        return new WhaleOptimizationAlgorithm(
                new AlgorithmMetadata("woa-levy", "WOA + Levy Flight",
                        "WOA with a Levy-flight jitter layered on top of the base encircle/bubble-net move.", true, true),
                new LevyFlightMovementPerturbation(),
                new GreedyAcceptanceStrategy(),
                new RandomPopulationSeeder()
        );
    }

    @Bean
    public WhaleOptimizationAlgorithm woaGaussian() {
        return new WhaleOptimizationAlgorithm(
                new AlgorithmMetadata("woa-gaussian", "WOA + Gaussian Mutation",
                        "WOA with a Gaussian-mutation jitter layered on top of the base encircle/bubble-net move.", true, true),
                new GaussianMutationPerturbation(),
                new GreedyAcceptanceStrategy(),
                new RandomPopulationSeeder()
        );
    }

    @Bean
    public WhaleOptimizationAlgorithm woaCauchy() {
        return new WhaleOptimizationAlgorithm(
                new AlgorithmMetadata("woa-cauchy", "WOA + Cauchy Mutation",
                        "WOA with a Cauchy-mutation jitter layered on top of the base encircle/bubble-net move.", true, true),
                new CauchyMutationPerturbation(),
                new GreedyAcceptanceStrategy(),
                new RandomPopulationSeeder()
        );
    }

    @Bean
    public WhaleOptimizationAlgorithm woaEmc() {
        return new WhaleOptimizationAlgorithm(
                new AlgorithmMetadata("woa-emc", "WOA + Exponential Monte Carlo",
                        "WOA with its greedy replacement rule swapped for EMC probabilistic acceptance.", true, true),
                new IdentityMovementPerturbation(),
                new ExponentialMonteCarloAcceptanceStrategy(),
                new RandomPopulationSeeder()
        );
    }

    @Bean
    public WhaleOptimizationAlgorithm woaObl() {
        return new WhaleOptimizationAlgorithm(
                new AlgorithmMetadata("woa-obl", "WOA + Opposition-Based Learning",
                        "WOA with opposition-based population seeding/refresh.", true, true),
                new IdentityMovementPerturbation(),
                new GreedyAcceptanceStrategy(),
                new OppositionBasedPopulationSeeder()
        );
    }

    // --- Late Acceptance Hill Climbing ---

    @Bean
    public LateAcceptanceHillClimbingAlgorithm lahcBaseline() {
        return new LateAcceptanceHillClimbingAlgorithm(
                new AlgorithmMetadata("lahc", "LAHC (Baseline)",
                        "Numeric port of the legacy LAHC search strategy for constrained covering arrays.", true, true),
                new LevyFlightMovementPerturbation(),
                new GreedyAcceptanceStrategy(),
                new RandomPopulationSeeder()
        );
    }

    @Bean
    public LateAcceptanceHillClimbingAlgorithm lahcLevy() {
        return new LateAcceptanceHillClimbingAlgorithm(
                new AlgorithmMetadata("lahc-levy", "LAHC + Levy Flight",
                        "LAHC neighbour moves via Levy-flight steps (identical mechanism to lahc-baseline; see class note).", true, true),
                new LevyFlightMovementPerturbation(),
                new GreedyAcceptanceStrategy(),
                new RandomPopulationSeeder()
        );
    }

    @Bean
    public LateAcceptanceHillClimbingAlgorithm lahcGaussian() {
        return new LateAcceptanceHillClimbingAlgorithm(
                new AlgorithmMetadata("lahc-gaussian", "LAHC + Gaussian Mutation",
                        "LAHC neighbour moves via Gaussian-mutation steps instead of Levy flight.", true, true),
                new GaussianMutationPerturbation(),
                new GreedyAcceptanceStrategy(),
                new RandomPopulationSeeder()
        );
    }

    @Bean
    public LateAcceptanceHillClimbingAlgorithm lahcCauchy() {
        return new LateAcceptanceHillClimbingAlgorithm(
                new AlgorithmMetadata("lahc-cauchy", "LAHC + Cauchy Mutation",
                        "LAHC neighbour moves via Cauchy-mutation steps instead of Levy flight.", true, true),
                new CauchyMutationPerturbation(),
                new GreedyAcceptanceStrategy(),
                new RandomPopulationSeeder()
        );
    }

    @Bean
    public LateAcceptanceHillClimbingAlgorithm lahcEmc() {
        return new LateAcceptanceHillClimbingAlgorithm(
                new AlgorithmMetadata("lahc-emc", "LAHC + Exponential Monte Carlo",
                        "LAHC's own late-acceptance rule composed (OR) with EMC probabilistic acceptance; "
                                + "late-acceptance history is still tracked.", true, true),
                new LevyFlightMovementPerturbation(),
                new ExponentialMonteCarloAcceptanceStrategy(),
                new RandomPopulationSeeder()
        );
    }

    @Bean
    public LateAcceptanceHillClimbingAlgorithm lahcObl() {
        return new LateAcceptanceHillClimbingAlgorithm(
                new AlgorithmMetadata("lahc-obl", "LAHC + Opposition-Based Learning",
                        "LAHC with opposition-based seeding of the non-anchored positions in each restart candidate.", true, true),
                new LevyFlightMovementPerturbation(),
                new GreedyAcceptanceStrategy(),
                new OppositionBasedPopulationSeeder()
        );
    }

    // --- Cuckoo Search (own move already is Levy flight; see class note) ---

    @Bean
    public CuckooSearchAlgorithm cuckooBaseline() {
        return new CuckooSearchAlgorithm(
                new AlgorithmMetadata("cuckoo", "Cuckoo Search (Baseline)",
                        "Numeric port of the legacy Cuckoo Search strategy.", true, true),
                new LevyFlightMovementPerturbation(),
                new GreedyAcceptanceStrategy(),
                new RandomPopulationSeeder()
        );
    }

    @Bean
    public CuckooSearchAlgorithm cuckooLevy() {
        return new CuckooSearchAlgorithm(
                new AlgorithmMetadata("cuckoo-levy", "Cuckoo Search + Levy Flight",
                        "Cuckoo Search neighbour moves via Levy-flight steps (identical mechanism to cuckoo-baseline; see class note).", true, true),
                new LevyFlightMovementPerturbation(),
                new GreedyAcceptanceStrategy(),
                new RandomPopulationSeeder()
        );
    }

    @Bean
    public CuckooSearchAlgorithm cuckooGaussian() {
        return new CuckooSearchAlgorithm(
                new AlgorithmMetadata("cuckoo-gaussian", "Cuckoo Search + Gaussian Mutation",
                        "Cuckoo Search neighbour moves via Gaussian-mutation steps instead of Levy flight.", true, true),
                new GaussianMutationPerturbation(),
                new GreedyAcceptanceStrategy(),
                new RandomPopulationSeeder()
        );
    }

    @Bean
    public CuckooSearchAlgorithm cuckooCauchy() {
        return new CuckooSearchAlgorithm(
                new AlgorithmMetadata("cuckoo-cauchy", "Cuckoo Search + Cauchy Mutation",
                        "Cuckoo Search neighbour moves via Cauchy-mutation steps instead of Levy flight.", true, true),
                new CauchyMutationPerturbation(),
                new GreedyAcceptanceStrategy(),
                new RandomPopulationSeeder()
        );
    }

    @Bean
    public CuckooSearchAlgorithm cuckooEmc() {
        return new CuckooSearchAlgorithm(
                new AlgorithmMetadata("cuckoo-emc", "Cuckoo Search + Exponential Monte Carlo",
                        "Cuckoo Search with its greedy replacement rule swapped for EMC probabilistic acceptance.", true, true),
                new LevyFlightMovementPerturbation(),
                new ExponentialMonteCarloAcceptanceStrategy(),
                new RandomPopulationSeeder()
        );
    }

    @Bean
    public CuckooSearchAlgorithm cuckooObl() {
        return new CuckooSearchAlgorithm(
                new AlgorithmMetadata("cuckoo-obl", "Cuckoo Search + Opposition-Based Learning",
                        "Cuckoo Search with opposition-based population seeding/refresh.", true, true),
                new LevyFlightMovementPerturbation(),
                new GreedyAcceptanceStrategy(),
                new OppositionBasedPopulationSeeder()
        );
    }

    // --- Flower Pollination Algorithm ---

    @Bean
    public FlowerPollinationAlgorithm flowerPollinationBaseline() {
        return new FlowerPollinationAlgorithm(
                new AlgorithmMetadata("flower-pollination", "Flower Pollination (Baseline)",
                        "Numeric port of the legacy Flower Pollination search strategy.", true, true),
                new IdentityMovementPerturbation(),
                new GreedyAcceptanceStrategy(),
                new RandomPopulationSeeder()
        );
    }

    @Bean
    public FlowerPollinationAlgorithm flowerPollinationLevy() {
        return new FlowerPollinationAlgorithm(
                new AlgorithmMetadata("flower-pollination-levy", "Flower Pollination + Levy Flight",
                        "Flower Pollination with an extra Levy-flight jitter layered on top of the base global/local pollination move.", true, true),
                new LevyFlightMovementPerturbation(),
                new GreedyAcceptanceStrategy(),
                new RandomPopulationSeeder()
        );
    }

    @Bean
    public FlowerPollinationAlgorithm flowerPollinationGaussian() {
        return new FlowerPollinationAlgorithm(
                new AlgorithmMetadata("flower-pollination-gaussian", "Flower Pollination + Gaussian Mutation",
                        "Flower Pollination with an extra Gaussian-mutation jitter layered on top of the base global/local pollination move.", true, true),
                new GaussianMutationPerturbation(),
                new GreedyAcceptanceStrategy(),
                new RandomPopulationSeeder()
        );
    }

    @Bean
    public FlowerPollinationAlgorithm flowerPollinationCauchy() {
        return new FlowerPollinationAlgorithm(
                new AlgorithmMetadata("flower-pollination-cauchy", "Flower Pollination + Cauchy Mutation",
                        "Flower Pollination with an extra Cauchy-mutation jitter layered on top of the base global/local pollination move.", true, true),
                new CauchyMutationPerturbation(),
                new GreedyAcceptanceStrategy(),
                new RandomPopulationSeeder()
        );
    }

    @Bean
    public FlowerPollinationAlgorithm flowerPollinationEmc() {
        return new FlowerPollinationAlgorithm(
                new AlgorithmMetadata("flower-pollination-emc", "Flower Pollination + Exponential Monte Carlo",
                        "Flower Pollination with its greedy replacement rule swapped for EMC probabilistic acceptance.", true, true),
                new IdentityMovementPerturbation(),
                new ExponentialMonteCarloAcceptanceStrategy(),
                new RandomPopulationSeeder()
        );
    }

    @Bean
    public FlowerPollinationAlgorithm flowerPollinationObl() {
        return new FlowerPollinationAlgorithm(
                new AlgorithmMetadata("flower-pollination-obl", "Flower Pollination + Opposition-Based Learning",
                        "Flower Pollination with opposition-based population seeding/refresh.", true, true),
                new IdentityMovementPerturbation(),
                new GreedyAcceptanceStrategy(),
                new OppositionBasedPopulationSeeder()
        );
    }

    // --- Jaya Algorithm ---

    @Bean
    public JayaAlgorithm jayaBaseline() {
        return new JayaAlgorithm(
                new AlgorithmMetadata("jaya", "Jaya (Baseline)",
                        "Numeric port of the legacy Jaya search strategy for constrained covering arrays.", true, true),
                new IdentityMovementPerturbation(),
                new GreedyAcceptanceStrategy(),
                new RandomPopulationSeeder()
        );
    }

    @Bean
    public JayaAlgorithm jayaLevy() {
        return new JayaAlgorithm(
                new AlgorithmMetadata("jaya-levy", "Jaya + Levy Flight",
                        "Jaya with an extra Levy-flight jitter layered on top of the base offset-reinitialization move.", true, true),
                new LevyFlightMovementPerturbation(),
                new GreedyAcceptanceStrategy(),
                new RandomPopulationSeeder()
        );
    }

    @Bean
    public JayaAlgorithm jayaGaussian() {
        return new JayaAlgorithm(
                new AlgorithmMetadata("jaya-gaussian", "Jaya + Gaussian Mutation",
                        "Jaya with an extra Gaussian-mutation jitter layered on top of the base offset-reinitialization move.", true, true),
                new GaussianMutationPerturbation(),
                new GreedyAcceptanceStrategy(),
                new RandomPopulationSeeder()
        );
    }

    @Bean
    public JayaAlgorithm jayaCauchy() {
        return new JayaAlgorithm(
                new AlgorithmMetadata("jaya-cauchy", "Jaya + Cauchy Mutation",
                        "Jaya with an extra Cauchy-mutation jitter layered on top of the base offset-reinitialization move.", true, true),
                new CauchyMutationPerturbation(),
                new GreedyAcceptanceStrategy(),
                new RandomPopulationSeeder()
        );
    }

    @Bean
    public JayaAlgorithm jayaEmc() {
        return new JayaAlgorithm(
                new AlgorithmMetadata("jaya-emc", "Jaya + Exponential Monte Carlo",
                        "Jaya with its greedy replacement rule swapped for EMC probabilistic acceptance.", true, true),
                new IdentityMovementPerturbation(),
                new ExponentialMonteCarloAcceptanceStrategy(),
                new RandomPopulationSeeder()
        );
    }

    @Bean
    public JayaAlgorithm jayaObl() {
        return new JayaAlgorithm(
                new AlgorithmMetadata("jaya-obl", "Jaya + Opposition-Based Learning",
                        "Jaya with opposition-based population seeding/refresh.", true, true),
                new IdentityMovementPerturbation(),
                new GreedyAcceptanceStrategy(),
                new OppositionBasedPopulationSeeder()
        );
    }

    // --- Aquila Optimizer (AO) ---

    @Bean
    public AquilaOptimizerAlgorithm aquilaOptimizerBaseline() {
        return new AquilaOptimizerAlgorithm(
                new AlgorithmMetadata("ao", "Aquila Optimizer (AO)",
                        "Swarm-intelligence metaheuristic inspired by Aquila eagle hunting strategies; "
                                + "four phase-specific operators (expanded/narrowed exploration and exploitation) "
                                + "with Levy-flight and spiral movement.", true, true),
                new IdentityMovementPerturbation(),
                new GreedyAcceptanceStrategy(),
                new RandomPopulationSeeder()
        );
    }

    // --- Particle Swarm Optimization (PSO) ---

    @Bean
    public ParticleSwarmOptimizationAlgorithm particleSwarmOptimizationBaseline() {
        return new ParticleSwarmOptimizationAlgorithm(
                new AlgorithmMetadata("pso", "Particle Swarm Optimization (PSO)",
                        "Inertia-weighted PSO (w 0.9 -> 0.4, c1 = c2 = 2) with velocity clamping, "
                                + "personal/global best memory, and random boundary handling.", true, true),
                new IdentityMovementPerturbation(),
                new RandomPopulationSeeder()
        );
    }

    // --- Sine Cosine Algorithm ---

    @Bean
    public SineCosineAlgorithm sineCosineBaseline() {
        return new SineCosineAlgorithm(
                new AlgorithmMetadata("sine-cosine", "Sine Cosine (Baseline)",
                        "Numeric port of the legacy Sine Cosine search strategy.", true, true),
                new IdentityMovementPerturbation(),
                new GreedyAcceptanceStrategy(),
                new RandomPopulationSeeder()
        );
    }

    @Bean
    public SineCosineAlgorithm sineCosineLevy() {
        return new SineCosineAlgorithm(
                new AlgorithmMetadata("sine-cosine-levy", "Sine Cosine + Levy Flight",
                        "Sine Cosine with an extra Levy-flight jitter layered on top of the base sine/cosine move.", true, true),
                new LevyFlightMovementPerturbation(),
                new GreedyAcceptanceStrategy(),
                new RandomPopulationSeeder()
        );
    }

    @Bean
    public SineCosineAlgorithm sineCosineGaussian() {
        return new SineCosineAlgorithm(
                new AlgorithmMetadata("sine-cosine-gaussian", "Sine Cosine + Gaussian Mutation",
                        "Sine Cosine with an extra Gaussian-mutation jitter layered on top of the base sine/cosine move.", true, true),
                new GaussianMutationPerturbation(),
                new GreedyAcceptanceStrategy(),
                new RandomPopulationSeeder()
        );
    }

    @Bean
    public SineCosineAlgorithm sineCosineCauchy() {
        return new SineCosineAlgorithm(
                new AlgorithmMetadata("sine-cosine-cauchy", "Sine Cosine + Cauchy Mutation",
                        "Sine Cosine with an extra Cauchy-mutation jitter layered on top of the base sine/cosine move.", true, true),
                new CauchyMutationPerturbation(),
                new GreedyAcceptanceStrategy(),
                new RandomPopulationSeeder()
        );
    }

    @Bean
    public SineCosineAlgorithm sineCosineEmc() {
        return new SineCosineAlgorithm(
                new AlgorithmMetadata("sine-cosine-emc", "Sine Cosine + Exponential Monte Carlo",
                        "Sine Cosine with its greedy replacement rule swapped for EMC probabilistic acceptance.", true, true),
                new IdentityMovementPerturbation(),
                new ExponentialMonteCarloAcceptanceStrategy(),
                new RandomPopulationSeeder()
        );
    }

    @Bean
    public SineCosineAlgorithm sineCosineObl() {
        return new SineCosineAlgorithm(
                new AlgorithmMetadata("sine-cosine-obl", "Sine Cosine + Opposition-Based Learning",
                        "Sine Cosine with opposition-based population seeding/refresh.", true, true),
                new IdentityMovementPerturbation(),
                new GreedyAcceptanceStrategy(),
                new OppositionBasedPopulationSeeder()
        );
    }
}
