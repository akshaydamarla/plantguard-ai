import { Link, useOutletContext } from "react-router-dom";
import Icon from "../components/common/Icon.jsx";
import Loader from "../components/common/Loader.jsx";
import StatusBadge from "../components/common/StatusBadge.jsx";
import KPICard from "../components/dashboard/KPICard.jsx";
import ProductionChart from "../components/dashboard/ProductionChart.jsx";
import RiskDistribution from "../components/dashboard/RiskDistribution.jsx";
import { formatCurrency } from "../utils/formatCurrency.js";
import { formatRelativeTime } from "../utils/formatDate.js";
import { formatEnumLabel } from "../utils/riskLevels.js";

export default function PlantManager() {
  const {
    selectedPlant,
    lines,
    machines,
    alerts,
    assessments,
    riskSummary,
    shifts,
    loading,
    refreshAll,
    lastSyncedAt,
  } = useOutletContext();

  if (loading && !selectedPlant) {
    return (
      <div className="page-content">
        <Loader label="Loading plant overview from Spring Boot backend..." />
      </div>
    );
  }

  const openAlerts = alerts.filter((alert) => alert.status !== "MITIGATED");
  const runningMachines = machines.filter((m) => m.status === "RUNNING").length;
  const attentionMachines = machines.filter((m) => m.status !== "RUNNING").length;
  const highOrCriticalRisks = assessments.filter(
    (a) => a.severity === "HIGH" || a.severity === "CRITICAL",
  );
  const avgEfficiency = lines.length > 0
    ? (lines.reduce((sum, l) => sum + (l.attainment || 0), 0) / lines.length).toFixed(1)
    : "0.0";
  const exposure = riskSummary?.totalRevenueAtRisk ?? 0;
  const healthScore = riskSummary?.plantHealthScore ?? 100;
  const activeShift = shifts.find((s) => s.status === "ACTIVE") || shifts[0] || null;
  const topRisk = [...assessments].sort((a, b) => b.riskScore - a.riskScore)[0] || null;

  return (
    <div className="page-content">
      <div className="overview-toolbar">
        <div className="shift-stamp">
          <span className="live-dot" />
          {activeShift ? (
            <>LIVE SHIFT <strong>{activeShift.shiftCode}</strong></>
          ) : (
            <>PLANT <strong>{selectedPlant?.code || "NONE"}</strong></>
          )}
          <span className="toolbar-separator" />
          Health score: <strong>{healthScore}/100</strong>
        </div>
        <div className="table-actions">
          <button className="button button-secondary" onClick={() => refreshAll()}>
            <Icon name="clock" size={15} /> Refresh
          </button>
          <button className="button button-secondary" onClick={() => window.print()}>
            <Icon name="download" size={15} /> Export overview
          </button>
        </div>
      </div>

      <div className="kpi-grid">
        <KPICard
          label="Production lines"
          value={String(lines.length).padStart(2, "0")}
          change={`${lines.filter((l) => l.status === "AT_RISK" || l.status === "DOWN").length} flagged`}
          note={selectedPlant ? `${selectedPlant.name}` : "No plant selected"}
          icon="production"
          tone="blue"
        />
        <KPICard
          label="Active machines"
          value={`${runningMachines} / ${machines.length}`}
          change={`${attentionMachines} non-running`}
          note={machines.length > 0 ? "Live machine status" : "No machines registered"}
          icon="machine"
          tone="green"
        />
        <KPICard
          label="Active alerts"
          value={String(openAlerts.length).padStart(2, "0")}
          change={`${openAlerts.filter((a) => a.severity === "CRITICAL").length} critical`}
          note="Open / acknowledged / escalated"
          icon="alerts"
          tone="orange"
        />
        <KPICard
          label="High/critical risks"
          value={String(highOrCriticalRisks.length).padStart(2, "0")}
          change={`Health ${healthScore}/100`}
          note="Deterministic risk engine"
          icon="risk"
          tone="red"
        />
        <KPICard
          label="Hourly attainment"
          value={`${avgEfficiency}%`}
          change="Live telemetry"
          note="Actual vs. hourly target"
          icon="quality"
          tone="amber"
        />
        <KPICard
          label="Revenue at risk"
          value={formatCurrency(exposure, "USD", { compact: true })}
          change="Active orders"
          note="Sum of impacted line orders"
          icon="reports"
          tone="neutral"
        />
      </div>

      <div className="dashboard-grid dashboard-grid-main">
        <ProductionChart />
        <RiskDistribution />
      </div>

      <div className="dashboard-grid lower-grid">
        <section className="panel line-panel">
          <div className="panel-heading">
            <div>
              <h2>Production health</h2>
              <p>Line status and live hourly attainment</p>
            </div>
            <Link to="/production" className="text-button">All production lines <span>→</span></Link>
          </div>
          <div className="line-list">
            {lines.slice(0, 5).map((line) => {
              const riskBand = line.latestRisk?.severity?.toLowerCase() || (line.status === "AT_RISK" ? "critical" : "low");
              return (
                <div className="line-row" key={line.id}>
                  <div className="line-name">
                    <span className={`line-status-mark ${riskBand}`} />
                    <div>
                      <strong>{line.name}</strong>
                      <small>{line.activeOrder ? line.activeOrder.orderNumber : "No active order"} <span>·</span> {line.code}</small>
                    </div>
                  </div>
                  <div className="line-progress-wrap">
                    <div className="line-progress-meta">
                      <span>{line.actualOutput.toLocaleString()} / {line.targetOutputPerHour.toLocaleString()} u/hr</span>
                      <strong>{line.attainment}%</strong>
                    </div>
                    <div className="progress-track">
                      <span className={riskBand} style={{ width: `${Math.min(100, line.attainment)}%` }} />
                    </div>
                  </div>
                  <StatusBadge status={line.status}>{formatEnumLabel(line.status)}</StatusBadge>
                </div>
              );
            })}
            {lines.length === 0 && <div className="empty-state">No production lines found for this plant.</div>}
          </div>
        </section>

        <section className="panel alerts-panel">
          <div className="panel-heading">
            <div>
              <h2>Recent disruption alerts</h2>
              <p>{openAlerts.length} active events need review</p>
            </div>
            <Link to="/alerts" className="text-button">View all <span>→</span></Link>
          </div>
          <div className="recent-alerts">
            {openAlerts.slice(0, 4).map((alert) => (
              <Link to="/alerts" className="recent-alert-row" key={alert.id}>
                <span className={`alert-severity-marker ${alert.severity.toLowerCase()}`} />
                <span className="recent-alert-copy">
                  <strong>{alert.headline}</strong>
                  <small>{alert.lineName} <span>·</span> {formatRelativeTime(alert.createdAt)}</small>
                </span>
                <StatusBadge status={alert.severity}>{formatEnumLabel(alert.severity)}</StatusBadge>
              </Link>
            ))}
            {openAlerts.length === 0 && <div className="empty-state">No open disruption alerts.</div>}
          </div>
        </section>
      </div>

      <div className="dashboard-grid bottom-grid">
        <section className="panel critical-panel">
          <div className="critical-copy">
            <span className="eyebrow">
              <span className={`status-dot ${topRisk && (topRisk.severity === "CRITICAL" || topRisk.severity === "HIGH") ? "status-dot-critical" : "status-dot-good"}`} />
              {topRisk ? `HIGHEST RISK ASSESSMENT · ${topRisk.severity}` : "PLANT RISK STATUS"}
            </span>
            <h2>
              {topRisk
                ? `${topRisk.productionLineCode} risk score ${topRisk.riskScore}/100 (${formatEnumLabel(topRisk.primaryRiskType)})`
                : "No risk assessments evaluated yet"}
            </h2>
            <p>
              {topRisk
                ? topRisk.explanation
                : "Run deterministic risk evaluation from Risk Prioritization or Machines to assess current operational exposure."}
            </p>
            {topRisk && (
              <div className="critical-meta">
                <span><small>LINE</small><strong>{topRisk.productionLineCode}</strong></span>
                <span><small>REVENUE AT RISK</small><strong>{formatCurrency(topRisk.revenueAtRisk)}</strong></span>
                <span><small>ASSESSED</small><strong>{formatRelativeTime(topRisk.assessedAt)}</strong></span>
              </div>
            )}
          </div>
          <Link to="/risks" className="button button-primary">
            Review risk register <Icon name="arrow" size={15} />
          </Link>
        </section>
      </div>

      <footer className="page-footer">
        <span>Synced via REST + Server-Sent Events (/api/v1/events/stream)</span>
        <span>Last updated {lastSyncedAt ? formatRelativeTime(lastSyncedAt) : "—"} <span className="live-dot" /></span>
      </footer>
    </div>
  );
}
