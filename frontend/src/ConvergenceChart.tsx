interface ConvergenceChartProps {
  history: number[];
}

export function ConvergenceChart({ history }: ConvergenceChartProps) {
  if (history.length < 2) {
    return null;
  }

  const iterationCount = history.length - 1;
  const width = Math.max(1120, history.length * 34);
  const height = 420;
  const paddingLeft = 98;
  const paddingRight = 30;
  const paddingTop = 34;
  const paddingBottom = 76;
  const innerWidth = width - paddingLeft - paddingRight;
  const innerHeight = height - paddingTop - paddingBottom;
  const maxY = Math.max(...history);
  const maxX = history.length - 1;

  const toX = (index: number) => paddingLeft + (index / Math.max(1, maxX)) * innerWidth;
  const toY = (value: number) => paddingTop + innerHeight - (value / Math.max(1, maxY)) * innerHeight;

  const linePath = history
    .map((value, index) => `${index === 0 ? "M" : "L"} ${toX(index)} ${toY(value)}`)
    .join(" ");

  const areaPath = `${linePath} L ${toX(maxX)} ${paddingTop + innerHeight} L ${toX(0)} ${paddingTop + innerHeight} Z`;
  const yTicks = Array.from(new Set([0, Math.round(maxY / 2), maxY])).sort((left, right) => left - right);
  const pointRadius = history.length > 45 ? 4.6 : 5.6;
  const lineWidth = history.length > 45 ? 4 : 4.6;

  return (
    <section className="panel convergence-panel">
      <div className="panel-heading">
        <div>
          <span className="panel-kicker">Convergence</span>
          <h2>Convergence Behavior</h2>
        </div>
        <span className="status-pill convergence-pill">{iterationCount} iterations</span>
      </div>

      <div className="chart-shell">
        <svg viewBox={`0 0 ${width} ${height}`} className="convergence-chart" role="img" aria-label="Convergence behavior chart">
          {yTicks.map((tick) => (
            <g key={`y-${tick}`}>
              <line
                x1={paddingLeft}
                y1={toY(tick)}
                x2={paddingLeft + innerWidth}
                y2={toY(tick)}
              className="chart-grid-line"
            />
              <text x={paddingLeft - 18} y={toY(tick) + 6} textAnchor="end" className="chart-axis-label chart-axis-label-y">
                {tick}
              </text>
            </g>
          ))}

          {history.map((_, index) => (
            <g key={`x-${index}`}>
              <line
                x1={toX(index)}
                y1={paddingTop}
                x2={toX(index)}
                y2={paddingTop + innerHeight}
                className="chart-grid-line chart-grid-line-vertical"
              />
              <text x={toX(index)} y={height - 26} textAnchor="middle" className="chart-axis-label chart-axis-label-x">
                {index}
              </text>
            </g>
          ))}

          <path d={areaPath} className="chart-area" />
          <path d={linePath} className="chart-line" style={{ strokeWidth: lineWidth }} />

          {history.map((value, index) => (
            <g key={`point-${index}`}>
              <circle cx={toX(index)} cy={toY(value)} r={pointRadius} className="chart-point" />
              <text x={toX(index)} y={toY(value) - 10} textAnchor="middle" className="chart-point-label">
                {value}
              </text>
            </g>
          ))}

          <text x={width / 2} y={height - 4} textAnchor="middle" className="chart-title-label">
            Iterations
          </text>
          <text
            x={24}
            y={height / 2}
            textAnchor="middle"
            transform={`rotate(-90 24 ${height / 2})`}
            className="chart-title-label"
          >
            Remaining uncovered interactions
          </text>
        </svg>
      </div>
    </section>
  );
}
