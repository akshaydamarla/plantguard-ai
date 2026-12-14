import { createContext, useCallback, useEffect, useMemo, useRef, useState } from "react";
import { getPlants } from "../services/plantService.js";
import {
  getAllShiftNotes,
  getMachines,
  getMachineTelemetry,
  getMaterials,
  getProductionLines,
  getProductionPlan,
  getQualityInspections,
  getShiftAssignments,
  getWorkforceShifts,
} from "../services/productionService.js";
import { getPlantRiskSummary, getRiskAssessments } from "../services/dashboardService.js";
import {
  createAlertFromAssessment,
  createIncidentFromAlert,
  getAlerts,
  getIncidents,
  updateAlertStatus,
} from "../services/alertService.js";
import { getWorkOrders } from "../services/maintenanceService.js";
import { useSSE } from "../hooks/useSSE.js";

export const PlantContext = createContext(null);

export function PlantProvider({ children }) {
  const [plants, setPlants] = useState([]);
  const [selectedPlantId, setSelectedPlantId] = useState(() => localStorage.getItem("plantguard-plant-id") || "");
  const [lines, setLines] = useState([]);
  const [machines, setMachines] = useState([]);
  const [telemetryByMachine, setTelemetryByMachine] = useState({});
  const [riskSummary, setRiskSummary] = useState(null);
  const [assessments, setAssessments] = useState([]);
  const [alerts, setAlerts] = useState([]);
  const [incidents, setIncidents] = useState([]);
  const [workOrders, setWorkOrders] = useState([]);
  const [inventory, setInventory] = useState([]);
  const [orders, setOrders] = useState([]);
  const [shifts, setShifts] = useState([]);
  const [shiftAssignments, setShiftAssignments] = useState([]);
  const [shiftNotes, setShiftNotes] = useState([]);
  const [inspections, setInspections] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [lastSyncedAt, setLastSyncedAt] = useState(null);
  const [liveToast, setLiveToast] = useState("");
  const refreshTimerRef = useRef(null);

  const loadPlantDetails = useCallback(async (plantId) => {
    if (!plantId) {
      setLines([]);
      setMachines([]);
      setTelemetryByMachine({});
      setRiskSummary(null);
      setAssessments([]);
      setAlerts([]);
      setIncidents([]);
      setWorkOrders([]);
      setInventory([]);
      setOrders([]);
      setShifts([]);
      setShiftAssignments([]);
      setShiftNotes([]);
      setInspections([]);
      return;
    }

    const [
      plantLines,
      allMachines,
      summary,
      plantAssessments,
      plantAlerts,
      plantIncidents,
      allWorkOrders,
      plantInventory,
      plantOrders,
      plantShifts,
      allNotes,
      allInspections,
    ] = await Promise.all([
      getProductionLines(plantId),
      getMachines(),
      getPlantRiskSummary(plantId),
      getRiskAssessments({ plantId }),
      getAlerts({ plantId }),
      getIncidents({ plantId }),
      getWorkOrders(),
      getMaterials(plantId),
      getProductionPlan({ plantId }),
      getWorkforceShifts(plantId),
      getAllShiftNotes(),
      getQualityInspections(),
    ]);

    const lineIds = new Set(plantLines.map((line) => line.id));
    const plantMachines = allMachines.filter((m) => lineIds.has(m.productionLineId));
    const shiftIds = new Set(plantShifts.map((s) => s.id));

    const telemetryEntries = await Promise.all(
      plantMachines.map(async (m) => {
        try {
          const readings = await getMachineTelemetry(m.id, 5);
          return [m.id, readings];
        } catch {
          return [m.id, []];
        }
      }),
    );

    const assignmentEntries = await Promise.all(
      plantShifts.slice(0, 6).map(async (s) => {
        try {
          return await getShiftAssignments(s.id);
        } catch {
          return [];
        }
      }),
    );

    setLines(plantLines);
    setMachines(plantMachines);
    setTelemetryByMachine(Object.fromEntries(telemetryEntries));
    setRiskSummary(summary);
    setAssessments(plantAssessments);
    setAlerts(plantAlerts);
    setIncidents(plantIncidents);
    setWorkOrders(allWorkOrders.filter((wo) => wo.plantId === plantId));
    setInventory(plantInventory);
    setOrders(plantOrders);
    setShifts(plantShifts);
    setShiftAssignments(assignmentEntries.flat());
    setShiftNotes(allNotes.filter((n) => shiftIds.has(n.shiftId)));
    setInspections(allInspections.filter((q) => lineIds.has(q.productionLineId)));
    setLastSyncedAt(new Date().toISOString());
  }, []);

  const refreshAll = useCallback(async ({ silent = false } = {}) => {
    if (!silent) setLoading(true);
    setError(null);
    try {
      const plantList = await getPlants();
      setPlants(plantList);
      if (plantList.length === 0) {
        setSelectedPlantId("");
        await loadPlantDetails("");
        return;
      }

      const targetId = plantList.some((p) => p.id === selectedPlantId)
        ? selectedPlantId
        : plantList[0].id;
      if (targetId !== selectedPlantId) {
        setSelectedPlantId(targetId);
        localStorage.setItem("plantguard-plant-id", targetId);
      }
      await loadPlantDetails(targetId);
    } catch (err) {
      setError(err.message || "Failed to load live plant data from backend.");
    } finally {
      if (!silent) setLoading(false);
    }
  }, [selectedPlantId, loadPlantDetails]);

  useEffect(() => {
    refreshAll();
  }, [selectedPlantId]);

  const selectPlant = useCallback((plantId) => {
    setSelectedPlantId(plantId);
    localStorage.setItem("plantguard-plant-id", plantId);
  }, []);

  const handleSseEvent = useCallback((event) => {
    if (!event || event.eventType === "CONNECTED") return;
    if (event.summary) {
      setLiveToast(`Live event: ${event.summary}`);
    }
    if (refreshTimerRef.current) {
      window.clearTimeout(refreshTimerRef.current);
    }
    refreshTimerRef.current = window.setTimeout(() => {
      refreshAll({ silent: true });
    }, 300);
  }, [refreshAll]);

  useEffect(() => () => {
    if (refreshTimerRef.current) {
      window.clearTimeout(refreshTimerRef.current);
    }
  }, []);

  const { status: sseStatus, lastEvent: lastSseEvent } = useSSE({
    plantId: selectedPlantId || undefined,
    enabled: Boolean(selectedPlantId),
    onEvent: handleSseEvent,
  });

  const changeAlertStatus = useCallback(async (alertId, status) => {
    const updated = await updateAlertStatus(alertId, status);
    await refreshAll({ silent: true });
    return updated;
  }, [refreshAll]);

  const openIncidentFromAlert = useCallback(async (alertId, reportedBy = "Operations UI") => {
    const created = await createIncidentFromAlert(alertId, reportedBy);
    await refreshAll({ silent: true });
    return created;
  }, [refreshAll]);

  const raiseAlertFromAssessment = useCallback(async (assessmentId) => {
    const created = await createAlertFromAssessment(assessmentId);
    await refreshAll({ silent: true });
    return created;
  }, [refreshAll]);

  const selectedPlant = useMemo(
    () => plants.find((p) => p.id === selectedPlantId) || null,
    [plants, selectedPlantId],
  );

  const enrichedLines = useMemo(() => {
    const assessmentByLine = new Map();
    assessments.forEach((a) => {
      const existing = assessmentByLine.get(a.productionLineId);
      if (!existing || a.assessedAt > existing.assessedAt) {
        assessmentByLine.set(a.productionLineId, a);
      }
    });

    return lines.map((line) => {
      const lineMachines = machines.filter((m) => m.productionLineId === line.id);
      const outputs = lineMachines
        .map((m) => telemetryByMachine[m.id]?.[0]?.outputUnitsPerHour)
        .filter((v) => typeof v === "number");
      const actualOutput = outputs.length > 0
        ? Math.round(outputs.reduce((sum, v) => sum + v, 0) / outputs.length)
        : 0;
      const target = line.targetOutputPerHour || 0;
      const attainment = target > 0 ? Math.min(100, Math.round((actualOutput / target) * 1000) / 10) : 0;
      const latestRisk = assessmentByLine.get(line.id) || null;
      const activeOrder = orders.find((o) => o.productionLineId === line.id && o.status === "IN_PROGRESS")
        || orders.find((o) => o.productionLineId === line.id)
        || null;

      return {
        ...line,
        actualOutput,
        attainment,
        latestRisk,
        activeOrder,
        machineCount: lineMachines.length,
      };
    });
  }, [lines, machines, telemetryByMachine, assessments, orders]);

  const enrichedMachines = useMemo(() => {
    const lineById = new Map(lines.map((l) => [l.id, l]));
    const assessmentByMachine = new Map();
    assessments.forEach((a) => {
      if (!a.machineId) return;
      const existing = assessmentByMachine.get(a.machineId);
      if (!existing || a.assessedAt > existing.assessedAt) {
        assessmentByMachine.set(a.machineId, a);
      }
    });

    return machines.map((machine) => {
      const line = lineById.get(machine.productionLineId) || null;
      const readings = telemetryByMachine[machine.id] || [];
      const latestTelemetry = readings[0] || null;
      const latestRisk = assessmentByMachine.get(machine.id) || null;
      return {
        ...machine,
        lineName: line?.name || machine.productionLineCode,
        latestTelemetry,
        telemetryHistory: readings,
        latestRisk,
      };
    });
  }, [machines, lines, telemetryByMachine, assessments]);

  const enrichedAlerts = useMemo(() => {
    const lineById = new Map(lines.map((l) => [l.id, l]));
    const machineById = new Map(machines.map((m) => [m.id, m]));
    const assessmentById = new Map(assessments.map((a) => [a.id, a]));
    const incidentByAlertId = new Map();
    incidents.forEach((inc) => {
      if (inc.riskAlertId) {
        incidentByAlertId.set(inc.riskAlertId, inc);
      }
    });

    return alerts.map((alert) => {
      const line = lineById.get(alert.productionLineId) || null;
      const machine = alert.machineId ? machineById.get(alert.machineId) || null : null;
      const assessment = assessmentById.get(alert.riskAssessmentId) || null;
      const incident = incidentByAlertId.get(alert.id) || null;
      return {
        ...alert,
        lineName: line?.name || line?.code || "Unknown line",
        lineCode: line?.code || "",
        machineName: machine?.name || machine?.code || null,
        machineCode: machine?.code || null,
        assessment,
        factors: assessment?.factors || [],
        revenueAtRisk: assessment?.revenueAtRisk ?? 0,
        incident,
      };
    });
  }, [alerts, lines, machines, assessments, incidents]);

  const value = {
    plants,
    selectedPlant,
    selectedPlantId,
    selectPlant,
    lines: enrichedLines,
    machines: enrichedMachines,
    telemetryByMachine,
    riskSummary,
    assessments,
    alerts: enrichedAlerts,
    incidents,
    workOrders,
    inventory,
    orders,
    shifts,
    shiftAssignments,
    shiftNotes,
    inspections,
    loading,
    error,
    lastSyncedAt,
    sseStatus,
    lastSseEvent,
    liveToast,
    setLiveToast,
    refreshAll,
    changeAlertStatus,
    openIncidentFromAlert,
    raiseAlertFromAssessment,
  };

  return <PlantContext.Provider value={value}>{children}</PlantContext.Provider>;
}
