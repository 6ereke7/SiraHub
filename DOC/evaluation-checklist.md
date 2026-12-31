# SiraHub evaluation checklist

A walk-through of the main features for the four roles, in the order a real hiring happens. Each line says what to do and what should happen. Install first with [`INSTALL.md`](INSTALL.md).

Use made-up accounts, for example `employer@test.local`, `seeker@test.local` and `hr@test.local`, and any small PDF or Word file as the CV. Use two browsers (or one normal and one private window) to be signed in as two people at once.

## Before starting

- [ ] Tomcat log shows `SiraHub database connection OK`.
- [ ] `http://localhost:8080/SiraHub-1.0-SNAPSHOT/` opens the home page; the language menu switches between English and Amharic.
- [ ] `admin@example.com` can log in with the password set in INSTALL step 6.

## 1. Accounts and access (FR-01 to FR-09)

- [ ] Register an **Employer** (role "Employer", with a company name) and a **Job Seeker**. Each sees a confirmation page.
- [ ] Registering the same email again is refused with a message next to the email field.
- [ ] A wrong password gives one general message; the right one opens the role's own start page.
- [ ] Signed in as the Job Seeker, open `/SiraHub-1.0-SNAPSHOT/admin`: an "access denied" page appears. Signed out, any member page leads to the login page.
- [ ] Log out, press the browser's Back button: the private page does not come back.

## 2. Employer posts a vacancy (FR-20 to FR-25)

- [ ] As the Employer, open the company profile and edit it (industry, city, description).
- [ ] Post a vacancy with a salary range, for example 20,000 to 30,000 ETB, and a deadline in the future. It shows the status **Pending Approval**.
- [ ] The vacancy is **not** yet in the public search on the home page.

## 3. Admin approves it (FR-37 to FR-45)

- [ ] As the Admin, the dashboard shows the figures and one vacancy waiting.
- [ ] Open the vacancy and **Approve** it. (Rejecting requires a reason, which the Employer then sees.)
- [ ] The approval appears under the vacancy history and the Admin activity log.
- [ ] Optional: add a job category; send an announcement to Job Seekers.

## 4. Job Seeker searches and applies (FR-10 to FR-19)

- [ ] On the home page, search by keyword and location; filter by category and employment type.
- [ ] **Salary filter (FR-11):** under the employment types, enter a salary "From" and "To" and press Apply. Only vacancies whose salary range overlaps it are listed; a filter chip shows the range and removes it with one click. Vacancies without a salary are left out while the filter is used.
- [ ] As the Job Seeker, open the vacancy and apply with a cover letter and a CV (PDF, DOC or DOCX up to 5 MB). The application shows **Submitted**.
- [ ] Opening the same vacancy again shows the existing application instead of a second form.
- [ ] A `.txt` file or a file over 5 MB is refused with a clear message.

## 5. Employer reads, HR Manager decides (FR-22, FR-27 to FR-36)

- [ ] As the Employer, Applications lists the new application; the CV opens. There are no buttons to change it (Employers read only).
- [ ] Employer > HR Managers: invite an HR Manager. Without email, the page shows the activation link. Open it in the other browser, choose a password, log in as the HR Manager.
- [ ] As the HR Manager, open the application: **Shortlist** it.
- [ ] **Schedule an interview** a few minutes ahead (online with a link, or in person with a place). The application becomes **Interview Scheduled**; "Selected" is not offered yet.
- [ ] After the interview time, record the **evaluation** (score 1 to 10 and notes), then choose **Selected** (or Rejected, or On Hold).
- [ ] As the Job Seeker, the notifications bell shows each change, and the application shows the final status. The interview appears under Interviews.

## 6. Admin control (FR-38 to FR-44, FR-48)

- [ ] Admin > Users: block the Job Seeker. In the Job Seeker's browser, the next click signs them out, and they cannot log in. Reactivate them.
- [ ] Admin > Companies: suspend the Employer's company. Its vacancies disappear from the public search; the Employer can read but not change anything. Reactivate it.
- [ ] Admin > Reports: choose a date range and download the CSV.
- [ ] Admin > Account activity shows the sign-ins of the test accounts.

## 7. Other features (beyond the requirements)

- [ ] Job Seeker: professional profile with photo (JPEG or PNG, at least 100 px), education, experience, skills.
- [ ] Withdraw an application while it is Submitted or Shortlisted.
- [ ] My Network: send a connection request; the other member accepts; then Messages works between them, including a file.
- [ ] Posts with a photo, likes and comments; Groups; Events.
- [ ] Settings: dark mode, language, two-step login with an authenticator app, signed-in devices.

## What needs a mailbox

Password reset emails, email verification and email change need the mail settings described in INSTALL section 9. Without them those pages say that email is not set up, and the HR invitation link is shown on screen. Everything else in this checklist works without email.
