import { api } from "./api.js";

function withQuery(base, params) {
  const search = new URLSearchParams();
  Object.entries(params || {}).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== "") {
      search.set(key, String(value));
    }
  });
  const qs = search.toString();
  return qs ? `${base}?${qs}` : base;
}

export const getProductionLines = (plantId) =>
  api.get(withQuery("/api/v1/production-lines", { plantId }));

export const getMachines = (productionLineId) =>
  api.get(withQuery("/api/v1/machines", { productionLineId }));

export const getMachineTelemetry = (machineId, limit = 10) =>
  api.get(withQuery(`/api/v1/telemetry/machines/${encodeURIComponent(machineId)}`, { limit }));

export const ingestTelemetry = (payload) => api.post("/api/v1/telemetry", payload);

export const getMaterials = (plantId) =>
  api.get(withQuery("/api/v1/inventory", { plantId }));

export const updateInventoryItem = (id, payload) =>
  api.put(`/api/v1/inventory/${encodeURIComponent(id)}`, payload);

export const getQualityInspections = ({ productionLineId, machineId, productionOrderId } = {}) =>
  api.get(withQuery("/api/v1/quality-inspections", { productionLineId, machineId, productionOrderId }));

export const createQualityInspection = (payload) =>
  api.post("/api/v1/quality-inspections", payload);

export const getWorkforceShifts = (plantId, status) =>
  api.get(withQuery("/api/v1/shifts", { plantId, status }));

export const getShiftAssignments = (shiftId) =>
  api.get(`/api/v1/shifts/${encodeURIComponent(shiftId)}/assignments`);

export const getShiftNotes = (shiftId) =>
  api.get(`/api/v1/shifts/${encodeURIComponent(shiftId)}/notes`);

export const getAllShiftNotes = ({ processingStatus, productionLineId } = {}) =>
  api.get(withQuery("/api/v1/shifts/notes", { processingStatus, productionLineId }));

export const createShiftNote = (shiftId, payload) =>
  api.post(`/api/v1/shifts/${encodeURIComponent(shiftId)}/notes`, payload);

export const getProductionPlan = ({ plantId, productionLineId } = {}) =>
  api.get(withQuery("/api/v1/production-orders", { plantId, productionLineId }));

export const updateProductionOrder = (id, payload) =>
  api.put(`/api/v1/production-orders/${encodeURIComponent(id)}`, payload);
