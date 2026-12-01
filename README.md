# Photo Sharing Platform

A full-stack platform for photography/event teams: team members upload photos for an
event, an admin reviews and selects the best ones, and publishes a PIN-protected
gallery the customer can open with just a link — no account required.

Built for the TrizenAI Full-Stack Internship Challenge.

## Overview

```
Admin → creates Event → adds Team Members
Team Member → uploads photos to the event
Admin → reviews photos → selects favorites → creates Gallery → sets PIN → publishes
Customer → opens the gallery link → enters PIN → views the published photos
```

## Features

- JWT authentication with BCrypt-hashed passwords
- Role-based authorization (Admin / Team Member), enforced on the backend — not just hidden buttons
- Event CRUD + team member assignment, with event-level access isolation
- Multi-file photo upload (drag & drop, progress, retry), stored entirely in PostgreSQL — no cloud storage account needed
- Admin photo review with select/unselect, filter by uploader/selection/filename, pagination
- Gallery creation with a cryptographically random share link and a BCrypt-hashed PIN
- Customer gallery: PIN entry → responsive photo grid → lightbox, no account needed
- Consistent JSON API responses and centralized error handling
- Swagger / OpenAPI docs with Bearer auth
- Automated backend tests (JUnit 5 + Mockito + MockMvc) covering auth, authorization, uploads, and the gallery/PIN flow

## User Roles

| Role | Can do |
|---|---|
| **Admin** | Register/login, create events, add/remove team members, review all uploaded photos, select photos, create & publish galleries, set PINs |
| **Team Member** | Login, view assigned events, upload photos, view their own uploads. Cannot publish galleries, manage other users, or access unrelated events |
| **Customer** | No account. Opens a gallery link, enters the PIN, views only the selected + published photos |

## Technology Stack

**Backend:** Java 21, Spring Boot 3.3, Spring Web/Data JPA/Security, JWT (jjwt), Bean Validation, PostgreSQL, Maven, Lombok, springdoc-openapi (Swagger), JUnit 5, Mockito, Spring Boot Test, H2 (tests only)

**Frontend:** React 18, Vite, JavaScript, React Router, Axios, React Hook Form, React Hot Toast, Recharts, Tailwind CSS

**Storage:** PostgreSQL only — no cloud/object storage provider of any kind. Photo bytes live in a dedicated `photo_images` table, separate from the `photos` metadata table, so listing photos stays fast (see [database.md](./database.md)).

## Architecture

See [architecture.md](./architecture.md) for the full system diagram, layer breakdown, and request-flow walkthroughs (photo upload, customer PIN verification).

## Database Design

See [database.md](./database.md) for the full ER diagram and table-by-table notes.

## API Documentation

Once the backend is running: **http://localhost:8080/swagger-ui/index.html**

Key endpoint groups: `/api/auth`, `/api/events`, `/api/team`, `/api/photos`, `/api/galleries`, `/api/public/galleries`, `/api/admin/stats`.

## Authentication

- `POST /api/auth/register`, `POST /api/auth/login`, `GET /api/auth/me`
- Login issues a JWT containing the user id, email, and role, expiring after `JWT_EXPIRATION` ms.
- Customers never log in. After a correct PIN, they receive a **separate, short-lived (30 min) "gallery access" token** scoped to one gallery — it cannot be used on any admin/team endpoint.

## Photo Storage

**Photos are stored entirely in PostgreSQL — there is no cloud storage provider in this project.** This is a deliberate simplicity choice: one database, one thing to run and configure, nothing external to sign up for.

Photos are uploaded as `multipart/form-data`, validated (JPEG/PNG/WEBP, ≤10MB), and written straight to Postgres as two related rows:
- `photos` — metadata only: filename, size, content type, uploader, event, selection state, and a random `imageToken`
- `photo_images` — the actual image bytes (a `bytea` column), in a separate table sharing the same id as its `photos` row

