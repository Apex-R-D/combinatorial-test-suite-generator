export type OutputMode = "SIZE_ONLY" | "SIZE_AND_TEST_CASES";

export interface AlgorithmSummary {
  id: string;
  name: string;
  description: string;
  supportsConstraints: boolean;
  supportsHigherStrength: boolean;
}

export interface GenerationRequest {
  algorithmId: string;
  parameters: number[];
  interactionStrength: number;
  constraints: number[][];
  outputMode: OutputMode;
  numberOfRuns?: number;
  candidatePoolSize?: number;
  maxSearchIterations?: number;
  includeDiversityAnalysis?: boolean;
}

export interface DiversityAnalysis {
  averageExploration: number[];
  averageExploitation: number[];
  perRunExploration: number[][];
  averageExplorationPercent: number;
  averageExploitationPercent: number;
  runCount: number;
}

export interface GenerationMetadata {
  parametersCount: number;
  interactionStrength: number;
  uncoveredInteractionCount: number;
  executionTimeMs: number;
  constraintsApplied: boolean;
  numberOfRuns: number;
  averageSuiteSize: number;
  candidatePoolSize: number;
  maxSearchIterations: number;
  convergenceHistory: number[];
  convergenceIteration: number;
  averageConvergenceIteration: number;
  diversity?: DiversityAnalysis | null;
}

export interface GenerationResponse {
  algorithmId: string;
  algorithmName: string;
  suiteSize: number;
  testCases: number[][];
  metadata: GenerationMetadata;
}
