import { api } from "./api.js";

export const extractShiftNote = (noteId) =>
  api.post(`/api/v1/ai/shift-notes/${encodeURIComponent(noteId)}/extract`);

export const generateIncidentPlaybook = (incidentId) =>
  api.post(`/api/v1/ai/incidents/${encodeURIComponent(incidentId)}/playbook`);

export const getIncidentPlaybooks = (incidentId) =>
  api.get(`/api/v1/ai/incidents/${encodeURIComponent(incidentId)}/playbooks`);
