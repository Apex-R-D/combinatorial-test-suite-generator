import { useEffect, useMemo, useState } from "react";

interface TupleRow {
  id: string;
  values: string[];
  coveredByCaseId: number | null;
}

interface IterationSnapshot {
  iteration: number;
  suiteRows: Array<{ values: number[]; weight: number }>;
  tupleRowsByPair: Record<string, TupleRow[]>;
  remainingCount: number;
  highlightedTupleIds: string[];
}

const pairKeys = ["AB", "AC", "AD", "BC", "BD", "CD"] as const;
const pairIndexMap: Record<(typeof pairKeys)[number], [number, number]> = {
  AB: [0, 1],
  AC: [0, 2],
  AD: [0, 3],
  BC: [1, 2],
  BD: [1, 3],
  CD: [2, 3]
};

const walkthroughSuite = [
  { values: [1, 1, 1, 0] },
  { values: [0, 0, 1, 1] },
  { values: [0, 0, 0, 0] },
  { values: [1, 1, 0, 1] },
  { values: [0, 1, 1, 1] },
  { values: [1, 0, 1, 0] }
];

const caseColorClasses = ["case-blue", "case-teal", "case-gold", "case-coral", "case-indigo", "case-mint"];

function buildAllTupleRows(): Record<string, TupleRow[]> {
  const grouped: Record<string, TupleRow[]> = {
    AB: [],
    AC: [],
    AD: [],
    BC: [],
    BD: [],
    CD: []
  };

  for (const pairKey of pairKeys) {
    for (let leftValue = 0; leftValue < 2; leftValue++) {
      for (let rightValue = 0; rightValue < 2; rightValue++) {
        const [leftIndex, rightIndex] = pairIndexMap[pairKey];
        const rowValues = ["x", "x", "x", "x"];
        rowValues[leftIndex] = String(leftValue);
        rowValues[rightIndex] = String(rightValue);

        grouped[pairKey].push({
          id: `${pairKey}-${leftValue}-${rightValue}`,
          values: rowValues,
          coveredByCaseId: null
        });
      }
    }
  }

  return grouped;
}

function buildSnapshots(): IterationSnapshot[] {
  const grouped = buildAllTupleRows();
  const seen = new Set<string>();
  const snapshots: IterationSnapshot[] = [];
  const suiteWeights: number[] = [];

  walkthroughSuite.forEach((suiteRow, index) => {
    const highlightedTupleIds: string[] = [];

    for (const pairKey of pairKeys) {
      const [leftIndex, rightIndex] = pairIndexMap[pairKey];
      const tupleId = `${pairKey}-${suiteRow.values[leftIndex]}-${suiteRow.values[rightIndex]}`;

      if (!seen.has(tupleId)) {
        seen.add(tupleId);
        const tuple = grouped[pairKey].find((item) => item.id === tupleId);
        if (tuple) {
          tuple.coveredByCaseId = index + 1;
          highlightedTupleIds.push(tupleId);
        }
      }
    }

    const tupleRowsByPair = Object.fromEntries(
      pairKeys.map((pairKey) => {
        const rows = grouped[pairKey].filter((row) => row.coveredByCaseId === null || row.coveredByCaseId > index + 1);
        return [pairKey, rows.map((row) => ({ ...row }))];
      })
    ) as Record<string, TupleRow[]>;

    const remainingCount = Object.values(tupleRowsByPair).reduce((count, rows) => count + rows.length, 0);
    suiteWeights.push(highlightedTupleIds.length);

    snapshots.push({
      iteration: index + 1,
      suiteRows: walkthroughSuite.slice(0, index + 1).map((row, suiteIndex) => ({
        values: row.values,
        weight: suiteWeights[suiteIndex]
      })),
      tupleRowsByPair,
      remainingCount,
      highlightedTupleIds
    });
  });

  return snapshots;
}

