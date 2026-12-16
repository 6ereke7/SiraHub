-- =============================================================================
-- SireHub - Online Job Recruitment and Employment Management System
-- schema.sql : creates the database, all 8 tables and the starter data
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
    password_hash     VARCHAR(255)  NOT NULL,
    phone             VARCHAR(20)   NULL,
    role              ENUM('Admin', 'Job Seeker', 'Employer', 'HR Manager') NOT NULL,
    account_status    ENUM('Active', 'Inactive', 'Blocked') NOT NULL DEFAULT 'Active',
    reset_token_hash  VARCHAR(64)   NULL,   -- optional, only for password reset (FR-04)
    reset_expires     DATETIME      NULL,   -- optional, only for password reset (FR-04)
    created_at        TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP
                                    ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (user_id),
    UNIQUE KEY uq_users_email (email),
    KEY idx_users_company (company_id),
    KEY idx_users_reset_token (reset_token_hash),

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
    title            VARCHAR(150)  NOT NULL,
    message          TEXT          NOT NULL,
    link_url         VARCHAR(255)  NULL,
    is_read          BOOLEAN       NOT NULL DEFAULT FALSE,
    created_at       TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (notification_id),
    KEY idx_notifications_user_read (user_id, is_read),

    CONSTRAINT fk_notifications_user
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;


-- =============================================================================
-- STARTER DATA
-- =============================================================================

-- Default Admin account (Admins cannot self-register).
--   Email    : admin@example.com
--   Password : Admin@12345
-- CHANGE THIS PASSWORD after the first login. The value below is a BCrypt hash
-- (cost 10, "$2a$" prefix, compatible with jBCrypt), never the plain password.
INSERT INTO users (full_name, email, password_hash, role)
VALUES ('System Administrator',
        'admin@example.com',
        '$2a$10$3z7VsqAxG4XXZdrV4Mr6xOwHiBboGARr1qpTRDNwX6Xlq6FXd4lvW',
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
