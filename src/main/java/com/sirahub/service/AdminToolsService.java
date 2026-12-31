package com.sirahub.service;

import com.sirahub.dao.AdminDAO;
import com.sirahub.dao.AdminDAO.CategoryRow;
import com.sirahub.dao.AdminDAO.CompanyRow;
import com.sirahub.dao.AdminDAO.Page;
import com.sirahub.dao.AdminDAO.UserRow;
import com.sirahub.dao.AdminDAO.VacancyRow;
import com.sirahub.dao.AuditDAO;
import com.sirahub.dao.AuditDAO.Action;
import com.sirahub.dao.AuditDAO.Review;
import com.sirahub.dao.AuditDAO.Target;
import com.sirahub.dao.CompanyDAO;
import com.sirahub.dao.JobDAO;
import com.sirahub.dao.NotificationDAO;
import com.sirahub.model.AccountStatus;
import com.sirahub.model.Company;
import com.sirahub.model.Job;
import com.sirahub.model.JobStatus;
import com.sirahub.model.Role;
import com.sirahub.util.DBConnection;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * The Admin's tools: accounts (FR-38, FR-39), companies (FR-41), approved
 * vacancies (FR-42) and job categories (FR-43). Every change is recorded in
 * admin_actions in the same transaction, with the Admin who made it.
 * AccessFilter lets only Admins reach the pages that call this class.
 */
public class AdminToolsService {

    private static final int MAX_CATEGORY_NAME = 100;
    private static final int MAX_CATEGORY_DESCRIPTION = 1000;

    /** What happened when the Admin tried to delete a category. */
    public enum DeleteResult { DONE, IN_USE, MISSING, BAD_TARGET }

    /** What happened when the Admin tried to change a vacancy. */
    public enum VacancyResult { DONE, MISSING, NOT_OPEN, NOT_CLOSED, EXPIRED, SUSPENDED, HAS_APPLICATIONS }

    private final AdminDAO adminDAO = new AdminDAO();
    private final AuditDAO auditDAO = new AuditDAO();
    private final JobDAO jobDAO = new JobDAO();
    private final CompanyDAO companyDAO = new CompanyDAO();
    private final NotificationDAO notificationDAO = new NotificationDAO();

    /** A unit of work in one transaction. */
    private interface Work<T> {
        T run(Connection con) throws SQLException;
    }

