import { FormEvent, useEffect, useState } from "react";
import { fetchAlgorithms, generateTestSuite } from "./api";
import { AlgorithmSelect } from "./AlgorithmSelect";
import { ConvergenceChart } from "./ConvergenceChart";
import { DiversityChart } from "./DiversityChart";
import { CoverageWalkthrough } from "./CoverageWalkthrough";
import { ReferencesPage } from "./ReferencesPage";
import type { AlgorithmSummary, GenerationResponse, OutputMode } from "./types";

type PageId = "home" | "walkthrough" | "references";

const SITE_URL = "https://combisuite.apexrnd.org";
const defaultTitle = "Combinatorial Test Suite Generator | Apex R&D";

const pageMetadata: Record<PageId, { title: string; description: string }> = {
  home: {
    title: defaultTitle,
    description:
      "Generate combinatorial test suites with constraints support, configurable interaction strength, and research-driven optimization algorithms from Apex R&D."
  },
  walkthrough: {
    title: "Coverage Walkthrough | Combinatorial Test Suite Generator",
    description:
      "Visualize how combinatorial testing removes covered t-tuples and builds a compact test suite step by step."
  },
  references: {
    title: "References | Combinatorial Test Suite Generator",
    description:
      "Explore the research publications behind the combinatorial test suite generator, including WOA, higher-strength t-way testing, and Q-learning-based constraints support."
  }
};

interface FormState {
  algorithmId: string;
  parametersText: string;
  interactionStrength: string;
  constraintsText: string;
  outputMode: OutputMode;
  numberOfRuns: string;
  candidatePoolSize: string;
  maxSearchIterations: string;
  includeDiversityAnalysis: boolean;
}

const navigationItems: Array<{ id: PageId; label: string }> = [
  { id: "home", label: "Home" },
  { id: "walkthrough", label: "Coverage Walkthrough" },
  { id: "references", label: "References" }
];

const initialFormState: FormState = {
  algorithmId: "",
  parametersText: "2,2,2,2",
  interactionStrength: "2",
  constraintsText: "-1,-1,0,0\n1,0,-1,-1",
  outputMode: "SIZE_AND_TEST_CASES",
  numberOfRuns: "1",
  candidatePoolSize: "48",
  maxSearchIterations: "96",
  includeDiversityAnalysis: false
};

function parseIntegerList(text: string, label: string): number[] {
  const values = text
    .split(",")
    .map((value) => value.trim())
    .filter(Boolean)
    .map((value) => Number.parseInt(value, 10));

  if (values.length === 0 || values.some(Number.isNaN)) {
    throw new Error(`${label} must contain comma-separated integers.`);
  }

  return values;
}

function parseConstraints(text: string): number[][] {
  const trimmed = text.trim();
  if (!trimmed) {
    return [];
  }

  return trimmed.split(/\r?\n/).map((line) => parseIntegerList(line, "Each constraint row"));
}

function calculateExhaustiveSuiteSize(parameters: number[]): number {
  return parameters.reduce((product, value) => product * value, 1);
}

function calculateReductionPercentage(exhaustiveSuiteSize: number, generatedSuiteSize: number): number {
  if (exhaustiveSuiteSize <= 0) {
    return 0;
  }

  return ((exhaustiveSuiteSize - generatedSuiteSize) / exhaustiveSuiteSize) * 100;
}

