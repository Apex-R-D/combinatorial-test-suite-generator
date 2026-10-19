import type { DiversityAnalysis } from "./types";

interface DiversityChartProps {
  diversity: DiversityAnalysis;
}

/**
 * Exploration vs. exploitation panel driven by HD-DWDM measurements.
 *
 * Renders a single aggregated chart: bold averaged exploration (solid) and
 * exploitation (dashed) curves across all runs, with faint per-run exploration
 * curves behind them. The y-axis is fixed to 0-100% so panels are comparable
 * between algorithms and problems.
 */
export function DiversityChart({ diversity }: DiversityChartProps) {
  const { averageExploration, averageExploitation, perRunExploration, runCount } = diversity;

  if (averageExploration.length < 2) {
    return null;
  }

  const width = Math.max(1120, averageExploration.length * 12);
  const height = 420;
  const paddingLeft = 84;
  const paddingRight = 30;
  const paddingTop = 34;
  const paddingBottom = 76;
  const innerWidth = width - paddingLeft - paddingRight;
  const innerHeight = height - paddingTop - paddingBottom;
  const maxX = averageExploration.length - 1;

  const toX = (index: number) => paddingLeft + (index / Math.max(1, maxX)) * innerWidth;
  const toY = (value: number) => paddingTop + innerHeight - (value / 100) * innerHeight;

  const buildPath = (series: number[]) =>
    series.map((value, index) => `${index === 0 ? "M" : "L"} ${toX(index)} ${toY(value)}`).join(" ");

  const explorationPath = buildPath(averageExploration);
  const exploitationPath = buildPath(averageExploitation);
  const yTicks = [0, 25, 50, 75, 100];
  const xTickStep = Math.max(1, Math.round(maxX / 10));
  const xTicks = Array.from(new Set([...Array.from({ length: maxX + 1 }, (_, index) => index).filter((index) => index % xTickStep === 0), maxX]));

  return (
    <section className="panel diversity-panel">
      <div className="panel-heading">
        <div>
          <span className="panel-kicker">Diversity</span>
          <h2>Exploration vs. Exploitation (HD-DWDM)</h2>
        </div>
        <span className="status-pill diversity-pill">
          {runCount} {runCount === 1 ? "run" : "runs"}
        </span>
      </div>

      <div className="diversity-kpis">
        <article className="metric-card compact diversity-kpi exploration-kpi">
          <span className="metric-label">Avg Exploration</span>
          <strong>{diversity.averageExplorationPercent.toFixed(1)}%</strong>
        </article>
        <article className="metric-card compact diversity-kpi exploitation-kpi">
          <span className="metric-label">Avg Exploitation</span>
          <strong>{diversity.averageExploitationPercent.toFixed(1)}%</strong>
        </article>
      </div>

      <div className="diversity-legend" role="list">
        <span className="legend-item" role="listitem">
          <span className="legend-swatch legend-exploration" /> Exploration (avg)
        </span>
        <span className="legend-item" role="listitem">
          <span className="legend-swatch legend-exploitation" /> Exploitation (avg)
        </span>
        {perRunExploration.length > 1 ? (
          <span className="legend-item" role="listitem">
            <span className="legend-swatch legend-run" /> Per-run exploration
          </span>
        ) : null}
      </div>

      <div className="chart-shell">
        <svg
          viewBox={`0 0 ${width} ${height}`}
          className="diversity-chart"
          role="img"
          aria-label="Exploration versus exploitation diversity chart"
        >
          {yTicks.map((tick) => (
            <g key={`y-${tick}`}>
              <line x1={paddingLeft} y1={toY(tick)} x2={paddingLeft + innerWidth} y2={toY(tick)} className="chart-grid-line" />
              <text x={paddingLeft - 18} y={toY(tick) + 6} textAnchor="end" className="chart-axis-label chart-axis-label-y">
                {tick}%
              </text>
            </g>
          ))}

          {xTicks.map((tick) => (
            <text key={`x-${tick}`} x={toX(tick)} y={height - 26} textAnchor="middle" className="chart-axis-label chart-axis-label-x">
              {tick}
            </text>
          ))}

          {perRunExploration.length > 1
            ? perRunExploration.map((series, runIndex) => (
                <path key={`run-${runIndex}`} d={buildPath(series)} className="diversity-run-line" />
              ))
            : null}

          <path d={exploitationPath} className="diversity-line diversity-exploitation" />
          <path d={explorationPath} className="diversity-line diversity-exploration" />

          <text x={width / 2} y={height - 4} textAnchor="middle" className="chart-title-label">
            Inner-search iteration
          </text>
          <text
            x={24}
            y={height / 2}
            textAnchor="middle"
            transform={`rotate(-90 24 ${height / 2})`}
            className="chart-title-label"
          >
            Share of population behavior (%)
          </text>
        </svg>
      </div>
    </section>
  );
}
