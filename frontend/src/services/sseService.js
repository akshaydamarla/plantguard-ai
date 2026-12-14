import { getApiBaseUrl } from "./api.js";

export const PLANT_EVENT_TYPES = [
  "CONNECTED",
  "HIGH_RISK_DETECTED",
  "ALERT_CREATED",
  "ALERT_STATUS_CHANGED",
  "INCIDENT_CREATED",
  "INCIDENT_STATUS_CHANGED",
  "WORK_ORDER_UPDATED",
];

/**
 * Subscribes to Spring Boot's named SSE event stream at /api/v1/events/stream.
 * Cleans up all listeners and closes the EventSource on dispose.
 */
export function subscribeToPlantEvents({ plantId, onEvent, onStatusChange, onError } = {}) {
  const apiBaseUrl = getApiBaseUrl();
  if (!apiBaseUrl) {
    const err = new Error("VITE_API_BASE_URL is not configured. Set it before opening the plant event stream.");
    onStatusChange?.("error");
    onError?.(err);
    return () => {};
  }

  const query = plantId ? `?plantId=${encodeURIComponent(plantId)}` : "";
  const url = `${apiBaseUrl}/api/v1/events/stream${query}`;
  onStatusChange?.("connecting");

  const source = new EventSource(url);
  const handlers = [];

  PLANT_EVENT_TYPES.forEach((eventName) => {
    const handler = (message) => {
      onStatusChange?.("open");
      if (!message?.data) return;
      try {
        const parsed = JSON.parse(message.data);
        onEvent?.(parsed);
      } catch {
        // Ignore non-JSON heartbeat payloads
      }
    };
    source.addEventListener(eventName, handler);
    handlers.push([eventName, handler]);
  });

  source.onopen = () => {
    onStatusChange?.("open");
  };

  source.onerror = (err) => {
    // EventSource reconnects automatically unless closed; reflect reconnecting state cleanly
    onStatusChange?.(source.readyState === EventSource.CLOSED ? "closed" : "reconnecting");
    onError?.(err);
  };

  return () => {
    handlers.forEach(([eventName, handler]) => {
      source.removeEventListener(eventName, handler);
    });
    source.close();
    onStatusChange?.("closed");
  };
}
