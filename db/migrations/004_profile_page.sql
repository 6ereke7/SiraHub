-- =============================================================================
-- Migration 004: the complete profile page
-- Adds 6 columns to seeker_profiles, 1 column to profile_experience and
-- 5 tables: profile_items, company_follows, profile_views, post_impressions and
-- search_appearances. Nothing is removed or renamed, and existing data stays as
-- it is: the new columns are empty (NULL) or "not open to work" for everybody.
-- Cover pictures are stored as files in the folder "covers" inside the private
-- upload folder (upload.dir), not in the database.
--
-- Run ONCE, after migrations 001, 002 and 003, on a database created with an earlier schema.sql:
--   mysql -u root -p sirahub_db < db/migrations/004_profile_page.sql
-- A new database created with the current schema.sql already has all of this.
-- =============================================================================

SET NAMES utf8mb4;

-- Cover picture and "Open to work" of the profile header.
--   open_audience: Recruiters = only Employers and HR Managers see it (and the owner);
--                  Everyone   = every signed-in member sees it.
ALTER TABLE seeker_profiles
    ADD COLUMN cover_path       VARCHAR(255)  NULL AFTER photo_path,
    ADD COLUMN open_to_work     TINYINT(1)    NOT NULL DEFAULT 0 AFTER cover_path,
    ADD COLUMN open_roles       VARCHAR(150)  NULL AFTER open_to_work,
    ADD COLUMN open_locations   VARCHAR(150)  NULL AFTER open_roles,
    ADD COLUMN open_workplaces  SET('On-site', 'Hybrid', 'Remote') NULL AFTER open_locations,
    ADD COLUMN open_audience    ENUM('Recruiters', 'Everyone') NOT NULL DEFAULT 'Recruiters' AFTER open_workplaces;

-- The kind of employment of a position; NULL = not given (all existing entries).
ALTER TABLE profile_experience
    ADD COLUMN employment_type  ENUM('Full-time', 'Part-time', 'Contract', 'Internship', 'Self-employed',
                                     'Freelance', 'Volunteer') NULL AFTER organization;

-- Projects, certifications, languages, honors and influences of a profile.
--   Project       : title, start_date, end_date (NULL = ongoing), url, description
--   Certification : title, detail = issuing organization, start_date = issued,
--                   end_date = expires, url = credential address, description
--   Language      : title = language, detail = proficiency (Elementary, Limited,
--                   Professional, Full or Native)
--   Honor         : title, detail = issuer, start_date = date received, description
--   Influence     : title = name, detail = Person, Book or Podcast, url
CREATE TABLE profile_items (
    item_id      INT           NOT NULL AUTO_INCREMENT,
    user_id      INT           NOT NULL,
    kind         ENUM('Project', 'Certification', 'Language', 'Honor', 'Influence') NOT NULL,
    title        VARCHAR(150)  NOT NULL,
    detail       VARCHAR(150)  NULL,
    start_date   DATE          NULL,   -- first day of the month
    end_date     DATE          NULL,
    url          VARCHAR(255)  NULL,   -- http or https only, checked by the application
    description  TEXT          NULL,
    created_at   TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP
                               ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (item_id),
    KEY idx_profile_items_user (user_id, kind),

    CONSTRAINT fk_profile_items_user
        FOREIGN KEY (user_id) REFERENCES seeker_profiles (user_id)
        ON DELETE CASCADE ON UPDATE RESTRICT,

    CONSTRAINT chk_profile_items_dates
        CHECK (end_date IS NULL OR start_date IS NULL OR end_date >= start_date)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

-- Companies a Job Seeker follows ("Following" on the profile).
CREATE TABLE company_follows (
    user_id     INT        NOT NULL,
    company_id  INT        NOT NULL,
    created_at  TIMESTAMP  NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (user_id, company_id),
    KEY idx_company_follows_company (company_id),

    CONSTRAINT fk_company_follows_user
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT fk_company_follows_company
        FOREIGN KEY (company_id) REFERENCES companies (company_id)
        ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

-- Profile analytics. Each table keeps at most one row per person and day, so a
-- reader who opens the same profile ten times in a day counts once.

-- A signed-in member other than the owner opened the profile.
CREATE TABLE profile_views (
    profile_id  INT   NOT NULL,
    viewer_id   INT   NOT NULL,
    view_date   DATE  NOT NULL,

    PRIMARY KEY (profile_id, viewer_id, view_date),
    KEY idx_profile_views_date (profile_id, view_date),

    CONSTRAINT fk_profile_views_profile
        FOREIGN KEY (profile_id) REFERENCES users (user_id)
        ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT fk_profile_views_viewer
        FOREIGN KEY (viewer_id) REFERENCES users (user_id)
        ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

-- A member other than the author was shown the post (dashboard, updates, profile).
CREATE TABLE post_impressions (
    post_id    INT   NOT NULL,
    viewer_id  INT   NOT NULL,
    seen_date  DATE  NOT NULL,

    PRIMARY KEY (post_id, viewer_id, seen_date),
    KEY idx_post_impressions_date (seen_date),

    CONSTRAINT fk_post_impressions_post
        FOREIGN KEY (post_id) REFERENCES posts (post_id)
        ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT fk_post_impressions_viewer
        FOREIGN KEY (viewer_id) REFERENCES users (user_id)
        ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

-- The profile was in the results of another member's search on My Network.
CREATE TABLE search_appearances (
    profile_id   INT   NOT NULL,
    searcher_id  INT   NOT NULL,
    seen_date    DATE  NOT NULL,

    PRIMARY KEY (profile_id, searcher_id, seen_date),
    KEY idx_search_appearances_date (profile_id, seen_date),

    CONSTRAINT fk_search_appearances_profile
        FOREIGN KEY (profile_id) REFERENCES users (user_id)
        ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT fk_search_appearances_searcher
        FOREIGN KEY (searcher_id) REFERENCES users (user_id)
        ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
