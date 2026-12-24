CREATE TABLE IF NOT EXISTS tc_org (
    id              BIGSERIAL PRIMARY KEY,
    code            VARCHAR(64)  NOT NULL UNIQUE,
    name            VARCHAR(128) NOT NULL,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS tc_user (
    id              BIGSERIAL PRIMARY KEY,
    org_id          BIGINT       NOT NULL REFERENCES tc_org (id),
    username        VARCHAR(64)  NOT NULL UNIQUE,
    password_hash   VARCHAR(255) NOT NULL,
    display_name    VARCHAR(128),
    role            VARCHAR(32)  NOT NULL,
    enabled         BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS tc_refresh_token (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT       NOT NULL REFERENCES tc_user (id),
    token_hash      VARCHAR(128) NOT NULL UNIQUE,
    expires_at      TIMESTAMPTZ  NOT NULL,
    revoked         BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS tc_evidence_seq (
    seq_date        CHAR(8) PRIMARY KEY,
    next_val        INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS tc_file (
    id              BIGSERIAL PRIMARY KEY,
    original_name   VARCHAR(512)  NOT NULL,
    stored_path     VARCHAR(1024) NOT NULL,
    content_type    VARCHAR(128),
    size_bytes      BIGINT        NOT NULL,
    sha256          CHAR(64)      NOT NULL,
    uploaded_by     BIGINT        NOT NULL REFERENCES tc_user (id),
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS tc_evidence (
    id                    BIGSERIAL PRIMARY KEY,
    evidence_no           VARCHAR(32)  NOT NULL UNIQUE,
    file_id               BIGINT       NOT NULL REFERENCES tc_file (id),
    version               INTEGER      NOT NULL DEFAULT 1,
    issuer_id             VARCHAR(128) NOT NULL,
    issued_at             TIMESTAMPTZ  NOT NULL,
    signature             TEXT         NOT NULL,
    biz_status            VARCHAR(32)  NOT NULL,
    chain_status          VARCHAR(32),
    previous_evidence_no  VARCHAR(32),
    superseded_by         VARCHAR(32),
    revoke_reason         TEXT,
    remark                VARCHAR(512),
    created_by            BIGINT       NOT NULL REFERENCES tc_user (id),
    created_at            TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS tc_chain_tx (
    id              BIGSERIAL PRIMARY KEY,
    evidence_id     BIGINT REFERENCES tc_evidence (id),
    action          VARCHAR(32) NOT NULL,
    tx_hash         VARCHAR(128),
    block_number    BIGINT,
    contract_address VARCHAR(128),
    success         BOOLEAN,
    error_message   TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS tc_audit_log (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT,
    username        VARCHAR(64),
    action          VARCHAR(64)  NOT NULL,
    target_type     VARCHAR(64),
    target_id       VARCHAR(64),
    detail          TEXT,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_tc_file_sha256 ON tc_file (sha256);
CREATE INDEX IF NOT EXISTS idx_tc_evidence_file_id ON tc_evidence (file_id);
CREATE INDEX IF NOT EXISTS idx_tc_audit_created_at ON tc_audit_log (created_at DESC);