function parsePageHash(hash: string): PageId {
  const normalized = hash.replace(/^#/, "");
  return normalized === "walkthrough" || normalized === "references" ? normalized : "home";
}

function App() {
  const [activePage, setActivePage] = useState<PageId>(() => parsePageHash(window.location.hash));
  const [algorithms, setAlgorithms] = useState<AlgorithmSummary[]>([]);
  const [formState, setFormState] = useState<FormState>(initialFormState);
  const [loadingAlgorithms, setLoadingAlgorithms] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [result, setResult] = useState<GenerationResponse | null>(null);
  const [lastSubmittedParameters, setLastSubmittedParameters] = useState<number[]>([]);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  useEffect(() => {
    const loadAlgorithms = async () => {
      try {
        const data = await fetchAlgorithms();
        setAlgorithms(data);
        setFormState((current) => ({
          ...current,
          algorithmId: current.algorithmId || data[0]?.id || ""
        }));
      } catch (error) {
        setErrorMessage(error instanceof Error ? error.message : "Failed to load algorithms.");
      } finally {
        setLoadingAlgorithms(false);
      }
    };

    void loadAlgorithms();
  }, []);

  useEffect(() => {
    const handleHashChange = () => setActivePage(parsePageHash(window.location.hash));
    window.addEventListener("hashchange", handleHashChange);
    return () => window.removeEventListener("hashchange", handleHashChange);
  }, []);

  useEffect(() => {
    const { title, description } = pageMetadata[activePage];
    const pageUrl = activePage === "home" ? `${SITE_URL}/` : `${SITE_URL}/#${activePage}`;

    document.title = title;

    const descriptionMeta = document.querySelector('meta[name="description"]');
    if (descriptionMeta) {
      descriptionMeta.setAttribute("content", description);
    }

    const canonicalLink = document.querySelector('link[rel="canonical"]');
    if (canonicalLink) {
      canonicalLink.setAttribute("href", pageUrl);
    }

    const ogTitle = document.querySelector('meta[property="og:title"]');
    if (ogTitle) {
      ogTitle.setAttribute("content", title);
    }

    const ogDescription = document.querySelector('meta[property="og:description"]');
    if (ogDescription) {
      ogDescription.setAttribute("content", description);
    }

    const ogUrl = document.querySelector('meta[property="og:url"]');
    if (ogUrl) {
      ogUrl.setAttribute("content", pageUrl);
    }

    const twitterTitle = document.querySelector('meta[name="twitter:title"]');
    if (twitterTitle) {
      twitterTitle.setAttribute("content", title);
    }

    const twitterDescription = document.querySelector('meta[name="twitter:description"]');
    if (twitterDescription) {
      twitterDescription.setAttribute("content", description);
    }
  }, [activePage]);

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setSubmitting(true);
    setErrorMessage(null);

    try {
      const parameters = parseIntegerList(formState.parametersText, "Parameters");
      const constraints = parseConstraints(formState.constraintsText);

      const response = await generateTestSuite({
        algorithmId: formState.algorithmId,
        parameters,
        interactionStrength: Number.parseInt(formState.interactionStrength, 10),
        constraints,
        outputMode: formState.outputMode,
        numberOfRuns: Number.parseInt(formState.numberOfRuns, 10),
        candidatePoolSize: Number.parseInt(formState.candidatePoolSize, 10),
        maxSearchIterations: Number.parseInt(formState.maxSearchIterations, 10),
        includeDiversityAnalysis: formState.includeDiversityAnalysis
      });

      setLastSubmittedParameters(parameters);
      setResult(response);
    } catch (error) {
      setErrorMessage(error instanceof Error ? error.message : "Generation failed.");
    } finally {
      setSubmitting(false);
    }
  };

  const exhaustiveSuiteSize = result ? calculateExhaustiveSuiteSize(lastSubmittedParameters) : 0;
  const reductionPercentage = result ? calculateReductionPercentage(exhaustiveSuiteSize, result.suiteSize) : 0;
  const selectedAlgorithm = algorithms.find((algorithm) => algorithm.id === formState.algorithmId) ?? null;

  return (
    <div className="app-shell">
      <div className="backdrop-grid" />
      <main className="app-frame">
        <header className="site-header">
          <div className="header-bar">
            <div className="brand-lockup">
              <img className="brand-logo" src="/apex-rd-logo.png" alt="Apex R&D logo" />
              <div className="brand-stack">
                <p className="eyeline">Designed by Apex R&amp;D</p>
                <h1>Combinatorial Test Suite Generator</h1>
                <nav className="site-nav" aria-label="Primary">
                  {navigationItems.map((item) => (
                    <button
                      key={item.id}
                      type="button"
                      className={`nav-link${activePage === item.id ? " nav-link-active" : ""}`}
                      onClick={() => {
                        window.location.hash = item.id === "home" ? "" : item.id;
                        setActivePage(item.id);
                      }}
                    >
                      {item.label}
                    </button>
                  ))}
                </nav>
              </div>
            </div>
          </div>
        </header>

        {activePage === "home" ? (
          <>
            <section className="intro-panel">
              <div className="intro-copy">
                <p className="panel-kicker">About Combinatorial Testing</p>
                <h2>Efficiently explore interaction coverage without exhaustive test explosion.</h2>
                <p>
                  Combinatorial testing is a software testing approach that targets interactions among input parameters
                  with a compact yet effective set of test cases. It helps reveal interaction faults while reducing the
                  cost of exhaustive testing, making it practical for complex configurable systems.
                </p>
              </div>
              <a
                className="read-more-button"
                href="https://ieeexplore.ieee.org/stamp/stamp.jsp?arnumber=9234407"
                target="_blank"
                rel="noreferrer"
              >
                Read More
              </a>
            </section>

            {result ? (
              <section className="summary-band">
                <div className="result-summary result-summary-wide">
                  <article className="metric-card size-card">
                    <span className="metric-label">Best Suite Size</span>
                    <strong>{result.suiteSize}</strong>
                  </article>
                  <article className="metric-card compact average-card">
                    <span className="metric-label">Average Size</span>
                    <strong>{result.metadata.averageSuiteSize.toFixed(2)}</strong>
                  </article>
                  <article className="metric-card compact">
                    <span className="metric-label">Convergence Iteration</span>
                    <strong>{result.metadata.convergenceIteration.toFixed(1)}</strong>
                  </article>
                  <article className="metric-card compact average-card">
                    <span className="metric-label">Avg Convergence Iter.</span>
                    <strong>{result.metadata.averageConvergenceIteration.toFixed(1)}</strong>
                  </article>
                  <article className="metric-card compact">
                    <span className="metric-label">Algorithm</span>
                    <strong>{result.algorithmName}</strong>
                  </article>
                  <article className="metric-card compact">
                    <span className="metric-label">Execution Time</span>
                    <strong>{result.metadata.executionTimeMs} ms</strong>
                  </article>
                  <article className="metric-card compact reduction-card">
                    <span className="metric-label">Reduction</span>
                    <strong>{reductionPercentage.toFixed(1)}%</strong>
                    <small>from {exhaustiveSuiteSize} exhaustive tests</small>
                  </article>
                </div>
              </section>
            ) : null}

            <div className="workspace-layout">
              <section className="panel control-panel">
                <div className="panel-heading">
                  <div>
                    <span className="panel-kicker">Configuration</span>
                    <h2>Generation Inputs</h2>
                  </div>
                  <span className="status-pill">{loadingAlgorithms ? "Loading..." : "Ready"}</span>
                </div>

                <form className="generator-form" onSubmit={handleSubmit}>
                  <label className="field">
                    <span>Algorithm</span>
                    <AlgorithmSelect
                      algorithms={algorithms}
                      value={formState.algorithmId}
                      onChange={(algorithmId) => setFormState((current) => ({ ...current, algorithmId }))}
                      disabled={loadingAlgorithms}
                    />
                    {selectedAlgorithm ? <small>{selectedAlgorithm.description}</small> : null}
                  </label>

                  <label className="field field-checkbox">
                    <input
                      type="checkbox"
                      checked={formState.includeDiversityAnalysis}
                      onChange={(event) =>
                        setFormState((current) => ({ ...current, includeDiversityAnalysis: event.target.checked }))
                      }
                    />
                    <span>
                      Analyze exploration vs. exploitation (HD-DWDM)
                      <small>Measures population diversity per iteration and renders an exploration/exploitation panel below the results.</small>
                    </span>
                  </label>

                  <label className="field">
                    <span>Parameter Values</span>
                    <input
                      type="text"
                      value={formState.parametersText}
                      onChange={(event) =>
                        setFormState((current) => ({ ...current, parametersText: event.target.value }))
                      }
                      placeholder="Example: 2,2,2,2"
                    />
                    <small>Comma-separated number of values per parameter.</small>
                  </label>

                  <div className="field-row">
                    <label className="field">
                      <span>Interaction Strength</span>
                      <input
                        type="number"
                        min="1"
                        value={formState.interactionStrength}
                        onChange={(event) =>
                          setFormState((current) => ({ ...current, interactionStrength: event.target.value }))
                        }
                      />
                    </label>

                    <label className="field">
                      <span>Output Mode</span>
                      <select
                        value={formState.outputMode}
                        onChange={(event) =>
                          setFormState((current) => ({ ...current, outputMode: event.target.value as OutputMode }))
                        }
                      >
                        <option value="SIZE_ONLY">Size Only</option>
                        <option value="SIZE_AND_TEST_CASES">Size + Test Cases</option>
                      </select>
                    </label>
                  </div>

                  <label className="field">
                    <span>Constraints</span>
                    <textarea
                      rows={6}
                      value={formState.constraintsText}
                      onChange={(event) =>
                        setFormState((current) => ({ ...current, constraintsText: event.target.value }))
                      }
                      placeholder={"-1,-1,0,0\n1,0,-1,-1"}
                    />
                    <small>Use one full-length constraint per line. Use `-1` as the wildcard value.</small>
                  </label>

                  <div className="field-row">
                    <label className="field">
                      <span>Population Size</span>
                      <input
                        type="number"
                        min="1"
                        value={formState.candidatePoolSize}
                        onChange={(event) =>
                          setFormState((current) => ({ ...current, candidatePoolSize: event.target.value }))
                        }
                      />
                    </label>

                    <label className="field">
                      <span>Max Search Iterations</span>
                      <input
                        type="number"
                        min="1"
                        value={formState.maxSearchIterations}
                        onChange={(event) =>
                          setFormState((current) => ({ ...current, maxSearchIterations: event.target.value }))
                        }
                      />
                    </label>
                  </div>

                  <label className="field">
                    <span>Number of Runs</span>
                    <input
                      type="number"
                      min="1"
                      value={formState.numberOfRuns}
                      onChange={(event) => setFormState((current) => ({ ...current, numberOfRuns: event.target.value }))}
                    />
                    <small>Run the selected algorithm multiple times and report the best suite size and the average.</small>
                  </label>

                  {errorMessage ? <div className="error-banner">{errorMessage}</div> : null}

                  <button className="generate-button" type="submit" disabled={submitting || loadingAlgorithms}>
                    {submitting ? "Generating..." : "Generate Test Suite"}
                  </button>
                </form>
              </section>

              <section className="panel results-panel">
                <div className="panel-heading">
                  <div>
                    <span className="panel-kicker">Results</span>
                    <h2>Suite Output</h2>
                  </div>
                  {result ? (
                    <span className="status-pill success">Complete</span>
                  ) : (
                    <span className="status-pill">Awaiting run</span>
                  )}
                </div>

                {result ? (
                  <>
                    <div className="metadata-grid">
                      <div className="metadata-chip">t = {result.metadata.interactionStrength}</div>
                      <div className="metadata-chip">Runs {result.metadata.numberOfRuns}</div>
                      <div className="metadata-chip">{result.metadata.uncoveredInteractionCount} interactions</div>
                      <div className="metadata-chip">Population {result.metadata.candidatePoolSize}</div>
                      <div className="metadata-chip">Iterations {result.metadata.maxSearchIterations}</div>
                      <div className="metadata-chip">
                        Constraints {result.metadata.constraintsApplied ? "enabled" : "disabled"}
                      </div>
                    </div>

                    {result.testCases.length > 0 ? (
                      <div className="table-shell">
                        <table>
                          <thead>
                            <tr>
                              <th>#</th>
                              <th>Test Case Values</th>
                            </tr>
                          </thead>
                          <tbody>
                            {result.testCases.map((testCase, index) => (
                              <tr key={`${index}-${testCase.join("-")}`}>
                                <td>{index + 1}</td>
                                <td>{testCase.join(", ")}</td>
                              </tr>
                            ))}
                          </tbody>
                        </table>
                      </div>
                    ) : (
                      <div className="empty-state">
                        <strong>Size-only mode selected.</strong>
                        <p>
                          Switch the output mode to "Size + Test Cases" if you want the generated suite rows displayed.
                        </p>
                      </div>
                    )}
                  </>
                ) : (
                  <div className="empty-state large">
                    <strong>No generation result yet.</strong>
                    <p>Use the configuration panel to submit a request to the backend and inspect the resulting suite.</p>
                  </div>
                )}
              </section>
            </div>

            {result ? <ConvergenceChart history={result.metadata.convergenceHistory} /> : null}

            {result && result.metadata.diversity ? (
              <DiversityChart diversity={result.metadata.diversity} />
            ) : result && formState.includeDiversityAnalysis ? (
              <section className="panel diversity-panel">
                <div className="panel-heading">
                  <div>
                    <span className="panel-kicker">Diversity</span>
                    <h2>Exploration vs. Exploitation (HD-DWDM)</h2>
                  </div>
                  <span className="status-pill">Not available</span>
                </div>
                <div className="empty-state">
                  <strong>Diversity analysis is not available for this algorithm.</strong>
                  <p>
                    HD-DWDM measures population diversity, so it applies to population-based metaheuristics
                    (AO, WOA, Jaya, Cuckoo, Flower Pollination, Sine Cosine, QWOA). Single-solution or
                    deterministic strategies do not expose a population to measure.
                  </p>
                </div>
              </section>
            ) : null}

            <section className="seo-copy-panel">
              <div className="seo-copy-grid">
                <article className="seo-copy-card">
                  <h2>Combinatorial testing and covering array generation</h2>
                  <p>
                    This platform is built for <strong>combinatorial testing</strong> workflows where teams need fast
                    <strong> covering array generation</strong> for configurable systems. Instead of running every
                    possible input combination, the generator targets the most valuable parameter interactions with a
                    compact test suite.
                  </p>
                </article>
                <article className="seo-copy-card">
                  <h2>T-way testing with constraint handling</h2>
                  <p>
                    The tool supports <strong>t-way testing</strong>, configurable <strong>interaction strength</strong>
                    , and practical <strong>constraint handling</strong>. That makes it suitable for research,
                    software-quality engineering, and systems where invalid combinations must be excluded while still
                    preserving strong interaction coverage.
                  </p>
                </article>
                <article className="seo-copy-card">
                  <h2>Research-driven optimization algorithms</h2>
                  <p>
                    The implementation brings together research-based search strategies such as the whale optimization
                    family and related metaheuristics to help reduce suite size while maintaining coverage. The result
                    is a web-based environment for generating test suites, inspecting test cases, and studying
                    convergence behavior in one place.
                  </p>
                </article>
              </div>
            </section>
          </>
        ) : activePage === "walkthrough" ? (
          <CoverageWalkthrough />
        ) : (
          <ReferencesPage />
        )}

        <footer className="site-footer">
          <div className="footer-brand">
            <strong>Developed by Apex R&amp;D</strong>
            <p>Research-driven tools for smarter software quality engineering.</p>
            <nav className="footer-links" aria-label="Footer links">
              <a href="https://ieeexplore.ieee.org/stamp/stamp.jsp?arnumber=9234407" target="_blank" rel="noreferrer">
                Documentation
              </a>
              <span>Support</span>
              <a href="mailto:ali87hassan@gmail.com">Contact Us</a>
            </nav>
          </div>
          <div className="footer-right">
            <a
              className="profile-link"
              href="https://scholar.google.com/citations?user=bwBn4uwAAAAJ&hl=en"
              target="_blank"
              rel="noreferrer"
            >
              <img className="profile-avatar" src="/ali-profile.jpg" alt="Ali Hassan profile" />
              <div className="profile-copy">
                <span>Ali Hassan</span>
                <small>Developer &amp; Researcher</small>
              </div>
            </a>
          </div>
        </footer>
      </main>
    </div>
  );
}

export default App;
