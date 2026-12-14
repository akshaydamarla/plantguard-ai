import { useContext } from "react";
import { PlantContext } from "../context/PlantContext.jsx";

export function useDashboard() {
  const context = useContext(PlantContext);
  if (!context) {
    throw new Error("useDashboard must be used within a PlantProvider");
  }
  return context;
}
