# PlantGuard AI — Frontend (`frontend/`)

React 18 + Vite + React Router 7 web application integrated with the **PlantGuard AI** Spring Boot backend (`http://localhost:8080/api/v1`).

## Architecture & Integration Boundaries

- Communicates **only** with the Spring Boot backend configured via `VITE_API_BASE_URL`.
- Never connects directly to PostgreSQL or the Python FastAPI microservice.
- Official plant health and risk scores come from the deterministic Java risk engine (`/api/v1/risk/**`).
- AI shift-note extractions and incident playbooks (`/api/v1/ai/**`) are clearly marked **Advisory Only** and require human manager approval (`/api/v1/incidents/{id}/approval`, `/api/v1/work-orders/{id}/approval`) before execution.
- Real-time operational notifications arrive over Server-Sent Events at `GET /api/v1/events/stream`.

## Setup

1. Copy the example environment file:
   ```bash
   cp .env.example .env
   ```
2. Ensure `VITE_API_BASE_URL=http://localhost:8080` matches your running Spring Boot server.
3. Install dependencies and start the dev server:
   ```bash
   npm ci
   npm run dev
   ```
4. Build for production:
   ```bash
   npm run build
   ```

## Documented Backend Gaps

- **Historical 7-day production trend (`GET /api/dashboard/production-trend`)**: Not yet exposed by Spring Boot; the production chart renders live per-line attainment (`actualOutput` vs `targetOutputPerHour`) until a time-series history endpoint is added.
- **Backend authentication**: Prototype role selection (`Plant manager`, `Production supervisor`, `Maintenance team`) is stored in `localStorage` because backend auth/JWT is not yet implemented.
