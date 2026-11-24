# Local deployment (Docker Compose)

Runs the **built** GWENA, as it would ship, on one machine. Use it for demos, testing on facility
hardware, and checking a release before it goes anywhere else. For day-to-day development, run from
source instead (see the README).

This is not a production deployment. Credentials are dev-only, there is no TLS, and AfyaLink is the
local mock. Production and on-prem deployment is Phase 5.

## Start and stop

Requires Docker with Compose v2. Node is only needed for the `pnpm` shortcuts; the plain `docker compose`
commands do the same thing.

| Action                       | Command         | Plain Docker equivalent                             |
| ---------------------------- | --------------- | --------------------------------------------------- |
| Build and start everything   | `pnpm app:up`   | `docker compose --profile app up -d --build --wait` |
| Follow logs                  | `pnpm app:logs` | `docker compose --profile app logs -f api web`      |
| Stop                         | `pnpm app:down` | `docker compose --profile app down`                 |
| Stop and delete the database |                 | `docker compose --profile app down -v`              |

Open **http://localhost:8088**. The first build downloads Maven and npm dependencies and takes about
five minutes; later builds reuse the caches.

## What runs

| Service         | Image                                   | Reachable at                    | Notes                                                   |
| --------------- | --------------------------------------- | ------------------------------- | ------------------------------------------------------- |
| `web`           | `gwena-web:local` (nginx, unprivileged) | `127.0.0.1:8088`                | Production web build; proxies `/api/` to `api`          |
| `api`           | `gwena-api:local` (Temurin 21 JRE)      | inside the compose network only | Default Spring profile; Flyway migrates on start        |
| `postgres`      | `postgres:17-alpine`                    | `127.0.0.1:55432`               | Shared with `pnpm infra:up`                             |
| `mock-afyalink` | `node:22-alpine`                        | `127.0.0.1:4010`                | Replays recordings; returns 501 for anything unrecorded |

`pnpm infra:up` still starts only Postgres and the mock. The API and web containers sit behind the
compose profile `app`, so running from source and running the containers don't get in each other's way.
The API container is not published on a host port, so it doesn't clash with a source run on `:8080`.

## Hardening already in place

- Both app containers run as non-root users with a read-only root filesystem (`/tmp` is tmpfs) and
  `no-new-privileges`.
- nginx sends a strict Content-Security-Policy (everything from the same origin, no inline script),
  `nosniff`, `no-referrer` and a Permissions-Policy that turns off camera, microphone and location.
- Hashed assets are cached for a year and `index.html` is never cached, so a new release shows up on the
  next page load while unchanged libraries stay cached.
- The web image is a production build, so it never contains the sample patients. Patient search shows
  "not connected" until the API offers it.
- Health checks: the API reports ready only after the database is migrated; `web` starts after the API
  is healthy.

## Not yet

- TLS. Terminate HTTPS in front of nginx for anything beyond one machine.
- Real secrets. The database password is the dev value from `docker-compose.yml`; production reads
  secrets from a vault (see `certification/security.md`).
- Backups, monitoring and upgrades: Phase 5 (`backup-restore.md`, `incident-response.md`).
