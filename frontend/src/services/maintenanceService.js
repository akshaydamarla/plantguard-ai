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

export const getWorkOrders = ({ incidentId, status } = {}) =>
  api.get(withQuery("/api/v1/work-orders", { incidentId, status }));

export const createWorkOrder = (payload) => api.post("/api/v1/work-orders", payload);

export const decideWorkOrderApproval = (workOrderId, payload) =>
  api.post(`/api/v1/work-orders/${encodeURIComponent(workOrderId)}/approval`, payload);

export const startWorkOrder = (workOrderId) =>
  api.post(`/api/v1/work-orders/${encodeURIComponent(workOrderId)}/start`);

export const completeWorkOrder = (workOrderId, payload) =>
  api.post(`/api/v1/work-orders/${encodeURIComponent(workOrderId)}/complete`, payload);
