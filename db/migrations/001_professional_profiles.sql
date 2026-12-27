-- =============================================================================
-- Migration 001: professional member profiles (Phase 1)
-- Adds 4 columns to seeker_profiles and 3 tables. Nothing is removed or changed,
-- and existing data stays as it is. Every Job Seeker keeps their profile row and
-- becomes a professional member with empty new fields.
--
-- Run ONCE on a database that was created with the earlier schema.sql:
--   mysql -u root -p sirahub_db < db/migrations/001_professional_profiles.sql
-- A new database created with the current schema.sql already has these changes.
-- =============================================================================

SET NAMES utf8mb4;

ALTER TABLE seeker_profiles
    ADD COLUMN headline   VARCHAR(150) NULL AFTER user_id,
    ADD COLUMN about      TEXT         NULL AFTER headline,
    ADD COLUMN location   VARCHAR(100) NULL AFTER about,
    ADD COLUMN photo_path VARCHAR(255) NULL AFTER location;

-- =============================================================================
-- 3b. Professional profile of a Job Seeker (Phase 1 of the expansion)
-- Several entries per person. Removed together with the profile.
-- =============================================================================
CREATE TABLE profile_education (
    education_id    INT           NOT NULL AUTO_INCREMENT,
    user_id         INT           NOT NULL,
    institution     VARCHAR(150)  NOT NULL,
    degree          VARCHAR(150)  NULL,
    field_of_study  VARCHAR(150)  NULL,
    start_year      SMALLINT      NULL,
    end_year        SMALLINT      NULL,   -- NULL = still studying
    description     TEXT          NULL,
    created_at      TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP
                                  ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (education_id),
    KEY idx_profile_education_user (user_id),

    CONSTRAINT fk_profile_education_user
        FOREIGN KEY (user_id) REFERENCES seeker_profiles (user_id)
        ON DELETE CASCADE ON UPDATE RESTRICT,

    CONSTRAINT chk_profile_education_years
        CHECK (end_year IS NULL OR start_year IS NULL OR end_year >= start_year)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE profile_experience (
    experience_id   INT           NOT NULL AUTO_INCREMENT,
    user_id         INT           NOT NULL,
    job_title       VARCHAR(150)  NOT NULL,
    organization    VARCHAR(150)  NOT NULL,
    location        VARCHAR(100)  NULL,
    start_date      DATE          NOT NULL,   -- first day of the month
    end_date        DATE          NULL,       -- NULL = current position
    description     TEXT          NULL,
    created_at      TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP
                                  ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (experience_id),
    KEY idx_profile_experience_user (user_id),

    CONSTRAINT fk_profile_experience_user
        FOREIGN KEY (user_id) REFERENCES seeker_profiles (user_id)
        ON DELETE CASCADE ON UPDATE RESTRICT,

    CONSTRAINT chk_profile_experience_dates
        CHECK (end_date IS NULL OR end_date >= start_date)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE profile_links (
    link_id     INT           NOT NULL AUTO_INCREMENT,
    user_id     INT           NOT NULL,
    link_type   ENUM('Portfolio', 'GitHub', 'LinkedIn', 'Website', 'Other') NOT NULL,
    url         VARCHAR(255)  NOT NULL,   -- http or https only, checked by the application
    created_at  TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (link_id),
    KEY idx_profile_links_user (user_id),

    CONSTRAINT fk_profile_links_user
        FOREIGN KEY (user_id) REFERENCES seeker_profiles (user_id)
        ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
