# PlantGuard AI — Spring Boot Backend

AI-enabled Production Disruption Early Warning System backend built with Java 21, Spring Boot 4.2.0, Spring Data JPA, Flyway, PostgreSQL, Spring `RestClient`, and Server-Sent Events (SSE).

---

## Architecture

```
React Frontend (separate)
        │  REST (/api/v1/*) + SSE (/api/v1/events/stream)
        ▼
Spring Boot Backend (com.plantguard)
   ├── PostgreSQL (exclusive DB owner, managed via Flyway V1–V7)
   ├── Deterministic Risk Engine (transparent Java rule-based scoring)
   ├── Plant Simulator (disabled by default; controlled scenario triggers)
   └── FastAPI AI Service (RestClient -> /ai/extract-notes, /ai/generate-playbook)
            └── LangChain + Gemini API (advisory insights only; no DB access)
```

### Key Architectural Boundaries
- **Spring Boot owns** all operational data, PostgreSQL access, telemetry validation/normalization, official deterministic risk calculations, alerts, incidents, work orders, manager approvals, and AI result persistence.
- **FastAPI owns** shift-note symptom extraction and advisory incident playbooks (hypotheses, what-if scenarios, mitigation suggestions). AI outputs are strictly advisory and never execute automatically without human manager approval.

---

## Prerequisites

- **Java 21+**
- **Maven Wrapper** (`./mvnw` included)
- **Local PostgreSQL** (`15+`) with a database named `plantguard` (managed via pgAdmin or `psql`; Docker is not required)
- *(Optional)* Python FastAPI `ai-warning-system` running on `http://localhost:8000`

---

## Configuration & Environment Variables

[application.properties](src/main/resources/application.properties) reads credentials from environment variables (`${DB_USERNAME}`, `${DB_PASSWORD}`) and optionally imports gitignored `src/main/resources/application-local.properties` for local development. OS environment variables always override local file values.

| Variable | Default / Required | Description |
| :--- | :--- | :--- |
| `DB_USERNAME` | Required (or set in `application-local.properties`) | PostgreSQL username |
| `DB_PASSWORD` | Required (or set in `application-local.properties`) | PostgreSQL password |
| `AI_SERVICE_URL` | `http://localhost:8000` | Base URL for Python FastAPI AI service |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173,http://localhost:3000` | Comma-separated frontend origins |

Create `backend/src/main/resources/application-local.properties` (gitignored) for local runs if not exporting `DB_USERNAME` / `DB_PASSWORD`:
```properties
DB_USERNAME=your_pg_user
DB_PASSWORD=your_pg_password
```

---

## Database Migrations (Flyway)

`spring.jpa.hibernate.ddl-auto=validate` is enforced. Schema changes are managed exclusively by Flyway in `src/main/resources/db/migration/`:

- `V1__create_plant_structure.sql` — `plants`, `production_lines`, `machines`
- `V2__create_machine_telemetry.sql` — `machine_telemetry` (`JSONB` + sensor checks)
- `V3__create_operational_inputs.sql` — `shifts`, `shift_assignments`, `shift_notes`, `production_orders`, `inventory_items`, `production_order_materials`, `quality_inspections`
- `V4__add_unique_machine_telemetry_timestamp.sql` — `uq_machine_telemetry_machine_recorded` on `(machine_id, recorded_at)`
- `V5__create_risk_assessments.sql` — `risk_assessments`, `risk_factors`
- `V6__create_alerts_incidents_work_orders.sql` — `risk_alerts`, `incidents`, `mitigation_actions`, `incident_history`, `work_orders`
- `V7__create_ai_insights.sql` — `shift_note_extractions`, `incident_ai_playbooks`

---

## Running Locally

### 1. Run Spring Boot Backend
```bash
cd backend
./mvnw spring-boot:run
```
API base URL: `http://localhost:8080`

### 2. Run FastAPI AI Service (separate repository)
Run the Python FastAPI service on port `8000` (with its Gemini API key configured solely in Python's `.env`).

#### Required Python-side contract note (UUID compatibility)
Spring Boot uses UUID primary keys for `ProductionLine` and `Incident`, so `AIServiceClient` sends `line_id` and `incident_id` as UUID strings:
- Update FastAPI Pydantic request schemas in `ai-warning-system` to accept `line_id: str | int` and `incident_id: str | int` instead of `int`-only validation.

---

## Running Tests

```bash
cd backend
./mvnw clean test
```
Tests run against local PostgreSQL (`Flyway` + Hibernate `validate`), Mockito unit slices, `@WebMvcTest` controller slices, `MockRestServiceServer` AI client tests (timeout/error/malformed JSON/unavailable), and end-to-end `@Transactional` workflows.

---

## Plant Simulator Instructions

Simulation is **disabled by default** (`plantguard.simulator.enabled=false`, `plantguard.simulator.scheduler-enabled=false`).

To enable controlled simulation in local development:
```bash
cd backend
./mvnw spring-boot:run -Dspring-boot.run.arguments="--plantguard.simulator.enabled=true"
```
Then:
1. Check status: `GET /api/v1/simulator/status`
2. Bootstrap multi-plant demo topology: `POST /api/v1/simulator/bootstrap`
3. Trigger a deterministic scenario (`NORMAL`, `ABNORMAL_TELEMETRY`, `MACHINE_DOWNTIME`, `QUALITY_DEVIATION`, `PRODUCTION_SLOWDOWN`, `MATERIAL_SHORTAGE`):
   ```json
   POST /api/v1/simulator/run
   {
     "scenario": "ABNORMAL_TELEMETRY",
     "seedOverride": 42
   }
   ```

---

## API Overview (`/api/v1`)

All REST JSON endpoints return `ApiResponse<T>` (`success`, `message`, `data`, `error`, `timestamp`).

- **Plant Hierarchy**: `/api/v1/plants`, `/api/v1/production-lines`, `/api/v1/machines`
- **Telemetry**: `POST /api/v1/telemetry`, `GET /api/v1/telemetry/machines/{machineId}`
- **Operations**: `/api/v1/shifts` (+ `/assignments`, `/notes`), `/api/v1/production-orders` (+ `/materials`), `/api/v1/inventory`, `/api/v1/quality-inspections`
- **Simulator**: `GET /api/v1/simulator/status`, `POST /api/v1/simulator/bootstrap`, `POST /api/v1/simulator/run`
- **Deterministic Risk Engine**: `POST /api/v1/risk/evaluate/machines/{machineId}`, `POST /api/v1/risk/evaluate/lines/{lineId}`, `GET /api/v1/risk/assessments`, `GET /api/v1/risk/plants/{plantId}/summary`
- **Alerts & Incidents (`DETECTED -> TRIAGED -> APPROVED -> RESOLVED`)**: `/api/v1/alerts`, `/api/v1/incidents` (+ `/triage`, `/mitigations`, `/approval`, `/resolve`, `/history`)
- **Work Orders**: `/api/v1/work-orders` (+ `/approval`, `/start`, `/complete`)
- **AI Integration (Advisory)**: `POST /api/v1/ai/shift-notes/{noteId}/extract`, `POST /api/v1/ai/incidents/{incidentId}/playbook`, `GET /api/v1/ai/incidents/{incidentId}/playbooks`
- **Real-Time SSE**: `GET /api/v1/events/stream` (optional `?plantId=`), `GET /api/v1/events/subscribers/count`
