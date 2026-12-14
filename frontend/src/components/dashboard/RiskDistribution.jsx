import { useDashboard } from "../../hooks/useDashboard.js";

const CATEGORIES = [
  { key: "MACHINE_DRIFT", label: "Machine", color: "var(--status-red)" },
  { key: "MATERIAL_STOCKOUT", label: "Material", color: "var(--status-orange)" },
  { key: "QUALITY_DEVIATION", label: "Quality", color: "var(--status-amber)" },
  { key: "WORKFORCE_GAP", label: "Workforce", color: "var(--status-blue)" },
  { key: "PRODUCTION_DELAY", label: "Demand", color: "var(--status-green)" },
];

export default function RiskDistribution() {
  const { assessments } = useDashboard();
  const active = assessments.filter((a) => a.riskScore > 0);
  const total = active.length;

  const slices = CATEGORIES.map((cat) => {
    const count = active.filter((a) => a.primaryRiskType === cat.key).length;
    const pct = total > 0 ? Math.round((count / total) * 100) : 0;
    return { ...cat, count, pct };
  });

  let offset = 0;
  const stops = total > 0
    ? slices
        .map((slice, index) => {
          const share = index === slices.length - 1 ? 100 - offset : slice.pct;
          const start = offset;
          offset += share;
          return `${slice.color} ${start}% ${offset}%`;
        })
        .join(", ")
    : "var(--border) 0% 100%";

  const topSlice = [...slices].sort((a, b) => b.count - a.count)[0];

  return (
    <section className="panel risk-panel">
      <div className="panel-heading">
        <div>
          <h2>Risk distribution</h2>
          <p>Deterministic risk assessments by primary driver</p>
        </div>
      </div>
      <div className="risk-content">
        <div className="donut-chart" style={{ background: `conic-gradient(${stops})` }}>
          <div className="donut-hole">
            <strong>{total}</strong>
            <span>active risks</span>
          </div>
        </div>
        <div className="risk-legend">
          {slices.map((slice) => (
            <div className="risk-legend-row" key={slice.key}>
              <span><i style={{ background: slice.color }} />{slice.label}</span>
              <strong>{total > 0 ? `${slice.pct}% (${slice.count})` : "0%"}</strong>
            </div>
          ))}
        </div>
      </div>
      <div className="risk-footnote">
        <span className="status-dot status-dot-warning" />
        {total > 0 && topSlice.count > 0 ? (
          <>
            {topSlice.label} risks account for <strong>{topSlice.pct}%</strong> of current risk assessments
          </>
        ) : (
          <span>No elevated risk assessments recorded yet</span>
        )}
      </div>
    </section>
  );
}
