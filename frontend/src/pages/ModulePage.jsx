import { useState } from "react";
import { Link, useOutletContext } from "react-router-dom";
import Loader from "../components/common/Loader.jsx";
import StatusBadge from "../components/common/StatusBadge.jsx";
import { generateIncidentPlaybook, getIncidentPlaybooks, extractShiftNote } from "../services/aiService.js";
import { decideIncidentApproval, getIncidentMitigations } from "../services/alertService.js";
import { evaluateLineRisk, evaluateMachineRisk } from "../services/dashboardService.js";
import { completeWorkOrder, decideWorkOrderApproval, startWorkOrder } from "../services/maintenanceService.js";
import {
  createQualityInspection,
  ingestTelemetry,
  updateInventoryItem,
} from "../services/productionService.js";
import { formatCurrency } from "../utils/formatCurrency.js";
import { formatDateTime, formatRelativeTime } from "../utils/formatDate.js";
import { formatEnumLabel, mapRiskTypeCategory } from "../utils/riskLevels.js";

function matchesQuery(query, parts) {
  if (!query) return true;
  const q = query.toLowerCase();
  return parts.filter(Boolean).join(" ").toLowerCase().includes(q);
}

export default function ModulePage({ section }) {
  const {
    selectedPlant,
    lines,
    machines,
    assessments,
    alerts,
    incidents,
    workOrders,
    inventory,
    orders,
    shifts,
    shiftAssignments,
    shiftNotes,
    inspections,
    loading,
    query,
    threshold,
    refreshAll,
    raiseAlertFromAssessment,
    setMessage,
  } = useOutletContext();

  const [busyId, setBusyId] = useState(null);

  // Machine manual telemetry ingestion state
  const [telemetryMachineId, setTelemetryMachineId] = useState("");
  const [telemetryTemp, setTelemetryTemp] = useState("74.5");
  const [telemetryVibration, setTelemetryVibration] = useState("3.20");
  const [telemetryOutput, setTelemetryOutput] = useState("115");

  // Inventory stock update state
  const [editingItemId, setEditingItemId] = useState("");
  const [stockOnHand, setStockOnHand] = useState("");
  const [stockReserved, setStockReserved] = useState("");
  const [stockReorder, setStockReorder] = useState("");

  // Quality inspection form state
  const [qiLineId, setQiLineId] = useState("");
  const [qiCharacteristic, setQiCharacteristic] = useState("Surface Roughness");
  const [qiMeasured, setQiMeasured] = useState("1.45");
  const [qiSampleSize, setQiSampleSize] = useState("25");
  const [qiDefective, setQiDefective] = useState("0");
  const [qiResult, setQiResult] = useState("PASS");

  // AI advisory playbook / extraction previews
  const [playbooksByIncident, setPlaybooksByIncident] = useState({});
  const [mitigationsByIncident, setMitigationsByIncident] = useState({});
  const [extractedNotes, setExtractedNotes] = useState({});

  if (loading && !selectedPlant) {
    return (
      <div className="page-content">
        <Loader label={`Loading ${section} data from backend...`} />
      </div>
    );
  }

  async function handleEvaluateLine(line) {
    setBusyId(line.id);
    try {
      const risk = await evaluateLineRisk(line.id);
      setMessage(`${line.code} deterministic risk: ${risk.riskScore}/100 (${risk.severity}).`);
      await refreshAll({ silent: true });
    } catch (err) {
      setMessage(err.message);
    } finally {
      setBusyId(null);
    }
  }

  async function handleEvaluateMachine(machine) {
    setBusyId(machine.id);
    try {
      const risk = await evaluateMachineRisk(machine.id);
      setMessage(`${machine.code} deterministic risk: ${risk.riskScore}/100 (${risk.severity}).`);
      await refreshAll({ silent: true });
    } catch (err) {
      setMessage(err.message);
    } finally {
      setBusyId(null);
    }
  }

  async function handleIngestTelemetry(event) {
    event.preventDefault();
    const targetMachineId = telemetryMachineId || machines[0]?.id;
    if (!targetMachineId) return;
    setBusyId("telemetry-submit");
    try {
      await ingestTelemetry({
        machineId: targetMachineId,
        recordedAt: new Date().toISOString(),
        temperatureC: Number(telemetryTemp),
        vibrationMmS: Number(telemetryVibration),
        outputUnitsPerHour: Number(telemetryOutput),
        sourceType: "SENSOR",
      });
      setMessage("Telemetry reading ingested & validated (qualityStatus=VALID).");
      await refreshAll({ silent: true });
    } catch (err) {
      setMessage(err.message);
    } finally {
      setBusyId(null);
    }
  }

  function startEditStock(item) {
    setEditingItemId(item.id);
    setStockOnHand(String(item.onHandQuantity ?? 0));
    setStockReserved(String(item.reservedQuantity ?? 0));
    setStockReorder(String(item.reorderLevel ?? 0));
  }

  async function handleSaveStock(item) {
    setBusyId(item.id);
    try {
      await updateInventoryItem(item.id, {
        onHandQuantity: Number(stockOnHand),
        reservedQuantity: Number(stockReserved),
        reorderLevel: Number(stockReorder),
        supplierName: item.supplierName || null,
        expectedRestockAt: item.expectedRestockAt || null,
      });
      setEditingItemId("");
      setMessage(`Updated stock for ${item.materialCode}.`);
      await refreshAll({ silent: true });
    } catch (err) {
      setMessage(err.message);
    } finally {
      setBusyId(null);
    }
  }

  async function handleCreateInspection(event) {
    event.preventDefault();
    const targetLineId = qiLineId || lines[0]?.id;
    if (!targetLineId) return;
    setBusyId("qi-submit");
    try {
      await createQualityInspection({
        productionLineId: targetLineId,
        inspectedAt: new Date().toISOString(),
        characteristicName: qiCharacteristic.trim(),
        measuredValue: Number(qiMeasured),
        sampleSize: Number(qiSampleSize),
        defectiveUnits: Number(qiDefective),
        inspectionResult: qiResult,
      });
      setMessage("Quality inspection recorded.");
      await refreshAll({ silent: true });
    } catch (err) {
      setMessage(err.message);
    } finally {
      setBusyId(null);
    }
  }

  async function handleExtractNote(noteId) {
    setBusyId(noteId);
    try {
      const result = await extractShiftNote(noteId);
      setExtractedNotes((prev) => ({ ...prev, [noteId]: result }));
      setMessage(`AI advisory extracted signal for ${result.asset}.`);
      await refreshAll({ silent: true });
    } catch (err) {
      setMessage(err.message);
    } finally {
      setBusyId(null);
    }
  }

  async function handleRaiseAlert(assessment) {
    setBusyId(assessment.id);
    try {
      await raiseAlertFromAssessment(assessment.id);
      setMessage(`Alert created for ${assessment.productionLineCode} (${assessment.severity}).`);
    } catch (err) {
      setMessage(err.message);
    } finally {
      setBusyId(null);
    }
  }

  async function handleLoadIncidentIntelligence(incidentId, generate = false) {
    setBusyId(incidentId);
    try {
      if (generate) {
        await generateIncidentPlaybook(incidentId);
        setMessage("AI advisory playbook generated. Review and approve actions manually.");
      }
      const [pbs, mits] = await Promise.all([
        getIncidentPlaybooks(incidentId),
        getIncidentMitigations(incidentId),
      ]);
      setPlaybooksByIncident((prev) => ({ ...prev, [incidentId]: pbs }));
      setMitigationsByIncident((prev) => ({ ...prev, [incidentId]: mits }));
      if (generate) {
        await refreshAll({ silent: true });
      }
    } catch (err) {
      setMessage(err.message);
    } finally {
      setBusyId(null);
    }
  }

  async function handleIncidentApproval(incidentId, approved, mitigationActionId = null) {
    setBusyId(mitigationActionId || incidentId);
    try {
      await decideIncidentApproval(incidentId, {
        approved,
        mitigationActionId,
        managerName: "Plant Manager",
        notes: approved ? "Approved in Recommendations center." : "Rejected in Recommendations center.",
      });
      setMessage(approved ? "Approved by manager." : "Rejected by manager.");
      const mits = await getIncidentMitigations(incidentId);
      setMitigationsByIncident((prev) => ({ ...prev, [incidentId]: mits }));
      await refreshAll({ silent: true });
    } catch (err) {
      setMessage(err.message);
    } finally {
      setBusyId(null);
    }
  }

  async function handleWorkOrderAction(wo, action) {
    setBusyId(wo.id);
    try {
      if (action === "approve") {
        await decideWorkOrderApproval(wo.id, { approved: true, managerName: "Plant Manager" });
        setMessage(`${wo.orderCode} approved.`);
      } else if (action === "reject") {
        await decideWorkOrderApproval(wo.id, { approved: false, managerName: "Plant Manager" });
        setMessage(`${wo.orderCode} rejected.`);
      } else if (action === "start") {
        await startWorkOrder(wo.id);
        setMessage(`${wo.orderCode} started.`);
      } else if (action === "complete") {
        await completeWorkOrder(wo.id, { completionNotes: "Completed via Recommendations & Work Orders view." });
        setMessage(`${wo.orderCode} completed.`);
      }
      await refreshAll({ silent: true });
    } catch (err) {
      setMessage(err.message);
    } finally {
      setBusyId(null);
    }
  }

  if (section === "production") {
    const filtered = lines.filter((l) =>
      matchesQuery(query, [l.name, l.code, l.status, l.activeOrder?.orderNumber]),
    );
    return (
      <div className="page-content">
        <div className="panel table-panel">
          <div className="panel-heading table-heading">
            <div>
              <h2>Production lines ({selectedPlant?.code || "PLANT"})</h2>
              <p>Live line status, throughput attainment, active orders, and deterministic risk score</p>
            </div>
            <button className="button button-secondary" onClick={() => refreshAll()}>Refresh</button>
          </div>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>LINE</th>
                  <th>OUTPUT</th>
                  <th>ATTAINMENT</th>
                  <th>RISK SCORE</th>
                  <th>STATUS</th>
                  <th>ACTION</th>
                </tr>
              </thead>
              <tbody>
                {filtered.map((line) => (
                  <tr key={line.id}>
                    <td>
                      <strong className="table-primary">{line.name}</strong>
                      <small className="table-secondary">
                        {line.code} · {line.machineCount} machines
                        {line.activeOrder ? ` · Order ${line.activeOrder.orderNumber}` : ""}
                      </small>
                    </td>
                    <td>{line.actualOutput} / {line.targetOutputPerHour} u/hr</td>
                    <td>{line.attainment}%</td>
                    <td>{line.latestRisk ? `${line.latestRisk.riskScore}/100 (${line.latestRisk.severity})` : "—"}</td>
                    <td><StatusBadge status={line.status}>{formatEnumLabel(line.status)}</StatusBadge></td>
                    <td>
                      <button
                        className="row-action-link"
                        disabled={busyId === line.id}
                        onClick={() => handleEvaluateLine(line)}
                      >
                        {busyId === line.id ? "Scoring..." : "Evaluate risk"}
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
            {filtered.length === 0 && <div className="empty-state">No production lines match the current filter.</div>}
          </div>
        </div>
      </div>
    );
  }

  if (section === "machines") {
    const filtered = machines.filter((m) =>
      matchesQuery(query, [m.code, m.name, m.machineType, m.lineName, m.status]),
    );
    return (
      <div className="page-content">
        <section className="panel">
          <div className="panel-heading">
            <div>
              <h2>Ingest telemetry reading</h2>
              <p>POST /api/v1/telemetry · Backend validates precision & assigns qualityStatus=VALID</p>
            </div>
          </div>
          <form className="inline-form" onSubmit={handleIngestTelemetry}>
            <div className="inline-actions">
              <select
                className="select-control"
                value={telemetryMachineId || machines[0]?.id || ""}
                onChange={(e) => setTelemetryMachineId(e.target.value)}
                aria-label="Machine for telemetry ingestion"
              >
                {machines.map((m) => (
                  <option key={m.id} value={m.id}>{m.code} — {m.name}</option>
                ))}
              </select>
              <input
                className="search-field"
                type="number"
                step="0.1"
                min="0"
                value={telemetryTemp}
                onChange={(e) => setTelemetryTemp(e.target.value)}
                placeholder="Temp °C"
                aria-label="Temperature Celsius"
              />
              <input
                className="search-field"
                type="number"
                step="0.01"
                min="0"
                value={telemetryVibration}
                onChange={(e) => setTelemetryVibration(e.target.value)}
                placeholder="Vibration mm/s"
                aria-label="Vibration mm/s"
              />
              <input
                className="search-field"
                type="number"
                min="0"
                value={telemetryOutput}
                onChange={(e) => setTelemetryOutput(e.target.value)}
                placeholder="Output u/hr"
                aria-label="Output units per hour"
              />
              <button
                className="button button-primary"
                type="submit"
                disabled={busyId === "telemetry-submit" || machines.length === 0}
              >
                {busyId === "telemetry-submit" ? "Submitting..." : "Send reading"}
              </button>
            </div>
          </form>
        </section>

        <div className="panel table-panel">
          <div className="panel-heading table-heading">
            <div>
              <h2>Machines & live telemetry</h2>
              <p>Click Evaluate to trigger the deterministic Java machine risk engine</p>
            </div>
          </div>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>MACHINE</th>
                  <th>LINE</th>
                  <th>TEMP</th>
                  <th>VIBRATION</th>
                  <th>OUTPUT</th>
                  <th>RISK</th>
                  <th>STATUS</th>
                  <th>ACTION</th>
                </tr>
              </thead>
              <tbody>
                {filtered.map((m) => (
                  <tr key={m.id}>
                    <td>
                      <strong className="table-primary">{m.code}</strong>
                      <small className="table-secondary">{m.name} · {m.machineType}</small>
                    </td>
                    <td>{m.lineName}</td>
                    <td>{m.latestTelemetry?.temperatureC != null ? `${m.latestTelemetry.temperatureC} °C` : "—"}</td>
                    <td>{m.latestTelemetry?.vibrationMmS != null ? `${m.latestTelemetry.vibrationMmS} mm/s` : "—"}</td>
                    <td>{m.latestTelemetry?.outputUnitsPerHour != null ? `${m.latestTelemetry.outputUnitsPerHour} u/hr` : "—"}</td>
                    <td>{m.latestRisk ? `${m.latestRisk.riskScore}/100` : "—"}</td>
                    <td><StatusBadge status={m.status}>{formatEnumLabel(m.status)}</StatusBadge></td>
                    <td>
                      <button
                        className="row-action-link"
                        disabled={busyId === m.id}
                        onClick={() => handleEvaluateMachine(m)}
                      >
                        {busyId === m.id ? "Scoring..." : "Evaluate"}
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
            {filtered.length === 0 && <div className="empty-state">No machines registered for this plant.</div>}
          </div>
        </div>
      </div>
    );
  }

  if (section === "materials") {
    const filtered = inventory.filter((i) =>
      matchesQuery(query, [i.materialCode, i.materialName, i.supplierName]),
    );
    return (
      <div className="page-content">
        <div className="panel table-panel">
          <div className="panel-heading table-heading">
            <div>
              <h2>Materials & inventory</h2>
              <p>On-hand, reserved, available quantity, and reorder levels from PostgreSQL</p>
            </div>
          </div>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>MATERIAL</th>
                  <th>ON HAND</th>
                  <th>RESERVED</th>
                  <th>AVAILABLE</th>
                  <th>REORDER LEVEL</th>
                  <th>SUPPLIER</th>
                  <th>STATUS</th>
                  <th>ACTION</th>
                </tr>
              </thead>
              <tbody>
                {filtered.map((item) => {
                  const avail = Number(item.availableQuantity ?? 0);
                  const reorder = Number(item.reorderLevel ?? 0);
                  const stockStatus = avail <= 0 ? "CRITICAL" : avail <= reorder ? "REORDER" : "HEALTHY";
                  const isEditing = editingItemId === item.id;
                  return (
                    <tr key={item.id}>
                      <td>
                        <strong className="table-primary">{item.materialName}</strong>
                        <small className="table-secondary">{item.materialCode} · {item.unitOfMeasure}</small>
                      </td>
                      <td>
                        {isEditing ? (
                          <input
                            className="search-field"
                            type="number"
                            step="0.1"
                            min="0"
                            value={stockOnHand}
                            onChange={(e) => setStockOnHand(e.target.value)}
                          />
                        ) : item.onHandQuantity}
                      </td>
                      <td>
                        {isEditing ? (
                          <input
                            className="search-field"
                            type="number"
                            step="0.1"
                            min="0"
                            value={stockReserved}
                            onChange={(e) => setStockReserved(e.target.value)}
                          />
                        ) : item.reservedQuantity}
                      </td>
                      <td>{item.availableQuantity} {item.unitOfMeasure}</td>
                      <td>
                        {isEditing ? (
                          <input
                            className="search-field"
                            type="number"
                            step="0.1"
                            min="0"
                            value={stockReorder}
                            onChange={(e) => setStockReorder(e.target.value)}
                          />
                        ) : item.reorderLevel}
                      </td>
                      <td>{item.supplierName || "—"}</td>
                      <td><StatusBadge status={stockStatus}>{formatEnumLabel(stockStatus)}</StatusBadge></td>
                      <td>
                        {isEditing ? (
                          <div className="inline-actions">
                            <button
                              className="row-action-link"
                              disabled={busyId === item.id}
                              onClick={() => handleSaveStock(item)}
                            >
                              Save
                            </button>
                            <button className="row-action-link" onClick={() => setEditingItemId("")}>
                              Cancel
                            </button>
                          </div>
                        ) : (
                          <button className="row-action-link" onClick={() => startEditStock(item)}>
                            Edit stock
                          </button>
                        )}
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
            {filtered.length === 0 && <div className="empty-state">No inventory items found for this plant.</div>}
          </div>
        </div>
      </div>
    );
  }

  if (section === "quality") {
    const filtered = inspections.filter((q) =>
      matchesQuery(query, [q.characteristicName, q.productionLineCode, q.inspectionResult, q.notes]),
    );
    return (
      <div className="page-content">
        <section className="panel">
          <div className="panel-heading">
            <div>
              <h2>Record quality inspection</h2>
              <p>POST /api/v1/quality-inspections</p>
            </div>
          </div>
          <form className="inline-form" onSubmit={handleCreateInspection}>
            <div className="inline-actions">
              <select
                className="select-control"
                value={qiLineId || lines[0]?.id || ""}
                onChange={(e) => setQiLineId(e.target.value)}
                aria-label="Production line for inspection"
              >
                {lines.map((l) => (
                  <option key={l.id} value={l.id}>{l.code} — {l.name}</option>
                ))}
              </select>
              <input
                className="search-field"
                value={qiCharacteristic}
                onChange={(e) => setQiCharacteristic(e.target.value)}
                placeholder="Characteristic"
                required
              />
              <input
                className="search-field"
                type="number"
                step="0.01"
                value={qiMeasured}
                onChange={(e) => setQiMeasured(e.target.value)}
                placeholder="Measured value"
                required
              />
              <input
                className="search-field"
                type="number"
                min="1"
                value={qiSampleSize}
                onChange={(e) => setQiSampleSize(e.target.value)}
                placeholder="Sample size"
                required
              />
              <input
                className="search-field"
                type="number"
                min="0"
                value={qiDefective}
                onChange={(e) => setQiDefective(e.target.value)}
                placeholder="Defective"
                required
              />
              <select
                className="select-control"
                value={qiResult}
                onChange={(e) => setQiResult(e.target.value)}
                aria-label="Inspection result"
              >
                <option value="PASS">PASS</option>
                <option value="WARNING">WARNING</option>
                <option value="FAIL">FAIL</option>
              </select>
              <button className="button button-primary" type="submit" disabled={busyId === "qi-submit" || lines.length === 0}>
                {busyId === "qi-submit" ? "Saving..." : "Record batch"}
              </button>
            </div>
          </form>
        </section>

        <div className="panel table-panel">
          <div className="panel-heading table-heading">
            <div>
              <h2>Quality control inspections</h2>
              <p>Sample sizes, defective units, measured tolerance, and outcomes</p>
            </div>
          </div>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>CHARACTERISTIC</th>
                  <th>LINE</th>
                  <th>MEASURED</th>
                  <th>DEFECTIVE / SAMPLE</th>
                  <th>INSPECTED</th>
                  <th>RESULT</th>
                </tr>
              </thead>
              <tbody>
                {filtered.map((q) => (
                  <tr key={q.id}>
                    <td>
                      <strong className="table-primary">{q.characteristicName}</strong>
                      {q.notes && <small className="table-secondary">{q.notes}</small>}
                    </td>
                    <td>{q.productionLineCode}</td>
                    <td>{q.measuredValue} {q.unitOfMeasure || ""}</td>
                    <td>{q.defectiveUnits ?? 0} / {q.sampleSize}</td>
                    <td>{formatRelativeTime(q.inspectedAt)}</td>
                    <td><StatusBadge status={q.inspectionResult}>{q.inspectionResult}</StatusBadge></td>
                  </tr>
                ))}
              </tbody>
            </table>
            {filtered.length === 0 && <div className="empty-state">No quality inspections found.</div>}
          </div>
        </div>
      </div>
    );
  }

  if (section === "workforce") {
    const filteredShifts = shifts.filter((s) =>
      matchesQuery(query, [s.shiftCode, s.supervisorName, s.status]),
    );
    return (
      <div className="page-content">
        <div className="panel table-panel">
          <div className="panel-heading table-heading">
            <div>
              <h2>Shifts & operator staffing</h2>
              <p>Planned vs. actual operators and shift status</p>
            </div>
          </div>
          <div className="table-wrap">
            <table>
              <thead>
                <tr><th>SHIFT</th><th>SUPERVISOR</th><th>WINDOW</th><th>STAFFING</th><th>STATUS</th></tr>
              </thead>
              <tbody>
                {filteredShifts.map((s) => (
                  <tr key={s.id}>
                    <td><strong className="table-primary">{s.shiftCode}</strong></td>
                    <td>{s.supervisorName || "—"}</td>
                    <td>{formatDateTime(s.startsAt)} → {formatDateTime(s.endsAt)}</td>
                    <td>{s.actualOperatorCount} / {s.plannedOperatorCount}</td>
                    <td><StatusBadge status={s.status}>{formatEnumLabel(s.status)}</StatusBadge></td>
                  </tr>
                ))}
              </tbody>
            </table>
            {filteredShifts.length === 0 && <div className="empty-state">No shifts recorded for this plant.</div>}
          </div>
        </div>

        <div className="dashboard-grid lower-grid">
          <section className="panel table-panel">
            <div className="panel-heading table-heading">
              <div>
                <h2>Line assignments ({shiftAssignments.length})</h2>
                <p>Operator codes, roles, and attendance</p>
              </div>
            </div>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr><th>OPERATOR</th><th>ROLE / SKILL</th><th>LINE</th><th>ATTENDANCE</th></tr>
                </thead>
                <tbody>
                  {shiftAssignments.slice(0, 10).map((a) => (
                    <tr key={a.id}>
                      <td><strong className="table-primary">{a.operatorCode}</strong></td>
                      <td>{a.operatorRole}{a.skillCode ? ` · ${a.skillCode}` : ""}</td>
                      <td>{a.productionLineCode}</td>
                      <td><StatusBadge status={a.attendanceStatus}>{formatEnumLabel(a.attendanceStatus)}</StatusBadge></td>
                    </tr>
                  ))}
                </tbody>
              </table>
              {shiftAssignments.length === 0 && <div className="empty-state">No shift assignments loaded.</div>}
            </div>
          </section>

          <section className="panel line-panel">
            <div className="panel-heading">
              <div>
                <h2>Operator shift notes & AI extraction</h2>
                <p>Advisory extraction via Spring Boot → FastAPI</p>
              </div>
            </div>
            <div className="line-list">
              {shiftNotes.map((n) => {
                const ext = extractedNotes[n.id];
                return (
                  <div className="incident-box" key={n.id}>
                    <div className="line-row">
                      <div className="line-name">
                        <div>
                          <strong>{n.noteText}</strong>
                          <small>{n.authorReference || "Operator"} · {formatRelativeTime(n.notedAt)}</small>
                        </div>
                      </div>
                      <StatusBadge status={n.processingStatus}>{formatEnumLabel(n.processingStatus)}</StatusBadge>
                      <button
                        className="row-action-link"
                        disabled={busyId === n.id}
                        onClick={() => handleExtractNote(n.id)}
                      >
                        {busyId === n.id ? "Extracting..." : "Extract AI"}
                      </button>
                    </div>
                    {ext && (
                      <div className="advisory-box">
                        <span className="eyebrow">AI ADVISORY (NOT CONFIRMED FACT)</span>
                        <p>
                          <strong>Asset:</strong> {ext.asset} · <strong>Symptom:</strong> {ext.symptom} ·{" "}
                          <strong>Severity:</strong> {ext.severity}
                        </p>
                      </div>
                    )}
                  </div>
                );
              })}
              {shiftNotes.length === 0 && <div className="empty-state">No shift notes recorded.</div>}
            </div>
          </section>
        </div>
      </div>
    );
  }

  if (section === "planning") {
    const filtered = orders.filter((o) =>
      matchesQuery(query, [o.orderNumber, o.productCode, o.productName, o.productionLineCode, o.status]),
    );
    return (
      <div className="page-content">
        <div className="panel table-panel">
          <div className="panel-heading table-heading">
            <div>
              <h2>Production planning & orders</h2>
              <p>Scheduled quantities, completion progress, revenue impact, and due dates</p>
            </div>
          </div>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>ORDER</th>
                  <th>PRODUCT</th>
                  <th>LINE</th>
                  <th>PROGRESS</th>
                  <th>DUE AT</th>
                  <th>VALUE</th>
                  <th>STATUS</th>
                </tr>
              </thead>
              <tbody>
                {filtered.map((o) => (
                  <tr key={o.id}>
                    <td><strong className="table-primary">{o.orderNumber}</strong></td>
                    <td>
                      <strong className="table-primary">{o.productName}</strong>
                      <small className="table-secondary">{o.productCode} · Priority {o.priority}</small>
                    </td>
                    <td>{o.productionLineCode}</td>
                    <td>{o.completedQuantity} / {o.plannedQuantity}</td>
                    <td>{formatDateTime(o.dueAt)}</td>
                    <td>{formatCurrency(o.revenueValue, selectedPlant?.currency || "USD")}</td>
                    <td><StatusBadge status={o.status}>{formatEnumLabel(o.status)}</StatusBadge></td>
                  </tr>
                ))}
              </tbody>
            </table>
            {filtered.length === 0 && <div className="empty-state">No production orders found for this plant.</div>}
          </div>
        </div>
      </div>
    );
  }

  if (section === "risks") {
    const minScore = Number(threshold) || 0;
    const filtered = assessments
      .filter((a) => a.riskScore >= minScore)
      .filter((a) => matchesQuery(query, [a.productionLineCode, a.machineCode, a.primaryRiskType, a.severity, a.explanation]));
    return (
      <div className="page-content">
        <div className="panel table-panel">
          <div className="panel-heading table-heading">
            <div>
              <h2>Deterministic risk assessments (Score ≥ {minScore})</h2>
              <p>Official risk scores computed by Spring Boot Java risk engine</p>
            </div>
            <Link to="/alerts" className="text-button">Manage alerts <span>→</span></Link>
          </div>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>LINE / MACHINE</th>
                  <th>TYPE</th>
                  <th>SCORE</th>
                  <th>SEVERITY</th>
                  <th>EXPOSURE</th>
                  <th>EXPLANATION</th>
                  <th>ACTION</th>
                </tr>
              </thead>
              <tbody>
                {filtered.map((a) => (
                  <tr key={a.id}>
                    <td>
                      <strong className="table-primary">{a.productionLineCode}</strong>
                      <small className="table-secondary">{a.machineCode || "Line-level"} · {formatRelativeTime(a.assessedAt)}</small>
                    </td>
                    <td>{mapRiskTypeCategory(a.primaryRiskType)}</td>
                    <td><strong>{a.riskScore}/100</strong></td>
                    <td><StatusBadge status={a.severity}>{a.severity}</StatusBadge></td>
                    <td>{formatCurrency(a.revenueAtRisk, selectedPlant?.currency || "USD", { compact: true })}</td>
                    <td>{a.explanation}</td>
                    <td>
                      <button
                        className="row-action-link"
                        disabled={busyId === a.id}
                        onClick={() => handleRaiseAlert(a)}
                      >
                        {busyId === a.id ? "Creating..." : "Create alert"}
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
            {filtered.length === 0 && (
              <div className="empty-state">
                No assessments meet the configured alert threshold ({minScore}). Adjust threshold in Settings or run Machine/Line evaluation.
              </div>
            )}
          </div>
        </div>
      </div>
    );
  }

  if (section === "predictions") {
    const sorted = [...assessments].sort((a, b) => b.riskScore - a.riskScore);
    return (
      <div className="page-content">
        <div className="panel">
          <div className="panel-heading">
            <div>
              <h2>Early-warning risk predictions & contributing factors</h2>
              <p>Transparent rule-based factor breakdown from the Java risk engine (AI insights are advisory only)</p>
            </div>
            <Link to="/alerts" className="button button-secondary">Open Alert & Playbook Drawer</Link>
          </div>
          <div className="line-list">
            {sorted.slice(0, 8).map((a) => (
              <div className="incident-box" key={a.id}>
                <div className="line-row">
                  <div className="line-name">
                    <div>
                      <strong>{a.productionLineCode}{a.machineCode ? ` / ${a.machineCode}` : ""} — {mapRiskTypeCategory(a.primaryRiskType)}</strong>
                      <small>{a.explanation} · {formatRelativeTime(a.assessedAt)}</small>
                    </div>
                  </div>
                  <StatusBadge status={a.severity}>{a.severity} ({a.riskScore}/100)</StatusBadge>
                </div>
                {a.factors?.length > 0 && (
                  <div className="drawer-section">
                    <span className="eyebrow">CONTRIBUTING DETERMINISTIC FACTORS</span>
                    {a.factors.map((f, idx) => (
                      <div className="driver-row" key={`${a.id}-${idx}`}>
                        <span>{f.description}</span>
                        <strong>+{f.points} pts ({f.factorCategory})</strong>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            ))}
            {sorted.length === 0 && <div className="empty-state">No risk assessments recorded yet.</div>}
          </div>
        </div>
      </div>
    );
  }

  // Default: section === "recommendations"
  return (
    <div className="page-content">
      <section className="panel">
        <div className="panel-heading">
          <div>
            <h2>AI Advisory Playbooks & Human Approval</h2>
            <p>AI recommendations never execute automatically — human manager approval is mandatory</p>
          </div>
          <Link to="/alerts" className="text-button">Full Incident Drawer <span>→</span></Link>
        </div>
        <div className="line-list">
          {incidents.map((inc) => {
            const pbs = playbooksByIncident[inc.id] || [];
            const mits = mitigationsByIncident[inc.id] || [];
            const latestPb = pbs[0] || null;
            return (
              <div className="incident-box" key={inc.id}>
                <div className="line-row">
                  <div className="line-name">
                    <div>
                      <strong>{inc.title}</strong>
                      <small>Severity: {inc.severity} · {formatRelativeTime(inc.createdAt)}</small>
                    </div>
                  </div>
                  <StatusBadge status={inc.status}>{inc.status}</StatusBadge>
                  <div className="inline-actions">
                    <button
                      className="button button-secondary"
                      disabled={busyId === inc.id}
                      onClick={() => handleLoadIncidentIntelligence(inc.id, false)}
                    >
                      Load AI & Mitigations
                    </button>
                    <button
                      className="button button-primary"
                      disabled={busyId === inc.id}
                      onClick={() => handleLoadIncidentIntelligence(inc.id, true)}
                    >
                      {busyId === inc.id ? "Working..." : "Generate AI Playbook"}
                    </button>
                  </div>
                </div>

                {latestPb && (
                  <div className="advisory-box">
                    <span className="eyebrow">AI ADVISORY PLAYBOOK (NOT CONFIRMED FACT — HUMAN APPROVAL REQUIRED)</span>
                    <p>{latestPb.incidentSummary}</p>
                    {latestPb.rootCauseHypotheses?.length > 0 && (
                      <p><strong>Root-cause hypotheses (unverified):</strong> {latestPb.rootCauseHypotheses.join(" · ")}</p>
                    )}
                    {latestPb.whatIfScenarios?.length > 0 && (
                      <p><strong>What-if scenarios:</strong> {latestPb.whatIfScenarios.join(" · ")}</p>
                    )}
                    {latestPb.mitigationActions?.length > 0 && (
                      <p><strong>Recommended mitigations:</strong> {latestPb.mitigationActions.join(" · ")}</p>
                    )}
                    {latestPb.expectedImpact && (
                      <p><strong>Expected impact:</strong> {latestPb.expectedImpact}</p>
                    )}
                  </div>
                )}

                {mits.length > 0 && (
                  <div className="drawer-section">
                    <span className="eyebrow">MITIGATION APPROVAL QUEUE</span>
                    {mits.map((m) => (
                      <div className="line-row" key={m.id}>
                        <div className="line-name">
                          <div>
                            <strong>{m.actionTitle}</strong>
                            <small>{m.actionDescription} · Source: {m.source}</small>
                          </div>
                        </div>
                        <StatusBadge status={m.approvalStatus}>{m.approvalStatus}</StatusBadge>
                        {m.approvalStatus === "PENDING" && inc.status === "TRIAGED" && (
                          <div className="inline-actions">
                            <button
                              className="button button-primary"
                              disabled={busyId === m.id}
                              onClick={() => handleIncidentApproval(inc.id, true, m.id)}
                            >
                              Approve
                            </button>
                            <button
                              className="button button-secondary"
                              disabled={busyId === m.id}
                              onClick={() => handleIncidentApproval(inc.id, false, m.id)}
                            >
                              Reject
                            </button>
                          </div>
                        )}
                      </div>
                    ))}
                  </div>
                )}
              </div>
            );
          })}
          {incidents.length === 0 && (
            <div className="empty-state">No active incidents. Open Alerts to escalate an alert into an incident.</div>
          )}
        </div>
      </section>

      <section className="panel table-panel">
        <div className="panel-heading table-heading">
          <div>
            <h2>Maintenance Work Orders & Approvals ({workOrders.length})</h2>
            <p>Manager approval required before starting or completing work orders</p>
          </div>
        </div>
        <div className="table-wrap">
          <table>
            <thead>
              <tr><th>CODE</th><th>TITLE</th><th>ASSIGNEE</th><th>STATUS</th><th>ACTIONS</th></tr>
            </thead>
            <tbody>
              {workOrders.map((wo) => (
                <tr key={wo.id}>
                  <td><strong className="table-primary">{wo.orderCode}</strong></td>
                  <td>{wo.title}</td>
                  <td>{wo.assignedTo || "Unassigned"}</td>
                  <td><StatusBadge status={wo.status}>{formatEnumLabel(wo.status)}</StatusBadge></td>
                  <td>
                    <div className="inline-actions">
                      {wo.status === "PENDING_APPROVAL" && (
                        <>
                          <button
                            className="row-action-link"
                            disabled={busyId === wo.id}
                            onClick={() => handleWorkOrderAction(wo, "approve")}
                          >
                            Approve
                          </button>
                          <button
                            className="row-action-link danger-link"
                            disabled={busyId === wo.id}
                            onClick={() => handleWorkOrderAction(wo, "reject")}
                          >
                            Reject
                          </button>
                        </>
                      )}
                      {wo.status === "APPROVED" && (
                        <button
                          className="row-action-link"
                          disabled={busyId === wo.id}
                          onClick={() => handleWorkOrderAction(wo, "start")}
                        >
                          Start
                        </button>
                      )}
                      {wo.status === "IN_PROGRESS" && (
                        <button
                          className="row-action-link"
                          disabled={busyId === wo.id}
                          onClick={() => handleWorkOrderAction(wo, "complete")}
                        >
                          Complete
                        </button>
                      )}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
          {workOrders.length === 0 && <div className="empty-state">No work orders recorded for this plant.</div>}
        </div>
      </section>
    </div>
  );
}
