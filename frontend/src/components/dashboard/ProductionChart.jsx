import { useDashboard } from "../../hooks/useDashboard.js";

export default function ProductionChart() {
  const { lines } = useDashboard();
  const chart = { left: 36, top: 16, width: 650, height: 190 };

  if (lines.length === 0) {
    return (
      <section className="panel chart-panel">
        <div className="panel-heading">
          <div>
            <h2>Production output</h2>
            <p>Live output against hourly target per production line</p>
          </div>
        </div>
        <div className="empty-state">No production lines registered for this plant yet.</div>
      </section>
    );
  }

  const maxOutput = Math.max(
    100,
    ...lines.map((l) => Math.max(l.actualOutput || 0, l.targetOutputPerHour || 0)),
  );
  const y = (value) => chart.top + chart.height - (value / maxOutput) * chart.height;
  const x = (index) =>
    lines.length === 1
      ? chart.left + chart.width / 2
      : chart.left + (index * chart.width) / (lines.length - 1);

  const actualPoints = lines.map((line, index) => `${x(index)},${y(line.actualOutput || 0)}`).join(" ");
  const plannedPoints = lines.map((line, index) => `${x(index)},${y(line.targetOutputPerHour || 0)}`).join(" ");
  const ticks = [0, 0.25, 0.5, 0.75, 1].map((ratio) => Math.round(maxOutput * ratio));

  return (
    <section className="panel chart-panel">
      <div className="panel-heading">
        <div>
          <h2>Production output</h2>
          <p>Live telemetry output vs. hourly target (multi-day trend endpoint not implemented)</p>
        </div>
      </div>
      <div className="chart-legend">
        <span><i className="legend-dot actual-dot" />Actual</span>
        <span><i className="legend-dot planned-dot" />Target</span>
        <span className="chart-unit">Units / hour</span>
      </div>
      <div className="chart-scroll">
        <svg className="production-chart" viewBox="0 0 720 250" role="img" aria-label="Production output actual versus hourly target">
          {ticks.map((value) => (
            <g key={value}>
              <line x1={chart.left} y1={y(value)} x2={chart.left + chart.width} y2={y(value)} className="chart-gridline" />
              <text x="0" y={y(value) + 4} className="chart-axis-label">{value}</text>
            </g>
          ))}
          {lines.length > 1 && (
            <>
              <polyline points={plannedPoints} className="chart-line planned-line" />
              <polyline points={actualPoints} className="chart-line actual-line" />
            </>
          )}
          {lines.map((line, index) => (
            <g key={line.id}>
              <circle cx={x(index)} cy={y(line.targetOutputPerHour || 0)} r="3.5" className="chart-point planned-point" />
              <circle cx={x(index)} cy={y(line.actualOutput || 0)} r="4.5" className="chart-point actual-point" />
              <text x={x(index)} y="232" textAnchor="middle" className="chart-axis-label">{line.code}</text>
            </g>
          ))}
        </svg>
      </div>
    </section>
  );
}
