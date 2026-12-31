package com.sirahub.service;

import com.sirahub.dao.ApplicationDAO;
import com.sirahub.dao.CompanyDAO;
import com.sirahub.dao.JobDAO;
import com.sirahub.dao.NotificationDAO;
import com.sirahub.dao.SeekerProfileDAO;
import com.sirahub.dao.UserDAO;
import com.sirahub.model.Application;
import com.sirahub.model.ApplicationPage;
import com.sirahub.model.Job;
import com.sirahub.model.JobStatus;
import com.sirahub.model.SeekerProfile;
import com.sirahub.util.DBConnection;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * Applications to vacancies: sending (FR-14 to FR-16), following (FR-17) and
 * withdrawing (FR-18) them as a Job Seeker, and reading them as an Employer
 * (FR-27). Employers cannot change an application.
 */
public class ApplicationService {

    /** Fits the TEXT column in Amharic, which needs 3 bytes a letter. */
    private static final int MAX_LETTER_LENGTH = 5000;

    private final ApplicationDAO applicationDAO = new ApplicationDAO();
    private final JobDAO jobDAO = new JobDAO();
    private final CompanyDAO companyDAO = new CompanyDAO();
    private final SeekerProfileDAO profileDAO = new SeekerProfileDAO();
    private final UserDAO userDAO = new UserDAO();
    private final NotificationDAO notificationDAO = new NotificationDAO();
    private final SeekerService seekerService = new SeekerService();

    /** Returns the vacancy if it accepts applications now (FR-16), or null. */
    public Job findOpenVacancy(int jobId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return findOpenVacancy(con, jobId);
        }
    }

    /** Returns the id of the seeker's application for this vacancy, or 0. */
    public int findId(int seekerId, int jobId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return applicationDAO.findId(con, jobId, seekerId);
        }
    }

    /**
     * Sends an application with the current CV and a cover letter. Both are
     * required.
     *
     * A CV uploaded with the form becomes the current one first. It is kept
     * even if the letter is refused, so it does not have to be chosen again.
     *
     * @param cvName name of the uploaded file, or null to use the current CV
     * @return the new application_id, or 0 if nothing was sent, because the
     *         seeker already applied or the vacancy accepts no applications
     */
    public int apply(int seekerId, int jobId, Map<String, String> input, String cvName, InputStream cvData)
            throws ValidationException, IOException, SQLException {
        FormInput form = new FormInput(input);
        String letter = form.text("coverLetter", MAX_LETTER_LENGTH, true);
        if (cvName != null) {
            try {
                seekerService.saveCv(seekerId, cvName, cvData);
            } catch (ValidationException e) {
                e.getFieldErrors().forEach(form::error);
            }
        } else if (seekerService.find(seekerId).getCvFile() == null) {
            // Whether the file exists is checked below, when the CV can no longer be replaced.
            form.error("cv", "error.cv.required");
        }
        form.throwIfInvalid();

        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                int id = apply(con, seekerId, jobId, letter);
                con.commit();
                return id;
            } catch (ValidationException | SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
    }

    private int apply(Connection con, int seekerId, int jobId, String letter)
            throws ValidationException, SQLException {
        // The vacancy cannot be closed, and the CV cannot be replaced, until this is saved.
        jobDAO.lock(con, jobId);
        String cvFile = profileDAO.lockCv(con, seekerId);

        Job vacancy = findOpenVacancy(con, jobId);
        if (vacancy == null || applicationDAO.findId(con, jobId, seekerId) != 0) {
            return 0;
        }
        if (CvStorage.find(cvFile) == null) {
            throw new ValidationException(Map.of("cv", "error.cv.required"));
        }
        int id = applicationDAO.insert(con, jobId, seekerId, cvFile, letter);
        String name = userDAO.findById(con, seekerId).getFullName();
        notificationDAO.insertApplicationNewsForCompany(con, vacancy, seekerId, id, "New application",
                name + " applied for: " + vacancy.getTitle());
        return id;
    }

    /** Returns one page of the seeker's applications, newest first. */
    public ApplicationPage findPageOfSeeker(int seekerId, int page) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            int total = applicationDAO.countBySeeker(con, seekerId);
            int pageCount = pageCount(total);
            int current = Math.min(Math.max(page, 1), pageCount);
            List<Application> applications = applicationDAO.findBySeeker(con, seekerId, JobService.PAGE_SIZE,
                    (current - 1) * JobService.PAGE_SIZE);
            return new ApplicationPage(applications, total, current, pageCount);
        }
    }

    /** Returns the application, or null if this Job Seeker has no such application. */
    public Application findOwn(int seekerId, int applicationId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return applicationDAO.findOwn(con, seekerId, applicationId);
        }
    }

    /** Withdraws an application and tells the Employer. Returns false if its status does not allow it. */
    public boolean withdraw(int seekerId, int applicationId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                boolean withdrawn = applicationDAO.withdraw(con, seekerId, applicationId);
                if (withdrawn) {
                    Application application = applicationDAO.findOwn(con, seekerId, applicationId);
                    Job vacancy = jobDAO.findById(con, application.getJobId());
                    String title = "Application withdrawn";
                    String message = application.getSeekerName() + " withdrew the application for: "
                            + application.getJobTitle();
                    if (vacancy == null) {
                        notificationDAO.insertApplicationNews(con, application.getEmployerId(), seekerId,
                                applicationId, title, message);
                    } else {
                        notificationDAO.insertApplicationNewsForCompany(con, vacancy, seekerId, applicationId,
                                title, message);
                    }
                }
                con.commit();
                return withdrawn;
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
    }

    /** Counts the applications for each vacancy of a company. Vacancies without any are not in the map. */
    public Map<Integer, Integer> countByVacancy(int companyId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return applicationDAO.countByJob(con, companyId);
        }
    }

    /** Returns one page of the applications for a vacancy of this company, newest first. */
    public ApplicationPage findPageOfVacancy(int companyId, int jobId, int page) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            int total = applicationDAO.countByJob(con, companyId).getOrDefault(jobId, 0);
            int pageCount = pageCount(total);
            int current = Math.min(Math.max(page, 1), pageCount);
            List<Application> applications = applicationDAO.findByJob(con, companyId, jobId, JobService.PAGE_SIZE,
                    (current - 1) * JobService.PAGE_SIZE);
            return new ApplicationPage(applications, total, current, pageCount);
        }
    }

    /** Returns the application, or null if it is not for a vacancy of this company. */
    public Application findForCompany(int companyId, int applicationId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return applicationDAO.findForCompany(con, companyId, applicationId);
        }
    }

    /** Returns the profile of the person who applied. The caller has checked that the reader may see it. */
    public SeekerProfile findApplicant(Application application) throws SQLException {
        return seekerService.find(application.getSeekerId());
    }

    private Job findOpenVacancy(Connection con, int jobId) throws SQLException {
        Job vacancy = jobDAO.findById(con, jobId);
        // A suspended company's vacancies take no applications (FR-41).
        return vacancy != null && vacancy.getStatus() == JobStatus.OPEN && !vacancy.isExpired()
                && !companyDAO.findById(con, vacancy.getCompanyId()).isSuspended() ? vacancy : null;
    }

    private static int pageCount(int total) {
        return Math.max(1, (total + JobService.PAGE_SIZE - 1) / JobService.PAGE_SIZE);
    }
}
