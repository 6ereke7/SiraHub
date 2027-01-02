-- SiraHub demo seed
-- Resets sirahub_db data and inserts demo rows that cover the app's main features.
--
-- Run after schema:
--   docker exec -i sirahub-db mysql -uroot -p"$MYSQL_ROOT_PASSWORD" < db/seed.sql
-- or locally:
--   mysql -u root -p < db/seed.sql
--
-- DEMO ONLY. This wipes existing data in sirahub_db.
-- Demo password for all usable accounts below: Demo@12345

USE sirahub_db;
SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

DELETE FROM account_events;
DELETE FROM user_sessions;
DELETE FROM user_recovery_codes;
DELETE FROM event_attendees;
DELETE FROM events;
DELETE FROM group_members;
DELETE FROM member_groups;
DELETE FROM post_comments;
DELETE FROM post_likes;
DELETE FROM post_impressions;
DELETE FROM posts;
DELETE FROM messages;
DELETE FROM connections;
DELETE FROM member_follows;
DELETE FROM company_follows;
DELETE FROM notification_settings;
DELETE FROM notifications;
DELETE FROM announcements;
DELETE FROM admin_actions;
DELETE FROM vacancy_reviews;
DELETE FROM interviews;
DELETE FROM applications;
DELETE FROM jobs;
DELETE FROM profile_items;
DELETE FROM profile_links;
DELETE FROM profile_experience;
DELETE FROM profile_education;
DELETE FROM seeker_profiles;
DELETE FROM user_settings;
DELETE FROM profile_views;
DELETE FROM search_appearances;
DELETE FROM job_categories;
DELETE FROM users;
DELETE FROM companies;

SET FOREIGN_KEY_CHECKS = 1;
START TRANSACTION;

-- Password for all demo accounts: Demo@12345
SET @pw := '$2a$10$6sPMBSt9TdNNx0SaJh9hfuPBDxa/TeA7jkjEASU9r4O9FsPcAN3uG';

INSERT INTO companies (company_id, company_name, industry, description, website, email, phone, address, city, logo_path, status, created_at, updated_at) VALUES
(1, 'Blue Nile Tech', 'Information Technology', 'Addis Ababa software company building products for African businesses.', 'https://blueniletech.example', 'contact@blueniletech.example', '+251-11-555-0101', 'Bole Road, Atlas Building', 'Addis Ababa', NULL, 'Active', NOW() - INTERVAL 120 DAY, NOW() - INTERVAL 2 DAY),
(2, 'EthioHealth Partners', 'Healthcare', 'Private healthcare network focused on quality care and community outreach.', 'https://ethiohealth.example', 'hr@ethiohealth.example', '+251-11-555-0202', 'Kazanchis, Health Plaza', 'Addis Ababa', NULL, 'Active', NOW() - INTERVAL 90 DAY, NOW() - INTERVAL 5 DAY),
(3, 'Rift Valley Logistics', 'Construction', 'Logistics and construction support company (suspended for demo).', 'https://riftvalley.example', 'info@riftvalley.example', '+251-11-555-0303', 'Industrial Zone', 'Adama', NULL, 'Suspended', NOW() - INTERVAL 60 DAY, NOW() - INTERVAL 10 DAY);

