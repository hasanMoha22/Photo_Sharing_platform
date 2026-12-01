# Architecture

## Overview

The platform is a **modular monolith**: one Spring Boot backend, one React frontend,
and one PostgreSQL database. No cloud object storage, no microservices, no message
queue, no cache layer — none of that is needed at this scale, and it would only make
the project harder to explain, deploy, and operate. Photos are stored directly in
PostgreSQL, so the entire application has exactly one piece of infrastructure to run.

```mermaid
flowchart TD
    Customer -->|no login, PIN only| React
    Admin -->|JWT login| React
    TeamMember -->|JWT login| React

    React -->|REST + JWT| SpringBoot

    SpringBoot --> SpringSecurity
    SpringBoot --> PostgreSQL

    PostgreSQL --> Users
    PostgreSQL --> Events
    PostgreSQL --> EventMembers
    PostgreSQL --> Photos
    PostgreSQL --> PhotoImages[Photo Images - bytea]
    PostgreSQL --> Galleries
    PostgreSQL --> GalleryPhotos
```

## Layers (backend)

```
controller/   -> receives HTTP requests, validates input, delegates to service, shapes response
service/      -> business logic, authorization checks, orchestration
repository/   -> Spring Data JPA interfaces (no manual SQL needed)
entity/       -> JPA-mapped domain objects
dto/          -> request/response shapes — entities are never returned directly
security/     -> JWT issuing/validation, Spring Security principal, filters
exception/    -> custom exceptions + a single GlobalExceptionHandler
config/       -> Spring Security, CORS, Swagger, demo data seeding
mapper/       -> entity <-> DTO conversion, kept out of services for readability
specification/ -> composable JPA Specifications for admin photo filtering
```

Controllers never touch the database directly and never contain business logic —
they parse the request, call one service method, and return a `ResponseEntity`.

## Request flow: Team Member uploads a photo

1. React sends `POST /api/events/{eventId}/photos` with `Authorization: Bearer <jwt>` and `multipart/form-data`.
2. `JwtAuthenticationFilter` validates the JWT and populates Spring Security's context with a `UserPrincipal`.
3. `PhotoController.upload()` receives the request and calls `PhotoService.uploadPhotos()`.
4. `PhotoService` checks the caller is either the event's owning Admin or a Team Member
   explicitly assigned to that event (`EventMemberRepository`) — a 403 is thrown otherwise.
5. Each file is validated (MIME type, size), then two rows are written in one local
   database transaction: a `photos` row (filename, size, content type, and a random
   `imageToken`) and a `photo_images` row holding the raw bytes, keyed by the same id.
   No external service call is involved, so there's no "uploaded but not recorded"
   failure mode to compensate for — it either both commit or neither does.
6. The controller returns `201 Created` with the new photo metadata, including a
   `url` field built as `{APP_BASE_URL}/api/photos/image/{imageToken}`.
7. That URL is deliberately public (no JWT required) — the random, non-guessable
   token is what grants viewing access, exactly like Cloudinary's URL did before this
   migration. This is what lets a plain `<img src="...">` work everywhere in the app
   without attaching an Authorization header.

## Request flow: Customer views a published gallery

1. Customer opens `/gallery/{shareToken}` in the React app (no login).
2. Frontend calls `GET /api/public/galleries/{shareToken}` to show the gallery title —
   unpublished galleries are reported as "not found" so their existence isn't leaked.
3. Customer submits the PIN → `POST /api/public/galleries/{shareToken}/verify`.
4. `PublicGalleryService` looks the gallery up by its random `shareToken`, confirms it's
   published and not expired, and compares the PIN against the stored **BCrypt hash**
   (the raw PIN is never stored). On success it issues a short-lived (30 min)
   "gallery access" JWT scoped to that one `galleryId` via a `type=gallery_access` claim —
   this token is structurally different from a login JWT and can't be used on any
   `/api/events/**` or `/api/team/**` endpoint.
5. Frontend calls `GET /api/public/galleries/{shareToken}/photos` with that access token
   in the `Authorization` header. The service re-validates the token's `gid` claim
   against the gallery being requested before returning photos.
6. Only photos that are both **selected** and belong to a **published** gallery are ever
   returned from this endpoint.

## Why this stack

- **React** — component reuse across Admin/Team/Customer UIs, huge ecosystem, fast dev loop with Vite.
- **Spring Boot** — batteries-included REST + security + JPA, mature and easy to explain in an interview.
- **PostgreSQL** — relational data (events, memberships, selections, gallery associations) with real foreign keys and constraints; nothing here needs a document store.
- **JWT** — stateless auth that scales horizontally without a session store; also a natural fit for the separate, narrowly-scoped "gallery access" token used by anonymous customers.
- **BCrypt** — industry-standard adaptive password hashing; same mechanism reused (a little unusually, but effectively) to hash gallery PINs so they're never recoverable from the database either.
- **PostgreSQL for everything, including photos** — by design, this project intentionally avoids any cloud/object storage dependency. Photo bytes live in a separate `photo_images` table (not inline with `photos`) specifically so that listing/paginating photos stays cheap; only the one dedicated image-serving endpoint ever loads binary data. The trade-off (documented in Known Limitations) is that this doesn't scale as gracefully as object storage + a CDN would for a very large photo library — an intentional simplicity-over-scale choice for this project.

## Scaling this further

- If the photo library grows large, move bytes out of Postgres into object storage (S3-compatible or similar) behind the same `PhotoService` seam — nothing above the service layer would need to change, since callers only ever see a `photo.url`.
- Add a CDN in front of the image-serving endpoint for faster, cached delivery at scale.
- Add server-side image thumbnailing (e.g. on upload) so grids don't load full-resolution bytes.
- The backend is stateless (JWT, no server-side sessions), so it can be horizontally scaled behind a load balancer without any code changes.
- If read load on `GET /api/events/{id}/photos` grows, add a read replica or cache the admin photo-review listing — not needed at this scale.
