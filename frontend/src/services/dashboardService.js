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

export const getPlantRiskSummary = (plantId) =>
  api.get(`/api/v1/risk/plants/${encodeURIComponent(plantId)}/summary`);

export const getRiskAssessments = ({ plantId, productionLineId } = {}) =>
  api.get(withQuery("/api/v1/risk/assessments", { plantId, productionLineId }));

export const evaluateMachineRisk = (machineId) =>
  api.post(`/api/v1/risk/evaluate/machines/${encodeURIComponent(machineId)}`);

export const evaluateLineRisk = (lineId) =>
  api.post(`/api/v1/risk/evaluate/lines/${encodeURIComponent(lineId)}`);
