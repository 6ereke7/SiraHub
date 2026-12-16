# Requirements

**Project:** Online Job Recruitment and Employment Management System
**Stack:** JSP (frontend), Java Servlets (backend), MySQL (database), Apache Tomcat 10.1

## 1. Actors

| Actor | Description | How the account is created |
|---|---|---|
| Admin | Manages users, companies, categories and vacancies, and oversees the system. | Seeded in the database (or created by another Admin). |
| Job Seeker | Searches and applies for jobs and tracks applications. | Self-registration. |
| Employer | Registers a company, posts vacancies and manages HR Managers. | Self-registration. |
| HR Manager | Reviews applications, conducts interviews and makes hiring decisions for one company. | Created by the Employer of that company. |

## 2. Status Definitions

**Application status**

`Submitted → Shortlisted → Interview Scheduled → Selected | Rejected | On Hold`

- `Rejected` can be set at any stage before the final decision.
- `Withdrawn` is set by the Job Seeker (see FR-18).
- `On Hold` can later be changed to `Selected` or `Rejected`.

**Job vacancy status**

`Pending Approval → Open → Closed`

- `Rejected` is set when the Admin declines a vacancy.
- Cancelling a vacancy sets it to `Closed`.
- A vacancy counts as expired once its deadline has passed. This is not a stored status; it is checked against the deadline date.
- Only `Open` vacancies whose deadline has not passed are visible to Job Seekers and accept applications.

**Interview status**

`Scheduled → Completed | Cancelled`

A rescheduled interview stays `Scheduled` with an updated date and time.

## 3. Priority Key

- **Must** – core feature, required for the system to work.
- **Should** – important, implement once all Musts are done.
- **Could** – nice to have, drop first if time runs short.

## 4. Functional Requirements

### 4.1 User Authentication and Account Management

| ID | Requirement | Priority |
|---|---|---|
| FR-01 | The system shall allow visitors to register as a Job Seeker or Employer using a unique email address and a password. | Must |
| FR-02 | The system shall allow registered users to log in with their email and password. | Must |
| FR-03 | The system shall allow users to log out, ending their session so protected pages are no longer accessible. | Must |
| FR-04 | The system shall allow users to reset a forgotten password through a time-limited link sent by email. | Could |
| FR-05 | The system shall assign every user exactly one role: Admin, Job Seeker, Employer or HR Manager. | Must |
| FR-06 | The system shall not allow self-registration as Admin or HR Manager. | Must |
| FR-07 | The system shall allow users to view and update their profile information and change their password. | Must |
| FR-08 | The system shall restrict every page and action to the roles allowed to use it, and deny access otherwise. | Must |
| FR-09 | The system shall prevent deactivated or blocked users from logging in. | Must |

### 4.2 Job Seeker

| ID | Requirement | Priority |
|---|---|---|
| FR-10 | The system shall allow Job Seekers to search open vacancies by keyword (job title or company name). | Must |
| FR-11 | The system shall allow Job Seekers to filter vacancies by category, location, employment type and salary range. | Must |
| FR-12 | The system shall allow Job Seekers to view the full details of a vacancy. | Must |
| FR-13 | The system shall allow Job Seekers to upload, replace and delete their CV. | Should |
| FR-14 | The system shall allow Job Seekers to apply to a vacancy with their CV and a cover letter. A copy of the CV reference is kept with the application. | Must |
| FR-15 | The system shall prevent a Job Seeker from applying more than once to the same vacancy. | Must |
| FR-16 | The system shall only accept applications for vacancies that are `Open` and whose deadline has not passed. | Must |
| FR-17 | The system shall allow Job Seekers to view their submitted applications and the current status of each. | Must |
| FR-18 | The system shall allow Job Seekers to withdraw an application while its status is `Submitted` or `Shortlisted`. | Should |
| FR-19 | The system shall allow Job Seekers to view their scheduled interviews (date, time, mode and location or link). | Must |

### 4.3 Employer

