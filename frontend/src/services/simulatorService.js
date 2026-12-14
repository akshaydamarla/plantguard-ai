import { api } from "./api.js";

export const getSimulatorStatus = () => api.get("/api/v1/simulator/status");
export const bootstrapDemoTopology = () => api.post("/api/v1/simulator/bootstrap");
export const runSimulation = (payload) => api.post("/api/v1/simulator/run", payload);
