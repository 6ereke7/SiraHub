package com.sirahub.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Rows of the Employer and HR Manager pages: search, companies, job seekers, reports and announcements. */
public final class WorkLists {

    private WorkLists() {
    }

    /** A vacancy of the company found by the search. "state" is as on the vacancy page (OPEN, EXPIRED...). */
    public record JobHit(int jobId, String title, String state, LocalDate deadline, int applications) {
    }

    /** An active company on SiraHub, with its open vacancies. */
    public record CompanyRow(int companyId, String name, String industry, String city, String website,
            String description, int openJobs, boolean own) {

        public String initials() {
            return WorkDashboard.initials(name);
        }
    }

    /** A Job Seeker who applied to the company: how often, when last, and the latest status. */
    public record SeekerRow(int seekerId, String name, boolean photo, String headline, String location,
            int applications, LocalDateTime lastApplied, ApplicationStatus lastStatus) {

        public String initials() {
            return WorkDashboard.initials(name);
        }
    }

    /** The applications of one vacancy by status. */
    public record VacancyReport(int jobId, String title, String state, int total, int submitted, int shortlisted,
            int interview, int selected, int rejected, int onHold, int withdrawn) {
    }

    /** Applications in one month. "height" is the bar height in percent of the busiest month. */
    public record MonthCount(int year, int month, int count, int height) {
    }

    /** Interviews of the company by status, with the average score of the evaluated ones. */
    public record InterviewSummary(int scheduled, int completed, int cancelled, String averageScore) {
    }

    /** An announcement that was sent: subject, text, when, by whom and to how many people. */
    public record Announcement(String subject, String text, LocalDateTime sentAt, String sender, int recipients) {
    }
}