INSERT INTO users (user_id, company_id, full_name, email, email_verified_at, password_hash, phone, role, account_status, hibernated_at, closed_at, reset_token_hash, reset_expires, verify_token_hash, verify_expires, pending_email, email_token_hash, email_token_expires, totp_secret, totp_enabled_at, totp_last_step, created_at, updated_at) VALUES
(1, NULL, 'System Administrator', 'admin@sirahub.local', NOW() - INTERVAL 120 DAY, @pw, '+251-11-000-0001', 'Admin', 'Active', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NOW() - INTERVAL 120 DAY, NOW()),
(2, 1, 'Dawit Bekele', 'employer.blue@demo.test', NOW() - INTERVAL 100 DAY, @pw, '+251-91-100-0002', 'Employer', 'Active', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NOW() - INTERVAL 100 DAY, NOW() - INTERVAL 1 DAY),
(3, 1, 'Hanna Tesfaye', 'hr.blue@demo.test', NOW() - INTERVAL 95 DAY, @pw, '+251-91-100-0003', 'HR Manager', 'Active', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NOW() - INTERVAL 95 DAY, NOW() - INTERVAL 1 DAY),
(4, 2, 'Samuel Girma', 'employer.health@demo.test', NOW() - INTERVAL 80 DAY, @pw, '+251-91-100-0004', 'Employer', 'Active', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NOW() - INTERVAL 80 DAY, NOW() - INTERVAL 2 DAY),
(5, NULL, 'Abel Mekonnen', 'seeker.abel@demo.test', NOW() - INTERVAL 70 DAY, @pw, '+251-91-100-0005', 'Job Seeker', 'Active', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NOW() - INTERVAL 70 DAY, NOW() - INTERVAL 1 HOUR),
(6, NULL, 'Sara Alemu', 'seeker.sara@demo.test', NOW() - INTERVAL 60 DAY, @pw, '+251-91-100-0006', 'Job Seeker', 'Active', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NOW() - INTERVAL 60 DAY, NOW() - INTERVAL 2 HOUR),
(7, NULL, 'Liya Kebede', 'seeker.liya@demo.test', NULL, @pw, '+251-91-100-0007', 'Job Seeker', 'Blocked', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NOW() - INTERVAL 50 DAY, NOW() - INTERVAL 20 DAY),
(8, NULL, 'Meron Tadesse', 'seeker.meron@demo.test', NOW() - INTERVAL 40 DAY, @pw, '+251-91-100-0008', 'Job Seeker', 'Inactive', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NOW() - INTERVAL 40 DAY, NOW() - INTERVAL 15 DAY),
(9, 3, 'Yonas Haile', 'employer.rift@demo.test', NOW() - INTERVAL 55 DAY, @pw, '+251-91-100-0009', 'Employer', 'Active', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NOW() - INTERVAL 55 DAY, NOW() - INTERVAL 10 DAY),
(10, 2, 'Rahel Worku', 'hr.health@demo.test', NOW() - INTERVAL 75 DAY, @pw, '+251-91-100-0010', 'HR Manager', 'Active', NOW() - INTERVAL 3 DAY, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NOW() - INTERVAL 75 DAY, NOW() - INTERVAL 3 DAY);

INSERT INTO seeker_profiles (user_id, headline, about, location, photo_path, cover_path, open_to_work, open_roles, open_locations, open_workplaces, open_audience, education, skills, experience_years, resume_path, updated_at) VALUES
(5, 'Junior Java Developer', 'Computer science graduate focused on backend development with Java, SQL, and web applications. I enjoy building useful products for local communities.', 'Addis Ababa', 'demo-abel-photo.jpg', 'demo-abel-cover.jpg', 1, 'Java Developer, Backend Developer', 'Addis Ababa, Remote', 'On-site,Hybrid,Remote', 'Recruiters', 'BSc Computer Science', 'Java,SQL,JSP,Servlets,Git,HTML,CSS', 2, 'demo-abel-cv.pdf', NOW() - INTERVAL 1 DAY),
(6, 'Marketing Assistant', 'Business graduate with internship experience in digital marketing and content planning.', 'Addis Ababa', NULL, NULL, 1, 'Marketing Assistant', 'Addis Ababa', 'On-site,Hybrid', 'Everyone', 'BA Marketing Management', 'Communication,Social Media,Canva,Excel', 1, 'demo-sara-cv.pdf', NOW() - INTERVAL 2 DAY),
(7, 'Customer Support Representative', 'Blocked demo account.', 'Adama', NULL, NULL, 0, NULL, NULL, NULL, 'Recruiters', 'Diploma', 'Customer Service', 1, NULL, NOW() - INTERVAL 20 DAY),
(8, 'Administrative Assistant', 'Inactive demo account.', 'Bahir Dar', NULL, NULL, 0, NULL, NULL, NULL, 'Recruiters', 'BA Management', 'Office Administration', 3, 'demo-meron-cv.pdf', NOW() - INTERVAL 15 DAY);

INSERT INTO profile_education (education_id, user_id, institution, degree, field_of_study, start_year, end_year, description, created_at, updated_at) VALUES
(1, 5, 'Addis Ababa University', 'BSc', 'Computer Science', 2020, 2024, 'Focused on software engineering and databases.', NOW() - INTERVAL 400 DAY, NOW() - INTERVAL 300 DAY),
(2, 5, 'SiraHub Learning', 'Certificate', 'Web Development', 2025, NULL, 'Currently studying advanced Java web development.', NOW() - INTERVAL 30 DAY, NOW() - INTERVAL 2 DAY),
(3, 6, 'Unity University', 'BA', 'Marketing Management', 2019, 2023, 'Graduated with honors.', NOW() - INTERVAL 500 DAY, NOW() - INTERVAL 400 DAY);