| ID | Requirement | Priority |
|---|---|---|
| FR-20 | The system shall allow Employers to register a company profile (name, description, industry, location, contact details). | Must |
| FR-21 | The system shall allow Employers to edit their company profile. | Should |
| FR-22 | The system shall allow Employers to create, deactivate and reactivate HR Manager accounts belonging to their own company. | Must |
| FR-23 | The system shall allow Employers to post a vacancy (title, description, category, location, employment type, salary range, deadline). A new vacancy starts as `Pending Approval`. | Must |
| FR-24 | The system shall allow Employers to edit their own vacancies. | Must |
| FR-25 | The system shall allow Employers to close or cancel their own vacancies. | Must |
| FR-26 | The system shall treat a vacancy as expired when its deadline passes, hiding it from search results and rejecting new applications. | Should |
| FR-27 | The system shall allow Employers to view (read-only) the applications submitted to their own vacancies. | Must |
| FR-28 | The system shall show Employers statistics for their vacancies (number of vacancies by status and number of applications per vacancy). | Should |

### 4.4 HR Manager

| ID | Requirement | Priority |
|---|---|---|
| FR-29 | The system shall allow HR Managers to view the applications submitted to vacancies of their own company only. | Must |
| FR-30 | The system shall allow HR Managers to review an applicant's profile, CV and cover letter. | Must |
| FR-31 | The system shall allow HR Managers to shortlist an application. | Must |
| FR-32 | The system shall allow HR Managers to reject an application. | Must |
| FR-33 | The system shall allow HR Managers to schedule an interview for a shortlisted candidate (date, time, mode and location or link). | Must |
| FR-34 | The system shall allow HR Managers to reschedule or cancel an interview. | Should |
| FR-35 | The system shall allow HR Managers to record an evaluation score and notes after an interview. | Should |
| FR-36 | The system shall allow HR Managers to record a final decision of `Selected`, `Rejected` or `On Hold` for an interviewed candidate. | Must |

### 4.5 Admin

| ID | Requirement | Priority |
|---|---|---|
| FR-37 | The system shall show the Admin a dashboard with system statistics (users by role, companies, vacancies by status, applications). | Should |
| FR-38 | The system shall allow the Admin to view and search all registered users. | Must |
| FR-39 | The system shall allow the Admin to activate, deactivate or block user accounts. | Must |
| FR-40 | The system shall allow the Admin to change a user's role. | Should |
| FR-41 | The system shall allow the Admin to view registered companies and suspend or reactivate them. | Should |
| FR-42 | The system shall allow the Admin to approve, reject or close vacancies. | Must |
| FR-43 | The system shall allow the Admin to add, edit and delete job categories. A category that is in use cannot be deleted. | Must |
| FR-44 | The system shall record important actions (logins, status changes, account changes) in an activity log that the Admin can view. | Could |
| FR-45 | The system shall allow the Admin to publish announcements that are shown to all users or to a selected role. | Could |

### 4.6 Notifications and Reports

| ID | Requirement | Priority |
|---|---|---|
| FR-46 | The system shall create an in-app notification for the affected user when: an application is submitted, an application status changes, an interview is scheduled, rescheduled or cancelled, a final decision is recorded, or a vacancy is approved or rejected. | Should |
| FR-47 | The system shall allow users to view their notifications, see the unread count and mark notifications as read. | Should |
| FR-48 | The system shall generate reports on vacancies, applications, interviews and hiring decisions, filterable by date range. Admins see all data; Employers see only their own company. | Could |

## 5. Non-Functional Requirements

### 5.1 Security

| ID | Requirement |
|---|---|
| NFR-01 | Passwords shall be stored only as salted hashes (e.g. BCrypt), never as plain text. |
| NFR-02 | All database access shall use parameterized queries (`PreparedStatement`) to prevent SQL injection. |
| NFR-03 | All user-supplied data shall be HTML-escaped when displayed (e.g. `<c:out>`) to prevent cross-site scripting. |
| NFR-04 | All state-changing requests (POST) shall be protected with a CSRF token. |
| NFR-05 | Access control shall be enforced on the server by a filter and by ownership checks. For example, an Employer or HR Manager can only access data of their own company, and a Job Seeker can only access their own applications. |
| NFR-06 | A new session shall be created at login, sessions shall expire after 30 minutes of inactivity, and session cookies shall be marked `HttpOnly`. |
| NFR-07 | Uploaded files shall be limited to PDF, DOC and DOCX, with a maximum size of 5 MB, validated on the server, stored outside the public web folder, and renamed to a generated unique name. |
| NFR-08 | All input shall be validated on the server, regardless of any client-side validation. |
| NFR-09 | Error pages shall not reveal stack traces or internal details to users. |

