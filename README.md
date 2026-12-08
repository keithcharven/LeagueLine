# LeagueLine

Esports League Management System built with **Spring Boot 3.3.5 (Java 17)**, **React (Vite + Tailwind CSS)**, and **Supabase PostgreSQL**.

LeagueLine supports multi-game collegiate and amateur tournaments (**Mobile Legends: Bang Bang**, **Valorant**, and **Dota 2**) with role-based portals for **Organizers**, **Team Managers**, and **Fans**.

---

## Tech Stack
- **Backend:** Java 17, Spring Boot 3.3.5, Spring Security (JWT + BCrypt), Spring Data JPA, Jakarta Bean Validation
- **Frontend:** React, Vite, React Router, Tailwind CSS, Axios
- **Database:** PostgreSQL (Supabase) for runtime; in-memory H2 for isolated automated testing
- **External Integrations:**
  - **Google OAuth 2.0** (`GoogleOAuthClient`) — backend ID token verification with explicit connect/read timeouts and graceful `503` fallback
  - **Cloudinary API** (`CloudinaryClient`) — signed backend image uploads for league banners and match proof screenshots
  - **Gmail SMTP** (`NotificationMailService`) — asynchronous (`@Async`) password reset and notification email dispatch with explicit SMTP timeouts

---

## Hardening Highlights
- **Validation & Error Handling:** Request DTO validation (`@Valid`), service-layer business rules, and a global `@RestControllerAdvice` (`GlobalExceptionHandler`) returning standardized JSON responses (`400`, `401`, `403`, `404`, `409`, `500`, `502`, `503`) with no stack traces.
- **Security & Access Control:** Backend-enforced RBAC on `/api/organizer/**` and protected endpoints, cross-organizer ownership verification (IDOR protection returning `403`), BCrypt password hashing, JWT expiration handling (`/login?expired=true`), explicit CORS origin allowlist, and DTO-only API responses (`LeagueResponse`, `PageResponse`).
- **Data Integrity:** JPA/database constraints, `@Transactional` service writes, delete protection (`409 Conflict` when a league has approved teams), and paginated league listings (`GET /api/leagues?page=0&size=5`).
- **Frontend Resilience:** Inline validation alerts, loading/disabled submit states, delete confirmation dialogs, expired-session banner on `/login`, `/unauthorized` access screen, and a custom `404` Not Found page.

---

## Project Structure
```text
LeagueLine/
├── docs/                  # Project reports (including Hardening Report PDF)
├── leagueline-backend/    # Spring Boot REST API & automated tests
├── leagueline-frontend/   # React + Vite web application
├── .env.example           # Environment variable template (no real secrets)
├── .gitignore
└── README.md
```

---

## Environment Variables
Secrets and API keys are never committed to the repository (`.env` is gitignored). Refer to `.env.example` and configure the following variables before running the backend locally:

| Variable | Purpose |
| :--- | :--- |
| `DB_PASSWORD` | Supabase PostgreSQL password |
| `JWT_SECRET` | Secret key for signing JWT tokens (32+ characters) |
| `GOOGLE_CLIENT_ID` | Google OAuth 2.0 Client ID |
| `MAIL_USERNAME` | Gmail address for SMTP notifications |
| `MAIL_PASSWORD` | Gmail App Password |
| `CLOUDINARY_CLOUD_NAME` | Cloudinary cloud name |
| `CLOUDINARY_API_KEY` | Cloudinary API key |
| `CLOUDINARY_API_SECRET` | Cloudinary API secret (backend-only SHA-1 signing) |

For the frontend (`leagueline-frontend/.env`):
- `VITE_API_BASE_URL` (e.g., `http://localhost:8080`)
- `VITE_GOOGLE_CLIENT_ID`

---

## Running the Application Locally

### 1. Backend (Spring Boot)
```bash
cd leagueline-backend
./mvnw spring-boot:run
```
*(On Windows PowerShell, use `.\mvnw.cmd spring-boot:run`.)*

### 2. Frontend (React + Vite)
```bash
cd leagueline-frontend
npm install
npm run dev
```

---

## Running Automated Backend Tests
Automated tests use **JUnit 5** and **Spring Boot Test / MockMvc** against an isolated in-memory **H2** database (`leagueline-backend/src/test/resources/application-test.properties`). No live Supabase, Gmail, Google OAuth, or Cloudinary credentials are required to run the test suite.

**Windows (PowerShell / CMD):**
```powershell
cd leagueline-backend
.\mvnw.cmd test
```

**macOS / Linux:**
```bash
cd leagueline-backend
./mvnw test
```

### Test Coverage (14 Tests)
- `LeaguelineBackendApplicationTests` — Spring context initialization
- `AuthIntegrationTest` — registration, login, JWT `/api/auth/me`, invalid input (`400`), wrong password (`401`), and unauthenticated rejection (`401`/`403`)
- `LeagueApiIntegrationTest` — health check, full Organizer CRUD lifecycle returning DTOs, RBAC (`403` for Fan), business-rule validation (`400`), pagination (`PageResponse`), clean `404` JSON without stack traces, and cross-organizer IDOR blocking (`403`)
- `ExternalIntegrationFailureTest` — unreachable/timeout resilience tests for both `GoogleOAuthClient` and `CloudinaryClient`

Expected result:
```text
Tests run: 14, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

---

## Documentation
- Project Hardening Report: `docs/LeagueLine-Canada-KeithCharven-G01-Hardening.pdf`