-- =============================================================================
-- Migration 010: Account activity log and Admin announcements (FR-44, FR-45)
-- Adds 2 tables (account_events, announcements). Nothing is removed or
-- renamed, and no existing row is changed. Both tables start empty.
--
-- Run ONCE, after migrations 001 to 009, on a database created with an earlier schema.sql:
--   mysql -u root -p sirahub_db < db/migrations/010_activity_announcements.sql
-- A new database created with the current schema.sql already has all of this.
-- =============================================================================

SET NAMES utf8mb4;

-- Sign-ins and account changes of every member, for the Admin's account activity log (FR-44).
-- Rows are only added, never changed. Passwords, codes and tokens are never stored here.
CREATE TABLE account_events (
    event_id    INT           NOT NULL AUTO_INCREMENT,
    user_id     INT           NOT NULL,
    event       VARCHAR(40)   NOT NULL,   -- for example login, login.failed, password.changed
    ip_address  VARCHAR(45)   NULL,
    user_agent  VARCHAR(255)  NULL,
    created_at  TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (event_id),
    KEY idx_account_events_user (user_id, created_at),
    KEY idx_account_events_time (event, created_at),

    CONSTRAINT fk_account_events_user
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

-- Announcements the Admin sends to all members or to one role (FR-45). Each member it reaches
-- also gets a notification; this row keeps the announcement itself and who sent it.
CREATE TABLE announcements (
    announcement_id  INT                                                 NOT NULL AUTO_INCREMENT,
    admin_id         INT                                                 NULL,
    admin_name       VARCHAR(100)                                        NOT NULL,   -- kept if the account goes
    audience         ENUM('All', 'Job Seeker', 'Employer', 'HR Manager') NOT NULL,
    subject          VARCHAR(150)                                        NOT NULL,
    message          TEXT                                                NOT NULL,
    recipients       INT                                                 NOT NULL DEFAULT 0,
    created_at       TIMESTAMP                                           NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (announcement_id),
    KEY idx_announcements_audience (audience, created_at),

    CONSTRAINT fk_announcements_admin
        FOREIGN KEY (admin_id) REFERENCES users (user_id)
        ON DELETE SET NULL ON UPDATE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
