import { useState } from "react";
import { Link, useOutletContext } from "react-router-dom";
import Icon from "../components/common/Icon.jsx";
import Loader from "../components/common/Loader.jsx";
import StatusBadge from "../components/common/StatusBadge.jsx";
import KPICard from "../components/dashboard/KPICard.jsx";
import { createShiftNote } from "../services/productionService.js";
import { extractShiftNote } from "../services/aiService.js";
import { formatDateTime, formatRelativeTime } from "../utils/formatDate.js";
import { formatEnumLabel } from "../utils/riskLevels.js";

export default function ProductionSupervisor() {
  const {
    selectedPlant,
    lines,
    orders,
    shifts,
    shiftAssignments,
    shiftNotes,
    inspections,
    alerts,
    loading,
    refreshAll,
    setMessage,
  } = useOutletContext();

  const [noteText, setNoteText] = useState("");
  const [noteLineId, setNoteLineId] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [extractingId, setExtractingId] = useState(null);
  const [extractedResult, setExtractedResult] = useState(null);

  if (loading && !selectedPlant) {
    return <div className="page-content"><Loader label="Loading supervisor workspace..." /></div>;
  }

  const activeShift = shifts.find((s) => s.status === "ACTIVE") || shifts[0] || null;
  const openOrders = orders.filter((o) => o.status !== "COMPLETED" && o.status !== "CANCELLED");
  const failedQuality = inspections.filter((q) => q.inspectionResult !== "PASS");
  const openAlerts = alerts.filter((a) => a.status !== "MITIGATED");

  async function handleNoteSubmit(event) {
    event.preventDefault();
    if (!activeShift || !noteText.trim()) return;
    setSubmitting(true);
    try {
      await createShiftNote(activeShift.id, {
        productionLineId: noteLineId || null,
        authorReference: "Production Supervisor",
        noteText: noteText.trim(),
        sourceType: "MANUAL",
      });
      setNoteText("");
      setMessage("Shift note saved to PostgreSQL.");
      await refreshAll({ silent: true });
    } catch (err) {
      setMessage(err.message);
    } finally {
      setSubmitting(false);
    }
  }

  async function handleExtractWithAi(noteId) {
    setExtractingId(noteId);
    try {
      const result = await extractShiftNote(noteId);
      setExtractedResult(result);
      setMessage(`AI advisory extracted signal for ${result.asset}.`);
      await refreshAll({ silent: true });
    } catch (err) {
      setMessage(err.message);
    } finally {
      setExtractingId(null);
    }
  }

  return (
    <div className="page-content">
      <div className="overview-toolbar">
        <div className="shift-stamp">
          <span className="live-dot" />
          SUPERVISOR VIEW <strong>{activeShift ? activeShift.shiftCode : "No active shift"}</strong>
          <span className="toolbar-separator" />
          {shiftAssignments.length} operator assignments
        </div>
        <button className="button button-secondary" onClick={() => refreshAll()}>
          <Icon name="clock" size={15} /> Refresh
        </button>
      </div>

      <div className="kpi-grid">
        <KPICard
          label="Active lines"
          value={`${lines.filter((l) => l.status === "RUNNING").length} / ${lines.length}`}
          change={`${lines.filter((l) => l.status === "AT_RISK").length} at risk`}
          note="Line execution status"
          icon="production"
          tone="blue"
        />
        <KPICard
          label="Open orders"
          value={String(openOrders.length).padStart(2, "0")}
          change={`${orders.filter((o) => o.status === "ON_HOLD").length} on hold`}
          note="Production schedule"
          icon="planning"
          tone="green"
        />
        <KPICard
          label="Shift staffing"
          value={activeShift ? `${activeShift.actualOperatorCount} / ${activeShift.plannedOperatorCount}` : "0 / 0"}
          change={activeShift ? activeShift.status : "None"}
          note="Actual vs. planned operators"
          icon="workforce"
          tone="amber"
        />
        <KPICard
          label="Quality alerts"
          value={String(failedQuality.length).padStart(2, "0")}
          change={`${inspections.length} checks total`}
          note="WARNING / FAIL batches"
          icon="quality"
          tone="orange"
        />
        <KPICard
          label="Shift notes"
          value={String(shiftNotes.length).padStart(2, "0")}
          change={`${shiftNotes.filter((n) => n.processingStatus === "PENDING").length} pending AI`}
          note="Operator logs"
          icon="prediction"
          tone="neutral"
        />
        <KPICard
          label="Active alerts"
          value={String(openAlerts.length).padStart(2, "0")}
          change="Needs review"
          note="Linked to plant"
          icon="alerts"
          tone="red"
        />
      </div>

      <div className="dashboard-grid lower-grid">
        <section className="panel table-panel">
          <div className="panel-heading table-heading">
            <div>
              <h2>Active production orders</h2>
              <p>Track completion and due windows across lines</p>
            </div>
            <Link to="/planning" className="text-button">All orders <span>→</span></Link>
          </div>
          <div className="table-wrap">
            <table>
              <thead>
                <tr><th>ORDER</th><th>LINE</th><th>PROGRESS</th><th>DUE</th><th>STATUS</th></tr>
              </thead>
              <tbody>
                {openOrders.slice(0, 6).map((order) => (
                  <tr key={order.id}>
                    <td>
                      <strong className="table-primary">{order.orderNumber}</strong>
                      <small className="table-secondary">{order.productName || order.productCode}</small>
                    </td>
                    <td>{order.productionLineCode}</td>
                    <td>{order.completedQuantity} / {order.plannedQuantity}</td>
                    <td>{formatDateTime(order.dueAt)}</td>
                    <td><StatusBadge status={order.status}>{formatEnumLabel(order.status)}</StatusBadge></td>
                  </tr>
                ))}
              </tbody>
            </table>
            {openOrders.length === 0 && <div className="empty-state">No open production orders.</div>}
          </div>
        </section>

        <section className="panel line-panel">
          <div className="panel-heading">
            <div>
              <h2>Shift log & AI extraction (Advisory)</h2>
              <p>Submit operator notes and extract structured symptoms via Spring Boot</p>
            </div>
          </div>
          {activeShift ? (
            <form className="inline-form" onSubmit={handleNoteSubmit}>
              <select
                className="select-control"
                value={noteLineId}
                onChange={(e) => setNoteLineId(e.target.value)}
                aria-label="Production line for shift note"
              >
                <option value="">All lines / Plant-wide</option>
                {lines.map((line) => (
                  <option key={line.id} value={line.id}>{line.name} ({line.code})</option>
                ))}
              </select>
              <textarea
                className="text-area-control"
                rows={2}
                value={noteText}
                onChange={(e) => setNoteText(e.target.value)}
                placeholder="Describe machine vibration, material delay, or quality issue..."
                required
              />
              <button className="button button-primary" type="submit" disabled={submitting}>
                {submitting ? "Saving..." : "Log shift note"}
              </button>
            </form>
          ) : (
            <div className="empty-state">Create or activate a shift to record shift notes.</div>
          )}

          {extractedResult && (
            <div className="advisory-box">
              <span className="eyebrow">AI ADVISORY EXTRACTION (NOT CONFIRMED FACT)</span>
              <p>
                <strong>Asset:</strong> {extractedResult.asset} · <strong>Symptom:</strong> {extractedResult.symptom} ·{" "}
                <strong>Severity:</strong> {extractedResult.severity}
              </p>
            </div>
          )}

          <div className="line-list">
            {shiftNotes.slice(0, 4).map((note) => (
              <div className="line-row" key={note.id}>
                <div className="line-name">
                  <div>
                    <strong>{note.noteText}</strong>
                    <small>{note.authorReference || "Operator"} · {formatRelativeTime(note.notedAt)}</small>
                  </div>
                </div>
                <StatusBadge status={note.processingStatus}>{formatEnumLabel(note.processingStatus)}</StatusBadge>
                <button
                  className="row-action-link"
                  disabled={extractingId === note.id}
                  onClick={() => handleExtractWithAi(note.id)}
                >
                  {extractingId === note.id ? "Extracting..." : "Extract AI"}
                </button>
              </div>
            ))}
          </div>
        </section>
      </div>
    </div>
  );
}
