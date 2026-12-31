-- =============================================================================
-- Migration 008: Vacancy approval history, Admin action log, edited posts
-- Adds 2 tables (vacancy_reviews, admin_actions) and 1 column (posts.edited_at).
-- Nothing is removed or renamed, and existing data stays as it is: the history
-- starts empty and fills from the first decision after this migration, and
-- existing posts count as never edited (NULL).
--
-- Both new tables keep their own copy of names and titles (job title, company
-- name, Admin name), and vacancy_reviews has no foreign key to jobs on purpose:
-- the history stays readable after a vacancy is deleted.
--
-- Run ONCE, after migrations 001 to 007, on a database created with an earlier schema.sql:
--   mysql -u root -p sirahub_db < db/migrations/008_admin_history.sql
-- A new database created with the current schema.sql already has all of this.
-- =============================================================================

SET NAMES utf8mb4;

-- When the author last changed the text of a post (My Posts > Edit).
ALTER TABLE posts
    ADD COLUMN edited_at TIMESTAMP NULL AFTER created_at;

-- Every approval or rejection of a vacancy by an Admin (FR-42), kept permanently.
CREATE TABLE vacancy_reviews (
    review_id     INT                            NOT NULL AUTO_INCREMENT,
    job_id        INT                            NOT NULL,   -- no foreign key: kept after the vacancy is deleted
    job_title     VARCHAR(150)                   NOT NULL,   -- the title when it was reviewed
    company_id    INT                            NULL,
    company_name  VARCHAR(150)                   NOT NULL,   -- the name when it was reviewed
    submitted_at  TIMESTAMP                      NULL,       -- when the Employer last sent it for review
    reviewed_at   TIMESTAMP                      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    admin_id      INT                            NULL,
    admin_name    VARCHAR(100)                   NOT NULL,
    decision      ENUM('Approved', 'Rejected')   NOT NULL,
    note          TEXT                           NULL,       -- the reason of a rejection

    PRIMARY KEY (review_id),
    KEY idx_vacancy_reviews_job (job_id, reviewed_at),
    KEY idx_vacancy_reviews_time (reviewed_at),

    CONSTRAINT fk_vacancy_reviews_admin
        FOREIGN KEY (admin_id) REFERENCES users (user_id)
        ON DELETE SET NULL ON UPDATE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

-- Every change an Admin makes to an account, company, vacancy or category.
CREATE TABLE admin_actions (
    action_id     INT                                              NOT NULL AUTO_INCREMENT,
    admin_id      INT                                              NULL,
    admin_name    VARCHAR(100)                                     NOT NULL,
    action        VARCHAR(40)                                      NOT NULL,   -- for example user.block, vacancy.close
    target_type   ENUM('User', 'Company', 'Vacancy', 'Category')   NOT NULL,
    target_id     INT                                              NOT NULL,   -- no foreign key: kept after deletion
    target_label  VARCHAR(255)                                     NOT NULL,   -- name or title at that time
    detail        TEXT                                             NULL,
    created_at    TIMESTAMP                                        NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (action_id),
    KEY idx_admin_actions_target (target_type, target_id, created_at),
    KEY idx_admin_actions_time (created_at),

    CONSTRAINT fk_admin_actions_admin
        FOREIGN KEY (admin_id) REFERENCES users (user_id)
        ON DELETE SET NULL ON UPDATE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
