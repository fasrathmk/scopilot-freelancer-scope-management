# Scopilot

**Intelligent Scope & Workload Decision Support for Freelancers**

Scopilot helps freelancers decide whether a project is realistic before they accept it, keep a structured record of the agreed scope, classify later client messages as revisions or extra work, and simulate how additional work affects capacity and deadlines.

The freelancer always makes the final decision. Scopilot recommends; it does not accept, reject, or send messages on the freelancer’s behalf.

---

## Problem

Freelancers receive work from Fiverr, Upwork, email, WhatsApp, social media, and direct clients. The difficulty is not finding the message. It is deciding what the message actually commits them to.

Typical issues:

- briefs are incomplete
- budget does not match expected effort
- deadlines do not match current workload
- the freelancer already has active projects
- a later client request may be a normal revision, extra scope, a revision-limit issue, or too vague to act on
- a long chat thread is not the same as an agreed scope

**Chat history is not scope.** A message thread does not tell you what was agreed, what changed, how many revisions remain, or whether the extra work still fits this week.

---

## Solution

1. The user signs up and receives a freelancer profile (30 hours/week, empty skills).
2. In Settings, they set available hours and add skills.
3. They create a project from a client brief, including budget, deadline, and allowed revisions (1–10 or Unlimited).
4. Scopilot extracts requirements, deliverables, missing information, effort, budget fit, and deadline risk.
5. The Freelancer Digital Twin scores feasibility from 0–100.
6. Scopilot recommends ACCEPT, NEGOTIATE, or REJECT.
7. The freelancer records the decision.
8. On accept, ScopeDNA V1 is created and the project becomes ACTIVE.
9. During the project, client requests are classified against ScopeDNA.
10. Classifications are NORMAL_REVISION, NEW_SCOPE, REVISION_LIMIT_EXCEEDED, or CLARIFICATION_REQUIRED.
11. NEW_SCOPE re-simulates workload on the Digital Twin.
12. Accepting additional work creates ScopeDNA V2, V3, and so on. Older versions are kept.
13. An active order can be completed (with actual hours) or cancelled by the client.
14. Completed history is used to adjust later estimates.

---

## Key Features

- Username/password signup and login
- JWT authentication and BCrypt password hashing
- User-specific freelancer profiles, skills, and projects
- Server-side ownership checks (changing a project ID in the URL cannot access another user’s work)
- Dynamic skills: add, edit, and remove (Beginner / Intermediate / Advanced)
- Available hours per week
- Client brief analysis with Gemini-assisted extraction and heuristic fallback
- Missing-information detection, effort estimation, budget assessment, and deadline assessment
- Digital Twin feasibility scoring (deterministic backend logic)
- Accept / Negotiate / Reject workflow for ANALYZED and NEGOTIATION projects
- ScopeDNA V1 on accept, with version history for later accepted scope
- Client request classification with backend revision-limit override
- Revision limits of 1–10, or Unlimited
- Digital Twin re-simulation for new scope
- Suggested client replies, copied manually and never sent
- Complete Project with actual hours
- Cancel Order for client-cancelled active work
- Soft delete (hidden from lists; history retained in the database)
- Dashboard counts for active projects, negotiations, workload, and upcoming deadlines

---

## ScopeDNA

ScopeDNA is a **structured, versioned representation of the agreed project scope**. It is a product name, not biological DNA.

Each version can store:

- requirements
- deliverables
- file formats
- concept / variation limits
- budget
- deadline
- revision rules (numeric limit or Unlimited)
- notes
- reason for the version

**V1** is created when the freelancer accepts the original project. **V2+** is created only when additional scope is accepted. Original versions are never overwritten.

A cancelled order keeps its ScopeDNA. Cancellation does not create a new version.

---

## Freelancer Digital Twin

The Digital Twin is a simplified, data-driven model of the freelancer. It is not a 3D avatar or physical simulation.

It uses:

- available hours per week
- skills and skill levels
- committed hours from **ACTIVE** projects only
- workload percentage
- upcoming deadlines
- completed projects (estimated vs actual hours)

ANALYZED, NEGOTIATION, REJECTED, COMPLETED, CANCELLED, and soft-deleted projects do not count toward active workload.

---

## Feasibility Scoring

Scoring is deterministic Java logic in `FeasibilityCalculator`. Gemini does not choose ACCEPT / NEGOTIATE / REJECT.

```text
score =
  workload capacity        × 30% +
  deadline feasibility     × 25% +
  skill match              × 20% +
  budget suitability       × 15% +
  complexity suitability   × 10%
```

Recommendations:

| Score | Recommendation |
| --- | --- |
| 80–100 | ACCEPT |
| 50–79 | NEGOTIATE |
| 0–49 | REJECT |