INSERT INTO profile_experience (experience_id, user_id, job_title, organization, employment_type, location, start_date, end_date, description, created_at, updated_at) VALUES
(1, 5, 'Software Intern', 'Blue Nile Tech', 'Internship', 'Addis Ababa', '2024-01-01', '2024-06-01', 'Built JSP pages and helped test recruitment features.', NOW() - INTERVAL 300 DAY, NOW() - INTERVAL 200 DAY),
(2, 5, 'Junior Developer', 'Freelance', 'Freelance', 'Remote', '2025-01-01', NULL, 'Developing small business web systems.', NOW() - INTERVAL 100 DAY, NOW() - INTERVAL 1 DAY),
(3, 6, 'Marketing Intern', 'EthioHealth Partners', 'Internship', 'Addis Ababa', '2023-07-01', '2023-12-01', 'Supported social media campaigns and event promotion.', NOW() - INTERVAL 200 DAY, NOW() - INTERVAL 150 DAY);

INSERT INTO profile_links (link_id, user_id, link_type, url, created_at) VALUES
(1, 5, 'GitHub', 'https://github.com/abel-demo', NOW() - INTERVAL 60 DAY),
(2, 5, 'LinkedIn', 'https://linkedin.com/in/abel-demo', NOW() - INTERVAL 60 DAY),
(3, 5, 'Portfolio', 'https://abel-demo.example.com', NOW() - INTERVAL 60 DAY),
(4, 6, 'LinkedIn', 'https://linkedin.com/in/sara-demo', NOW() - INTERVAL 50 DAY);

INSERT INTO profile_items (item_id, user_id, kind, title, detail, start_date, end_date, url, description, created_at, updated_at) VALUES
(1, 5, 'Project', 'SiraHub Demo', 'Personal Project', '2026-01-01', NULL, 'https://github.com/abel-demo/sirahub', 'Job recruitment platform built with JSP/Servlets and MySQL.', NOW() - INTERVAL 20 DAY, NOW() - INTERVAL 20 DAY),
(2, 5, 'Certification', 'Java Fundamentals', 'Online Academy', '2025-06-01', NULL, 'https://example.com/cert/java', 'Core Java and OOP certification.', NOW() - INTERVAL 100 DAY, NOW() - INTERVAL 100 DAY),
(3, 5, 'Language', 'Amharic', 'Native speaker', NULL, NULL, NULL, 'Native proficiency.', NOW() - INTERVAL 100 DAY, NOW() - INTERVAL 100 DAY),
(4, 5, 'Honor', 'Dean''s List', 'Addis Ababa University', '2023-09-01', NULL, NULL, 'Recognized for academic performance.', NOW() - INTERVAL 300 DAY, NOW() - INTERVAL 300 DAY),
(5, 6, 'Influence', 'Campus Marketing Volunteer', 'Unity University', '2022-05-01', '2022-09-01', NULL, 'Organized student outreach events.', NOW() - INTERVAL 400 DAY, NOW() - INTERVAL 400 DAY);
INSERT INTO job_categories (category_id, category_name, description) VALUES
(1, 'Information Technology',  'Software, networks, data and IT support'),
(2, 'Engineering',             'Civil, electrical, mechanical and other engineering'),
(3, 'Healthcare',              'Medical, nursing, pharmacy and public health'),
(4, 'Education',               'Teaching, training and academic positions'),
(5, 'Finance and Accounting',  'Accounting, auditing, banking and insurance'),
(6, 'Sales and Marketing',     'Sales, marketing, advertising and customer growth'),
(7, 'Administration',          'Office management, secretarial and clerical work'),
(8, 'Hospitality and Tourism', 'Hotels, restaurants, travel and tourism'),
(9, 'Agriculture',             'Farming, agribusiness and food production'),
(10, 'Construction',           'Building, site management and skilled trades'),
(11, 'Other',                  'Positions that fit no other category');

