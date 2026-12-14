import { useDashboard } from "./useDashboard.js";

export function useAlerts() {
  const {
    alerts,
    incidents,
    changeAlertStatus,
    openIncidentFromAlert,
    refreshAll,
  } = useDashboard();
  return {
    alerts,
    incidents,
    changeAlertStatus,
    openIncidentFromAlert,
    refreshAll,
  };
}
