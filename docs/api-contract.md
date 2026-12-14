# PlantGuard AI — API Contract (v1)

Base URL (Local): `http://localhost:8080`
Content-Type: `application/json`

## Enums
- **Role:** `PLANT_MANAGER` | `PRODUCTION_SUPERVISOR` | `MAINTENANCE_TEAM`
- **AlertStatus:** `DETECTED` | `ACKNOWLEDGED` | `ESCALATED` | `MITIGATED`
- **RiskType:** `MACHINE_DRIFT` | `MATERIAL_STOCKOUT` | `QUALITY_DEVIATION` | `WORKFORCE_GAP`
- **Severity:** `CRITICAL` | `HIGH` | `MEDIUM` | `LOW`
- **Scenario:** `BEARING_FAILURE` | `MATERIAL_DELAY` | `QUALITY_DRIFT`

---

## 1. Dashboard Summary (Role-Aware)
`GET /api/dashboard/summary?role=PLANT_MANAGER`

```json
{
  "plantHealthScore": 78,
  "activeAlertsCount": 3,
  "totalRevenueAtRiskUsd": 42500.0,
  "ordersAtRiskCount": 2,
  "lines": [
    {
      "id": "LINE-1",
      "name": "Assembly Line 1",
      "status": "HEALTHY",
      "currentOutputPerHr": 118,
      "targetUnitsPerHr": 120,
      "activeOrderId": "ORD-401",
      "riskScore": 14
    },
    {
      "id": "LINE-2",
      "name": "CNC Machining Line 2",
      "status": "AT_RISK",
      "currentOutputPerHr": 84,
      "targetUnitsPerHr": 100,
      "activeOrderId": "ORD-408",
      "riskScore": 89
    }
  ],
  "topPrioritizedAlerts": [
    {
      "id": 101,
      "lineId": "LINE-2",
      "machineId": "M-204",
      "riskType": "MACHINE_DRIFT",
      "severity": "CRITICAL",
      "status": "DETECTED",
      "priorityScore": 94.5,
      "predictedTimeToFailureMins": 90,
      "businessImpactUsd": 18500.0,
      "roleHeadline": "High SLA risk on Order #408 — approve Line 3 overflow shift",
      "recommendedAction": "Reroute 30% batch volume to Line 3 to protect 6 PM dispatch.",
      "createdAt": "2026-12-14T13:05:00Z"
    }
  ]
}