### Historical adjustment

If at least two completed projects have both estimated and actual hours, later estimates are multiplied by the average actual/estimated ratio, clamped to **0.8–1.5**. Example: a consistent 20% overrun becomes ×1.2.

---

## Role of Gemini AI

Gemini is called only from the Spring Boot backend. The frontend never talks to Gemini or PostgreSQL.

Gemini assists with:

- extracting structured requirements and deliverables from a brief
- listing missing information
- classifying the semantic meaning of a client request
- explaining that classification
- drafting a suggested client reply

Gemini does **not** control:

- the final project decision
- revision-limit enforcement
- workload math
- authentication or JWT issuance
- project ownership
- status transitions (accept, reject, complete, cancel, delete)

If `GEMINI_API_KEY` is missing or Gemini is unavailable, brief extraction, request classification, and replies fall back to transparent heuristics so the workflow still runs, with lower extraction quality.

Current default model: `gemini-3.5-flash` (`GEMINI_MODEL`).

---

## Request Classification

| Classification | Meaning | Revision counter |
| --- | --- | --- |
| NORMAL_REVISION | Small change to agreed deliverables | Incremented |
| NEW_SCOPE | Extra deliverable, extra concept, or a different product | Unchanged until extra work is accepted |
| REVISION_LIMIT_EXCEEDED | A revision was requested after the agreed limit | Not incremented |
| CLARIFICATION_REQUIRED | Too vague to act on (for example “make it better”) | Unchanged |

Backend override: if Gemini (or the heuristic) returns NORMAL_REVISION but `revisionsUsed >= revisionLimit`, the final classification becomes REVISION_LIMIT_EXCEEDED.

Unlimited revisions (`unlimitedRevisions = true`, `revisionLimit = null`) never produce REVISION_LIMIT_EXCEEDED from the count. `revisionsUsed` still increases so history remains visible, for example `12 / Unlimited`.

Limited example: `2 / 3`.

---

## Project Status Lifecycle

Statuses in code:

`DRAFT` → `ANALYZED` → `NEGOTIATION` or `REJECTED` or `ACTIVE` → `COMPLETED` or `CANCELLED`

| From | Action | To |
| --- | --- | --- |
| New project | Create | DRAFT |
| DRAFT / ANALYZED / NEGOTIATION | Analyze Brief | ANALYZED |
| ANALYZED or NEGOTIATION | Accept | ACTIVE (ScopeDNA V1 if missing) |
| ANALYZED or NEGOTIATION | Negotiate | NEGOTIATION |
| ANALYZED or NEGOTIATION | Reject | REJECTED |
| ACTIVE | Complete Project | COMPLETED |
| ACTIVE | Cancel Order | CANCELLED |

Soft delete is **not** a status. `deletedAt` is set; the project disappears from normal lists and Digital Twin calculations. ScopeDNA and request history remain in the database.

UI actions by status:

- ANALYZED / NEGOTIATION: Accept, Negotiate, Reject, Delete
- ACTIVE: Analyze Request, ScopeDNA, Complete Project, Cancel Order, Delete
- COMPLETED / CANCELLED: ScopeDNA, Delete
- REJECTED: Delete

---

## Cancelled Orders

Use **Cancel Order** only when the project is ACTIVE and the client has cancelled after acceptance.

On confirm:

- status becomes CANCELLED
- `cancelledAt` is stored
- an optional reason is stored (Client cancelled, Budget issue, Requirements changed, Communication issue, Other)
- remaining hours leave active workload
- ScopeDNA and client request history stay readable, with an “Order Cancelled” note

---

## Authentication and Authorization

| Item | Implementation |
| --- | --- |
| Signup | `POST /api/auth/signup` — username, email, password |
| Login | `POST /api/auth/login` — username, password |
| Password | BCrypt hash only; hashes are never returned |
| Token | JWT in `Authorization: Bearer <token>` |
| Frontend storage | `localStorage` (`scopilot_token`) |
| Protected UI | Dashboard, New Project, Projects, Project Details, Digital Twin, Settings |
| Unauthenticated users | Redirected to `/login` |

Signup rules: username 3–50 characters (unique), email required and unique, password 6–100 characters. A freelancer profile is created automatically with **30 hours/week** and no skills.

Every `/api/**` route except `/api/auth/**` requires a valid JWT. Project lookups use the current user’s freelancer id (`findByIdAndFreelancerIdAndDeletedAtIsNull`). User A cannot read User B’s project by changing the URL.

There is no Google/Facebook/OAuth login and no email verification.

---

## Architecture