INSERT INTO jobs (job_id, company_id, posted_by, category_id, job_title, job_description, requirements, responsibilities, employment_type, experience_required, education_required, salary_min, salary_max, location, deadline, openings, status, created_at, updated_at) VALUES
(1, 1, 2, 1, 'Junior Java Developer', 'Build and maintain Java web features for SiraHub clients.', 'Java, SQL, basic web development', 'Develop servlets/JSP pages, fix bugs, write clean code.', 'Full-time', '0-2 years', 'BSc Computer Science or related', 15000.00, 25000.00, 'Addis Ababa', CURRENT_DATE + INTERVAL 30 DAY, 2, 'Open', NOW() - INTERVAL 20 DAY, NOW() - INTERVAL 3 DAY),
(2, 1, 3, 1, 'QA Tester', 'Test web applications and report defects.', 'Attention to detail, basic SQL', 'Write test cases, run regression tests, report bugs.', 'Contract', '1-3 years', 'Diploma or BSc', 12000.00, 18000.00, 'Addis Ababa', CURRENT_DATE + INTERVAL 15 DAY, 1, 'Pending Approval', NOW() - INTERVAL 2 DAY, NOW() - INTERVAL 2 DAY),
(3, 1, 2, 7, 'Office Administrator', 'Manage office operations and schedules.', 'Communication, organization', 'Coordinate meetings, handle records, support staff.', 'Full-time', '2+ years', 'BA Management', 10000.00, 15000.00, 'Addis Ababa', CURRENT_DATE + INTERVAL 10 DAY, 1, 'Closed', NOW() - INTERVAL 40 DAY, NOW() - INTERVAL 5 DAY),
(4, 2, 4, 3, 'Nurse', 'Provide patient care at our Addis Ababa clinic.', 'Nursing license, patient care', 'Assess patients, administer medication, keep records.', 'Full-time', '1+ years', 'BSc Nursing', 18000.00, 28000.00, 'Addis Ababa', CURRENT_DATE + INTERVAL 25 DAY, 3, 'Open', NOW() - INTERVAL 10 DAY, NOW() - INTERVAL 1 DAY),
(5, 2, 4, 6, 'Marketing Officer', 'Plan and run health outreach campaigns.', 'Marketing experience, social media', 'Create campaigns, manage content, report performance.', 'Part-time', '1-2 years', 'BA Marketing', 9000.00, 14000.00, 'Addis Ababa', CURRENT_DATE + INTERVAL 20 DAY, 1, 'Rejected', NOW() - INTERVAL 12 DAY, NOW() - INTERVAL 7 DAY),
(6, 1, 2, 1, 'Frontend Intern', 'Internship for frontend web development.', 'HTML, CSS, JavaScript basics', 'Assist UI implementation and testing.', 'Internship', 'No experience', 'Student/Graduate', 5000.00, 8000.00, 'Addis Ababa', CURRENT_DATE - INTERVAL 5 DAY, 1, 'Open', NOW() - INTERVAL 35 DAY, NOW() - INTERVAL 35 DAY),
(7, 3, 9, 10, 'Site Supervisor', 'Supervise construction site operations.', 'Construction supervision', 'Manage workers, ensure safety, report progress.', 'Full-time', '3+ years', 'Diploma in Construction', 20000.00, 30000.00, 'Adama', CURRENT_DATE + INTERVAL 20 DAY, 1, 'Open', NOW() - INTERVAL 15 DAY, NOW() - INTERVAL 10 DAY);

INSERT INTO applications (application_id, job_id, seeker_id, resume_path, cover_letter, status, applied_at, updated_at) VALUES
(1, 1, 5, 'demo-abel-cv.pdf', 'I am excited to apply for the Junior Java Developer role. I have built JSP/Servlet projects and enjoy backend work.', 'Interview Scheduled', NOW() - INTERVAL 12 DAY, NOW() - INTERVAL 2 DAY),
(2, 1, 6, 'demo-sara-cv.pdf', 'I am applying to learn and grow in a tech environment.', 'Submitted', NOW() - INTERVAL 4 DAY, NOW() - INTERVAL 4 DAY),
(3, 4, 5, 'demo-abel-cv.pdf', 'I would like to contribute to your digital systems team.', 'Rejected', NOW() - INTERVAL 9 DAY, NOW() - INTERVAL 3 DAY),
(4, 4, 6, 'demo-sara-cv.pdf', 'I have communication and outreach experience suitable for this role.', 'Shortlisted', NOW() - INTERVAL 8 DAY, NOW() - INTERVAL 2 DAY),
(5, 3, 8, 'demo-meron-cv.pdf', 'My administration experience matches this position.', 'Selected', NOW() - INTERVAL 30 DAY, NOW() - INTERVAL 20 DAY),
(6, 1, 8, 'demo-meron-cv.pdf', 'I can bring strong organization skills.', 'Withdrawn', NOW() - INTERVAL 18 DAY, NOW() - INTERVAL 16 DAY),
(7, 4, 8, 'demo-meron-cv.pdf', 'I am interested in this opening.', 'On Hold', NOW() - INTERVAL 15 DAY, NOW() - INTERVAL 6 DAY);

