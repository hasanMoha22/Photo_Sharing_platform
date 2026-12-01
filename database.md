# Database Design

PostgreSQL, managed through Hibernate/JPA (`spring.jpa.hibernate.ddl-auto=update` for local
dev; use a real migration tool like Flyway for a production-grade evolution — see
"Known Limitations" in the README).

## Entity-Relationship Diagram

```mermaid
erDiagram
    USERS ||--o{ EVENTS : "creates"
    USERS ||--o{ EVENT_MEMBERS : "is assigned via"
    EVENTS ||--o{ EVENT_MEMBERS : "has"
    EVENTS ||--o{ PHOTOS : "contains"
    PHOTOS ||--|| PHOTO_IMAGES : "bytes stored in"
    USERS ||--o{ PHOTOS : "uploads"
    EVENTS ||--o| GALLERIES : "has one"
    GALLERIES ||--o{ GALLERY_PHOTOS : "contains"
    PHOTOS ||--o{ GALLERY_PHOTOS : "selected into"

    USERS {
        bigint id PK
        varchar name
        varchar email UK
        varchar password "BCrypt hash"
        varchar role "ADMIN or TEAM_MEMBER"
        timestamp created_at
        timestamp updated_at
    }

    EVENTS {
        bigint id PK
        varchar name
        varchar description
        date event_date
        varchar location
        bigint created_by FK "-> users.id"
        timestamp created_at
        timestamp updated_at
    }

    EVENT_MEMBERS {
        bigint id PK
        bigint event_id FK
        bigint user_id FK
        timestamp assigned_at
        "unique(event_id, user_id)"
    }

    PHOTOS {
        bigint id PK
        bigint event_id FK
        bigint uploaded_by FK "-> users.id"
        varchar filename
        varchar image_token UK "random, non-guessable"
        bigint file_size
        varchar content_type
        boolean selected
        timestamp created_at
    }

    PHOTO_IMAGES {
        bigint id PK_FK "same id as photos.id"
        bytea data "the actual image bytes"
    }

    GALLERIES {
        bigint id PK
        bigint event_id FK UK "one gallery per event"
        varchar share_token UK "random, not sequential"
        varchar pin_hash "BCrypt hash"
        boolean published
        timestamp published_at
        timestamp created_at
        timestamp expires_at "nullable"
    }

    GALLERY_PHOTOS {
        bigint id PK
        bigint gallery_id FK
        bigint photo_id FK
        "unique(gallery_id, photo_id)"
    }
```

## Table notes

### `users`
Stores both Admins and Team Members in one table, distinguished by the `role` enum
(`ADMIN`, `TEAM_MEMBER`). `email` is unique. `password` is always a BCrypt hash —
the application never has access to or stores a plain-text password.

### `events`
An Admin (`created_by`) owns one or more events. Only the owning Admin can edit,
delete, add/remove team members, review photos, or manage the gallery for their events.

### `event_members`
A join table between `events` and `users`, representing which Team Members are
assigned to which event. A `unique(event_id, user_id)` constraint prevents the same
person being added twice. Explicitly modeled (rather than a bare `@ManyToMany`) so it
can later carry extra fields (e.g. a per-event role) without a schema rewrite.

### `photos` and `photo_images`
Everything is stored in PostgreSQL — there is no external storage provider. `photos`
holds metadata only (filename, size, content type, selection state, and a random
`image_token` used to build its public image URL). The actual bytes live in the
separate `photo_images` table, which shares its primary key with `photos` (a classic
"detail table" one-to-one). This split means listing/paginating photos for the admin
review screen never has to load megabytes of binary data — only the dedicated
`GET /api/photos/image/{imageToken}` endpoint touches `photo_images`, and only for
the one photo being displayed. `selected` is a simple boolean the Admin toggles during
review; it drives which photos get pulled into a gallery at publish time.

### `galleries`
One gallery per event (`event_id` is unique). `share_token` is generated with
`SecureRandom` + URL-safe Base64 — never a sequential database ID, so galleries can't
be enumerated. `pin_hash` is a BCrypt hash of the numeric PIN; the raw PIN is never
persisted. `expires_at` is optional (bonus feature) and null by default.

### `gallery_photos`
A join table snapshotting which photos are part of a gallery. Re-synced from the
event's currently-selected photos at publish time, so it always reflects the Admin's
latest selection at the moment they hit "Publish."

## Why explicit join entities instead of `@ManyToMany`

`EventMember` and `GalleryPhoto` are modeled as first-class entities rather than a bare
`@ManyToMany` mapping. This gives:
- A real unique constraint to prevent duplicates.
- A natural place to add fields later (e.g. `assignedAt` is already there; a per-member
  role or a `sortOrder` on gallery photos could be added without restructuring).
- Simpler, more predictable Hibernate behavior (no "phantom" join table Hibernate manages implicitly).
