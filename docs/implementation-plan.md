# CloudInfra Monitor Implementation Plan

## Backend (Spring Boot)
- Configure PostgreSQL datasource, JPA properties, and Flyway-style schema bootstrap.
- Define domain entities: `SystemUser`, `Role`, and `LogEntry` with performance indexes.
- Implement repositories and query methods for paginated log retrieval and aggregated metrics.
- Build services for log ingestion (JSON parsing + batch persistence), metrics aggregation, and remediation suggestion rules.
- Add JWT-based authentication with role-based authorization gates for API routes.
- Expose REST controllers for auth, logs query/ingestion, metrics, and alerts. Enable CORS for frontend.
- Seed database with baseline users/roles and ingest sample datasets on startup when empty.

## Frontend (React + Vite + TypeScript)
- Set up API client with JWT storage, axios interceptors, and error handling.
- Implement auth pages (login) and role-aware routing guards.
- Build dashboard layout with navigation, summary cards, alerts list, and charts (latency trends, compliance breakdown, throughput).
- Create table view for logs with filters (service, severity, compliance) and pagination.
- Provide remediation insights panel leveraging backend suggestions.
- Add global loading/error states and consistent styling (CSS modules + Tailwind-lite utilities).

## Infrastructure & Tooling
- Define Dockerfiles for backend and frontend, and a Docker Compose stack with PostgreSQL, migrations, and sample data volume.
- Configure GitHub Actions workflow for CI: backend tests (`mvn test`), frontend lint/build, and Docker build validation.
- Author README with setup, environment variables, run instructions, and architecture overview.
- Add Makefile or npm scripts to streamline local dev/test.

## Data Simulation & Tests
- Generate realistic sample JSON log file (10k+ entries) and document ingestion workflow.
- Implement backend unit tests for ingestion pipeline, metrics service, and security.
- Add frontend component/integration tests with Vitest + React Testing Library for critical views.
