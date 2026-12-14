import { useEffect, useRef, useState } from "react";
import { subscribeToPlantEvents } from "../services/sseService.js";

/**
 * Subscribes to /api/v1/events/stream for a plant and cleans up on unmount or plant switch.
 */
export function useSSE({ plantId, enabled = true, onEvent }) {
  const [status, setStatus] = useState(enabled ? "connecting" : "closed");
  const [lastEvent, setLastEvent] = useState(null);
  const onEventRef = useRef(onEvent);

  useEffect(() => {
    onEventRef.current = onEvent;
  }, [onEvent]);

  useEffect(() => {
    if (!enabled) {
      setStatus("closed");
      return undefined;
    }

    const unsubscribe = subscribeToPlantEvents({
      plantId,
      onStatusChange: setStatus,
      onEvent: (event) => {
        setLastEvent(event);
        onEventRef.current?.(event);
      },
      onError: () => {
        // Status is updated via onStatusChange
      },
    });

    return () => {
      unsubscribe();
    };
  }, [plantId, enabled]);

  return { status, lastEvent };
}
