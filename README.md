# CloudInfra Monitor

CloudInfra Monitor is a full-stack observability dashboard for cloud infrastructure logs. The backend is a Spring Boot service that ingests and analyzes compliance/performance data stored in PostgreSQL; the frontend is a Vite + React app that visualizes metrics and alerts with role-based access control.

## Architecture at a Glance
- **Backend**: Spring Boot 3 (Java 21), JWT auth, JPA/Hibernate, REST APIs under `/api`, seeded sample dataset, automated analytics.
- **Database**: PostgreSQL by default (H2 in tests). Tables for log entries, remediation details, and system users.
- **Frontend**: React 19 with Vite tooling, React Query data fetching, Recharts visuals, Zustand state management.
- **Build & Tooling**: Maven Wrapper for Java builds, npm/Vite for the UI, Vitest and Spring Test for automated coverage.

## Prerequisites
- Java 21+ (JDK) – verify with `java -version`.
- Node.js 20+ and npm 10+ – verify with `node -v` and `npm -v`.
- PostgreSQL 14+ running locally (or provide a connection string via environment variables).
- macOS/Linux shell utilities (commands below assume zsh/bash).

## One-Time Setup
1. **Clone & install dependencies**
   ```bash
   git clone <repo-url>
   cd CloudInfra\ Monitor
   ```
2. **Prepare PostgreSQL (skip if you already have a database)**
   ```bash
   createdb cloudinfra
   psql -d cloudinfra -c "create user cloudinfra with password 'cloudinfra';"
   psql -d cloudinfra -c "grant all privileges on database cloudinfra to cloudinfra;"
   ```
3. **Backend environment**
   - Default connection uses `jdbc:postgresql://localhost:5432/cloudinfra` with user/password `cloudinfra`.
   - Override via environment variables before launching:
     ```bash
     export SPRING_DATASOURCE_URL="jdbc:postgresql://<host>:<port>/<db>"
     export SPRING_DATASOURCE_USERNAME="<user>"
     export SPRING_DATASOURCE_PASSWORD="<pass>"
     export JWT_SECRET="replace-with-strong-secret"
     export APP_CORS_ALLOWED_ORIGINS="http://localhost:5173"
     ```
4. **Frontend environment**
   - Create `frontend/.env.local` (ignored by git because of `frontend/.gitignore`) with the API base URL:
     ```bash
     VITE_API_BASE_URL=http://localhost:8080/api
     ```

5. **Ensure baseline dataset**
   - Run the helper script any time you reset the database to guarantee 10k+ rows:
     ```bash
     ./ensure_log_entries.sh
     ```
   - The script uses `psql` to top up `log_entries`; override the connection with `DATABASE_URL="postgresql://user:pass@host:port/db"` if needed.

## Running the Stack Locally
### Backend (API + data seeding)
```bash
cd backend
./mvnw spring-boot:run
```
- Runs on `http://localhost:8080`.
- On first launch, seeds ~10k log entries from `data/sample-logs.jsonl` and creates default users.

### Frontend (dashboard UI)
```bash
cd frontend
npm install
npm run dev
```
- Vite serves the UI on `http://localhost:5173`.
- Uses the API base URL configured in `.env.local` for requests.

### Sample Accounts
| Role | Username | Password |
|------|----------|----------|
| Admin & Analyst | `admin` | `Admin@123` |
| Analyst & Viewer | `analyst` | `Analyst@123` |

Log in with either account to explore the dashboard and API.

## Smoke Test Checklist (UI, API, DB)
1. **Database health**
   ```bash
   psql postgresql://cloudinfra:cloudinfra@localhost:5432/cloudinfra -c "SELECT COUNT(*) FROM log_entries;"
   ```
   Expect a count around 10,000 after the backend runs once.
2. **Backend status**
   ```bash
   curl http://localhost:8080/actuator/health
   ```
   Response should include `"status":"UP"`.
3. **Authenticate & call metrics API**
   ```bash
   curl -X POST http://localhost:8080/api/auth/login \
     -H "Content-Type: application/json" \
     -d '{"username":"admin","password":"Admin@123"}'
   ```
   Copy the `token` from the response, then:
   ```bash
   curl http://localhost:8080/api/metrics/overview \
     -H "Authorization: Bearer <token>"
   ```
   You should see aggregate counts, percentile latency, and compliance/severity breakdowns.
4. **Frontend walkthrough**
   - Open `http://localhost:5173` in a browser.
   - Log in using the admin credentials.
   - Confirm the dashboard loads charts and tables populated from the backend.

If each step succeeds, the UI, backend, database, and seeded dataset are functioning.

## Automated Tests
- **Backend**: `cd backend && ./mvnw test`
- **Frontend**: `cd frontend && npm run test`

## Additional Tips
- Update `application.yml` if you deploy against managed PostgreSQL or need to disable auto bootstrapping (`app.bootstrap.create-sample-users=false`).
- `.env.local` stays untracked; recreate it locally or use environment variables when moving between machines.
- Use `./ensure_log_entries.sh` whenever you need to back-fill the log table after cleaning the database.
- The backend exposes OpenAPI docs at `http://localhost:8080/swagger-ui.html` once running.
- For production builds, run `./mvnw clean package` and `npm run build`; serve the React build behind a static server or reverse proxy pointing to the API.
