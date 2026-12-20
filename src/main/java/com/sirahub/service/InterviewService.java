package com.sirahub.service;

import com.sirahub.dao.ApplicationDAO;
import com.sirahub.dao.CompanyDAO;
import com.sirahub.dao.InterviewDAO;
import com.sirahub.dao.NotificationDAO;
import com.sirahub.model.Application;
import com.sirahub.model.ApplicationStatus;
import com.sirahub.model.Interview;
import com.sirahub.model.InterviewMode;
import com.sirahub.model.InterviewPage;
import com.sirahub.model.InterviewStatus;
import com.sirahub.service.RecruitmentService.Outcome;
import com.sirahub.util.DBConnection;
import java.net.URI;
import java.net.URISyntaxException;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Interviews: planning, moving and cancelling them (FR-33, FR-34), recording
 * the evaluation (FR-35) and showing them to the Job Seeker (FR-19).
 *
 * Every change first locks the application, so two HR Managers of a company,
 * or an HR Manager and the Job Seeker, cannot change it at the same moment.
 */
public class InterviewService {

    private static final int MAX_PLACE_LENGTH = 255;
    /** Fits the TEXT column in Amharic, which needs 3 bytes a letter. */
    private static final int MAX_NOTES_LENGTH = 5000;

    private final ApplicationDAO applicationDAO = new ApplicationDAO();
    private final InterviewDAO interviewDAO = new InterviewDAO();
    private final CompanyDAO companyDAO = new CompanyDAO();
    private final NotificationDAO notificationDAO = new NotificationDAO();

