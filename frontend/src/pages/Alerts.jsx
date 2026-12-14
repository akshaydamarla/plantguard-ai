import { useEffect, useMemo, useState } from "react";
import { useOutletContext } from "react-router-dom";
import Icon from "../components/common/Icon.jsx";
import Loader from "../components/common/Loader.jsx";
import StatusBadge from "../components/common/StatusBadge.jsx";
import {
  decideIncidentApproval,
  getIncidentHistory,
  getIncidentMitigations,
  resolveIncident,
  triageIncident,
} from "../services/alertService.js";
import { generateIncidentPlaybook, getIncidentPlaybooks } from "../services/aiService.js";
import { createWorkOrder } from "../services/maintenanceService.js";
import { formatCurrency } from "../utils/formatCurrency.js";
import { formatRelativeTime } from "../utils/formatDate.js";
import { formatEnumLabel, mapRiskTypeCategory } from "../utils/riskLevels.js";

export default function Alerts() {
  const {
    alerts,
    loading,
    query,
    setMessage,
    changeAlertStatus,
    openIncidentFromAlert,
    refreshAll,
  } = useOutletContext();

  const [filter, setFilter] = useState("ALL");
  const [selectedId, setSelectedId] = useState(null);
  const [busy, setBusy] = useState(false);

  // Incident drawer sub-state
  const [playbooks, setPlaybooks] = useState([]);
  const [mitigations, setMitigations] = useState([]);
  const [history, setHistory] = useState([]);
  const [assignee, setAssignee] = useState("Maintenance Lead");
  const [triageNotes, setTriageNotes] = useState("");
  const [resolutionNotes, setResolutionNotes] = useState("");
  const [woCode, setWoCode] = useState("");
  const [woTitle, setWoTitle] = useState("");

  const selected = useMemo(
    () => alerts.find((a) => a.id === selectedId) || null,
    [alerts, selectedId],
  );

  useEffect(() => {
    let active = true;
    async function loadIncidentDetails() {
      if (!selected?.incident?.id) {
        setPlaybooks([]);
        setMitigations([]);
        setHistory([]);
        return;
      }
      try {
        const [pb, mit, hist] = await Promise.all([
          getIncidentPlaybooks(selected.incident.id),
          getIncidentMitigations(selected.incident.id),
          getIncidentHistory(selected.incident.id),
        ]);
        if (active) {
          setPlaybooks(pb);
          setMitigations(mit);
          setHistory(hist);
        }
      } catch {
        if (active) {
          setPlaybooks([]);
          setMitigations([]);
          setHistory([]);
        }
      }
    }
    loadIncidentDetails();
    return () => {
      active = false;
    };
  }, [selected?.incident?.id, selected?.incident?.status]);

  const filtered = useMemo(
    () =>
      alerts.filter((alert) => {
        const haystack = [
          alert.headline,
          alert.lineName,
          alert.machineName,
          alert.riskType,
          alert.severity,
          alert.status,
          ...alert.factors.map((f) => f.description),
        ]
          .filter(Boolean)
          .join(" ")
          .toLowerCase();
        const matchesText = !query || haystack.includes(query.toLowerCase());
        const matchesFilter =
          filter === "ALL" || alert.status === filter || alert.severity === filter;
        return matchesText && matchesFilter;
      }),
    [alerts, query, filter],
  );

  if (loading && alerts.length === 0) {
    return (
      <div className="page-content">
        <Loader label="Loading disruption alerts from backend..." />
      </div>
    );
  }

  async function handleAlertStatus(alert, nextStatus) {
    setBusy(true);
    try {
      await changeAlertStatus(alert.id, nextStatus);
      setMessage(`Alert marked ${formatEnumLabel(nextStatus)}.`);
    } catch (err) {
      setMessage(err.message);
    } finally {
      setBusy(false);
    }
  }

  async function handleOpenIncident(alert) {
    setBusy(true);
    try {
      await openIncidentFromAlert(alert.id, "Operations UI");
      setMessage("Incident opened in DETECTED state.");
    } catch (err) {
      setMessage(err.message);
    } finally {
      setBusy(false);
    }
  }

  async function handleTriage(event) {
    event.preventDefault();
    if (!selected?.incident || !triageNotes.trim()) return;
    setBusy(true);
    try {
      await triageIncident(selected.incident.id, {
        assignedTo: assignee.trim() || "Maintenance Lead",
        investigationNotes: triageNotes.trim(),
        actor: "Operations Supervisor",
      });
      setTriageNotes("");
      setMessage("Incident triaged (DETECTED → TRIAGED).");
      await refreshAll({ silent: true });
    } catch (err) {
      setMessage(err.message);
    } finally {
      setBusy(false);
    }
  }

  async function handleGeneratePlaybook() {
    if (!selected?.incident) return;
    setBusy(true);
    try {
      await generateIncidentPlaybook(selected.incident.id);
      setMessage("Advisory AI playbook generated. Human approval is required before execution.");
      await refreshAll({ silent: true });
      const [pb, mit] = await Promise.all([
        getIncidentPlaybooks(selected.incident.id),
        getIncidentMitigations(selected.incident.id),
      ]);
      setPlaybooks(pb);
      setMitigations(mit);
    } catch (err) {
      setMessage(err.message);
    } finally {
      setBusy(false);
    }
  }

  async function handleApproval(approved, mitigationActionId = null) {
    if (!selected?.incident) return;
    setBusy(true);
    try {
      await decideIncidentApproval(selected.incident.id, {
        approved,
        mitigationActionId,
        managerName: "Plant Manager",
        notes: approved ? "Approved via PlantGuard UI" : "Rejected pending further review",
      });
      setMessage(approved ? "Mitigation approved (TRIAGED → APPROVED)." : "Mitigation rejected.");
      await refreshAll({ silent: true });
    } catch (err) {
      setMessage(err.message);
    } finally {
      setBusy(false);
    }
  }

  async function handleCreateWorkOrder(event) {
    event.preventDefault();
    if (!selected?.incident || !woCode.trim() || !woTitle.trim()) return;
    setBusy(true);
    try {
      await createWorkOrder({
        incidentId: selected.incident.id,
        orderCode: woCode.trim(),
        title: woTitle.trim(),
        instructions: selected.incident.investigationNotes || selected.headline,
        assignedTo: selected.incident.assignedTo || "Maintenance Team",
      });
      setWoCode("");
      setWoTitle("");
      setMessage("Work order created (PENDING_APPROVAL).");
      await refreshAll({ silent: true });
    } catch (err) {
      setMessage(err.message);
    } finally {
      setBusy(false);
    }
  }

  async function handleResolve(event) {
    event.preventDefault();
    if (!selected?.incident || !resolutionNotes.trim()) return;
    setBusy(true);
    try {
      await resolveIncident(selected.incident.id, {
        resolvedBy: "Maintenance Lead",
        resolutionNotes: resolutionNotes.trim(),
      });
      setResolutionNotes("");
      setMessage("Incident resolved (APPROVED → RESOLVED) and alert mitigated.");
      await refreshAll({ silent: true });
    } catch (err) {
      setMessage(err.message);
    } finally {
      setBusy(false);
    }
  }

  const totalExposure = alerts
    .filter((a) => a.status !== "MITIGATED")
    .reduce((sum, a) => sum + Number(a.revenueAtRisk || 0), 0);

  return (
    <div className="page-content">
      <section className="alert-summary-grid">
        <div className="summary-stat">
          <span className="summary-label">Open alerts</span>
          <strong>{alerts.filter((item) => item.status === "OPEN").length}</strong>
          <span className="summary-note"><i className="status-dot status-dot-critical" />Require action</span>
        </div>
        <div className="summary-stat">
          <span className="summary-label">Acknowledged / escalated</span>
          <strong>{alerts.filter((item) => item.status === "ACKNOWLEDGED" || item.status === "ESCALATED").length}</strong>
          <span className="summary-note"><i className="status-dot status-dot-warning" />In progress</span>
        </div>
        <div className="summary-stat">
          <span className="summary-label">Mitigated</span>
          <strong>{alerts.filter((item) => item.status === "MITIGATED").length}</strong>
          <span className="summary-note"><i className="status-dot status-dot-good" />Closed</span>
        </div>
        <div className="summary-stat">
          <span className="summary-label">Active exposure</span>
          <strong>{formatCurrency(totalExposure, "USD", { compact: true })}</strong>
          <span className="summary-note">From linked assessments</span>
        </div>
      </section>

      <section className="panel table-panel">
        <div className="panel-heading table-heading">
          <div>
            <h2>Disruption alert & incident queue</h2>
            <p>Track alerts, open incidents, inspect AI advisory playbooks, and enforce human approval</p>
          </div>
          <div className="table-actions">
            <label className="select-with-icon">
              <Icon name="filter" size={15} />
              <select
                className="select-control"
                value={filter}
                onChange={(event) => setFilter(event.target.value)}
                aria-label="Filter alerts"
              >
                <option value="ALL">All events</option>
                <option value="OPEN">Open</option>
                <option value="ACKNOWLEDGED">Acknowledged</option>
                <option value="ESCALATED">Escalated</option>
                <option value="MITIGATED">Mitigated</option>
                <option value="CRITICAL">Critical</option>
                <option value="HIGH">High</option>
                <option value="MEDIUM">Medium</option>
              </select>
            </label>
            <button className="button button-secondary" onClick={() => refreshAll()}>
              <Icon name="clock" size={15} /> Refresh
            </button>
          </div>
        </div>

        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>ALERT</th>
                <th>CATEGORY</th>
                <th>SEVERITY</th>
                <th>PRIORITY</th>
                <th>INCIDENT</th>
                <th>STATUS</th>
                <th>DETECTED</th>
                <th />
              </tr>
            </thead>
            <tbody>
              {filtered.map((alert) => (
                <tr key={alert.id} onClick={() => setSelectedId(alert.id)} className="clickable-row">
                  <td>
                    <strong className="table-primary">{alert.headline}</strong>
                    <small className="table-secondary">
                      {alert.lineName}{alert.machineName ? ` · ${alert.machineName}` : ""}
                    </small>
                  </td>
                  <td>{mapRiskTypeCategory(alert.riskType)}</td>
                  <td><StatusBadge status={alert.severity}>{formatEnumLabel(alert.severity)}</StatusBadge></td>
                  <td>
                    <div className="confidence-cell">
                      <span>{Math.round(Number(alert.priorityScore || 0))} / 100</span>
                      <div className="mini-track"><i style={{ width: `${Math.min(100, Number(alert.priorityScore || 0))}%` }} /></div>
                    </div>
                  </td>
                  <td>
                    {alert.incident
                      ? <StatusBadge status={alert.incident.status}>{formatEnumLabel(alert.incident.status)}</StatusBadge>
                      : <span className="muted-cell">None</span>}
                  </td>
                  <td><StatusBadge status={alert.status}>{formatEnumLabel(alert.status)}</StatusBadge></td>
                  <td className="muted-cell">{formatRelativeTime(alert.createdAt)}</td>
                  <td>
                    <button
                      className="icon-button row-more"
                      onClick={(event) => {
                        event.stopPropagation();
                        setSelectedId(alert.id);
                      }}
                      aria-label={`View alert ${alert.id}`}
                    >
                      <Icon name="arrow" size={15} />
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
          {filtered.length === 0 && <div className="empty-state">No disruption alerts match your search and filters.</div>}
        </div>
        <div className="table-footer">
          <span>Showing {filtered.length} of {alerts.length} alerts</span>
          <span>Lifecycle: OPEN → ACKNOWLEDGED / ESCALATED → MITIGATED</span>
        </div>
      </section>

      {selected && (
        <div className="modal-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget) setSelectedId(null); }}>
          <section className="detail-drawer" role="dialog" aria-modal="true" aria-labelledby="alert-title">
            <div className="drawer-heading">
              <span className="eyebrow">ALERT · {selected.lineCode || selected.lineName}</span>
              <button className="icon-button" onClick={() => setSelectedId(null)} aria-label="Close event details">
                <Icon name="close" />
              </button>
            </div>

            <div className="drawer-title">
              <StatusBadge status={selected.severity}>{formatEnumLabel(selected.severity)}</StatusBadge>{" "}
              <StatusBadge status={selected.status}>{formatEnumLabel(selected.status)}</StatusBadge>
              <h2 id="alert-title">{selected.headline}</h2>
              <p>{selected.lineName}{selected.machineName ? ` · ${selected.machineName}` : ""}</p>
            </div>

            <div className="drawer-metrics">
              <span><small>RISK SCORE</small><strong>{Math.round(Number(selected.priorityScore || 0))} / 100</strong></span>
              <span><small>REVENUE AT RISK</small><strong>{formatCurrency(selected.revenueAtRisk)}</strong></span>
              <span><small>DETECTED</small><strong>{formatRelativeTime(selected.createdAt)}</strong></span>
            </div>

            <h3>Deterministic risk factors</h3>
            <ul className="factor-list">
              {selected.factors.map((factor) => (
                <li key={factor.id}>
                  <span className="status-dot status-dot-warning" />
                  <span>{factor.description} (+{factor.points} pts)</span>
                </li>
              ))}
              {selected.factors.length === 0 && <li>No contributing factors recorded.</li>}
            </ul>

            {selected.status !== "MITIGATED" && (
              <div className="drawer-actions">
                {selected.status === "OPEN" && (
                  <button className="button button-primary full-button" disabled={busy} onClick={() => handleAlertStatus(selected, "ACKNOWLEDGED")}>
                    Acknowledge alert
                  </button>
                )}
                {selected.status !== "ESCALATED" && (
                  <button className="button button-secondary full-button" disabled={busy} onClick={() => handleAlertStatus(selected, "ESCALATED")}>
                    Escalate alert
                  </button>
                )}
                <button className="button button-secondary full-button" disabled={busy} onClick={() => handleAlertStatus(selected, "MITIGATED")}>
                  <Icon name="check" size={15} /> Mark as mitigated
                </button>
              </div>
            )}

            <h3>Incident & approval workflow</h3>
            {!selected.incident ? (
              <div className="drawer-actions">
                <button className="button button-primary full-button" disabled={busy} onClick={() => handleOpenIncident(selected)}>
                  Open incident (DETECTED)
                </button>
              </div>
            ) : (
              <div className="incident-box">
                <div className="drawer-heading">
                  <span className="eyebrow">INCIDENT STATUS</span>
                  <StatusBadge status={selected.incident.status}>{formatEnumLabel(selected.incident.status)}</StatusBadge>
                </div>

                {selected.incident.status === "DETECTED" && (
                  <form className="inline-form" onSubmit={handleTriage}>
                    <input
                      className="select-control"
                      value={assignee}
                      onChange={(e) => setAssignee(e.target.value)}
                      placeholder="Assign to..."
                      required
                    />
                    <textarea
                      className="text-area-control"
                      rows={2}
                      value={triageNotes}
                      onChange={(e) => setTriageNotes(e.target.value)}
                      placeholder="Investigation notes..."
                      required
                    />
                    <button className="button button-primary full-button" type="submit" disabled={busy}>
                      Triage incident (DETECTED → TRIAGED)
                    </button>
                  </form>
                )}

                {selected.incident.status === "TRIAGED" && (
                  <div className="drawer-actions">
                    <button className="button button-secondary full-button" disabled={busy} onClick={handleGeneratePlaybook}>
                      <Icon name="prediction" size={15} /> Generate AI advisory playbook
                    </button>
                    <button
                      className="button button-primary full-button"
                      disabled={busy}
                      onClick={() => handleApproval(true, mitigations[0]?.id || null)}
                    >
                      <Icon name="check" size={15} /> Manager approve mitigation (TRIAGED → APPROVED)
                    </button>
                    <button className="button button-secondary full-button" disabled={busy} onClick={() => handleApproval(false, mitigations[0]?.id || null)}>
                      Reject mitigation
                    </button>
                  </div>
                )}

                {selected.incident.status === "APPROVED" && (
                  <>
                    <form className="inline-form" onSubmit={handleCreateWorkOrder}>
                      <input
                        className="select-control"
                        value={woCode}
                        onChange={(e) => setWoCode(e.target.value)}
                        placeholder="Work order code (e.g. WO-204)"
                        required
                      />
                      <input
                        className="select-control"
                        value={woTitle}
                        onChange={(e) => setWoTitle(e.target.value)}
                        placeholder="Work order title"
                        required
                      />
                      <button className="button button-secondary full-button" type="submit" disabled={busy}>
                        Create work order
                      </button>
                    </form>
                    <form className="inline-form" onSubmit={handleResolve}>
                      <textarea
                        className="text-area-control"
                        rows={2}
                        value={resolutionNotes}
                        onChange={(e) => setResolutionNotes(e.target.value)}
                        placeholder="Resolution verification notes..."
                        required
                      />
                      <button className="button button-primary full-button" type="submit" disabled={busy}>
                        Resolve incident (APPROVED → RESOLVED)
                      </button>
                    </form>
                  </>
                )}

                {playbooks.length > 0 && (
                  <div className="advisory-box">
                    <span className="eyebrow">AI ADVISORY PLAYBOOK (NOT CONFIRMED FACT)</span>
                    <p><strong>Summary:</strong> {playbooks[0].incidentSummary}</p>
                    <p><strong>Hypotheses:</strong> {playbooks[0].rootCauseHypotheses.join("; ")}</p>
                    <p><strong>What-if scenarios:</strong> {playbooks[0].whatIfScenarios.join("; ")}</p>
                    <p><strong>Expected impact:</strong> {playbooks[0].expectedImpact}</p>
                  </div>
                )}

                {history.length > 0 && (
                  <>
                    <h3>Audit history</h3>
                    <ul className="factor-list">
                      {history.map((item) => (
                        <li key={item.id}>
                          <span className="status-dot status-dot-good" />
                          <span>{item.eventType} ({item.toStatus}) by {item.actor}</span>
                        </li>
                      ))}
                    </ul>
                  </>
                )}
              </div>
            )}
          </section>
        </div>
      )}
    </div>
  );
}
