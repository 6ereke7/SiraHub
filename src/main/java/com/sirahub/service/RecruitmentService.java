package com.sirahub.service;

import com.sirahub.dao.ApplicationDAO;
import com.sirahub.dao.CompanyDAO;
import com.sirahub.dao.InterviewDAO;
import com.sirahub.dao.NotificationDAO;
import com.sirahub.model.Application;
import com.sirahub.model.ApplicationFilter;
import com.sirahub.model.ApplicationPage;
import com.sirahub.model.ApplicationStatus;
import com.sirahub.model.Company;
import com.sirahub.model.Interview;
import com.sirahub.model.InterviewStatus;
import com.sirahub.util.DBConnection;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The work of an HR Manager with applications: reading them (FR-29, FR-30),
 * shortlisting, rejecting (FR-31, FR-32) and deciding (FR-36). Interviews are
 * in InterviewService. The company always comes from the HR Manager's session.
 */
public class RecruitmentService {

    /** What became of a change. Everything except DONE means that nothing was saved. */
    public enum Outcome {
        DONE,
        /** No such application in this company. */
        NOT_FOUND,
        /** Somebody changed it in the meantime, or its status does not allow the change (NFR-20). */
        CHANGED,
        /** The Admin has suspended the company. */
        SUSPENDED,
        /** Selected and On Hold need a completed interview. */
        NOT_INTERVIEWED,
        /** An interview is still planned. */
        INTERVIEW_OPEN,
        /** An interview cannot be evaluated before it begins. */
        NOT_STARTED
    }

    /** Where an HR Manager can move an application. "Interview Scheduled" is set by InterviewService. */
    private static final Map<ApplicationStatus, Set<ApplicationStatus>> NEXT = Map.of(
            ApplicationStatus.SUBMITTED, Set.of(ApplicationStatus.SHORTLISTED, ApplicationStatus.REJECTED),
            ApplicationStatus.SHORTLISTED, Set.of(ApplicationStatus.REJECTED),
            ApplicationStatus.INTERVIEW_SCHEDULED, Set.of(ApplicationStatus.SELECTED, ApplicationStatus.REJECTED,
                    ApplicationStatus.ON_HOLD),
            ApplicationStatus.ON_HOLD, Set.of(ApplicationStatus.SELECTED, ApplicationStatus.REJECTED));

    private final ApplicationDAO applicationDAO = new ApplicationDAO();
    private final InterviewDAO interviewDAO = new InterviewDAO();
    private final CompanyDAO companyDAO = new CompanyDAO();
    private final NotificationDAO notificationDAO = new NotificationDAO();

    public Company findCompany(int companyId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return companyDAO.findById(con, companyId);
        }
    }

    /** Counts the applications of a company in each status, including statuses without any. */
    public Map<ApplicationStatus, Integer> countByStatus(int companyId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return applicationDAO.countByStatus(con, companyId);
        }
    }

    /** Returns the vacancies of a company that have applications: job_id and title, by title. */
    public Map<Integer, String> findVacancies(int companyId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return applicationDAO.findVacancyTitles(con, companyId);
        }
    }

    /** Returns the latest applications of a company. */
    public List<Application> findLatest(int companyId, int limit) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return applicationDAO.findByCompany(con, companyId, ApplicationFilter.ALL, limit, 0);
        }
    }

    /** Returns one page of the applications that match the filter, newest first. */
    public ApplicationPage findPage(int companyId, ApplicationFilter filter, int page) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            int total = applicationDAO.countByCompany(con, companyId, filter);
            int pageCount = Math.max(1, (total + JobService.PAGE_SIZE - 1) / JobService.PAGE_SIZE);
            int current = Math.min(Math.max(page, 1), pageCount);
            List<Application> applications = applicationDAO.findByCompany(con, companyId, filter,
                    JobService.PAGE_SIZE, (current - 1) * JobService.PAGE_SIZE);
            return new ApplicationPage(applications, total, current, pageCount);
        }
    }

    /** Where the HR Manager can move an application with this status and these interviews. */
    public Set<ApplicationStatus> nextStatuses(Application application, List<Interview> interviews) {
        Set<ApplicationStatus> next = NEXT.getOrDefault(application.getStatus(), Set.of());
        return application.getStatus() == ApplicationStatus.INTERVIEW_SCHEDULED
                && checkInterviews(interviews) != Outcome.DONE ? Set.of(ApplicationStatus.REJECTED) : next;
    }

    /**
     * Moves an application to another status and tells the Job Seeker.
     * Rejecting also cancels a planned interview.
     *
     * @param seen the status on the page of the HR Manager. If the application
     *             has another one now, they decide again.
     */
    public Outcome changeStatus(int companyId, int applicationId, ApplicationStatus seen, ApplicationStatus to)
            throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                Outcome outcome = changeStatus(con, companyId, applicationId, seen, to);
                con.commit();
                return outcome;
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
    }

    private Outcome changeStatus(Connection con, int companyId, int applicationId, ApplicationStatus seen,
            ApplicationStatus to) throws SQLException {
        // First statement of the transaction, so everything read below is up to date.
        applicationDAO.lock(con, applicationId);
        Application application = applicationDAO.findForCompany(con, companyId, applicationId);
        if (application == null) {
            return Outcome.NOT_FOUND;
        }
        ApplicationStatus from = application.getStatus();
        if (from == to) {
            // A second click on the same button.
            return Outcome.DONE;
        }
        if (to == null || from != seen || !NEXT.getOrDefault(from, Set.of()).contains(to)) {
            return Outcome.CHANGED;
        }
        if (companyDAO.findById(con, companyId).isSuspended()) {
            return Outcome.SUSPENDED;
        }
        if (from == ApplicationStatus.INTERVIEW_SCHEDULED && to != ApplicationStatus.REJECTED) {
            Outcome interviews = checkInterviews(interviewDAO.findByApplication(con, companyId, applicationId));
            if (interviews != Outcome.DONE) {
                return interviews;
            }
        }
        applicationDAO.updateStatus(con, applicationId, to);
        if (to == ApplicationStatus.REJECTED) {
            interviewDAO.cancelPlanned(con, applicationId);
        }
        notificationDAO.insertSeekerNews(con, application.getSeekerId(), "Application update",
                "The status of your application for " + application.getJobTitle() + " is now: "
                + (to == ApplicationStatus.REJECTED ? "Not selected" : to.getDbValue()),
                "/seeker/application?id=" + applicationId);
        return Outcome.DONE;
    }

    /** Selected and On Hold are for interviewed candidates only (FR-36). */
    private static Outcome checkInterviews(List<Interview> interviews) {
        if (interviews.stream().anyMatch(Interview::isPlanned)) {
            return Outcome.INTERVIEW_OPEN;
        }
        return interviews.stream().anyMatch(interview -> interview.getStatus() == InterviewStatus.COMPLETED)
                ? Outcome.DONE : Outcome.NOT_INTERVIEWED;
    }
}