INSERT INTO interviews (interview_id, application_id, hr_manager_id, interview_at, interview_mode, location, meeting_link, interview_status, evaluation_score, evaluation_notes, created_at, updated_at) VALUES
(1, 1, 3, NOW() + INTERVAL 2 DAY, 'Online', NULL, 'https://meet.example.com/sirahub-abel', 'Scheduled', NULL, NULL, NOW() - INTERVAL 2 DAY, NOW() - INTERVAL 2 DAY),
(2, 4, 3, NOW() - INTERVAL 3 DAY, 'In-person', 'Blue Nile Tech Office, Bole Road', NULL, 'Completed', 8, 'Strong communication and good attitude. Recommended for next step.', NOW() - INTERVAL 6 DAY, NOW() - INTERVAL 3 DAY),
(3, 3, 3, NOW() - INTERVAL 7 DAY, 'Phone', NULL, NULL, 'Cancelled', NULL, 'Candidate unavailable; cancelled by HR.', NOW() - INTERVAL 8 DAY, NOW() - INTERVAL 7 DAY);

INSERT INTO vacancy_reviews (review_id, job_id, job_title, company_id, company_name, submitted_at, reviewed_at, admin_id, admin_name, decision, note) VALUES
(1, 1, 'Junior Java Developer', 1, 'Blue Nile Tech', NOW() - INTERVAL 20 DAY, NOW() - INTERVAL 19 DAY, 1, 'System Administrator', 'Approved', 'Vacancy meets posting guidelines.'),
(2, 5, 'Marketing Officer', 2, 'EthioHealth Partners', NOW() - INTERVAL 12 DAY, NOW() - INTERVAL 7 DAY, 1, 'System Administrator', 'Rejected', 'Please clarify salary range and responsibilities.'),
(3, 3, 'Office Administrator', 1, 'Blue Nile Tech', NOW() - INTERVAL 40 DAY, NOW() - INTERVAL 39 DAY, 1, 'System Administrator', 'Approved', 'Approved for publication.');

INSERT INTO admin_actions (action_id, admin_id, admin_name, action, target_type, target_id, target_label, detail, created_at) VALUES
(1, 1, 'System Administrator', 'vacancy.approve', 'Vacancy', 1, 'Junior Java Developer', 'Approved vacancy for Blue Nile Tech.', NOW() - INTERVAL 19 DAY),
(2, 1, 'System Administrator', 'vacancy.reject', 'Vacancy', 5, 'Marketing Officer', 'Rejected: missing clear responsibilities.', NOW() - INTERVAL 7 DAY),
(3, 1, 'System Administrator', 'user.block', 'User', 7, 'Liya Kebede', 'Blocked for demo (policy violation example).', NOW() - INTERVAL 20 DAY),
(4, 1, 'System Administrator', 'company.suspend', 'Company', 3, 'Rift Valley Logistics', 'Suspended for demo.', NOW() - INTERVAL 10 DAY),
(5, 1, 'System Administrator', 'category.edit', 'Category', 1, 'Information Technology', 'Updated category description.', NOW() - INTERVAL 30 DAY);
INSERT INTO connections (connection_id, requester_id, addressee_id, status, created_at, accepted_at) VALUES
(1, 5, 6, 'Accepted', NOW() - INTERVAL 15 DAY, NOW() - INTERVAL 14 DAY),
(2, 7, 5, 'Pending', NOW() - INTERVAL 5 DAY, NULL),
(3, 2, 4, 'Accepted', NOW() - INTERVAL 25 DAY, NOW() - INTERVAL 24 DAY);

INSERT INTO member_follows (follower_id, followee_id, created_at) VALUES
(6, 5, NOW() - INTERVAL 10 DAY),
(5, 2, NOW() - INTERVAL 9 DAY);

INSERT INTO company_follows (user_id, company_id, created_at) VALUES
(5, 1, NOW() - INTERVAL 12 DAY),
(6, 1, NOW() - INTERVAL 11 DAY),
(5, 2, NOW() - INTERVAL 8 DAY);

