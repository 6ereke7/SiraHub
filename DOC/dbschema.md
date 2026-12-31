# Database Schema

**Project:** Online Job Recruitment and Employment Management System
**Database:** MySQL 8.0.16 or later (character set `utf8mb4`, collation `utf8mb4_unicode_ci`)

> **Note:** this document describes the 8 core tables of the first version. The current `db/schema.sql` has 34 tables: these 8 and 26 more added by migrations 001 to 010 (profiles, network and messages, posts, settings, groups and events, Admin history, account security, the account activity log and Admin announcements). `db/schema.sql` and the comments in `db/migrations` describe them; `DOC/setup-database.md` lists the migrations.

The first version had 8 tables. All four roles (Admin, Job Seeker, Employer, HR Manager) share one `users` table for accounts. Job Seekers have an extra row in `seeker_profiles`. Each user belongs to at most one company.

| No. | Table | Purpose |
|---|---|---|
| 1 | `companies` | Company information |
| 2 | `users` | All accounts and their roles |
| 3 | `seeker_profiles` | Extra profile data that only Job Seekers have |
| 4 | `job_categories` | Categories used to classify vacancies |
| 5 | `jobs` | Vacancies posted by companies |
| 6 | `applications` | Applications by job seekers and their recruitment status |
| 7 | `interviews` | Interview scheduling and evaluation |
| 8 | `notifications` | In-app notifications for all users |

**Key:** PK = primary key, FK = foreign key, UQ = unique, NN = not null.

## Delete rules

Hiring data is never physically deleted. Users are blocked or deactivated, companies are suspended, vacancies are closed, and applications are withdrawn or rejected. For this reason, every foreign key uses `ON DELETE RESTRICT` (the database refuses to delete a row that is still referenced), with one exception: `seeker_profiles.user_id` uses `ON DELETE CASCADE`, because a profile has no meaning without its user.

---

## 1. companies

Stores the companies registered by Employers. A company is suspended instead of deleted, so its users and jobs keep their references.

| Column | Type | Constraints | Notes |
|---|---|---|---|
| `company_id` | INT | PK, auto increment | |
| `company_name` | VARCHAR(150) | NN | |
| `industry` | VARCHAR(100) | | |
| `description` | TEXT | | |
| `website` | VARCHAR(255) | | |
| `email` | VARCHAR(100) | | Company contact email |
| `phone` | VARCHAR(20) | | |
| `address` | VARCHAR(255) | | |
| `city` | VARCHAR(100) | | |
| `logo_path` | VARCHAR(255) | | Path of the uploaded logo file |
| `status` | ENUM('Active', 'Suspended') | NN, default `Active` | Set by the Admin (FR-41) |
| `created_at` | TIMESTAMP | NN, default current time | |
| `updated_at` | TIMESTAMP | NN, default current time, updates on change | |

---

## 2. users

Stores every account. The `role` column decides what the user can do. Admin, Job Seeker, Employer and HR Manager are all rows in this table, and it holds only the fields every role has.

| Column | Type | Constraints | Notes |
|---|---|---|---|
| `user_id` | INT | PK, auto increment | |
| `company_id` | INT | FK → `companies`, NULL allowed | Filled for Employer and HR Manager. NULL for Admin and Job Seeker. |
| `full_name` | VARCHAR(100) | NN | |
| `email` | VARCHAR(100) | NN, UQ | Used for login |
| `password_hash` | VARCHAR(255) | NN | BCrypt hash, never plain text |
| `phone` | VARCHAR(20) | | |
| `role` | ENUM('Admin', 'Job Seeker', 'Employer', 'HR Manager') | NN | |
| `account_status` | ENUM('Active', 'Inactive', 'Blocked') | NN, default `Active` | Only `Active` users can log in (FR-09) |
| `reset_token_hash` | VARCHAR(64) | | Optional, only for password reset (FR-04). Stores a hash of the token, not the token. |
| `reset_expires` | DATETIME | | Optional, expiry time of the reset token |
| `created_at` | TIMESTAMP | NN, default current time | |
| `updated_at` | TIMESTAMP | NN, default current time, updates on change | |

**Rules to enforce in the servlets:** only Job Seekers and Employers can self-register, HR Managers are created by an Employer of the same company, and Admins are added directly in the database.

---

## 3. seeker_profiles

Stores the profile data that only Job Seekers have. One row exists per Job Seeker, created in the same transaction as the account at registration.

| Column | Type | Constraints | Notes |
|---|---|---|---|
| `user_id` | INT | PK, FK → `users`, delete cascades | One profile per Job Seeker |
| `education` | VARCHAR(100) | | |
| `skills` | TEXT | | |
| `experience_years` | INT | NN, default 0, must be 0 or more | |
| `resume_path` | VARCHAR(255) | | The seeker's current CV file |
| `updated_at` | TIMESTAMP | NN, default current time, updates on change | |

---

## 4. job_categories

Stores the categories that the Admin manages and that Job Seekers use as a search filter.

| Column | Type | Constraints | Notes |
|---|---|---|---|
| `category_id` | INT | PK, auto increment | |
| `category_name` | VARCHAR(100) | NN, UQ | |
| `description` | TEXT | | |

A category that is used by a job cannot be deleted (FR-43). The `RESTRICT` rule enforces this automatically.

---

## 5. jobs

Stores vacancies. A new vacancy starts as `Pending Approval` and becomes visible only after the Admin approves it.