```mermaid
flowchart TD
    U[User]
    F[React + Vite frontend]
    B[Spring Boot REST API]
    DB[(PostgreSQL)]
    G[Gemini API]

    U --> F
    F -->|JWT + REST| B
    B --> DB
    B --> G
```

---

## Technology Stack

| Layer | Stack |
| --- | --- |
| Frontend | React, Vite, Tailwind CSS, JavaScript, React Router, Axios, Recharts |
| Backend | Java 21, Spring Boot 3.4, Maven, Spring Web, Spring Data JPA, Bean Validation, Spring Security, JWT (jjwt), BCrypt |
| Database | PostgreSQL (local or Neon) |
| AI | Gemini API |
| Frontend hosting | Vercel |
| Backend hosting | Render |
| Version control | Git / GitHub |

---

## Folder Structure

```text
scopilot/
  README.md
  frontend/                 React + Vite
    src/
      api/
      auth/
      components/
      lib/
      pages/
  backend/                  Spring Boot
    src/main/java/com/scopilot/
      controller/
      dto/
      entity/
      repository/
      service/
      service/ai/
      security/
      config/
      exception/
      util/
    src/test/java/com/scopilot/
```

---

## Database Model

High-level relationships (Hibernate `ddl-auto=update` in development):

```text
UserAccount
  └── Freelancer
        ├── FreelancerSkill
        └── Project
              ├── ScopeVersion
              │     └── ScopeItem
              ├── ClientRequest
              └── AnalysisResult
```

- `UserAccount`: username, email, passwordHash, createdAt
- `Freelancer`: name, email, availableHoursPerWeek, linked `user_id`
- `Project`: status, budget, deadline, revisionLimit (nullable), unlimitedRevisions, revisionsUsed, acceptedAt, completedAt, cancelledAt, cancellationReason, deletedAt
- Workload uses ACTIVE projects with `deletedAt` null only

---

## REST API

Unauthenticated:

| Method | Path | Purpose |
| --- | --- | --- |
| POST | `/api/auth/signup` | Create account + freelancer profile |
| POST | `/api/auth/login` | Return JWT and username |

Authenticated (`Authorization: Bearer <token>`):

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/api/freelancer` | Current freelancer profile |
| PUT | `/api/freelancer` | Update name, email, hours, skills |
| GET | `/api/freelancer/dashboard` | Dashboard stats |
| GET | `/api/freelancer/digital-twin` | Digital Twin snapshot |
| GET | `/api/projects` | List non-deleted projects |
| POST | `/api/projects` | Create draft |
| GET | `/api/projects/{id}` | Project details (owner only) |
| POST | `/api/projects/{id}/analyze` | Brief + feasibility |
| POST | `/api/projects/{id}/decision` | ACCEPT / NEGOTIATE / REJECT |
| GET | `/api/projects/{id}/scope` | Current ScopeDNA |
| GET | `/api/projects/{id}/scope/history` | Scope version history |
| POST | `/api/projects/{id}/requests/analyze` | Classify a client message |
| POST | `/api/projects/{id}/scope/accept-change` | Accept additional scope |
| POST | `/api/projects/{id}/complete` | Complete with actual hours |
| POST | `/api/projects/{id}/cancel` | Cancel an active order |
| DELETE | `/api/projects/{id}` | Soft-delete the project |

---

## Local Setup

Prerequisites:

- Java 21 (`JAVA_HOME` should point at JDK 21 if another JDK is installed)
- Maven 3.9+ or the included `mvnw` / `mvnw.cmd`
- Node.js 18+
- PostgreSQL 14+
- A Gemini API key (optional; heuristics run without it)

### Database

```sql
CREATE DATABASE scopilot;
```

Default URL: `jdbc:postgresql://localhost:5432/scopilot`

### Environment variables

Copy the example files and fill in local values. Do not commit `.env` files, passwords, JWT secrets, or API keys.

```text
frontend/.env.example
backend/.env.example
```

Frontend (`frontend/.env`):

```env
VITE_API_BASE_URL=http://localhost:8080/api
```

Backend (`backend/.env`):

```env
DB_URL=jdbc:postgresql://localhost:5432/scopilot
DB_USERNAME=postgres
DB_PASSWORD=postgres
GEMINI_API_KEY=
GEMINI_MODEL=gemini-3.5-flash
FRONTEND_URL=http://localhost:5173
JWT_SECRET=
PORT=8080
```

Optional: `JWT_EXPIRATION_MS` (default 604800000, seven days), `DATABASE_URL` (Neon-style `postgresql://` is converted to JDBC).

The backend loads `backend/.env` at startup if the variables are not already set in the environment. Use a long random `JWT_SECRET` (at least 32 characters) outside local experiments.

### Run the backend

```bash
cd backend
./mvnw spring-boot:run
```

Windows:

```bat
cd backend
mvnw.cmd spring-boot:run
```

API: [http://localhost:8080](http://localhost:8080)

If the database has no users yet, a demo account is seeded:

- Username: `demo`
- Password: `demo1234`
- 30 hours/week, sample skills, and sample projects (about 16.5 committed hours)

If any user already exists, seeding is skipped. A new signup starts with an empty project list.

### Run the frontend

```bash
cd frontend
cp .env.example .env
npm install
npm run dev
```

Windows copy: `copy .env.example .env`

App: [http://localhost:5173](http://localhost:5173)

---

## Demo Workflow

1. Open `/signup` or sign in as `demo` / `demo1234` if that account was seeded.
2. Open **Settings**. Set available hours. Add or edit skills (for example Logo Design — Advanced). Save.
3. Open **Digital Twin** and note current committed hours.
4. Open **New Project**. Enter a client, title, brief, budget, deadline, allowed revisions (1–10 or Unlimited), and deliverables.
5. Click **Analyze Brief**. Review extraction and the Digital Twin recommendation.
6. Click **Accept**. The project becomes ACTIVE and ScopeDNA V1 is created.
7. Open **Analyze request**. Paste `Please make the icon slightly bigger.`
   - Expected: NORMAL_REVISION (for example `1 / 3` or `1 / Unlimited`).
8. Paste `Can you also design a business card using this logo?`
   - Expected: NEW_SCOPE, with Digital Twin re-simulation.
9. Copy the suggested reply (Scopilot does not send it). Optionally accept additional scope to create ScopeDNA V2.
10. Either **Complete Project** with actual hours, or **Cancel Order** if the client cancelled.

Do not expect a fixed feasibility score: it depends on the signed-in user’s hours, skills, and active work.

---

## Deployment

### Neon PostgreSQL

1. Create a Neon project.
2. Copy the connection string.
3. Set `DATABASE_URL` or `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` on Render.
4. Use SSL as required (`sslmode=require`).

### Render backend

`backend/render.yaml` is a starting blueprint.

1. Web Service, root directory `backend`.
2. Build: `mvn -DskipTests clean package`
3. Start: `java -Dserver.port=$PORT -jar target/scopilot-backend-1.0.0.jar`
4. Set `DB_URL` or `DATABASE_URL`, `DB_USERNAME`, `DB_PASSWORD`, `GEMINI_API_KEY`, `GEMINI_MODEL`, `JWT_SECRET`, and `FRONTEND_URL` (the Vercel origin).

The sample `healthCheckPath` is `/api/freelancer`, which now requires a JWT and will return 401 without one.

### Vercel frontend

`frontend/vercel.json` rewrites routes to `index.html` for client-side routing.

1. Root directory: `frontend`
2. Build: `npm run build`
3. Output: `dist`
4. Set `VITE_API_BASE_URL` to `https://<render-service>/api`

---

## Security Notes

- Passwords are stored as BCrypt hashes only.
- JWT is required for all API routes except `/api/auth/**`.
- `JWT_SECRET` belongs in the environment, not in git.
- Gemini keys stay on the backend.
- CORS is limited to `FRONTEND_URL`.
- Project access is checked on the server, not only by hiding UI.
- Suggested replies are never sent automatically.
- `.env`, `node_modules`, and `target` are gitignored.

---

## Testing

Backend:

```bash
cd backend
./mvnw test
```

Windows: `mvnw.cmd test`

Covered today:

- feasibility scoring and recommendation thresholds
- limited revision override (`REVISION_LIMIT_EXCEEDED`)
- unlimited revisions never exceeding the limit
- workload counted for ACTIVE projects only (not CANCELLED, COMPLETED, REJECTED, or deleted)
- unauthenticated API access returns 401
- one user cannot read another user’s project
- JDBC URL conversion and request-classification heuristics

Frontend production check:

```bash
cd frontend
npm run build
```

---

## Limitations

- Client messages are pasted manually; there is no Fiverr or Upwork API.
- Extraction quality depends on the brief and on Gemini availability.
- Workload and effort models are simplified.
- The Digital Twin is a decision-support snapshot, not a physical twin.
- Suggested replies must be copied by the freelancer.
- There is no email verification, password reset, or social login.
- Soft-deleted rows remain in PostgreSQL; there is no admin purge UI.

---

## Future Improvements

- Authorized freelance-platform integrations
- Richer service-specific effort models
- In-project progress tracking
- Stronger historical learning from completed work
- Exportable scope agreement (PDF)
- Dispute-oriented audit reports
- Email or notification integrations
- Production-grade observability
- A public health endpoint that does not require a JWT

Payment, marketplace checkout, live chat, invoicing, and custom NLP training are out of scope for this prototype.
