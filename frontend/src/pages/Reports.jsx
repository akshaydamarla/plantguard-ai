import { useOutletContext } from "react-router-dom";
import Icon from "../components/common/Icon.jsx";
import Loader from "../components/common/Loader.jsx";
import { formatRelativeTime } from "../utils/formatDate.js";

export default function Reports() {
  const {
    selectedPlant,
    lines,
    inspections,
    inventory,
    shifts,
    assessments,
    loading,
    lastSyncedAt,
    setMessage,
  } = useOutletContext();

  if (loading && !selectedPlant) {
    return (
      <div className="page-content">
        <Loader label="Loading plant scorecard from backend..." />
      </div>
    );
  }

  const avgAttainment = lines.length > 0
    ? (lines.reduce((sum, l) => sum + (l.attainment || 0), 0) / lines.length).toFixed(1)
    : "0.0";

  const passCount = inspections.filter((q) => q.inspectionResult === "PASS").length;
  const qualityPassRate = inspections.length > 0
    ? ((passCount / inspections.length) * 100).toFixed(1)
    : "100.0";

  const healthyInventory = inventory.filter((i) => Number(i.onHandQuantity) > Number(i.reorderLevel)).length;
  const inventoryReadiness = inventory.length > 0
    ? ((healthyInventory / inventory.length) * 100).toFixed(1)
    : "100.0";

  const activeShift = shifts.find((s) => s.status === "ACTIVE") || shifts[0] || null;
  const laborRatio = activeShift && activeShift.plannedOperatorCount > 0
    ? ((activeShift.actualOperatorCount / activeShift.plannedOperatorCount) * 100).toFixed(1)
    : "0.0";

  const reportRows = [
    ["Line output attainment", `${avgAttainment}%`, `${lines.length} active lines`, Number(avgAttainment) >= 85 ? "good" : "warning"],
    ["Quality inspection pass rate", `${qualityPassRate}%`, `${inspections.length} inspections`, Number(qualityPassRate) >= 95 ? "good" : "warning"],
    ["Inventory above reorder", `${inventoryReadiness}%`, `${healthyInventory} of ${inventory.length} SKUs`, Number(inventoryReadiness) >= 80 ? "good" : "warning"],
    ["Shift labor coverage", `${laborRatio}%`, activeShift ? activeShift.shiftCode : "No active shift", Number(laborRatio) >= 90 ? "good" : "warning"],
    ["High/critical risk count", String(assessments.filter((a) => a.severity === "HIGH" || a.severity === "CRITICAL").length), `${assessments.length} assessments`, assessments.some((a) => a.severity === "CRITICAL") ? "warning" : "good"],
  ];

  function exportReport() {
    const header = "Metric,Current,Context\n";
    const body = reportRows.map((row) => `"${row[0]}","${row[1]}","${row[2]}"`).join("\n");
    const link = document.createElement("a");
    link.href = URL.createObjectURL(new Blob([header + body], { type: "text/csv" }));
    link.download = `plantguard-${selectedPlant?.code || "plant"}-scorecard.csv`;
    link.click();
    URL.revokeObjectURL(link.href);
    setMessage("Performance scorecard downloaded.");
  }

  function generateDetailedReport() {
    const body = [
      `PlantGuard AI Operational Scorecard (${selectedPlant?.name || "Plant"})`,
      `Synced: ${lastSyncedAt || "Live"}`,
      "",
      ...reportRows.map((row) => `${row[0]}: ${row[1]} (${row[2]})`),
    ].join("\n");
    const link = document.createElement("a");
    link.href = URL.createObjectURL(new Blob([body], { type: "text/plain" }));
    link.download = `plantguard-${selectedPlant?.code || "plant"}-report.txt`;
    link.click();
    URL.revokeObjectURL(link.href);
    setMessage("Operational summary downloaded.");
  }

  const maxOutput = Math.max(
    100,
    ...lines.map((l) => Math.max(l.actualOutput || 0, l.targetOutputPerHour || 0)),
  );
  const points = lines.map((line, index) => {
    const barWidth = 28;
    const groupX = 44 + index * 91;
    const targetH = ((line.targetOutputPerHour || 0) / maxOutput) * 165;
    const actualH = ((line.actualOutput || 0) / maxOutput) * 165;
    return (
      <g key={line.id}>
        <rect x={groupX} y={205 - targetH} width={barWidth} height={targetH} rx="2" className="bar-planned" />
        <rect x={groupX + 34} y={205 - actualH} width={barWidth} height={actualH} rx="2" className="bar-actual" />
        <text x={groupX + 31} y="229" textAnchor="middle" className="chart-axis-label">{line.code}</text>
      </g>
    );
  });

  return (
    <div className="page-content">
      <div className="reports-toolbar">
        <button className="button button-primary" onClick={exportReport}>
          <Icon name="download" size={15} /> Export CSV scorecard
        </button>
      </div>

      <div className="report-kpi-grid">
        {reportRows.slice(0, 3).map((row) => (
          <div className="report-kpi panel" key={row[0]}>
            <span>{row[0]}</span>
            <strong>{row[1]}</strong>
            <small className={row[3]}>{row[2]}</small>
          </div>
        ))}
      </div>

      <div className="dashboard-grid reports-grid">
        <section className="panel report-chart-panel">
          <div className="panel-heading">
            <div>
              <h2>Target vs. actual output by line</h2>
              <p>Live hourly comparison (historical multi-period trend endpoint not implemented)</p>
            </div>
            <div className="chart-legend">
              <span><i className="legend-dot planned-dot" />Target</span>
              <span><i className="legend-dot actual-dot" />Actual</span>
            </div>
          </div>
          {lines.length > 0 ? (
            <div className="chart-scroll">
              <svg viewBox="0 0 720 250" className="report-bars" role="img" aria-label="Target and actual production bars">
                {[0, 0.25, 0.5, 0.75, 1].map((ratio) => {
                  const val = Math.round(maxOutput * ratio);
                  const yPos = 205 - ratio * 165;
                  return (
                    <g key={ratio}>
                      <line x1="30" y1={yPos} x2="700" y2={yPos} className="chart-gridline" />
                      <text x="0" y={yPos + 4} className="chart-axis-label">{val}</text>
                    </g>
                  );
                })}
                {points}
              </svg>
            </div>
          ) : (
            <div className="empty-state">No production lines available for charting.</div>
          )}
        </section>

        <section className="panel report-notes">
          <div className="panel-heading">
            <div>
              <h2>Operational highlights</h2>
              <p>Computed from current PostgreSQL records</p>
            </div>
          </div>
          <div className="highlight-list">
            <div>
              <span className="highlight-icon positive"><Icon name="arrow" size={15} /></span>
              <p><strong>{lines.length} production lines monitored</strong><small>Average live attainment is {avgAttainment}%.</small></p>
            </div>
            <div>
              <span className="highlight-icon negative"><Icon name="risk" size={15} /></span>
              <p><strong>{assessments.filter((a) => a.severity === "CRITICAL" || a.severity === "HIGH").length} elevated risk assessments</strong><small>Evaluated by deterministic Java risk engine.</small></p>
            </div>
            <div>
              <span className="highlight-icon neutral"><Icon name="materials" size={15} /></span>
              <p><strong>{inventory.length - healthyInventory} inventory items at/below reorder</strong><small>Across {inventory.length} tracked SKUs.</small></p>
            </div>
          </div>
          <button className="button button-secondary full-button" onClick={generateDetailedReport}>
            Download text report <Icon name="arrow" size={14} />
          </button>
        </section>
      </div>

      <section className="panel table-panel report-table">
        <div className="panel-heading">
          <div>
            <h2>Plant performance scorecard</h2>
            <p>Live operational snapshot · {selectedPlant?.name || "Plant"}</p>
          </div>
          <span className="table-updated">Synced {lastSyncedAt ? formatRelativeTime(lastSyncedAt) : "—"}</span>
        </div>
        <div className="table-wrap">
          <table>
            <thead>
              <tr><th>OPERATING METRIC</th><th>CURRENT</th><th>CONTEXT</th><th>STATUS</th></tr>
            </thead>
            <tbody>
              {reportRows.map((row) => (
                <tr key={row[0]}>
                  <td><strong className="table-primary">{row[0]}</strong></td>
                  <td>{row[1]}</td>
                  <td className="muted-cell">{row[2]}</td>
                  <td><span className={`trend-label ${row[3]}`}>{row[3] === "good" ? "Healthy" : "Monitor"}</span></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>
    </div>
  );
}