| Column | Type | Constraints | Notes |
|---|---|---|---|
| `job_id` | INT | PK, auto increment | |
| `company_id` | INT | FK → `companies`, NN | Company that owns the vacancy |
| `posted_by` | INT | FK → `users`, NN | Employer who created it |
| `category_id` | INT | FK → `job_categories` | |
| `job_title` | VARCHAR(150) | NN | |
| `job_description` | TEXT | NN | |
| `requirements` | TEXT | | |
| `responsibilities` | TEXT | | |
| `employment_type` | ENUM('Full-time', 'Part-time', 'Contract', 'Internship') | NN | |
| `experience_required` | VARCHAR(100) | | |
| `education_required` | VARCHAR(100) | | |
| `salary_min` | DECIMAL(10,2) | | |
| `salary_max` | DECIMAL(10,2) | | Must be at least `salary_min` when both are set |
| `location` | VARCHAR(150) | | |
| `deadline` | DATE | NN | |
| `openings` | INT | NN, default 1, must be 1 or more | Number of positions to fill |
| `status` | ENUM('Pending Approval', 'Open', 'Closed', 'Rejected') | NN, default `Pending Approval` | |
| `created_at` | TIMESTAMP | NN, default current time | |
| `updated_at` | TIMESTAMP | NN, default current time, updates on change | |

**Indexes:** `status`, `category_id`, `location`, `deadline`.

**Notes:**

- Cancelling a vacancy sets it to `Closed`.
- There is no `Expired` status. A vacancy counts as expired when `deadline` is before today, and that check is done when listing jobs and accepting applications.

---

## 6. applications

Stores one application per job seeker per vacancy, together with its current recruitment status. This is the single place where the status and the final decision are kept.

| Column | Type | Constraints | Notes |
|---|---|---|---|
| `application_id` | INT | PK, auto increment | |
| `job_id` | INT | FK → `jobs`, NN | |
| `seeker_id` | INT | FK → `users`, NN | The Job Seeker who applied |
| `resume_path` | VARCHAR(255) | | Copy of the seeker's CV path at the time of applying |
| `cover_letter` | TEXT | | |
| `status` | ENUM('Submitted', 'Shortlisted', 'Interview Scheduled', 'Selected', 'Rejected', 'On Hold', 'Withdrawn') | NN, default `Submitted` | |
| `applied_at` | TIMESTAMP | NN, default current time | |
| `updated_at` | TIMESTAMP | NN, default current time, updates on change | |

**Unique constraint:** (`job_id`, `seeker_id`) prevents a second application for the same vacancy (FR-15).

**Index:** `status`.

---

## 7. interviews

Stores interview scheduling and the evaluation after the interview. An application can have more than one interview row, for example after one was cancelled. The final decision is not stored here. It goes into `applications.status`.

| Column | Type | Constraints | Notes |
|---|---|---|---|
| `interview_id` | INT | PK, auto increment | |
| `application_id` | INT | FK → `applications`, NN | |
| `hr_manager_id` | INT | FK → `users`, NN | HR Manager who scheduled it |
| `interview_at` | DATETIME | NN | Date and time together |
| `interview_mode` | ENUM('Online', 'In-person', 'Phone') | NN, default `Online` | |
| `location` | VARCHAR(255) | | For in-person interviews |
| `meeting_link` | VARCHAR(255) | | For online interviews |
| `interview_status` | ENUM('Scheduled', 'Completed', 'Cancelled') | NN, default `Scheduled` | Rescheduling only changes `interview_at` |
| `evaluation_score` | INT | Must be between 1 and 10 when set | Filled after the interview |
| `evaluation_notes` | TEXT | | Filled after the interview |
| `created_at` | TIMESTAMP | NN, default current time | |
| `updated_at` | TIMESTAMP | NN, default current time, updates on change | |

**Index:** `interview_at`.

---

## 8. notifications

Stores in-app notifications for any user (status changes, interview schedules, vacancy approvals).

| Column | Type | Constraints | Notes |
|---|---|---|---|
| `notification_id` | INT | PK, auto increment | |
| `user_id` | INT | FK → `users`, NN | Receiver |
| `title` | VARCHAR(150) | NN | |
| `message` | TEXT | NN | |
| `link_url` | VARCHAR(255) | | Page that opens when the notification is clicked |
| `is_read` | BOOLEAN | NN, default false | |
| `created_at` | TIMESTAMP | NN, default current time | |

**Index:** (`user_id`, `is_read`).

---

## Relationships

| Relationship | Meaning |
|---|---|
| `companies` 1 → many `users` | A company has one Employer and several HR Managers. |
| `users` 1 → 0 or 1 `seeker_profiles` | Each Job Seeker has one profile. Other roles have none. |
| `companies` 1 → many `jobs` | A company owns many vacancies. |
| `users` 1 → many `jobs` | An Employer posts many vacancies (`posted_by`). |
| `job_categories` 1 → many `jobs` | A category groups many vacancies. |
| `jobs` 1 → many `applications` | A vacancy receives many applications. |
| `users` 1 → many `applications` | A Job Seeker submits many applications. |
| `applications` 1 → many `interviews` | An application can have more than one interview. |
| `users` 1 → many `interviews` | An HR Manager conducts many interviews. |
| `users` 1 → many `notifications` | A user receives many notifications. |

## Not covered by the tables

- **Activity log (FR-44)** and **announcements (FR-45)** are Could requirements with no table yet. Add an `activity_logs` table if you implement the log. Announcements can be sent as one `notifications` row per user.
- **Reports (FR-48)** and **statistics (FR-28, FR-37)** need no table because they are calculated from the existing tables.
- **Status history** is not kept. Only the latest status of an application is stored.
- **MySQL cannot check roles in foreign keys**, so the servlets must verify that `posted_by` is an Employer, `hr_manager_id` is an HR Manager, `seeker_id` is a Job Seeker, and that a `seeker_profiles` row exists only for Job Seekers.
