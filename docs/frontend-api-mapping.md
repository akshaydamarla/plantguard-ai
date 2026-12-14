# PlantGuard AI — Frontend-to-Backend API Mapping

Verified against Spring Boot controllers under `backend/src/main/java/com/plantguard` (`http://localhost:8080`).

All backend JSON endpoints return the `ApiResponse<T>` envelope:
```json
{
  "success": true,
  "message": "Success",
  "data": { ... },
  "error": null,
  "timestamp": "2026-12-14T..."
}
```

## Mapping Table

| Frontend functionality | Old frontend stub | Actual backend endpoint | HTTP method | Status |
| :--- | :--- | :--- | :--- | :--- |
| Plant selector | Hardcoded `"Plant 01/02/03"` | `/api/v1/plants`, `/api/v1/plants/{id}`, `/api/v1/plants/code/{code}` | `GET`, `POST`, `PUT` | Mapped |
| Dashboard summary | `/api/dashboard/summary` | Composed from `/api/v1/risk/plants/{plantId}/summary`, `/api/v1/production-lines?plantId=`, `/api/v1/machines`, `/api/v1/alerts?plantId=`, `/api/v1/production-orders?plantId=` | `GET` | Composed (no single `/api/dashboard/summary` route) |
| Production trend (7-day) | `/api/dashboard/production-trend` | *Missing* (no historical multi-day aggregated trend endpoint) | — | Gap documented (live line actual-vs-target used instead) |
| Risk distribution | `/api/dashboard/risk-distribution` | Derived from `/api/v1/risk/assessments?plantId=` (`primaryRiskType` counts) | `GET` | Derived from live assessments |
| Production lines | `/api/production/lines` | `/api/v1/production-lines?plantId=` | `GET`, `POST`, `PUT` | Mapped |
| Machines & telemetry | `/api/production/machines` | `/api/v1/machines?productionLineId=`, `/api/v1/telemetry/machines/{machineId}?limit=1`, `/api/v1/telemetry` | `GET`, `POST`, `PUT` | Mapped |
| Inventory / materials | `/api/production/materials` | `/api/v1/inventory?plantId=`, `/api/v1/inventory/{id}` | `GET`, `POST`, `PUT` | Mapped |
| Quality inspections | `/api/production/quality` | `/api/v1/quality-inspections?productionLineId=` | `GET`, `POST` | Mapped |
| Workforce / shifts & notes | `/api/production/workforce` | `/api/v1/shifts?plantId=`, `/api/v1/shifts/{shiftId}/assignments`, `/api/v1/shifts/{shiftId}/notes`, `/api/v1/shifts/notes` | `GET`, `POST` | Mapped |
| Production orders / planning | `/api/production/plan` | `/api/v1/production-orders?plantId=`, `/api/v1/production-orders/{id}`, `/{orderId}/materials` | `GET`, `POST`, `PUT` | Mapped |
| Risk assessments & evaluation | `/api/ai/predictions` | `/api/v1/risk/assessments?plantId=`, `/api/v1/risk/evaluate/machines/{machineId}`, `/api/v1/risk/evaluate/lines/{lineId}` | `GET`, `POST` | Mapped (Java deterministic engine) |
| Alerts | `/api/alerts` | `/api/v1/alerts?plantId=`, `/api/v1/alerts/from-assessment/{assessmentId}` | `GET`, `POST` | Mapped |
| Alert acknowledgement / escalation / mitigation | `POST /api/alerts/{id}/acknowledge`, `POST /api/alerts/{id}/resolve` | `PATCH /api/v1/alerts/{id}/status?status=ACKNOWLEDGED\|ESCALATED\|MITIGATED` (`MITIGATED` cannot be reopened) | `PATCH` | Mapped |
| Incidents & human approvals | *Not wired* | `/api/v1/incidents`, `/from-alert/{alertId}`, `/{id}/triage`, `/{id}/mitigations`, `/{id}/approval`, `/{id}/resolve`, `/{id}/history` | `GET`, `POST` | Mapped (`DETECTED -> TRIAGED -> APPROVED -> RESOLVED`) |
| Work orders & approvals | *Empty `maintenanceService.js`* | `/api/v1/work-orders`, `/{id}/approval`, `/{id}/start`, `/{id}/complete` | `GET`, `POST` | Mapped (manager `APPROVED` required before `start`) |
| AI insights (advisory only) | `/api/ai/recommendations` | `/api/v1/ai/shift-notes/{noteId}/extract`, `/api/v1/ai/incidents/{incidentId}/playbook`, `/api/v1/ai/incidents/{incidentId}/playbooks` | `POST`, `GET` | Mapped (advisory only; human approval required) |
| SSE real-time events | `GET /api/events` (`onmessage`) | `GET /api/v1/events/stream?plantId=` (named events: `CONNECTED`, `HIGH_RISK_DETECTED`, `ALERT_CREATED`, `ALERT_STATUS_CHANGED`, `INCIDENT_CREATED`, `INCIDENT_STATUS_CHANGED`, `WORK_ORDER_UPDATED`) | `GET` | Mapped (named `EventSource` listeners) |
| Controlled simulator | *None* | `/api/v1/simulator/status`, `/api/v1/simulator/bootstrap`, `/api/v1/simulator/run` | `GET`, `POST` | Mapped (when `plantguard.simulator.enabled=true`) |
| Authentication / login | Prototype role setting | *Missing* (no backend auth/JWT endpoints) | — | Gap documented (prototype role switcher retained) |