INSERT INTO messages (message_id, sender_id, recipient_id, body, attachment_path, attachment_name, attachment_type, attachment_size, created_at, read_at) VALUES
(1, 5, 6, 'Hi Sara, did you apply for the Java role at Blue Nile Tech?', NULL, NULL, NULL, NULL, NOW() - INTERVAL 3 DAY, NOW() - INTERVAL 3 DAY + INTERVAL 10 MINUTE),
(2, 6, 5, 'Yes! I submitted my application yesterday.', NULL, NULL, NULL, NULL, NOW() - INTERVAL 3 DAY + INTERVAL 15 MINUTE, NOW() - INTERVAL 3 DAY + INTERVAL 20 MINUTE),
(3, 5, 6, 'Great. I can share my CV format.', 'demo-cv.png', 'cv-format.png', 'Image', 24576, NOW() - INTERVAL 2 DAY, NULL),
(4, 2, 4, 'Welcome to SiraHub. Let us connect.', NULL, NULL, NULL, NULL, NOW() - INTERVAL 24 DAY, NOW() - INTERVAL 24 DAY);

INSERT INTO member_groups (group_id, owner_id, name, description, rules, privacy, created_at) VALUES
(1, 2, 'Addis Tech Jobs', 'A public group for tech job seekers and employers in Addis Ababa.', 'Be respectful. No spam. Share relevant opportunities.', 'Public', NOW() - INTERVAL 30 DAY),
(2, 5, 'Java Learners Ethiopia', 'Private study group for Java learners.', 'Share resources and help each other.', 'Private', NOW() - INTERVAL 20 DAY);

INSERT INTO group_members (group_id, user_id, role, status, requested_at, joined_at) VALUES
(1, 2, 'Owner', 'Member', NOW() - INTERVAL 30 DAY, NOW() - INTERVAL 30 DAY),
(1, 3, 'Admin', 'Member', NOW() - INTERVAL 29 DAY, NOW() - INTERVAL 29 DAY),
(1, 5, 'Member', 'Member', NOW() - INTERVAL 25 DAY, NOW() - INTERVAL 25 DAY),
(1, 6, 'Member', 'Member', NOW() - INTERVAL 24 DAY, NOW() - INTERVAL 24 DAY),
(2, 5, 'Owner', 'Member', NOW() - INTERVAL 20 DAY, NOW() - INTERVAL 20 DAY),
(2, 6, 'Member', 'Member', NOW() - INTERVAL 19 DAY, NOW() - INTERVAL 19 DAY),
(2, 8, 'Member', 'Requested', NOW() - INTERVAL 2 DAY, NULL);

INSERT INTO posts (post_id, user_id, kind, title, body, media_type, media_path, group_id, repost_of, created_at) VALUES
(1, 5, 'Update', NULL, 'Excited to apply for Java developer roles in Addis Ababa! #Java #SiraHub', NULL, NULL, NULL, NULL, NOW() - INTERVAL 6 DAY),
(2, 2, 'Article', 'How we interview junior developers', 'At Blue Nile Tech we look for learning mindset, fundamentals, and clear communication.', NULL, NULL, NULL, NULL, NOW() - INTERVAL 5 DAY),
(3, 6, 'Update', NULL, 'Great career tips from today''s webinar.', 'Photo', 'demo-post-photo.jpg', NULL, NULL, NOW() - INTERVAL 4 DAY),
(4, 5, 'Update', NULL, '', NULL, NULL, NULL, 2, NOW() - INTERVAL 3 DAY),
(5, 3, 'Update', NULL, 'We are reviewing applications this week. Please keep your profiles updated.', NULL, NULL, 1, NULL, NOW() - INTERVAL 2 DAY),
(6, 4, 'Update', NULL, 'EthioHealth Partners is hiring nurses and outreach staff.', 'Video', 'demo-post-video.mp4', NULL, NULL, NOW() - INTERVAL 1 DAY);

INSERT INTO post_likes (post_id, user_id, created_at) VALUES
(1, 6, NOW() - INTERVAL 5 DAY),
(1, 2, NOW() - INTERVAL 5 DAY),
(2, 5, NOW() - INTERVAL 4 DAY),
(3, 5, NOW() - INTERVAL 3 DAY),
(6, 5, NOW() - INTERVAL 12 HOUR);

INSERT INTO post_comments (comment_id, post_id, user_id, parent_id, body, created_at) VALUES
(1, 1, 6, NULL, 'Good luck, Abel!', NOW() - INTERVAL 5 DAY),
(2, 1, 5, 1, 'Thank you Sara!', NOW() - INTERVAL 5 DAY + INTERVAL 10 MINUTE),
(3, 2, 5, NULL, 'This is very helpful for fresh graduates.', NOW() - INTERVAL 4 DAY),
(4, 5, 6, NULL, 'Thanks for the update.', NOW() - INTERVAL 2 DAY + INTERVAL 1 HOUR);