    /** Returns the interview, or null if it is not for a vacancy of this company. */
    public Interview findForCompany(int companyId, int interviewId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return interviewDAO.findForCompany(con, companyId, interviewId);
        }
    }

    public List<Interview> findByApplication(int companyId, int applicationId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return interviewDAO.findByApplication(con, companyId, applicationId);
        }
    }

    public int count(int companyId, InterviewStatus status) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return interviewDAO.countByCompany(con, companyId, status);
        }
    }

    /** Returns one page of the interviews of a company. With a status, only those. */
    public InterviewPage findPageOfCompany(int companyId, InterviewStatus status, int page) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            int total = interviewDAO.countByCompany(con, companyId, status);
            int pageCount = pageCount(total);
            int current = Math.min(Math.max(page, 1), pageCount);
            return new InterviewPage(interviewDAO.findByCompany(con, companyId, status, JobService.PAGE_SIZE,
                    (current - 1) * JobService.PAGE_SIZE), total, current, pageCount);
        }
    }

    /** Returns one page of a Job Seeker's interviews, without the evaluation. */
    public InterviewPage findPageOfSeeker(int seekerId, int page) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            int total = interviewDAO.countBySeeker(con, seekerId);
            int pageCount = pageCount(total);
            int current = Math.min(Math.max(page, 1), pageCount);
            return new InterviewPage(interviewDAO.findBySeeker(con, seekerId, JobService.PAGE_SIZE,
                    (current - 1) * JobService.PAGE_SIZE), total, current, pageCount);
        }
    }

    /** True if an interview can be planned: the candidate is shortlisted, or no earlier interview is open. */
    public boolean canSchedule(Application application, List<Interview> interviews) {
        return (application.getStatus() == ApplicationStatus.SHORTLISTED
                || application.getStatus() == ApplicationStatus.INTERVIEW_SCHEDULED)
                && interviews.stream().noneMatch(Interview::isPlanned);
    }

    /** True if the evaluation can be written or corrected: the interview has begun and no final decision is made. */
    public boolean canEvaluate(Application application, Interview interview) {
        return interview.isStarted() && interview.getStatus() != InterviewStatus.CANCELLED
                && (application.getStatus() == ApplicationStatus.INTERVIEW_SCHEDULED
                || application.getStatus() == ApplicationStatus.ON_HOLD);
    }

    /** The saved appointment as form fields. */
    public Map<String, String> toForm(Interview interview) {
        Map<String, String> form = new LinkedHashMap<>();
        form.put("date", interview.getStartsAt().toLocalDate().toString());
        form.put("time", interview.getTime());
        form.put("mode", interview.getMode().name());
        form.put("location", interview.getLocation());
        form.put("link", interview.getMeetingLink());
        return form;
    }

    /** The saved evaluation as form fields. */
    public Map<String, String> toEvaluationForm(Interview interview) {
        Map<String, String> form = new LinkedHashMap<>();
        form.put("score", interview.getScore() == null ? "" : interview.getScore().toString());
        form.put("notes", interview.getNotes());
        return form;
    }

    /** Plans an interview, sets the application to "Interview Scheduled" and tells the Job Seeker. */
    public Outcome schedule(int companyId, int hrManagerId, int applicationId, Map<String, String> input)
            throws ValidationException, SQLException {
        Interview planned = read(input);
        planned.setApplicationId(applicationId);
        return change(companyId, applicationId, (con, application) -> {
            List<Interview> interviews = interviewDAO.findByApplication(con, companyId, applicationId);
            if (interviews.stream().anyMatch(old -> old.isPlanned() && isSame(old, planned))) {
                // A second click on the same button.
                return Outcome.DONE;
            }
            if (!canSchedule(application, interviews)) {
                return Outcome.CHANGED;
            }
            interviewDAO.insert(con, planned, hrManagerId);
            applicationDAO.updateStatus(con, applicationId, ApplicationStatus.INTERVIEW_SCHEDULED);
            tell(con, application, "Interview scheduled", "Your interview for " + application.getJobTitle()
                    + " is on " + describe(planned) + ".");
            return Outcome.DONE;
        });
    }

    /** Moves a planned interview to another time or place. */
    public Outcome reschedule(int companyId, int interviewId, Map<String, String> input)
            throws ValidationException, SQLException {
        Interview moved = read(input);
        moved.setInterviewId(interviewId);
        return change(companyId, applicationOf(companyId, interviewId), (con, application) -> {
            Interview old = interviewDAO.findForCompany(con, companyId, interviewId);
            if (!old.isPlanned()) {
                return Outcome.CHANGED;
            }
            if (!isSame(old, moved)) {
                interviewDAO.update(con, moved);
                tell(con, application, "Interview changed", "Your interview for " + application.getJobTitle()
                        + " is now on " + describe(moved) + ".");
            }
            return Outcome.DONE;
        });
    }

    /** Cancels a planned interview. The application keeps its status, and a new interview can be planned. */
    public Outcome cancel(int companyId, int interviewId) throws SQLException {
        return change(companyId, applicationOf(companyId, interviewId), (con, application) -> {
            Interview old = interviewDAO.findForCompany(con, companyId, interviewId);
            if (old.getStatus() == InterviewStatus.COMPLETED) {
                return Outcome.CHANGED;
            }
            if (old.isPlanned()) {
                interviewDAO.cancelPlanned(con, application.getApplicationId());
                tell(con, application, "Interview cancelled", "Your interview for " + application.getJobTitle()
                        + " on " + describe(old) + " is cancelled.");
            }
            return Outcome.DONE;
        });
    }

    /** Records the score and notes. This completes the interview. The Job Seeker does not see them. */
    public Outcome evaluate(int companyId, int interviewId, Map<String, String> input)
            throws ValidationException, SQLException {
        FormInput form = new FormInput(input);
        String score = form.line("score", 10, true);
        if (score != null && !score.matches("[1-9]|10")) {
            form.error("score", "error.score");
        }
        String notes = form.text("notes", MAX_NOTES_LENGTH, false);
        form.throwIfInvalid();

        return change(companyId, applicationOf(companyId, interviewId), (con, application) -> {
            Interview interview = interviewDAO.findForCompany(con, companyId, interviewId);
            if (interview.isPlanned() && !interview.isStarted()) {
                return Outcome.NOT_STARTED;
            }
            if (!canEvaluate(application, interview)) {
                return Outcome.CHANGED;
            }
            interviewDAO.evaluate(con, interviewId, Integer.parseInt(score), notes);
            return Outcome.DONE;
        });
    }

    private interface Change {
        Outcome run(Connection con, Application application) throws SQLException;
    }

    /** Runs a change in one transaction, after locking the application and checking the company. */
    private Outcome change(int companyId, int applicationId, Change change) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                // First statement of the transaction, so everything read below is up to date.
                applicationDAO.lock(con, applicationId);
                Application application = applicationDAO.findForCompany(con, companyId, applicationId);
                Outcome outcome;
                if (application == null) {
                    outcome = Outcome.NOT_FOUND;
                } else if (companyDAO.findById(con, companyId).isSuspended()) {
                    outcome = Outcome.SUSPENDED;
                } else {
                    outcome = change.run(con, application);
                }
                con.commit();
                return outcome;
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
    }

    /** The application of an interview of this company, or 0. It never changes. */
    private int applicationOf(int companyId, int interviewId) throws SQLException {
        Interview interview = findForCompany(companyId, interviewId);
        return interview == null ? 0 : interview.getApplicationId();
    }

    private void tell(Connection con, Application application, String title, String message) throws SQLException {
        notificationDAO.insertSeekerNews(con, application.getSeekerId(), title, message, "/seeker/interviews");
    }

    private static String describe(Interview interview) {
        return interview.getStartsAt().toLocalDate() + " at " + interview.getTime() + " (Ethiopian time)";
    }

    private static boolean isSame(Interview one, Interview other) {
        return one.getStartsAt().equals(other.getStartsAt()) && one.getMode() == other.getMode()
                && Objects.equals(one.getLocation(), other.getLocation())
                && Objects.equals(one.getMeetingLink(), other.getMeetingLink());
    }

    private static Interview read(Map<String, String> input) throws ValidationException {
        FormInput form = new FormInput(input);
        Interview interview = new Interview();
        LocalDate date = date(form);
        LocalTime time = time(form);
        if (date != null && time != null) {
            interview.setStartsAt(LocalDateTime.of(date, time));
            if (interview.isStarted()) {
                form.error(date.isBefore(LocalDate.now(Interview.ZONE)) ? "date" : "time", "error.interview.past");
            }
        }

        String mode = form.line("mode", 20, true);
        for (InterviewMode value : InterviewMode.values()) {
            if (value.name().equals(mode)) {
                interview.setMode(value);
            }
        }
        // Only the field that belongs to the mode is saved.
        if (interview.getMode() == InterviewMode.IN_PERSON) {
            interview.setLocation(form.line("location", MAX_PLACE_LENGTH, true));
        } else if (interview.getMode() == InterviewMode.ONLINE) {
            interview.setMeetingLink(form.line("link", MAX_PLACE_LENGTH, true));
            if (interview.getMeetingLink() != null && !isWebAddress(interview.getMeetingLink())) {
                form.error("link", "error.website");
            }
        } else if (interview.getMode() == null) {
            form.error("mode", "error.interview.mode");
        }
        form.throwIfInvalid();
        return interview;
    }

    private static LocalDate date(FormInput form) {
        String value = form.line("date", 20, true);
        if (value != null) {
            try {
                LocalDate date = LocalDate.parse(value);
                if (date.getYear() <= 9999) {
                    return date;
                }
            } catch (DateTimeParseException e) {
                // Reported below.
            }
            form.error("date", "error.deadline");
        }
        return null;
    }

    private static LocalTime time(FormInput form) {
        String value = form.line("time", 20, true);
        if (value != null) {
            try {
                return LocalTime.parse(value).withSecond(0).withNano(0);
            } catch (DateTimeParseException e) {
                form.error("time", "error.interview.time");
            }
        }
        return null;
    }

    /** True for a complete http or https address. Any other kind could run code when it is clicked. */
    private static boolean isWebAddress(String value) {
        try {
            URI address = new URI(value);
            return ("https".equalsIgnoreCase(address.getScheme()) || "http".equalsIgnoreCase(address.getScheme()))
                    && address.getHost() != null;
        } catch (URISyntaxException e) {
            return false;
        }
    }

    private static int pageCount(int total) {
        return Math.max(1, (total + JobService.PAGE_SIZE - 1) / JobService.PAGE_SIZE);
    }
}
