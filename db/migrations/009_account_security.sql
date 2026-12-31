-- =============================================================================
-- Migration 009: Email change, two-step login and signed-in devices (Settings > Security)
-- Adds 6 columns to users and 2 tables (user_recovery_codes, user_sessions).
-- Nothing is removed or renamed, and existing data stays as it is: every
-- account starts with two-step login off, no email change waiting, and no
-- devices listed until its next sign-in.
--
-- Run ONCE, after migrations 001 to 008, on a database created with an earlier schema.sql:
--   mysql -u root -p sirahub_db < db/migrations/009_account_security.sql
-- A new database created with the current schema.sql already has all of this.
-- =============================================================================

SET NAMES utf8mb4;

ALTER TABLE users
    -- A new email address waits here until the link sent to it is opened.
    ADD COLUMN pending_email       VARCHAR(100)  NULL AFTER verify_expires,
    ADD COLUMN email_token_hash    VARCHAR(64)   NULL AFTER pending_email,   -- SHA-256 of the link's token
    ADD COLUMN email_token_expires DATETIME      NULL AFTER email_token_hash,
    -- Two-step login with an authenticator app (RFC 6238 time-based codes).
    ADD COLUMN totp_secret         VARCHAR(64)   NULL AFTER email_token_expires,   -- Base32; NULL while off
    ADD COLUMN totp_enabled_at     DATETIME      NULL AFTER totp_secret,
    ADD COLUMN totp_last_step      BIGINT        NULL AFTER totp_enabled_at,   -- a code works only once
    ADD KEY idx_users_email_token (email_token_hash);

-- One-time recovery codes for two-step login, for when the phone is lost. Only hashes are stored.
CREATE TABLE user_recovery_codes (
    code_id     INT          NOT NULL AUTO_INCREMENT,
    user_id     INT          NOT NULL,
    code_hash   CHAR(64)     NOT NULL,   -- SHA-256 of the code
    used_at     DATETIME     NULL,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (code_id),
    UNIQUE KEY uq_user_recovery_codes (user_id, code_hash),

    CONSTRAINT fk_user_recovery_codes_user
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

-- Each sign-in on a browser (Settings > Security > Signed-in devices). Signing a device out
-- sets revoked_at: its session ends at the next click and its "Remember me" cookie stops working.
CREATE TABLE user_sessions (
    session_id    INT           NOT NULL AUTO_INCREMENT,
    user_id       INT           NOT NULL,
    token_hash    CHAR(64)      NOT NULL,   -- SHA-256 of the token kept in the session and cookie
    user_agent    VARCHAR(255)  NULL,
    ip_address    VARCHAR(45)   NULL,
    remembered    TINYINT(1)    NOT NULL DEFAULT 0,   -- "Remember me" was ticked
    created_at    TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_seen_at  DATETIME      NOT NULL,
    revoked_at    DATETIME      NULL,

    PRIMARY KEY (session_id),
    UNIQUE KEY uq_user_sessions_token (token_hash),
    KEY idx_user_sessions_user (user_id, revoked_at),

    CONSTRAINT fk_user_sessions_user
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
