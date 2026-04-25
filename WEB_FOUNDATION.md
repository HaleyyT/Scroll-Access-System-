# Web Foundation

This branch adds a lightweight web foundation for the Virtual Scroll Access System without replacing the existing CLI application.

## What is included

- A small Java HTTP server entry point at `src/main/java/web/WebApp.java`
- JSON API routes for:
  - `GET /api/health`
  - `GET /api/scrolls`
  - `GET /api/scrolls/{id}/preview`
  - `GET /api/scrolls/{id}/download`
  - `POST /api/scrolls`
  - `POST /api/auth/login`
  - `POST /api/auth/register`
- A frontend shell served from `src/main/resources/web/`
- A new Gradle task: `./gradlew runWeb`

## Design direction

The frontend shell is intentionally styled as a modern digital archive:

- editorial serif + modern sans typography
- calm spacing and generous negative space
- warm parchment neutrals with refined copper accents
- layered backgrounds and subtle lift animations
- simplified browse, preview, auth, and upload flows

## Current scope

This scaffold is meant to establish the web direction quickly and keep the current Java domain logic reusable.

- `POST /api/scrolls` currently supports text uploads via base64 JSON payloads
- sessions and route protection are not yet implemented
- the backend still uses the existing JSON-file persistence layer
- password hashing is still the current project implementation and should be upgraded before public deployment

## Run

```bash
./gradlew runWeb
```

Then open:

- `http://localhost:8080/`
- `http://localhost:8080/api/health`

## Recommended next branches

1. `feat/frontend-shell` for componentising the UI into a dedicated SPA
2. `feat/archive-ui` for deeper visual polish and responsive refinement
3. `feat/scroll-browse` for richer search, filters, and pagination
4. `feat/auth-profile` for sessions, protected views, and profile UX
5. `feat/scroll-management` for richer uploads and file handling
6. `feat/deploy-production` for security, persistence, and deployment hardening
