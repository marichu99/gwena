-- GWENA HMIS — Phase 0 schema: tenancy, staff, audit and outbox only.
-- Clinical, registry and claims tables arrive in Phases 1–3, once the DHA field specs are in hand.
--
-- PHI columns (added later) are stored as application-encrypted bytes, suffixed _enc (ADR-0003).
-- Never add a plaintext column for identifiers or clinical data.

-- One facility or facility group. SaaS deployments host many; on-prem deployments have one.
CREATE TABLE tenant (
    id         UUID PRIMARY KEY,
    name       TEXT        NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- A facility operated by a tenant. Registry details are cached from the HIE Facility Registry (FR-02).
CREATE TABLE facility (
    id            UUID PRIMARY KEY,
    tenant_id     UUID        NOT NULL REFERENCES tenant (id),
    -- Identifier issued by the HIE Facility Registry. TODO(DHA-SPEC): exact identifier system (OQ-FR-01).
    registry_code TEXT        NOT NULL,
    display_name  TEXT        NOT NULL,
    -- KEPH level exactly as the HIE returns it, e.g. 'LEVEL 3B'. Never normalised silently (FM-01).
    hie_level     TEXT,
    -- Level as recorded locally by the facility, kept to detect mismatches with hie_level.
    local_level   TEXT,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, registry_code)
);

CREATE TABLE app_user (
    id             UUID PRIMARY KEY,
    tenant_id      UUID        NOT NULL REFERENCES tenant (id),
    username       TEXT        NOT NULL,
    password_hash  TEXT        NOT NULL,
    mfa_secret_enc BYTEA, -- TOTP secret, application-encrypted
    mfa_enabled    BOOLEAN     NOT NULL DEFAULT FALSE,
    disabled_at    TIMESTAMPTZ,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, username)
);

CREATE TABLE app_user_role (
    user_id UUID NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    role    TEXT NOT NULL CHECK (role IN ('RECORDS_OFFICER', 'CLINICIAN', 'PHARMACIST', 'LAB',
                                          'CASHIER', 'CLAIMS_OFFICER', 'ADMIN')),
    PRIMARY KEY (user_id, role)
);

-- Append-only audit trail (who, what, when, where, outcome). UPDATE/DELETE are revoked from the
-- application role and blocked by trigger in a Phase 4 migration (SEC-07).
CREATE TABLE audit_event (
    id             BIGSERIAL PRIMARY KEY,
    occurred_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    tenant_id      UUID        NOT NULL,
    actor_user_id  UUID,
    actor_role     TEXT,
    source_ip      TEXT,
    action         TEXT        NOT NULL, -- e.g. patient.read, cr.decrypt, claim.submit
    resource_type  TEXT,
    resource_id    TEXT,
    outcome        TEXT        NOT NULL CHECK (outcome IN ('SUCCESS', 'FAILURE')),
    correlation_id TEXT        NOT NULL,
    detail         JSONB, -- redacted detail only, never PHI
    prev_hash      TEXT,  -- hash of the previous event in this tenant's chain (tamper evidence)
    hash           TEXT        NOT NULL
);
CREATE INDEX audit_event_tenant_time_idx ON audit_event (tenant_id, occurred_at);
CREATE INDEX audit_event_tenant_resource_idx ON audit_event (tenant_id, resource_type, resource_id);

-- Durable queue of outbound HIE work (claims, preauth, updates). Survives restarts and offline
-- periods. Workers claim rows with SELECT ... FOR UPDATE SKIP LOCKED (ADR-0004).
CREATE TABLE outbox_message (
    id              UUID PRIMARY KEY,
    tenant_id       UUID        NOT NULL,
    idempotency_key TEXT        NOT NULL UNIQUE,
    operation       TEXT        NOT NULL,
    payload_enc     BYTEA       NOT NULL, -- application-encrypted, can contain PHI
    status          TEXT        NOT NULL DEFAULT 'PENDING'
        CHECK (status IN ('PENDING', 'IN_FLIGHT', 'SUCCEEDED', 'FAILED_RETRYABLE', 'DEAD_LETTER')),
    attempts        INTEGER     NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    last_error      TEXT, -- redacted
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX outbox_message_due_idx ON outbox_message (status, next_attempt_at);