INSERT INTO post_impressions (post_id, viewer_id, seen_date) VALUES
(1, 6, CURRENT_DATE - INTERVAL 5 DAY),
(1, 2, CURRENT_DATE - INTERVAL 5 DAY),
(2, 5, CURRENT_DATE - INTERVAL 4 DAY),
(2, 6, CURRENT_DATE - INTERVAL 4 DAY),
(3, 5, CURRENT_DATE - INTERVAL 3 DAY),
(6, 5, CURRENT_DATE);

INSERT INTO events (event_id, organizer_id, title, description, format, location, online_link, starts_at, ends_at, banner_path, cancelled_at, created_at) VALUES
(1, 2, 'Tech Careers in Addis', 'Meet employers and learn about junior tech roles.', 'In person', 'Blue Nile Tech Hall, Addis Ababa', NULL, NOW() + INTERVAL 7 DAY, NOW() + INTERVAL 7 DAY + INTERVAL 2 HOUR, NULL, NULL, NOW() - INTERVAL 5 DAY),
(2, 4, 'Healthcare Hiring Webinar', 'Online session about careers in healthcare.', 'Online', NULL, 'https://meet.example.com/health-webinar', NOW() + INTERVAL 3 DAY, NOW() + INTERVAL 3 DAY + INTERVAL 1 HOUR, 'demo-event-banner.jpg', NULL, NOW() - INTERVAL 4 DAY),
(3, 3, 'CV Review Session', 'Cancelled demo event.', 'Online', NULL, 'https://meet.example.com/cv-review', NOW() + INTERVAL 1 DAY, NOW() + INTERVAL 1 DAY + INTERVAL 1 HOUR, NULL, NOW() - INTERVAL 1 HOUR, NOW() - INTERVAL 6 DAY);

INSERT INTO event_attendees (event_id, user_id, response, created_at) VALUES
(1, 5, 'Attending', NOW() - INTERVAL 4 DAY),
(1, 6, 'Interested', NOW() - INTERVAL 4 DAY),
(2, 5, 'Interested', NOW() - INTERVAL 3 DAY),
(2, 6, 'Attending', NOW() - INTERVAL 3 DAY);
INSERT INTO notifications (notification_id, user_id, actor_id, title, message, detail, link_url, is_read, hidden_at, created_at) VALUES
(1, 2, 1, 'notify.vacancy_approved', '', 'Junior Java Developer', '/employer/vacancy?id=1', 0, NULL, NOW() - INTERVAL 19 DAY),
(2, 4, 1, 'notify.vacancy_rejected', 'Please clarify salary range and responsibilities.', 'Marketing Officer', '/employer/vacancy?id=5', 0, NULL, NOW() - INTERVAL 7 DAY),
(3, 5, 3, 'notify.application_status', 'Interview Scheduled', 'Junior Java Developer', '/seeker/applications', 0, NULL, NOW() - INTERVAL 2 DAY),
(4, 5, 3, 'notify.interview_scheduled', '2026-05-15 10:00', 'Junior Java Developer', '/seeker/interviews', 0, NULL, NOW() - INTERVAL 2 DAY),
(5, 6, 5, 'notify.message', 'Great. I can share my CV format.', NULL, '/messages?with=5', 0, NULL, NOW() - INTERVAL 2 DAY),
(6, 5, 6, 'notify.connected', '', NULL, '/member?id=6', 1, NULL, NOW() - INTERVAL 14 DAY),
(7, 5, 6, 'notify.comment', 'Good luck, Abel!', NULL, '/posts?focus=1', 1, NULL, NOW() - INTERVAL 5 DAY),
(8, 2, 5, 'notify.follow', '', NULL, '/member?id=5', 1, NULL, NOW() - INTERVAL 9 DAY),
(9, 5, 1, 'notify.announcement', 'Welcome to SiraHub demo', 'Please explore the system features.', '/announcements#announcement-1', 0, NULL, NOW() - INTERVAL 1 DAY);

INSERT INTO notification_settings (user_id, type, in_app, email) VALUES
(5, 'message', 1, 0),
(5, 'comment', 1, 0),
(6, 'jobs', 1, 1),
(2, 'vacancy_approved', 1, 1);

INSERT INTO announcements (announcement_id, admin_id, admin_name, audience, subject, message, recipients, created_at) VALUES
(1, 1, 'System Administrator', 'All', 'Welcome to SiraHub demo', 'This demo environment contains sample users, jobs, applications, and community activity.', 8, NOW() - INTERVAL 1 DAY),
(2, 1, 'System Administrator', 'Job Seeker', 'Complete your profile', 'Job seekers should add education, experience, and a CV to improve applications.', 4, NOW() - INTERVAL 12 HOUR);

