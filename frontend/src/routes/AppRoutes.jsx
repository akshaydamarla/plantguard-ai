import { Routes, Route, Navigate, useOutletContext } from "react-router-dom";
import PlantManager from "../pages/PlantManager.jsx";
import ProductionSupervisor from "../pages/ProductionSupervisor.jsx";
import MaintenanceTeam from "../pages/MaintenanceTeam.jsx";
import ModulePage from "../pages/ModulePage.jsx";
import Alerts from "../pages/Alerts.jsx";
import Reports from "../pages/Reports.jsx";
import Settings from "../pages/Settings.jsx";
import { ROLES } from "../utils/constants.js";

const modules = [
  "production",
  "predictions",
  "risks",
  "machines",
  "materials",
  "quality",
  "workforce",
  "planning",
  "recommendations",
];

function RoleOverview() {
  const { role } = useOutletContext();
  if (role === ROLES.PRODUCTION_SUPERVISOR) {
    return <ProductionSupervisor />;
  }
  if (role === ROLES.MAINTENANCE_TEAM) {
    return <MaintenanceTeam />;
  }
  return <PlantManager />;
}

export function AppRoutes({ layout }) {
  return (
    <Routes>
      <Route element={layout}>
        <Route index element={<RoleOverview />} />
        {modules.map((module) => (
          <Route
            key={module}
            path={module}
            element={<ModulePage module={module} />}
          />
        ))}
        <Route path="alerts" element={<Alerts />} />
        <Route path="reports" element={<Reports />} />
        <Route path="settings" element={<Settings />} />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Route>
    </Routes>
  );
}
