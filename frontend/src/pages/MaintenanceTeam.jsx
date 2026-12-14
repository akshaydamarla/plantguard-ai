import { useState } from "react";
import { Link, useOutletContext } from "react-router-dom";
import Icon from "../components/common/Icon.jsx";
import Loader from "../components/common/Loader.jsx";
import StatusBadge from "../components/common/StatusBadge.jsx";
import KPICard from "../components/dashboard/KPICard.jsx";
import { evaluateMachineRisk } from "../services/dashboardService.js";
import {
  completeWorkOrder,
  decideWorkOrderApproval,
  startWorkOrder,
} from "../services/maintenanceService.js";
import { formatRelativeTime } from "../utils/formatDate.js";
import { formatEnumLabel } from "../utils/riskLevels.js";

export default function MaintenanceTeam() {
  const {
    selectedPlant,
    machines,
    workOrders,
    incidents,
    loading,
    refreshAll,
    setMessage,
  } = useOutletContext();

  const [busyId, setBusyId] = useState(null);

  if (loading && !selectedPlant) {
    return <div className="page-content"><Loader label="Loading maintenance workspace..." /></div>;
  }

  const flaggedMachines = machines.filter((m) => m.status !== "RUNNING" || (m.latestRisk?.riskScore ?? 0) >= 50);
  const pendingApprovalWos = workOrders.filter((wo) => wo.status === "PENDING_APPROVAL");
  const activeWos = workOrders.filter((wo) => wo.status === "APPROVED" || wo.status === "IN_PROGRESS");

  async function handleEvaluateMachine(machine) {
    setBusyId(machine.id);
    try {
      const risk = await evaluateMachineRisk(machine.id);
      setMessage(`${machine.code} risk evaluated: ${risk.riskScore}/100 (${risk.severity}).`);
      await refreshAll({ silent: true });
    } catch (err) {
      setMessage(err.message);
    } finally {
      setBusyId(null);
    }
  }

  async function handleWorkOrderApproval(wo, approved) {
    setBusyId(wo.id);
    try {
      await decideWorkOrderApproval(wo.id, { approved, managerName: "Maintenance Manager" });
      setMessage(`${wo.orderCode} ${approved ? "approved" : "rejected"}.`);
      await refreshAll({ silent: true });
    } catch (err) {
      setMessage(err.message);
    } finally {
      setBusyId(null);
    }
  }

  async function handleStartWorkOrder(wo) {
    setBusyId(wo.id);
    try {
      await startWorkOrder(wo.id);
      setMessage(`${wo.orderCode} started.`);
      await refreshAll({ silent: true });
    } catch (err) {
      setMessage(err.message);
    } finally {
      setBusyId(null);
    }
  }

  async function handleCompleteWorkOrder(wo) {
    setBusyId(wo.id);
    try {
      await completeWorkOrder(wo.id, { completionNotes: "Completed via PlantGuard Maintenance workspace." });
      setMessage(`${wo.orderCode} completed.`);
      await refreshAll({ silent: true });
    } catch (err) {
      setMessage(err.message);
    } finally {
      setBusyId(null);
    }
  }

  return (
    <div className="page-content">
      <div className="overview-toolbar">
        <div className="shift-stamp">
          <span className="live-dot" />
          MAINTENANCE TEAM <strong>{selectedPlant?.code || "PLANT"}</strong>
          <span className="toolbar-separator" />
          Manager approval required before work-order execution
        </div>
        <button className="button button-secondary" onClick={() => refreshAll()}>
          <Icon name="clock" size={15} /> Refresh
        </button>
      </div>

      <div className="kpi-grid">
        <KPICard
          label="Flagged machines"
          value={String(flaggedMachines.length).padStart(2, "0")}
          change={`${machines.filter((m) => m.status === "DOWN").length} down`}
          note="Maintenance / down / high risk"
          icon="machine"
          tone="red"
        />
        <KPICard
          label="Pending approval"
          value={String(pendingApprovalWos.length).padStart(2, "0")}
          change="Blocked until approved"
          note="Human approval gate"
          icon="recommendations"
          tone="amber"
        />
        <KPICard
          label="Active work orders"
          value={String(activeWos.length).padStart(2, "0")}
          change="Approved or in progress"
          note="Ready for execution"
          icon="planning"
          tone="blue"
        />
        <KPICard
          label="Open incidents"
          value={String(incidents.filter((i) => i.status !== "RESOLVED").length).padStart(2, "0")}
          change="Linked to plant"
          note="Across production lines"
          icon="alerts"
          tone="orange"
        />
        <KPICard
          label="Completed WOs"
          value={String(workOrders.filter((wo) => wo.status === "COMPLETED").length).padStart(2, "0")}
          change="Verified"
          note="Closed maintenance tasks"
          icon="quality"
          tone="green"
        />
        <KPICard
          label="Total machines"
          value={String(machines.length).padStart(2, "0")}
          change="Monitored"
          note="Live telemetry linked"
          icon="production"
          tone="neutral"
        />
      </div>

      <div className="dashboard-grid lower-grid">
        <section className="panel table-panel">
          <div className="panel-heading table-heading">
            <div>
              <h2>Machine condition & telemetry</h2>
              <p>Latest sensor readings and deterministic risk score</p>
            </div>
            <Link to="/machines" className="text-button">All machines <span>→</span></Link>
          </div>
          <div className="table-wrap">
            <table>
              <thead>
                <tr><th>MACHINE</th><th>TEMP</th><th>VIBRATION</th><th>RISK</th><th>STATUS</th><th /></tr>
              </thead>
              <tbody>
                {machines.map((machine) => (
                  <tr key={machine.id}>
                    <td>
                      <strong className="table-primary">{machine.name}</strong>
                      <small className="table-secondary">{machine.lineName} · {machine.code}</small>
                    </td>
                    <td>{machine.latestTelemetry?.temperatureC != null ? `${machine.latestTelemetry.temperatureC}°C` : "—"}</td>
                    <td>{machine.latestTelemetry?.vibrationMmS != null ? `${machine.latestTelemetry.vibrationMmS} mm/s` : "—"}</td>
                    <td>{machine.latestRisk ? `${machine.latestRisk.riskScore}/100` : "—"}</td>
                    <td><StatusBadge status={machine.status}>{formatEnumLabel(machine.status)}</StatusBadge></td>
                    <td>
                      <button
                        className="row-action-link"
                        disabled={busyId === machine.id}
                        onClick={() => handleEvaluateMachine(machine)}
                      >
                        {busyId === machine.id ? "Evaluating..." : "Evaluate risk"}
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
            {machines.length === 0 && <div className="empty-state">No machines registered.</div>}
          </div>
        </section>

        <section className="panel table-panel">
          <div className="panel-heading table-heading">
            <div>
              <h2>Work order queue</h2>
              <p>Approval-gated maintenance tasks</p>
            </div>
            <Link to="/recommendations" className="text-button">All approvals <span>→</span></Link>
          </div>
          <div className="table-wrap">
            <table>
              <thead>
                <tr><th>ORDER</th><th>ASSIGNED</th><th>STATUS</th><th>ACTION</th></tr>
              </thead>
              <tbody>
                {workOrders.map((wo) => (
                  <tr key={wo.id}>
                    <td>
                      <strong className="table-primary">{wo.orderCode} · {wo.title}</strong>
                      <small className="table-secondary">{formatRelativeTime(wo.createdAt)}</small>
                    </td>
                    <td>{wo.assignedTo || "Unassigned"}</td>
                    <td><StatusBadge status={wo.status}>{formatEnumLabel(wo.status)}</StatusBadge></td>
                    <td>
                      {wo.status === "PENDING_APPROVAL" && (
                        <div className="inline-actions">
                          <button className="row-action-link" disabled={busyId === wo.id} onClick={() => handleWorkOrderApproval(wo, true)}>Approve</button>
                          <button className="row-action-link danger-link" disabled={busyId === wo.id} onClick={() => handleWorkOrderApproval(wo, false)}>Reject</button>
                        </div>
                      )}
                      {wo.status === "APPROVED" && (
                        <button className="row-action-link" disabled={busyId === wo.id} onClick={() => handleStartWorkOrder(wo)}>Start</button>
                      )}
                      {wo.status === "IN_PROGRESS" && (
                        <button className="row-action-link" disabled={busyId === wo.id} onClick={() => handleCompleteWorkOrder(wo)}>Complete</button>
                      )}
                      {(wo.status === "COMPLETED" || wo.status === "REJECTED") && <span className="muted-cell">—</span>}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
            {workOrders.length === 0 && <div className="empty-state">No work orders created yet.</div>}
          </div>
        </section>
      </div>
    </div>
  );
}