    private static <T> T inTransaction(Work<T> work) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                T result = work.run(con);
                con.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
    }

    private static <T> T read(Work<T> work) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return work.run(con);
        }
    }

    // ---------- accounts ----------

    public Page<UserRow> users(String query, Role role, AccountStatus status, int page) throws SQLException {
        return read(con -> adminDAO.findUsers(con, query, role, status, page));
    }

    public UserRow user(int userId) throws SQLException {
        return read(con -> adminDAO.findUser(con, userId));
    }

    /**
     * Activates, deactivates or blocks an account and records it. "from" is the
     * status the Admin saw, so a second click or another Admin's change is not
     * overwritten. Admin accounts are never changed. A deactivated or blocked
     * member is signed out at their next click, because AccessFilter reads the
     * account from the database on every protected page.
     */
    public boolean changeUserStatus(int adminId, int userId, AccountStatus from, AccountStatus to)
            throws SQLException {
        if (from == null || to == null || from == to) {
            return false;
        }
        return inTransaction(con -> {
            if (!adminDAO.changeUserStatus(con, userId, from, to)) {
                return false;
            }
            UserRow user = adminDAO.findUser(con, userId);
            String action = switch (to) {
                case ACTIVE -> "user.activate";
                case INACTIVE -> "user.deactivate";
                case BLOCKED -> "user.block";
            };
            auditDAO.record(con, adminId, action, Target.USER, userId,
                    user.getFullName() + " (" + user.getEmail() + ")", from.getDbValue() + " → " + to.getDbValue());
            return true;
        });
    }

    /**
     * Changes an account between Employer and HR Manager of its company (FR-40), records it and tells the
     * member. The account row is locked, so a repeated click or another Admin's change finds the new role
     * and changes nothing. The member's pages change at their next click (AccessFilter reads the role).
     */
    public RoleChangePolicy.Result changeUserRole(int adminId, int userId, Role seen, Role to) throws SQLException {
        if (seen == null || to == null) {
            return RoleChangePolicy.Result.NOT_ALLOWED;
        }
        return inTransaction(con -> {
            AdminDAO.RoleTarget target = adminDAO.lockForRole(con, userId);
            if (target == null) {
                return RoleChangePolicy.Result.MISSING;
            }
            int others = target.companyId() > 0 && target.role() == Role.EMPLOYER
                    ? adminDAO.countOtherEmployers(con, target.companyId(), userId) : 0;
            RoleChangePolicy.Result result = RoleChangePolicy.check(seen, target.role(), to, target.companyId(),
                    target.invited(), others);
            if (result != RoleChangePolicy.Result.OK) {
                return result;
            }
            if (!adminDAO.changeRole(con, userId, target.role(), to)) {
                return RoleChangePolicy.Result.CHANGED_MEANWHILE;
            }
            auditDAO.record(con, adminId, "user.role", Target.USER, userId,
                    target.fullName() + " (" + target.email() + ")",
                    target.role().getDbValue() + " → " + to.getDbValue());
            notificationDAO.insertRoleChanged(con, userId, to);
            return RoleChangePolicy.Result.OK;
        });
    }

    // ---------- companies ----------

    public Page<CompanyRow> companies(String query, Boolean suspended, int page) throws SQLException {
        return read(con -> adminDAO.findCompanies(con, query, suspended, page));
    }

    public Company company(int companyId) throws SQLException {
        return read(con -> companyDAO.findById(con, companyId));
    }

    public List<UserRow> members(int companyId) throws SQLException {
        return read(con -> adminDAO.findMembers(con, companyId));
    }

    public List<VacancyRow> vacanciesOfCompany(int companyId) throws SQLException {
        return read(con -> adminDAO.findVacanciesOfCompany(con, companyId));
    }

    public List<CompanyRow> companyNames() throws SQLException {
        return read(adminDAO::findCompanyNames);
    }

    /**
     * Suspends or reactivates a company and records it. While it is suspended,
     * its vacancies are hidden from Job Seekers, nobody can apply to them, and
     * its Employer and HR Managers can read but not change anything.
     */
    public boolean changeCompanyStatus(int adminId, int companyId, boolean suspend) throws SQLException {
        return inTransaction(con -> {
            if (!adminDAO.changeCompanyStatus(con, companyId, suspend)) {
                return false;
            }
            auditDAO.record(con, adminId, suspend ? "company.suspend" : "company.reactivate", Target.COMPANY,
                    companyId, companyDAO.findById(con, companyId).getName(), null);
            return true;
        });
    }

    // ---------- approved vacancies ----------

    public Page<VacancyRow> approvedVacancies(String query, int companyId, int categoryId, String state, int page)
            throws SQLException {
        return read(con -> adminDAO.findApprovedVacancies(con, query, companyId, categoryId, state, page));
    }

    public int countApplications(int jobId) throws SQLException {
        return read(con -> adminDAO.countApplications(con, jobId));
    }

    /** Closes an open vacancy, records it and tells the Employer who posted it. */
    public VacancyResult closeVacancy(int adminId, int jobId) throws SQLException {
        return inTransaction(con -> {
            jobDAO.lock(con, jobId);
            Job vacancy = jobDAO.findById(con, jobId);
            if (vacancy == null) {
                return VacancyResult.MISSING;
            }
            if (vacancy.getStatus() != JobStatus.OPEN || !adminDAO.closeVacancy(con, jobId)) {
                return VacancyResult.NOT_OPEN;
            }
            notificationDAO.insertClosedByAdmin(con, vacancy);
            auditDAO.record(con, adminId, "vacancy.close", Target.VACANCY, jobId, label(con, vacancy), null);
            return VacancyResult.DONE;
        });
    }

    /**
     * Opens a closed vacancy again, records it and tells the Employer. Only
     * before its deadline, and not while its company is suspended.
     */
    public VacancyResult reopenVacancy(int adminId, int jobId) throws SQLException {
        return inTransaction(con -> {
            jobDAO.lock(con, jobId);
            Job vacancy = jobDAO.findById(con, jobId);
            if (vacancy == null) {
                return VacancyResult.MISSING;
            }
            if (vacancy.getStatus() != JobStatus.CLOSED) {
                return VacancyResult.NOT_CLOSED;
            }
            if (vacancy.getDeadline() == null || vacancy.getDeadline().isBefore(LocalDate.now())) {
                return VacancyResult.EXPIRED;
            }
            if (companyDAO.findById(con, vacancy.getCompanyId()).isSuspended()) {
                return VacancyResult.SUSPENDED;
            }
            if (!adminDAO.reopenVacancy(con, jobId)) {
                return VacancyResult.EXPIRED;
            }
            notificationDAO.insertReopenedByAdmin(con, vacancy);
            auditDAO.record(con, adminId, "vacancy.reopen", Target.VACANCY, jobId, label(con, vacancy), null);
            return VacancyResult.DONE;
        });
    }

    /**
     * Deletes a vacancy that has no applications, records it and tells the
     * Employer. Its approval history and action log stay. A vacancy with
     * applications is never deleted, so no Job Seeker loses an application:
     * the Admin closes it instead.
     */
    public VacancyResult deleteVacancy(int adminId, int jobId, String reason) throws SQLException {
        return inTransaction(con -> {
            jobDAO.lock(con, jobId);
            Job vacancy = jobDAO.findById(con, jobId);
            if (vacancy == null) {
                return VacancyResult.MISSING;
            }
            if (adminDAO.countApplications(con, jobId) > 0) {
                return VacancyResult.HAS_APPLICATIONS;
            }
            String label = label(con, vacancy);
            if (!adminDAO.deleteVacancy(con, jobId)) {
                // An application arrived between the count and the delete.
                return VacancyResult.HAS_APPLICATIONS;
            }
            notificationDAO.insertDeletedByAdmin(con, vacancy, reason);
            auditDAO.record(con, adminId, "vacancy.delete", Target.VACANCY, jobId, label, reason);
            return VacancyResult.DONE;
        });
    }

    /** "Title (Company)", as the action log keeps it. */
    private String label(Connection con, Job vacancy) throws SQLException {
        return vacancy.getTitle() + " (" + companyDAO.findById(con, vacancy.getCompanyId()).getName() + ")";
    }

    /** Checks the optional reason given for deleting a vacancy. */
    public static String deleteReason(Map<String, String> input) throws ValidationException {
        FormInput form = new FormInput(input);
        String reason = form.text("reason", 1000, false);
        form.throwIfInvalid();
        return reason;
    }

    // ---------- history ----------

    public Page<Review> reviews(String query, Boolean approved, int page) throws SQLException {
        return read(con -> auditDAO.findReviews(con, query, approved, page));
    }

    public List<Review> reviewsOfVacancy(int jobId) throws SQLException {
        return read(con -> auditDAO.findReviewsOfJob(con, jobId));
    }

    public Page<Action> actions(Target target, int targetId, int page) throws SQLException {
        return read(con -> auditDAO.findActions(con, target, targetId, page));
    }

    // ---------- job categories ----------

    public List<CategoryRow> categories() throws SQLException {
        return read(adminDAO::findCategories);
    }

    public CategoryRow category(int categoryId) throws SQLException {
        return read(con -> adminDAO.findCategory(con, categoryId));
    }

    /**
     * Adds a category (categoryId 0) or changes one, and records it. The name
     * is required and must be unique; the description is optional. Returns
     * false if the category to change does not exist.
     */
    public boolean saveCategory(int adminId, int categoryId, Map<String, String> input)
            throws ValidationException, SQLException {
        FormInput form = new FormInput(input);
        String name = form.line("name", MAX_CATEGORY_NAME, true);
        String description = form.text("description", MAX_CATEGORY_DESCRIPTION, false);
        form.throwIfInvalid();
        try {
            Boolean saved = inTransaction(con -> {
                if (adminDAO.categoryNameTaken(con, name, categoryId)) {
                    return null;
                }
                if (categoryId == 0) {
                    adminDAO.insertCategory(con, name, description);
                    int id = lastInsertId(con);
                    auditDAO.record(con, adminId, "category.add", Target.CATEGORY, id, name, null);
                    return true;
                }
                CategoryRow before = adminDAO.findCategory(con, categoryId);
                if (before == null || !adminDAO.updateCategory(con, categoryId, name, description)) {
                    return false;
                }
                auditDAO.record(con, adminId, "category.edit", Target.CATEGORY, categoryId, name,
                        before.getName().equals(name) ? null : before.getName() + " → " + name);
                return true;
            });
            if (saved == null) {
                throw duplicate();
            }
            return saved;
        } catch (SQLIntegrityConstraintViolationException e) {
            // Another Admin saved the same name at the same moment.
            throw duplicate();
        }
    }

    /**
     * Deletes a category (FR-43) and records it. A category that vacancies use
     * is deleted only when the Admin names another category for them (moveTo);
     * the vacancies are moved in the same transaction. Without moveTo, a used
     * category is kept.
     */
    public DeleteResult deleteCategory(int adminId, int categoryId, int moveTo) throws SQLException {
        try {
            return inTransaction(con -> {
                CategoryRow category = adminDAO.findCategory(con, categoryId);
                if (category == null) {
                    return DeleteResult.MISSING;
                }
                int moved = 0;
                String target = null;
                if (moveTo > 0) {
                    CategoryRow to = adminDAO.findCategory(con, moveTo);
                    if (to == null || moveTo == categoryId) {
                        return DeleteResult.BAD_TARGET;
                    }
                    moved = adminDAO.moveCategory(con, categoryId, moveTo);
                    target = to.getName();
                }
                if (!adminDAO.deleteUnusedCategory(con, categoryId)) {
                    con.rollback();
                    return DeleteResult.IN_USE;
                }
                auditDAO.record(con, adminId, "category.delete", Target.CATEGORY, categoryId, category.getName(),
                        moved == 0 ? null : moved + (moved == 1 ? " vacancy" : " vacancies") + " moved to " + target);
                return DeleteResult.DONE;
            });
        } catch (SQLIntegrityConstraintViolationException e) {
            // A vacancy got this category at the same moment; the foreign key keeps it.
            return DeleteResult.IN_USE;
        }
    }

    private static int lastInsertId(Connection con) throws SQLException {
        try (var ps = con.prepareStatement("SELECT LAST_INSERT_ID()"); var rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private static ValidationException duplicate() {
        return new ValidationException(Map.of("name", "admin.category.duplicate"));
    }
}
