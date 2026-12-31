-- =============================================================================
-- SiraHub - Online Job Recruitment and Employment Management System
-- schema.sql : creates the database, all 34 tables and the starter data
--
--
-- Full description of every table and column: DOC/dbschema.md
--
-- HOW TO RUN
--   Command line : mysql -u root -p < schema.sql
--
-- Run it ONCE on a fresh server. To start over, uncomment the DROP DATABASE
-- line below (THIS DELETES ALL DATA in that database) and run the script again.
-- =============================================================================

-- DROP DATABASE IF EXISTS sirahub_db;

CREATE DATABASE IF NOT EXISTS sirahub_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE sirahub_db;

SET NAMES utf8mb4;

-- Delete rule used everywhere: ON DELETE RESTRICT. Hiring data is never
-- physically deleted (users are blocked, companies suspended, jobs closed).
-- The only exception is seeker_profiles, which is removed with its user.


-- =============================================================================
-- 1. companies
-- Companies registered by Employers. Suspended instead of deleted.
-- =============================================================================
CREATE TABLE companies (
    company_id    INT           NOT NULL AUTO_INCREMENT,
    company_name  VARCHAR(150)  NOT NULL,
    industry      VARCHAR(100)  NULL,
    description   TEXT          NULL,
    website       VARCHAR(255)  NULL,
    email         VARCHAR(100)  NULL,
    phone         VARCHAR(20)   NULL,
    address       VARCHAR(255)  NULL,
    city          VARCHAR(100)  NULL,
    logo_path     VARCHAR(255)  NULL,
    status        ENUM('Active', 'Suspended') NOT NULL DEFAULT 'Active',
    created_at    TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP
                                ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (company_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;


-- =============================================================================
-- 2. users
-- Every account: Admin, Job Seeker, Employer and HR Manager.
-- company_id is used by Employer and HR Manager. It stays NULL for Admin and
-- Job Seeker, and for an Employer until the company profile is created.
-- =============================================================================
CREATE TABLE users (
    user_id           INT           NOT NULL AUTO_INCREMENT,
    company_id        INT           NULL,
    full_name         VARCHAR(100)  NOT NULL,
    email             VARCHAR(100)  NOT NULL,
    email_verified_at DATETIME      NULL,   -- when the verification link was opened (Settings)
    password_hash     VARCHAR(255)  NOT NULL,
    phone             VARCHAR(20)   NULL,
    role              ENUM('Admin', 'Job Seeker', 'Employer', 'HR Manager') NOT NULL,
    account_status    ENUM('Active', 'Inactive', 'Blocked') NOT NULL DEFAULT 'Active',
    hibernated_at     DATETIME      NULL,   -- hidden from others until the next sign-in
    closed_at         DATETIME      NULL,   -- closed by the member; personal data deleted
    reset_token_hash  VARCHAR(64)   NULL,   -- optional, only for password reset (FR-04)
    reset_expires     DATETIME      NULL,   -- optional, only for password reset (FR-04)
    verify_token_hash VARCHAR(64)   NULL,   -- open email verification link (SHA-256)
    verify_expires    DATETIME      NULL,
    pending_email       VARCHAR(100)  NULL,   -- new address, until the link sent to it is opened
    email_token_hash    VARCHAR(64)   NULL,   -- SHA-256 of that link's token
    email_token_expires DATETIME      NULL,
    totp_secret         VARCHAR(64)   NULL,   -- two-step login (authenticator app); NULL while off
    totp_enabled_at     DATETIME      NULL,
    totp_last_step      BIGINT        NULL,   -- the last code used, so a code works only once
    created_at        TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP
                                    ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (user_id),
    UNIQUE KEY uq_users_email (email),
    KEY idx_users_company (company_id),
    KEY idx_users_reset_token (reset_token_hash),
    KEY idx_users_verify_token (verify_token_hash),
    KEY idx_users_email_token (email_token_hash),

    CONSTRAINT fk_users_company
        FOREIGN KEY (company_id) REFERENCES companies (company_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;


-- =============================================================================
-- 3. seeker_profiles
-- Extra data that only Job Seekers have. One row per Job Seeker, created in the
-- same transaction as the account.
-- =============================================================================
CREATE TABLE seeker_profiles (
    user_id           INT           NOT NULL,
    headline          VARCHAR(150)  NULL,   -- professional profile (Phase 1)
    about             TEXT          NULL,
    location          VARCHAR(100)  NULL,
    photo_path        VARCHAR(255)  NULL,   -- random file name of the profile photo
    cover_path        VARCHAR(255)  NULL,   -- random file name of the cover picture
    open_to_work      TINYINT(1)    NOT NULL DEFAULT 0,   -- "Open to work" on the profile
    open_roles        VARCHAR(150)  NULL,
    open_locations    VARCHAR(150)  NULL,
    open_workplaces   SET('On-site', 'Hybrid', 'Remote') NULL,
    open_audience     ENUM('Recruiters', 'Everyone') NOT NULL DEFAULT 'Recruiters',
    education         VARCHAR(100)  NULL,
    skills            TEXT          NULL,
    experience_years  INT           NOT NULL DEFAULT 0,
    resume_path       VARCHAR(255)  NULL,   -- the seeker's current CV file
    updated_at        TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP
                                    ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (user_id),

    CONSTRAINT fk_seeker_profiles_user
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON DELETE CASCADE ON UPDATE RESTRICT,

    CONSTRAINT chk_seeker_profiles_experience
        CHECK (experience_years >= 0)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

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
    employment_type ENUM('Full-time', 'Part-time', 'Contract', 'Internship', 'Self-employed',
                         'Freelance', 'Volunteer') NULL,   -- NULL = not given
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


-- =============================================================================
-- 4. job_categories
-- Managed by the Admin, used as a search filter.
-- A category that is used by a job cannot be deleted (RESTRICT on jobs).
-- =============================================================================
CREATE TABLE job_categories (
    category_id    INT           NOT NULL AUTO_INCREMENT,
    category_name  VARCHAR(100)  NOT NULL,
    description    TEXT          NULL,

    PRIMARY KEY (category_id),
    UNIQUE KEY uq_job_categories_name (category_name)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;


-- =============================================================================
-- 5. jobs
-- Vacancies. A new vacancy starts as 'Pending Approval' until the Admin
-- approves it. There is no 'Expired' status: a vacancy is expired when its
-- deadline is before today.
-- =============================================================================
CREATE TABLE jobs (
    job_id               INT            NOT NULL AUTO_INCREMENT,
    company_id           INT            NOT NULL,
    posted_by            INT            NOT NULL,
    category_id          INT            NULL,
    job_title            VARCHAR(150)   NOT NULL,
    job_description      TEXT           NOT NULL,
    requirements         TEXT           NULL,
    responsibilities     TEXT           NULL,
    employment_type      ENUM('Full-time', 'Part-time', 'Contract', 'Internship') NOT NULL,
    experience_required  VARCHAR(100)   NULL,
    education_required   VARCHAR(100)   NULL,
    salary_min           DECIMAL(10,2)  NULL,
    salary_max           DECIMAL(10,2)  NULL,
    location             VARCHAR(150)   NULL,
    deadline             DATE           NOT NULL,
    openings             INT            NOT NULL DEFAULT 1,
    status               ENUM('Pending Approval', 'Open', 'Closed', 'Rejected')
                                        NOT NULL DEFAULT 'Pending Approval',
    created_at           TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at           TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP
                                        ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (job_id),
    KEY idx_jobs_company (company_id),
    KEY idx_jobs_posted_by (posted_by),
    KEY idx_jobs_status (status),
    KEY idx_jobs_category (category_id),
    KEY idx_jobs_location (location),
    KEY idx_jobs_deadline (deadline),

    CONSTRAINT fk_jobs_company
        FOREIGN KEY (company_id) REFERENCES companies (company_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,

    CONSTRAINT fk_jobs_posted_by
        FOREIGN KEY (posted_by) REFERENCES users (user_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,

    CONSTRAINT fk_jobs_category
        FOREIGN KEY (category_id) REFERENCES job_categories (category_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,

    CONSTRAINT chk_jobs_salary
        CHECK (salary_min IS NULL OR salary_max IS NULL OR salary_min <= salary_max),

    CONSTRAINT chk_jobs_openings
        CHECK (openings >= 1)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;


-- =============================================================================
-- 6. applications
-- One application per Job Seeker per vacancy. This table is the single place
-- where the recruitment status and the final decision are stored.
-- =============================================================================
CREATE TABLE applications (
    application_id  INT        NOT NULL AUTO_INCREMENT,
    job_id          INT        NOT NULL,
    seeker_id       INT        NOT NULL,
    resume_path     VARCHAR(255) NULL,   -- copy of the seeker's CV path when applying
    cover_letter    TEXT       NULL,
    status          ENUM('Submitted', 'Shortlisted', 'Interview Scheduled',
                         'Selected', 'Rejected', 'On Hold', 'Withdrawn')
                               NOT NULL DEFAULT 'Submitted',
    applied_at      TIMESTAMP  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP  NOT NULL DEFAULT CURRENT_TIMESTAMP
                               ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (application_id),
    UNIQUE KEY uq_applications_job_seeker (job_id, seeker_id),
    KEY idx_applications_seeker (seeker_id),
    KEY idx_applications_status (status),

    CONSTRAINT fk_applications_job
        FOREIGN KEY (job_id) REFERENCES jobs (job_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,

    CONSTRAINT fk_applications_seeker
        FOREIGN KEY (seeker_id) REFERENCES users (user_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;


-- =============================================================================
-- 7. interviews
-- Scheduling and evaluation. An application can have several interview rows
-- (for example after one was cancelled). The final decision is NOT stored here;
-- it goes into applications.status.
-- =============================================================================
CREATE TABLE interviews (
    interview_id      INT           NOT NULL AUTO_INCREMENT,
    application_id    INT           NOT NULL,
    hr_manager_id     INT           NOT NULL,
    interview_at      DATETIME      NOT NULL,
    interview_mode    ENUM('Online', 'In-person', 'Phone') NOT NULL DEFAULT 'Online',
    location          VARCHAR(255)  NULL,
    meeting_link      VARCHAR(255)  NULL,
    interview_status  ENUM('Scheduled', 'Completed', 'Cancelled')
                                    NOT NULL DEFAULT 'Scheduled',
    evaluation_score  INT           NULL,
    evaluation_notes  TEXT          NULL,
    created_at        TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP
                                    ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (interview_id),
    KEY idx_interviews_application (application_id),
    KEY idx_interviews_hr_manager (hr_manager_id),
    KEY idx_interviews_at (interview_at),

    CONSTRAINT fk_interviews_application
        FOREIGN KEY (application_id) REFERENCES applications (application_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,

    CONSTRAINT fk_interviews_hr_manager
        FOREIGN KEY (hr_manager_id) REFERENCES users (user_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,

    CONSTRAINT chk_interviews_score
        CHECK (evaluation_score IS NULL OR evaluation_score BETWEEN 1 AND 10)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;


-- =============================================================================
-- 8. notifications
-- In-app notifications for any user.
-- =============================================================================
CREATE TABLE notifications (
    notification_id  INT           NOT NULL AUTO_INCREMENT,
    user_id          INT           NOT NULL,
    actor_id         INT           NULL,     -- the member whose action it is about (shows their photo)
    title            VARCHAR(150)  NOT NULL,
    message          TEXT          NOT NULL,
    detail           VARCHAR(200)  NULL,     -- the group, event, company or position named with the member
    link_url         VARCHAR(255)  NULL,
    is_read          BOOLEAN       NOT NULL DEFAULT FALSE,
    hidden_at        TIMESTAMP     NULL,     -- deleted from the owner's list; the row stays
    created_at       TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (notification_id),
    KEY idx_notifications_user_read (user_id, is_read),
    KEY idx_notifications_actor (actor_id),

    CONSTRAINT fk_notifications_user
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_notifications_actor
        FOREIGN KEY (actor_id) REFERENCES users (user_id)
        ON DELETE SET NULL ON UPDATE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;


-- =============================================================================
-- 9. connections and 10. messages (Phase 2 of the expansion)
-- The professional network and private messages between connected members.
-- =============================================================================

-- One connection between two members. A request is Pending until the other
-- member accepts it. Declining, withdrawing or removing deletes the row, so the
-- two can connect again later. Only one row may exist for a pair, whoever asked.
CREATE TABLE connections (
    connection_id  INT                          NOT NULL AUTO_INCREMENT,
    requester_id   INT                          NOT NULL,
    addressee_id   INT                          NOT NULL,
    status         ENUM('Pending', 'Accepted')  NOT NULL DEFAULT 'Pending',
    created_at     TIMESTAMP                    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    accepted_at    TIMESTAMP                    NULL,

    PRIMARY KEY (connection_id),
    UNIQUE KEY uq_connections_pair ((LEAST(requester_id, addressee_id)), (GREATEST(requester_id, addressee_id))),
    KEY idx_connections_addressee (addressee_id, status),
    KEY idx_connections_requester (requester_id, status),

    CONSTRAINT fk_connections_requester
        FOREIGN KEY (requester_id) REFERENCES users (user_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_connections_addressee
        FOREIGN KEY (addressee_id) REFERENCES users (user_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

-- A private message between two connected members. read_at is set when the
-- recipient opens the conversation.
CREATE TABLE messages (
    message_id    INT        NOT NULL AUTO_INCREMENT,
    sender_id     INT        NOT NULL,
    recipient_id  INT        NOT NULL,
    body          TEXT       NOT NULL,
    -- A file or picture sent with the message: random stored name, the sender's file name, kind, bytes.
    attachment_path  VARCHAR(64)            NULL,
    attachment_name  VARCHAR(150)           NULL,
    attachment_type  ENUM('Image', 'File')  NULL,
    attachment_size  INT                    NULL,
    created_at    TIMESTAMP  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    read_at       TIMESTAMP  NULL,

    PRIMARY KEY (message_id),
    KEY idx_messages_recipient_read (recipient_id, read_at),
    KEY idx_messages_pair (sender_id, recipient_id, message_id),

    CONSTRAINT chk_messages_attachment
        CHECK ((attachment_path IS NULL) = (attachment_type IS NULL)
           AND (attachment_path IS NULL) = (attachment_name IS NULL)
           AND (attachment_path IS NULL) = (attachment_size IS NULL)),

    CONSTRAINT fk_messages_sender
        FOREIGN KEY (sender_id) REFERENCES users (user_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_messages_recipient
        FOREIGN KEY (recipient_id) REFERENCES users (user_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;


-- =============================================================================
-- 11. posts (dashboard updates and articles)
-- =============================================================================
-- An update or article that a member shares with their connections. An update
-- has text, a photo or a video (or text with one of them); an article always has
-- a title. media_path is the random name of the stored file, outside the web
-- folder. Only the author and the author's connections can read a post.
CREATE TABLE posts (
    post_id     INT                        NOT NULL AUTO_INCREMENT,
    user_id     INT                        NOT NULL,
    kind        ENUM('Update', 'Article')  NOT NULL DEFAULT 'Update',
    title       VARCHAR(150)               NULL,
    body        TEXT                       NOT NULL,
    media_type  ENUM('Photo', 'Video')     NULL,
    media_path  VARCHAR(64)                NULL,
    repost_of   INT                        NULL,   -- a repost: the original post (no text or file of its own)
    group_id    INT                        NULL,   -- a post in a group's discussion (not in the feed)
    created_at  TIMESTAMP                  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    edited_at   TIMESTAMP                  NULL,   -- when the author last changed the text

    PRIMARY KEY (post_id),
    KEY idx_posts_user (user_id, created_at),
    UNIQUE KEY uq_posts_repost (user_id, repost_of),
    KEY idx_posts_repost_of (repost_of),
    KEY idx_posts_group (group_id, created_at),

    CONSTRAINT fk_posts_user
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_posts_repost_of
        FOREIGN KEY (repost_of) REFERENCES posts (post_id)
        ON DELETE CASCADE ON UPDATE RESTRICT,

    CONSTRAINT chk_posts_media
        CHECK ((media_type IS NULL) = (media_path IS NULL)),
    CONSTRAINT chk_posts_article
        CHECK (kind = 'Update' OR title IS NOT NULL)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;



-- One like of a member for a post. Unlike deletes the row.
CREATE TABLE post_likes (
    post_id     INT        NOT NULL,
    user_id     INT        NOT NULL,
    created_at  TIMESTAMP  NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (post_id, user_id),
    KEY idx_post_likes_user (user_id),

    CONSTRAINT fk_post_likes_post
        FOREIGN KEY (post_id) REFERENCES posts (post_id)
        ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT fk_post_likes_user
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

-- A comment on a post, or a reply to a comment (parent_id). Replies are one
-- level deep: a reply to a reply belongs to the same first comment. Deleting a
-- post or a comment deletes its replies.
CREATE TABLE post_comments (
    comment_id  INT        NOT NULL AUTO_INCREMENT,
    post_id     INT        NOT NULL,
    user_id     INT        NOT NULL,
    parent_id   INT        NULL,
    body        TEXT       NOT NULL,
    created_at  TIMESTAMP  NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (comment_id),
    KEY idx_post_comments_post (post_id, comment_id),
    KEY idx_post_comments_parent (parent_id),

    CONSTRAINT fk_post_comments_post
        FOREIGN KEY (post_id) REFERENCES posts (post_id)
        ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT fk_post_comments_user
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT fk_post_comments_parent
        FOREIGN KEY (parent_id) REFERENCES post_comments (comment_id)
        ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;


-- =============================================================================
-- 12. profile_items (projects, certifications, languages, honors, influences)
-- =============================================================================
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

-- =============================================================================
-- 13. company_follows
-- =============================================================================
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

-- =============================================================================
-- 14-16. profile_views, post_impressions, search_appearances (profile analytics)
-- =============================================================================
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


-- =============================================================================
-- STARTER DATA
-- =============================================================================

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

-- Default Admin account (Admins cannot self-register).
--   Email : admin@example.com
-- The account has NO usable password. '!' is not a BCrypt hash, so no password
-- matches it. Each installation sets its own private admin password: see
-- DOC/setup-database.md, step 3. Never write that password in this file.
INSERT INTO users (full_name, email, password_hash, role)
VALUES ('System Administrator',
        'admin@example.com',
        '!',
        'Admin');

-- Job categories, so that vacancies can be posted right away.
-- The Admin can add, edit and delete categories later (FR-43).
INSERT INTO job_categories (category_name, description) VALUES
    ('Information Technology',  'Software, networks, data and IT support'),
    ('Engineering',             'Civil, electrical, mechanical and other engineering'),
    ('Healthcare',              'Medical, nursing, pharmacy and public health'),
    ('Education',               'Teaching, training and academic positions'),
    ('Finance and Accounting',  'Accounting, auditing, banking and insurance'),
    ('Sales and Marketing',     'Sales, marketing, advertising and customer growth'),
    ('Administration',          'Office management, secretarial and clerical work'),
    ('Hospitality and Tourism', 'Hotels, restaurants, travel and tourism'),
    ('Agriculture',             'Farming, agribusiness and food production'),
    ('Construction',            'Building, site management and skilled trades'),
    ('Other',                   'Positions that fit no other category');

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

-- =============================================================================
-- Follows, notification preferences, groups and events (migration 007)
-- =============================================================================

-- Follow: one member sees another member's posts without being connected.
-- Separate from connections: following needs no acceptance and goes one way.
CREATE TABLE member_follows (
    follower_id  INT        NOT NULL,
    followee_id  INT        NOT NULL,
    created_at   TIMESTAMP  NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (follower_id, followee_id),
    KEY idx_member_follows_followee (followee_id),

    CONSTRAINT fk_member_follows_follower
        FOREIGN KEY (follower_id) REFERENCES users (user_id)
        ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT fk_member_follows_followee
        FOREIGN KEY (followee_id) REFERENCES users (user_id)
        ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT chk_member_follows_self
        CHECK (follower_id <> followee_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

-- Settings > Notifications: one row per member and notification type that the
-- member changed. No row: shown in SiraHub (in_app) and not emailed.
--   type   like, comment, repost, mention, invite, connected, follow, milestone,
--          message, group_request, group_accepted, group_post, event_attend,
--          event_cancelled, company_job, profile_view, jobs
CREATE TABLE notification_settings (
    user_id  INT          NOT NULL,
    type     VARCHAR(30)  NOT NULL,
    in_app   TINYINT(1)   NOT NULL DEFAULT 1,
    email    TINYINT(1)   NOT NULL DEFAULT 0,

    PRIMARY KEY (user_id, type),

    CONSTRAINT fk_notification_settings_user
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

-- Groups. Public: anyone joins at once and reads the posts. Private: members
-- ask to join and an owner or admin of the group accepts; only members read the posts.
CREATE TABLE member_groups (
    group_id     INT                          NOT NULL AUTO_INCREMENT,
    owner_id     INT                          NOT NULL,
    name         VARCHAR(100)                 NOT NULL,
    description  TEXT                         NOT NULL,
    rules        TEXT                         NULL,
    privacy      ENUM('Public', 'Private')    NOT NULL DEFAULT 'Public',
    created_at   TIMESTAMP                    NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (group_id),
    KEY idx_member_groups_owner (owner_id),
    KEY idx_member_groups_name (name),

    CONSTRAINT fk_member_groups_owner
        FOREIGN KEY (owner_id) REFERENCES users (user_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

-- Members of a group and requests to join it.
--   role    Owner (one per group), Admin (accepts requests, removes posts and members), Member
--   status  Requested (waits for an owner or admin) or Member
CREATE TABLE group_members (
    group_id      INT                                NOT NULL,
    user_id       INT                                NOT NULL,
    role          ENUM('Owner', 'Admin', 'Member')   NOT NULL DEFAULT 'Member',
    status        ENUM('Requested', 'Member')        NOT NULL,
    requested_at  TIMESTAMP                          NOT NULL DEFAULT CURRENT_TIMESTAMP,
    joined_at     TIMESTAMP                          NULL,

    PRIMARY KEY (group_id, user_id),
    KEY idx_group_members_user (user_id, status),

    CONSTRAINT fk_group_members_group
        FOREIGN KEY (group_id) REFERENCES member_groups (group_id)
        ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT fk_group_members_user
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

-- Events that members organise. Online events have a link, events in person a place.
-- cancelled_at: the organiser cancelled it; it stays visible as cancelled.
CREATE TABLE events (
    event_id      INT                            NOT NULL AUTO_INCREMENT,
    organizer_id  INT                            NOT NULL,
    title         VARCHAR(150)                   NOT NULL,
    description   TEXT                           NOT NULL,
    format        ENUM('Online', 'In person')    NOT NULL,
    location      VARCHAR(200)                   NULL,
    online_link   VARCHAR(255)                   NULL,
    starts_at     DATETIME                       NOT NULL,
    ends_at       DATETIME                       NULL,
    banner_path   VARCHAR(64)                    NULL,
    cancelled_at  DATETIME                       NULL,
    created_at    TIMESTAMP                      NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (event_id),
    KEY idx_events_starts (starts_at),
    KEY idx_events_organizer (organizer_id),

    CONSTRAINT fk_events_organizer
        FOREIGN KEY (organizer_id) REFERENCES users (user_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_events_place
        CHECK ((format = 'Online' AND online_link IS NOT NULL) OR (format = 'In person' AND location IS NOT NULL)),
    CONSTRAINT chk_events_end
        CHECK (ends_at IS NULL OR ends_at > starts_at)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

-- Who is interested in an event, or attends it.
CREATE TABLE event_attendees (
    event_id    INT                                NOT NULL,
    user_id     INT                                NOT NULL,
    response    ENUM('Interested', 'Attending')    NOT NULL,
    created_at  TIMESTAMP                          NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (event_id, user_id),
    KEY idx_event_attendees_user (user_id),

    CONSTRAINT fk_event_attendees_event
        FOREIGN KEY (event_id) REFERENCES events (event_id)
        ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT fk_event_attendees_user
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

-- A post in a group's discussion (posts.group_id) belongs to its group.
ALTER TABLE posts
    ADD CONSTRAINT fk_posts_group
        FOREIGN KEY (group_id) REFERENCES member_groups (group_id)
        ON DELETE CASCADE ON UPDATE RESTRICT;

-- =============================================================================
-- Two-step login recovery codes and signed-in devices (migration 009)
-- =============================================================================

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