INSERT INTO user_settings (user_id, theme, language, email_language, feed_order, profile_visibility, show_online, read_receipts, notify_likes, notify_comments, notify_reposts, notify_messages, notify_network, updated_at) VALUES
(1, 'System', 'en', 'en', 'Recent', 'Members', 1, 1, 1, 1, 1, 1, 1, NOW()),
(2, 'Light', 'en', 'en', 'Recent', 'Members', 1, 1, 1, 1, 1, 1, 1, NOW()),
(3, 'Dark', 'en', 'en', 'Relevant', 'Members', 1, 1, 1, 1, 1, 1, 1, NOW()),
(5, 'System', 'en', 'am', 'Relevant', 'Members', 1, 1, 1, 1, 1, 1, 1, NOW()),
(6, 'Light', 'am', 'am', 'Recent', 'Connections', 0, 0, 1, 1, 0, 1, 1, NOW());


INSERT INTO profile_views (profile_id, viewer_id, view_date) VALUES
(5, 2, CURRENT_DATE - INTERVAL 6 DAY),
(5, 3, CURRENT_DATE - INTERVAL 5 DAY),
(6, 5, CURRENT_DATE - INTERVAL 4 DAY),
(5, 6, CURRENT_DATE - INTERVAL 3 DAY),
(6, 4, CURRENT_DATE - INTERVAL 2 DAY);

INSERT INTO search_appearances (profile_id, searcher_id, seen_date) VALUES
(5, 2, CURRENT_DATE - INTERVAL 6 DAY),
(5, 3, CURRENT_DATE - INTERVAL 5 DAY),
(6, 3, CURRENT_DATE - INTERVAL 4 DAY),
(6, 2, CURRENT_DATE - INTERVAL 3 DAY);

INSERT INTO user_sessions (session_id, user_id, token_hash, user_agent, ip_address, remembered, created_at, last_seen_at, revoked_at) VALUES
(1, 5, SHA2('demo-session-abel-active', 256), 'Mozilla/5.0 Demo Browser', '127.0.0.1', 1, NOW() - INTERVAL 2 DAY, NOW() - INTERVAL 1 HOUR, NULL),
(2, 5, SHA2('demo-session-abel-revoked', 256), 'Mozilla/5.0 Old Phone', '127.0.0.1', 0, NOW() - INTERVAL 10 DAY, NOW() - INTERVAL 9 DAY, NOW() - INTERVAL 9 DAY),
(3, 2, SHA2('demo-session-dawit', 256), 'Mozilla/5.0 Demo Browser', '127.0.0.1', 1, NOW() - INTERVAL 3 DAY, NOW() - INTERVAL 2 HOUR, NULL);

INSERT INTO account_events (event_id, user_id, event, ip_address, user_agent, created_at) VALUES
(1, 5, 'login', '127.0.0.1', 'Mozilla/5.0 Demo Browser', NOW() - INTERVAL 1 DAY),
(2, 5, 'password.changed', '127.0.0.1', 'Mozilla/5.0 Demo Browser', NOW() - INTERVAL 20 DAY),
(3, 7, 'login.failed', '127.0.0.1', 'Mozilla/5.0 Demo Browser', NOW() - INTERVAL 20 DAY),
(4, 2, 'login', '127.0.0.1', 'Mozilla/5.0 Demo Browser', NOW() - INTERVAL 2 HOUR),
(5, 1, 'login', '127.0.0.1', 'Mozilla/5.0 Demo Browser', NOW() - INTERVAL 30 MINUTE);


COMMIT;

SELECT 'seed complete' AS status;
SELECT 'users' AS tbl, COUNT(*) AS n FROM users
UNION ALL SELECT 'companies', COUNT(*) FROM companies
UNION ALL SELECT 'jobs', COUNT(*) FROM jobs
UNION ALL SELECT 'applications', COUNT(*) FROM applications
UNION ALL SELECT 'interviews', COUNT(*) FROM interviews
UNION ALL SELECT 'posts', COUNT(*) FROM posts
UNION ALL SELECT 'messages', COUNT(*) FROM messages
UNION ALL SELECT 'notifications', COUNT(*) FROM notifications
UNION ALL SELECT 'groups', COUNT(*) FROM member_groups
UNION ALL SELECT 'events', COUNT(*) FROM events
UNION ALL SELECT 'announcements', COUNT(*) FROM announcements
UNION ALL SELECT 'account_events', COUNT(*) FROM account_events;
