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

export const getAlerts = ({ plantId, status } = {}) =>
  api.get(withQuery("/api/v1/alerts", { plantId, status }));

export const createAlertFromAssessment = (assessmentId) =>
  api.post(`/api/v1/alerts/from-assessment/${encodeURIComponent(assessmentId)}`);

export const updateAlertStatus = (alertId, status) =>
  api.patch(withQuery(`/api/v1/alerts/${encodeURIComponent(alertId)}/status`, { status }));

export const getIncidents = ({ plantId, status } = {}) =>
  api.get(withQuery("/api/v1/incidents", { plantId, status }));

export const createIncident = (payload) => api.post("/api/v1/incidents", payload);

export const createIncidentFromAlert = (alertId, reportedBy) =>
  api.post(withQuery(`/api/v1/incidents/from-alert/${encodeURIComponent(alertId)}`, { reportedBy }));

export const triageIncident = (incidentId, payload) =>
  api.post(`/api/v1/incidents/${encodeURIComponent(incidentId)}/triage`, payload);

export const getIncidentMitigations = (incidentId) =>
  api.get(`/api/v1/incidents/${encodeURIComponent(incidentId)}/mitigations`);

export const proposeMitigation = (incidentId, payload) =>
  api.post(`/api/v1/incidents/${encodeURIComponent(incidentId)}/mitigations`, payload);

export const decideIncidentApproval = (incidentId, payload) =>
  api.post(`/api/v1/incidents/${encodeURIComponent(incidentId)}/approval`, payload);

export const resolveIncident = (incidentId, payload) =>
  api.post(`/api/v1/incidents/${encodeURIComponent(incidentId)}/resolve`, payload);

export const getIncidentHistory = (incidentId) =>
  api.get(`/api/v1/incidents/${encodeURIComponent(incidentId)}/history`);
