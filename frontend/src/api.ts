import type { AlgorithmSummary, GenerationRequest, GenerationResponse } from "./types";

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8080";

async function handleResponse<T>(response: Response): Promise<T> {
  if (!response.ok) {
    const contentType = response.headers.get("content-type") ?? "";
    if (contentType.includes("application/problem+json")) {
      const body = await response.json();
      throw new Error(body.detail ?? "Request failed.");
    }

    throw new Error(`Request failed with status ${response.status}.`);
  }

  return response.json() as Promise<T>;
}

export async function fetchAlgorithms(): Promise<AlgorithmSummary[]> {
  const response = await fetch(`${API_BASE_URL}/api/algorithms`);
  return handleResponse<AlgorithmSummary[]>(response);
}

export async function generateTestSuite(payload: GenerationRequest): Promise<GenerationResponse> {
  const response = await fetch(`${API_BASE_URL}/api/generation`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json"
    },
    body: JSON.stringify(payload)
  });

  return handleResponse<GenerationResponse>(response);
}
