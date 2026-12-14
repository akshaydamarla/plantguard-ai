import { api } from "./api.js";

export const getPlants = () => api.get("/api/v1/plants");
export const getPlantById = (id) => api.get(`/api/v1/plants/${encodeURIComponent(id)}`);
export const createPlant = (payload) => api.post("/api/v1/plants", payload);
export const updatePlant = (id, payload) => api.put(`/api/v1/plants/${encodeURIComponent(id)}`, payload);