### 5.2 Performance

| ID | Requirement |
|---|---|
| NFR-10 | Typical pages shall load within 3 seconds under normal load. |
| NFR-11 | The system shall support at least 50 concurrent users. |
| NFR-12 | Lists (vacancies, applications, users) shall be paginated, with no more than 20 records per page. |
| NFR-13 | Columns used in search, filter and join operations shall be indexed in the database. |

### 5.3 Usability

| ID | Requirement |
|---|---|
| NFR-14 | The interface shall have consistent navigation and a layout adapted to each role. |
| NFR-15 | Pages shall be responsive and usable on desktop, tablet and mobile screen widths. |
| NFR-16 | Forms shall show clear, specific error messages next to the invalid fields and keep valid input when validation fails. |
| NFR-17 | After every create, update or delete action, the system shall show a success or failure message. |

### 5.4 Reliability and Data Integrity

| ID | Requirement |
|---|---|
| NFR-18 | The database shall enforce integrity with primary keys, foreign keys, unique constraints (e.g. user email, one application per seeker per vacancy) and NOT NULL constraints. |
| NFR-19 | Operations that change several tables (e.g. submitting an application with its notification) shall run in a database transaction. |
| NFR-20 | Status changes shall follow the transitions defined in Section 2, and invalid transitions shall be rejected. |
| NFR-21 | The system shall support regular database backups and restoring from a backup. |

### 5.5 Maintainability

| ID | Requirement |
|---|---|
| NFR-22 | The code shall be organized in layers: servlets (request handling), DAOs (database access), models (data classes) and JSPs (presentation only). |
| NFR-23 | JSP pages shall not contain SQL or business logic. They shall use EL and JSTL for display. |
| NFR-24 | The project shall be built with Maven and use a consistent naming convention. |
| NFR-25 | Database settings (URL, user, password) shall be kept in a configuration file or environment variables, not hard-coded in source files. |

### 5.6 Compatibility and Portability

| ID | Requirement |
|---|---|
| NFR-26 | The system shall work in the latest versions of Chrome, Firefox and Edge. |
| NFR-27 | The system shall run on JDK 21, Apache Tomcat 10.1 and MySQL 8 on Windows and Linux. |
| NFR-28 | Pages and the database shall use UTF-8 encoding so that non-Latin text (e.g. Amharic) is stored and displayed correctly. |

### 5.7 Auditability and Data Retention

| ID | Requirement |
|---|---|
| NFR-29 | Records shall store creation and last-update timestamps. |
| NFR-30 | Users, companies, vacancies and applications shall not be physically deleted. They shall be blocked, deactivated, suspended, closed or withdrawn instead, so the hiring history is preserved. |

## 6. Constraints and Assumptions

**Constraints**

- The frontend shall be implemented with JSP, HTML, CSS and JavaScript, and the backend with Java Servlets (no Spring).
- The database shall be MySQL, accessed through JDBC.
- The application shall be packaged as a `.war` file and deployed on Apache Tomcat.

**Assumptions**

- Each HR Manager belongs to exactly one company, and each Employer account owns exactly one company.
- Employers have read-only access to applications. Shortlisting, interviews and decisions are made by HR Managers only.
- Notifications are in-app only. Email is used only for password reset (FR-04), if implemented.
- A Job Seeker has one current CV, stored in their seeker profile. Its file reference is copied into each application, so replacing the CV later does not change earlier applications.
- A Job Seeker can have only one application per vacancy, even if the earlier one was withdrawn.
