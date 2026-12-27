-- =============================================================================
-- Migration 006: Settings & Privacy
-- Adds 1 table (user_settings) and 5 columns to users. Nothing is removed or
-- renamed, and existing data stays as it is: every new column is empty (NULL),
-- and a member without a user_settings row has the default settings.
--
-- Run ONCE, after migrations 001 to 005, on a database created with an earlier schema.sql:
--   mysql -u root -p sirahub_db < db/migrations/006_settings.sql
-- A new database created with the current schema.sql already has all of this.
-- =============================================================================

SET NAMES utf8mb4;

-- email_verified_at: when the member opened the link of the verification email.
-- verify_token_hash, verify_expires: the open verification link (SHA-256 of the
--   token, like reset_token_hash); emptied when it is used.
-- hibernated_at: the member hid the account until the next sign-in. Others do
--   not see a hibernated member anywhere.
-- closed_at: the member closed the account. Its personal data was deleted and
--   the row keeps only what the companies' application records need.
ALTER TABLE users
    ADD COLUMN email_verified_at  DATETIME     NULL AFTER email,
    ADD COLUMN verify_token_hash  VARCHAR(64)  NULL AFTER reset_expires,
    ADD COLUMN verify_expires     DATETIME     NULL AFTER verify_token_hash,
    ADD COLUMN hibernated_at      DATETIME     NULL AFTER account_status,
    ADD COLUMN closed_at          DATETIME     NULL AFTER hibernated_at,
    ADD KEY idx_users_verify_token (verify_token_hash);

-- The choices of the Settings pages. One row per member, made at the first change.
--   theme              Light, Dark, or System (follows the device)
--   language           language of the pages after signing in; NULL = as chosen on this device
--   email_language     language of the emails SiraHub sends; NULL = the language of the pages
--   feed_order         Recent: newest first; Relevant: posts with more reactions first, newer first
--   profile_visibility Members: every signed-in member sees the whole profile;
--                      Connections: others see only name, photo, headline and location
--   show_online        others see when the member is online
--   read_receipts      the other person sees "Read" ticks; off in either member hides them both ways
--   notify_*           which member notifications are made; recruitment news always is
CREATE TABLE user_settings (
    user_id             INT                                 NOT NULL,
    theme               ENUM('Light', 'Dark', 'System')     NOT NULL DEFAULT 'Light',
    language            ENUM('en', 'am')                    NULL,
    email_language      ENUM('en', 'am')                    NULL,
    feed_order          ENUM('Recent', 'Relevant')          NOT NULL DEFAULT 'Recent',
    profile_visibility  ENUM('Members', 'Connections')      NOT NULL DEFAULT 'Members',
    show_online         TINYINT(1)                          NOT NULL DEFAULT 1,
    read_receipts       TINYINT(1)                          NOT NULL DEFAULT 1,
    notify_likes        TINYINT(1)                          NOT NULL DEFAULT 1,
    notify_comments     TINYINT(1)                          NOT NULL DEFAULT 1,
    notify_reposts      TINYINT(1)                          NOT NULL DEFAULT 1,
    notify_messages     TINYINT(1)                          NOT NULL DEFAULT 1,
    notify_network      TINYINT(1)                          NOT NULL DEFAULT 1,
    updated_at          TIMESTAMP                           NOT NULL DEFAULT CURRENT_TIMESTAMP
                                                            ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (user_id),

    CONSTRAINT fk_user_settings_user
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
