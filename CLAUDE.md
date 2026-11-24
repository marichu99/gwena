# GWENA HMIS — notes for coding agents

Product: GWENA HMIS. Vendor: Trovana Hub (Kenya). Goal: DHA certification + native AfyaLink/HIE integration.

- Backend: Java 21, Spring Boot 4.2, Maven multi-module (root `pom.xml`). Frontend: React/Vite/TypeScript (pnpm).
- Read `docs/architecture.md` and `docs/adr/` (0005 is the current stack) before structural changes.
- `packages/hie-core` must stay plain Java (no Spring/JPA/servlet; SLF4J API only) and in-process.
  Never introduce a proxy or middleware service between GWENA and AfyaLink (DHA rule). If any DHA
  document in `docs/dha/` contradicts this framing, stop and tell the user.
- Never invent AfyaLink endpoints, payload fields, code systems or error codes. Unknowns get
  `TODO(DHA-SPEC)` + an entry in `docs/open-questions.md`.
- Schema changes are Flyway migrations in `apps/api/src/main/resources/db/migration`; Hibernate only validates.
- Update `docs/certification/traceability.md` whenever a checklist item gains code, tests or a demo.
- No PHI in logs (no `System.out`/`printStackTrace`; SLF4J only, output is redacted), tests or recordings.
- Work is phased. Stop for user review at the end of each phase.
- Commands: `./mvnw verify` (backend, needs Docker for Testcontainers); `npx pnpm@9.15.0 <lint|typecheck|test|build>` (web).
  Local Postgres from docker-compose is on port 55432.

## Frontend design

- Follow the project skills in `.claude/skills/` (mirrored in `.agents/skills/`) when designing or building UI.
- App screens (apps/web): primarily `frontend-design`, `design-taste-frontend` and `minimalist-ui`; use
  `redesign-existing-projects` when reworking existing screens. Motion-heavy (`gpt-taste`), image-generation
  (`imagegen-*`, `image-to-code`, `brandkit`) and editorial styles are for marketing/brand work, not clinical screens.
- Where a skill conflicts with GWENA's constraints, the constraints win: fast on low-spec PCs and tablets,
  WCAG-accessible, keyboard-friendly data entry, English + Kiswahili, no PHI in the browser beyond display.