This split matters for performance: admin photo review pages and other listing endpoints never load binary data, only metadata. The bytes are loaded exactly once — when `GET /api/photos/image/{imageToken}` is hit to actually display the image. That endpoint is deliberately public (no JWT) so a plain `<img src="...">` works everywhere; the random, non-guessable token is what grants access, the same trade-off any "unlisted link" makes.

## Local Setup

### Prerequisites
- Java 21
- Node.js 18+
- PostgreSQL 14+ (or use the included `docker-compose.yml`)

### Clone & configure
```bash
git clone <your-repo-url>
cd photo-sharing-platform
cp .env.example .env   # fill in real values; never commit this file
```

## Environment Variables

**Backend** (export these, or use a `.env` loader / your IDE's run config):

| Variable | Purpose |
|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | PostgreSQL connection |
| `JWT_SECRET` | Signing key for JWTs (32+ random characters) |
| `JWT_EXPIRATION` | Login token lifetime in ms (default 24h) |
| `APP_BASE_URL` | This backend's own public URL, used to build each photo's image link (default `http://localhost:8080`) |
| `FRONTEND_URL` | Allowed CORS origin |
| `SEED_ADMIN_EMAIL` / `SEED_ADMIN_PASSWORD` / `SEED_TEAM_EMAIL` / `SEED_TEAM_PASSWORD` | Override demo seed credentials |

**Frontend:**

| Variable | Purpose |
|---|---|
| `VITE_API_BASE_URL` | Backend base URL, e.g. `http://localhost:8080/api` |

## Database Setup

```bash
# Option A: your own local Postgres
createdb photosharing

# Option B: the included docker-compose (optional convenience, not required)
docker compose up -d
```
Hibernate creates/updates the schema automatically (`ddl-auto=update`) on first boot — no manual migration needed for local dev.

## Running Backend

### Windows PowerShell

Set the connection values for your PostgreSQL database in this terminal. The
password is read as a secure prompt and is not included in the command history.

```powershell
Set-Location .\backend
$env:DB_URL = 'jdbc:postgresql://localhost:5432/photosharing'
$env:DB_USERNAME = 'your-postgres-user'
$securePassword = Read-Host 'PostgreSQL password' -AsSecureString
$passwordPtr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($securePassword)
try {
    $env:DB_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($passwordPtr)
} finally {
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($passwordPtr)
}
$rng = [Security.Cryptography.RandomNumberGenerator]::Create()
$jwtBytes = New-Object byte[] 32
$rng.GetBytes($jwtBytes)
$rng.Dispose()
$env:JWT_SECRET = [Convert]::ToBase64String($jwtBytes)
$env:FRONTEND_URL = 'http://localhost:5173'
mvn spring-boot:run
```

Replace the URL and username with the values for your original database. Do not
put real credentials in source files or share them in chat.

### macOS / Linux

```bash
cd backend
export DB_URL=jdbc:postgresql://localhost:5432/photosharing
export DB_USERNAME=<your-postgres-user>
export DB_PASSWORD=<your-postgres-password>
export JWT_SECRET=$(openssl rand -hex 32)
export FRONTEND_URL=http://localhost:5173
./mvnw spring-boot:run
```
Backend starts on **http://localhost:8080**. Demo data (Admin, Team Member, and the "Arjun & Priya Wedding" event) seeds automatically on first run.

## Running Frontend

### Windows PowerShell

In a second terminal from the project root:

```powershell
Set-Location .\frontend
$env:VITE_API_BASE_URL = 'http://localhost:8080/api'
npm install
npm run dev -- --host localhost
```

The frontend starts on **http://localhost:5173**.

### macOS / Linux

```bash
cd frontend
npm install
cp .env.example .env   # set VITE_API_BASE_URL if different from the default
npm run dev
```
Frontend starts on **http://localhost:5173**.

## Demo Credentials

| Role | Email | Password |
|---|---|---|
| Admin | `admin@trizenai-demo.com` | `Admin@12345` |
| Team Member | `photographer@trizenai-demo.com` | `Team@12345` |

(Override via the `SEED_*` env vars before first boot if you don't want these defaults.)

**Demo flow:** log in as Admin → open "Arjun & Priya Wedding" → Team tab (photographer is already assigned) → log in as the Team Member in another browser/incognito window → upload photos → back as Admin → Photos tab → select some → Gallery tab → set a PIN → Create Gallery → Publish → copy the `/gallery/...` link → open it in a new tab/incognito → enter the PIN → view photos.

## Testing

```bash
cd backend
./mvnw test
```
Tests use an in-memory H2 database in PostgreSQL-compatibility mode (never your real Postgres) and cover:
- Registration/login (valid & invalid), password hashing
- Authorization: unauthenticated → 401, Team Member on admin endpoints → 403, Team Member on an unrelated event → 403, Team Member publishing a gallery → 403
- Photo upload: assigned vs. unassigned team member, invalid file type rejection, oversized file rejection, multi-file upload, selection authorization (Admin-only), deletion authorization
- Photo serving: the image endpoint returns the right bytes/content-type with no auth required, and 404s for an unknown token
- Gallery: creation, publish validation (rejects an empty selection), correct/incorrect PIN, unpublished-gallery denial, missing access token rejection

## Deployment

Suggested targets — any equivalent provider works the same way:

- **Frontend:** Vercel (`npm run build`, output `dist/`, set `VITE_API_BASE_URL` to your deployed backend)
- **Backend:** Railway / Render (deploy `backend/`, set all backend env vars above, expose port `$PORT`)
- **Database:** Railway/Render/Neon PostgreSQL — point `DB_URL` at it. No separate storage service to provision — photos live in this same database.

```
Customer → Vercel (React) → Railway (Spring Boot) → PostgreSQL (metadata + photo bytes)
```

Set `FRONTEND_URL` on the backend to your deployed frontend origin (no wildcard CORS in production), and `APP_BASE_URL` to wherever the backend is actually reachable, so generated image URLs resolve correctly.

## Known Limitations

- Photo bytes are stored directly in PostgreSQL (`bytea`), not a cloud object store or CDN. This keeps the project simple and dependency-free, but means the database grows with every photo and image delivery isn't CDN-accelerated. Fine for an internship-scale demo; a very large production photo library would eventually want to move bytes to object storage behind the same `PhotoService` interface.
- The image-serving URL is public (no JWT) — anyone with the exact, random `imageToken` URL can view that image. This is an intentional trade-off for simplicity (same as an "unlisted" link), not a signed/expiring URL.
- Schema evolves via `ddl-auto=update` for simplicity; a real production system should use Flyway/Liquibase migrations instead.
- No image thumbnailing/resizing yet — the grid loads full-resolution images (lazy-loaded).
- Gallery `expiresAt` exists in the schema but isn't yet surfaced in the UI.
- No CI/CD pipeline is included (out of scope per the SRD's "if time permits" list).

## Future Improvements

- If photo volume grows significantly, move bytes to object storage behind the existing `PhotoService` seam — nothing above the service layer needs to change
- Server-side thumbnail generation on upload, so grids don't load full-resolution bytes
- A CDN in front of the image-serving endpoint for faster, cached delivery
- Flyway migrations instead of `ddl-auto`
- Infinite scroll on the customer gallery for very large sets
- Rate-limiting PIN attempts on `/api/public/galleries/{shareToken}/verify`
- CI pipeline (build + test) on push

## Screenshots

_Add screenshots of the Admin dashboard, photo review screen, and customer gallery here before submission._

---

### Project Structure
```
photo-sharing-platform/
├── backend/            Spring Boot API (Java 21, Maven)
├── frontend/           React + Vite app
├── README.md           You are here
├── architecture.md      System architecture + request flows
├── database.md          ER diagram + table notes
├── docker-compose.yml   Optional local Postgres
└── .env.example         All required environment variables (no secrets)
```