export function CoverageWalkthrough() {
  const snapshots = useMemo(buildSnapshots, []);
  const [iterationIndex, setIterationIndex] = useState(-1);
  const [phase, setPhase] = useState<"idle" | "show-case" | "highlight-tuples" | "remove-tuples">("idle");
  const [isRunning, setIsRunning] = useState(false);
  const [isComplete, setIsComplete] = useState(false);

  useEffect(() => {
    if (!isRunning) {
      return undefined;
    }

    const timeoutId = window.setTimeout(() => {
      if (phase === "show-case") {
        setPhase("highlight-tuples");
        return;
      }

      if (phase === "highlight-tuples") {
        setPhase("remove-tuples");
        return;
      }

      if (phase === "remove-tuples") {
        setIterationIndex((current) => {
          const next = current + 1;
          if (next >= snapshots.length) {
            setIsRunning(false);
            setIsComplete(true);
            setPhase("idle");
            return current;
          }
          setPhase("show-case");
          return next;
        });
      }
    }, phase === "show-case" ? 900 : phase === "highlight-tuples" ? 1000 : 850);

    return () => window.clearTimeout(timeoutId);
  }, [isRunning, phase, snapshots.length]);

  const currentSnapshot = iterationIndex >= 0 ? snapshots[iterationIndex] : null;
  const previousSnapshot = iterationIndex > 0 ? snapshots[iterationIndex - 1] : null;
  const allTupleRows = useMemo(buildAllTupleRows, []);

  const currentSuiteRows = currentSnapshot?.suiteRows ?? [];

  const currentTupleRows =
    phase === "highlight-tuples"
      ? previousSnapshot?.tupleRowsByPair ?? allTupleRows
      : currentSnapshot && (phase === "remove-tuples" || isComplete)
        ? currentSnapshot.tupleRowsByPair
        : previousSnapshot?.tupleRowsByPair ?? allTupleRows;

  const remainingCount =
    currentSnapshot && (phase === "remove-tuples" || isComplete)
      ? currentSnapshot.remainingCount
      : previousSnapshot?.remainingCount ?? 24;

  const highlightedTupleIds =
    phase === "highlight-tuples" && currentSnapshot ? new Set(currentSnapshot.highlightedTupleIds) : new Set<string>();

  const handleRunVisualization = () => {
    setIterationIndex(0);
    setIsComplete(false);
    setIsRunning(true);
    setPhase("show-case");
  };

  return (
    <section className="walkthrough-shell">
      <div className="walkthrough-hero walkthrough-hero-compact">
        <div>
          <p className="panel-kicker">Coverage Walkthrough</p>
          <h2>Test Suite Generation Summary Process</h2>
          <p>
            This visualization shows how combinatorial testing builds and covers interaction tuples step by step. In
            this example, we use four binary parameters `A`, `B`, `C`, and `D`, where each parameter can take value
            `0` or `1`. For pairwise testing (`t = 2`), the process first creates all 2-parameter interaction tuples
            such as `A=0, B=1`, `A=1, C=0`, or `C=1, D=0`. You can think of this like testing a real system with
            options such as `Browser = Chrome or Firefox`, `Login = Enabled or Disabled`, `Theme = Light or Dark`, and
            `Region = Local or Cloud`. Instead of testing every full combination, the method generates test cases that
            progressively cover these smaller but important interactions until no uncovered `t`-tuple remains.
          </p>
          <div className="walkthrough-actions">
            <button className="walkthrough-button" type="button" onClick={handleRunVisualization} disabled={isRunning}>
              {isRunning ? "Visualizing..." : isComplete ? "Replay Visualization" : "Start Visualization"}
            </button>
            <span className="walkthrough-state">
              {isComplete
                ? "The t-tuple is empty."
                : isRunning
                  ? phase === "show-case"
                    ? "A new test case is being added."
                    : phase === "highlight-tuples"
                      ? "Covered t-tuples are highlighted in the same color."
                      : "Highlighted t-tuples are now being eliminated."
                  : "Ready to demonstrate."}
            </span>
          </div>
        </div>
        <div className="walkthrough-stats walkthrough-stats-inline">
          <div className="walkthrough-stat">
            <span>Iteration</span>
            <strong>{currentSnapshot?.iteration ?? 0}</strong>
          </div>
          <div className="walkthrough-stat emphasis">
            <span>Remaining t-tuples</span>
            <strong>{remainingCount}</strong>
          </div>
        </div>
      </div>

      <div className="walkthrough-figure">
        <div className="walkthrough-column">
          <div className="walkthrough-column-title">T-tuple table covering (eliminating) process</div>
          <div className="tuple-coverage-table">
            <div className="tuple-table-header">
              {pairKeys.map((pairKey) => (
                <div key={pairKey}>{pairKey}</div>
              ))}
            </div>
            <div className="tuple-table-body">
              {Array.from({ length: 4 }).map((_, rowIndex) => (
                <div key={`tuple-row-${rowIndex}`} className="tuple-table-row">
                  {pairKeys.map((pairKey) => {
                    const tuple = currentTupleRows[pairKey][rowIndex];
                    const tupleClassName =
                      tuple && highlightedTupleIds.has(tuple.id) && currentSnapshot?.iteration
                        ? `${caseColorClasses[currentSnapshot.iteration - 1]} walkthrough-highlight-cell`
                        : "";
                    return (
                      <div key={`${pairKey}-${rowIndex}`} className={`tuple-table-cell ${tupleClassName}`.trim()}>
                        {tuple ? tuple.values.join(" ") : ""}
                      </div>
                    );
                  })}
                </div>
              ))}
            </div>
          </div>
        </div>

        <div className="walkthrough-column walkthrough-column-narrow">
          <div className="walkthrough-column-title">Test suite generation process</div>
          <div className="suite-table">
            <div className="suite-table-header">
              <div>A</div>
              <div>B</div>
              <div>C</div>
              <div>D</div>
              <div>Weights</div>
            </div>
            <div className="suite-table-body">
              {currentSuiteRows.map((row, index) => (
                <div key={`suite-row-${index}`} className={`suite-table-row ${caseColorClasses[index]}`}>
                  <div>{row.values[0]}</div>
                  <div>{row.values[1]}</div>
                  <div>{row.values[2]}</div>
                  <div>{row.values[3]}</div>
                  <div>{row.weight}</div>
                </div>
              ))}
            </div>
          </div>
        </div>
      </div>
    </section>
  );
}
