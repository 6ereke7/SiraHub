package com.sirahub.dao;

import com.sirahub.model.AccountStatus;
import com.sirahub.model.Role;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Database access for the Admin's tools: accounts (FR-38, FR-39), companies
 * (FR-41), open vacancies (FR-42) and job categories (FR-43).
 */
public class AdminDAO {

    /** Rows shown on one page of an Admin list. */
    public static final int PAGE_SIZE = 20;

    // ---------- accounts ----------

    private static final String USERS_FROM =
            " FROM users u LEFT JOIN companies c ON c.company_id = u.company_id"
            + " WHERE (u.full_name LIKE ? OR u.email LIKE ?)";

    private static final String USERS_SELECT =
            "SELECT u.user_id, u.full_name, u.email, u.role, u.account_status, c.company_name, u.created_at,"
            + " u.password_hash LIKE 'invited:%' AS invited";

    /** Admin accounts are never changed here, so no Admin can lock out another or themself. */
    private static final String CHANGE_USER_STATUS =
            "UPDATE users SET account_status = ? WHERE user_id = ? AND role <> 'Admin' AND account_status = ?";

    /** Finds accounts by part of the name or email, newest first. Empty filters are not applied. */
    public Page<UserRow> findUsers(Connection con, String query, Role role, AccountStatus status, int page)
            throws SQLException {
        List<Object> values = new ArrayList<>(List.of(like(query), like(query)));
        StringBuilder where = new StringBuilder();
        if (role != null) {
            where.append(" AND u.role = ?");
            values.add(role.getDbValue());
        }
        if (status != null) {
            where.append(" AND u.account_status = ?");
            values.add(status.getDbValue());
        }
        int total = count(con, "SELECT COUNT(*)" + USERS_FROM + where, values);
        Page<UserRow> result = new Page<>(total, page);
        values.add(PAGE_SIZE);
        values.add(result.offset());
        try (PreparedStatement ps = con.prepareStatement(
                USERS_SELECT + USERS_FROM + where + " ORDER BY u.user_id DESC LIMIT ? OFFSET ?")) {
            bind(ps, values);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    UserRow row = new UserRow();
                    row.userId = rs.getInt("user_id");
                    row.fullName = rs.getString("full_name");
                    row.email = rs.getString("email");
                    row.role = Role.fromDbValue(rs.getString("role"));
                    row.status = AccountStatus.fromDbValue(rs.getString("account_status"));
                    row.companyName = rs.getString("company_name");
                    row.joinedOn = day(rs.getTimestamp("created_at"));
                    row.invited = rs.getBoolean("invited");
                    result.items.add(row);
                }
            }
        }
        return result;
    }

    /** Changes the status of an account that is not an Admin. Returns false if it was not "from". */
    public boolean changeUserStatus(Connection con, int userId, AccountStatus from, AccountStatus to)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(CHANGE_USER_STATUS)) {
            bind(ps, List.of(to.getDbValue(), userId, from.getDbValue()));
            return ps.executeUpdate() == 1;
        }
    }

    /** Locks one account for a role change and returns its role, company and whether it is still invited. */
    public record RoleTarget(int userId, Role role, int companyId, boolean invited, String fullName, String email) {
    }

    public RoleTarget lockForRole(Connection con, int userId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT user_id, role, COALESCE(company_id, 0),"
                + " password_hash LIKE 'invited:%', full_name, email FROM users WHERE user_id = ? FOR UPDATE")) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? new RoleTarget(rs.getInt(1), Role.fromDbValue(rs.getString(2)), rs.getInt(3),
                        rs.getBoolean(4), rs.getString(5), rs.getString(6)) : null;
            }
        }
    }

    /**
     * Counts the company's other active Employers who can sign in, locking their rows, so two Admins cannot
     * each turn one of the last two Employers into an HR Manager at the same moment.
     */
    public int countOtherEmployers(Connection con, int companyId, int exceptUserId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT user_id FROM users WHERE company_id = ?"
                + " AND role = 'Employer' AND account_status = 'Active' AND password_hash NOT LIKE 'invited:%'"
                + " AND user_id <> ? FOR UPDATE")) {
            ps.setInt(1, companyId);
            ps.setInt(2, exceptUserId);
            int count = 0;
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    count++;
                }
            }
            return count;
        }
    }

    /** Changes the role. The caller has checked the rules and holds the row lock. */
    public boolean changeRole(Connection con, int userId, Role from, Role to) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "UPDATE users SET role = ? WHERE user_id = ? AND role = ? AND role <> 'Admin'")) {
            ps.setString(1, to.getDbValue());
            ps.setInt(2, userId);
            ps.setString(3, from.getDbValue());
            return ps.executeUpdate() == 1;
        }
    }

    private static final String USER_DETAIL =
            USERS_SELECT + ", u.company_id, u.phone,"
            + " (SELECT COUNT(*) FROM applications a WHERE a.seeker_id = u.user_id) AS applications,"
            + " (SELECT COUNT(*) FROM jobs j WHERE j.posted_by = u.user_id) AS posted"
            + " FROM users u LEFT JOIN companies c ON c.company_id = u.company_id";

    /** One account with its company, phone and activity counts, or null. */
    public UserRow findUser(Connection con, int userId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(USER_DETAIL + " WHERE u.user_id = ?")) {
            ps.setInt(1, userId);
            List<UserRow> rows = users(ps);
            return rows.isEmpty() ? null : rows.get(0);
        }
    }

    /** The Employer and HR Managers of a company. */
    public List<UserRow> findMembers(Connection con, int companyId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(USER_DETAIL + " WHERE u.company_id = ? ORDER BY u.role DESC, u.user_id")) {
            ps.setInt(1, companyId);
            return users(ps);
        }
    }

    private static List<UserRow> users(PreparedStatement ps) throws SQLException {
        List<UserRow> rows = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                UserRow row = new UserRow();
                row.userId = rs.getInt("user_id");
                row.fullName = rs.getString("full_name");
                row.email = rs.getString("email");
                row.role = Role.fromDbValue(rs.getString("role"));
                row.status = AccountStatus.fromDbValue(rs.getString("account_status"));
                row.companyName = rs.getString("company_name");
                row.joinedOn = day(rs.getTimestamp("created_at"));
                row.invited = rs.getBoolean("invited");
                row.companyId = rs.getInt("company_id");
                row.phone = rs.getString("phone");
                row.applications = rs.getInt("applications");
                row.postedVacancies = rs.getInt("posted");
                rows.add(row);
            }
        }
        return rows;
    }

    // ---------- companies ----------

    private static final String COMPANIES_FROM = " FROM companies c WHERE c.company_name LIKE ?";

    private static final String COMPANIES_SELECT =
            "SELECT c.company_id, c.company_name, c.industry, c.city, c.status, c.created_at,"
            + " (SELECT COUNT(*) FROM users u WHERE u.company_id = c.company_id) AS members,"
            + " (SELECT COUNT(*) FROM jobs j WHERE j.company_id = c.company_id AND j.status = 'Open'"
            + "  AND j.deadline >= CURRENT_DATE) AS open_jobs,"
            + " (SELECT COUNT(*) FROM applications a JOIN jobs j ON j.job_id = a.job_id"
            + "  WHERE j.company_id = c.company_id) AS applications";

    private static final String CHANGE_COMPANY_STATUS =
            "UPDATE companies SET status = ? WHERE company_id = ? AND status = ?";

    /** Finds companies by part of the name, newest first. */
    public Page<CompanyRow> findCompanies(Connection con, String query, Boolean suspended, int page)
            throws SQLException {
        List<Object> values = new ArrayList<>(List.of(like(query)));
        String where = "";
        if (suspended != null) {
            where = " AND c.status = ?";
            values.add(suspended ? "Suspended" : "Active");
        }
        int total = count(con, "SELECT COUNT(*)" + COMPANIES_FROM + where, values);
        Page<CompanyRow> result = new Page<>(total, page);
        values.add(PAGE_SIZE);
        values.add(result.offset());
        try (PreparedStatement ps = con.prepareStatement(
                COMPANIES_SELECT + COMPANIES_FROM + where + " ORDER BY c.company_id DESC LIMIT ? OFFSET ?")) {
            bind(ps, values);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    CompanyRow row = new CompanyRow();
                    row.companyId = rs.getInt("company_id");
                    row.name = rs.getString("company_name");
                    row.industry = rs.getString("industry");
                    row.city = rs.getString("city");
                    row.suspended = "Suspended".equals(rs.getString("status"));
                    row.joinedOn = day(rs.getTimestamp("created_at"));
                    row.members = rs.getInt("members");
                    row.openJobs = rs.getInt("open_jobs");
                    row.applications = rs.getInt("applications");
                    result.items.add(row);
                }
            }
        }
        return result;
    }

    /** Suspends or reactivates a company. Returns false if it already had that status. */
    public boolean changeCompanyStatus(Connection con, int companyId, boolean suspend) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(CHANGE_COMPANY_STATUS)) {
            bind(ps, List.of(suspend ? "Suspended" : "Active", companyId, suspend ? "Active" : "Suspended"));
            return ps.executeUpdate() == 1;
        }
    }

    // ---------- approved vacancies ----------

    private static final String APPROVED_FROM =
            " FROM jobs j JOIN companies c ON c.company_id = j.company_id"
            + " LEFT JOIN job_categories cat ON cat.category_id = j.category_id"
            + " WHERE j.status IN ('Open', 'Closed') AND (j.job_title LIKE ? OR c.company_name LIKE ?)";

    private static final String ADMIN_CLOSE =
            "UPDATE jobs SET status = 'Closed' WHERE job_id = ? AND status = 'Open'";

    /** Only before the deadline, so a reopened vacancy is really public again. */
    private static final String ADMIN_REOPEN =
            "UPDATE jobs SET status = 'Open' WHERE job_id = ? AND status = 'Closed' AND deadline >= CURRENT_DATE";

    /** Only without applications: the applications of Job Seekers are never deleted with a vacancy. */
    private static final String ADMIN_DELETE =
            "DELETE FROM jobs WHERE job_id = ? AND NOT EXISTS (SELECT 1 FROM applications a WHERE a.job_id = ?)";

    private static final String VACANCY_COLUMNS =
            "SELECT j.job_id, j.job_title, j.status, c.company_id, c.company_name, c.status AS company_status,"
            + " cat.category_name, j.deadline, j.created_at, j.deadline < CURRENT_DATE AS expired,"
            + " (SELECT COUNT(*) FROM applications a WHERE a.job_id = j.job_id) AS applications";

    /**
     * Approved vacancies (open, past the deadline or closed), newest first. state is
     * OPEN, EXPIRED, CLOSED or null for all; companyId and categoryId 0 mean all.
     */
    public Page<VacancyRow> findApprovedVacancies(Connection con, String query, int companyId, int categoryId,
            String state, int page) throws SQLException {
        List<Object> values = new ArrayList<>(List.of(like(query), like(query)));
        StringBuilder where = new StringBuilder();
        if (companyId > 0) {
            where.append(" AND j.company_id = ?");
            values.add(companyId);
        }
        if (categoryId > 0) {
            where.append(" AND j.category_id = ?");
            values.add(categoryId);
        }
        if ("OPEN".equals(state)) {
            where.append(" AND j.status = 'Open' AND j.deadline >= CURRENT_DATE");
        } else if ("EXPIRED".equals(state)) {
            where.append(" AND j.status = 'Open' AND j.deadline < CURRENT_DATE");
        } else if ("CLOSED".equals(state)) {
            where.append(" AND j.status = 'Closed'");
        }
        int total = count(con, "SELECT COUNT(*)" + APPROVED_FROM + where, values);
        Page<VacancyRow> result = new Page<>(total, page);
        values.add(PAGE_SIZE);
        values.add(result.offset());
        try (PreparedStatement ps = con.prepareStatement(VACANCY_COLUMNS + APPROVED_FROM + where
                + " ORDER BY j.created_at DESC, j.job_id DESC LIMIT ? OFFSET ?")) {
            bind(ps, values);
            result.items.addAll(vacancies(ps));
        }
        return result;
    }

    /** All vacancies of one company, whatever their status, newest first. */
    public List<VacancyRow> findVacanciesOfCompany(Connection con, int companyId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(VACANCY_COLUMNS
                + " FROM jobs j JOIN companies c ON c.company_id = j.company_id"
                + " LEFT JOIN job_categories cat ON cat.category_id = j.category_id"
                + " WHERE j.company_id = ? ORDER BY j.created_at DESC, j.job_id DESC")) {
            ps.setInt(1, companyId);
            return vacancies(ps);
        }
    }

    private static List<VacancyRow> vacancies(PreparedStatement ps) throws SQLException {
        List<VacancyRow> rows = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                VacancyRow row = new VacancyRow();
                row.jobId = rs.getInt("job_id");
                row.title = rs.getString("job_title");
                String status = rs.getString("status");
                row.expired = rs.getBoolean("expired");
                row.state = "Open".equals(status) && row.expired ? "EXPIRED"
                        : status.toUpperCase(java.util.Locale.ROOT).replace(' ', '_');
                row.companyId = rs.getInt("company_id");
                row.companyName = rs.getString("company_name");
                row.companySuspended = "Suspended".equals(rs.getString("company_status"));
                row.categoryName = rs.getString("category_name");
                Date deadline = rs.getDate("deadline");
                row.deadline = deadline == null ? null : deadline.toLocalDate();
                row.postedOn = day(rs.getTimestamp("created_at"));
                row.applications = rs.getInt("applications");
                rows.add(row);
            }
        }
        return rows;
    }

    /** Closes an open vacancy of any company. Returns false if it is not open. */
    public boolean closeVacancy(Connection con, int jobId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(ADMIN_CLOSE)) {
            ps.setInt(1, jobId);
            return ps.executeUpdate() == 1;
        }
    }

    /** Opens a closed vacancy again. Returns false if it is not closed or its deadline has passed. */
    public boolean reopenVacancy(Connection con, int jobId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(ADMIN_REOPEN)) {
            ps.setInt(1, jobId);
            return ps.executeUpdate() == 1;
        }
    }

    /** Deletes a vacancy that has no applications. Returns false if it has some or does not exist. */
    public boolean deleteVacancy(Connection con, int jobId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(ADMIN_DELETE)) {
            bind(ps, List.of(jobId, jobId));
            return ps.executeUpdate() == 1;
        }
    }

    public int countApplications(Connection con, int jobId) throws SQLException {
        return count(con, "SELECT COUNT(*) FROM applications WHERE job_id = ?", List.of(jobId));
    }

    /** Every company, by name, for the company filter. */
    public List<CompanyRow> findCompanyNames(Connection con) throws SQLException {
        List<CompanyRow> rows = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT company_id, company_name FROM companies ORDER BY company_name, company_id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                CompanyRow row = new CompanyRow();
                row.companyId = rs.getInt(1);
                row.name = rs.getString(2);
                rows.add(row);
            }
        }
        return rows;
    }

    // ---------- job categories ----------

    private static final String CATEGORIES =
            "SELECT c.category_id, c.category_name, c.description, COUNT(j.job_id) AS jobs"
            + " FROM job_categories c LEFT JOIN jobs j ON j.category_id = c.category_id";

    /** Every category with the number of vacancies that use it, whatever their status. */
    public List<CategoryRow> findCategories(Connection con) throws SQLException {
        List<CategoryRow> rows = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(
                CATEGORIES + " GROUP BY c.category_id, c.category_name, c.description ORDER BY c.category_name");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rows.add(category(rs));
            }
        }
        return rows;
    }

    /** One category, or null. */
    public CategoryRow findCategory(Connection con, int categoryId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                CATEGORIES + " WHERE c.category_id = ? GROUP BY c.category_id, c.category_name, c.description")) {
            ps.setInt(1, categoryId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? category(rs) : null;
            }
        }
    }

    /** True if another category has this name. The column's collation ignores case. */
    public boolean categoryNameTaken(Connection con, String name, int exceptId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT 1 FROM job_categories WHERE category_name = ? AND category_id <> ?")) {
            bind(ps, List.of(name, exceptId));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public void insertCategory(Connection con, String name, String description) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "INSERT INTO job_categories (category_name, description) VALUES (?, ?)")) {
            ps.setString(1, name);
            ps.setString(2, description);
            ps.executeUpdate();
        }
    }

    /** Returns false if there is no such category. */
    public boolean updateCategory(Connection con, int categoryId, String name, String description)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "UPDATE job_categories SET category_name = ?, description = ? WHERE category_id = ?")) {
            ps.setString(1, name);
            ps.setString(2, description);
            ps.setInt(3, categoryId);
            return ps.executeUpdate() == 1;
        }
    }

    /** Moves every vacancy of one category to another. Returns how many moved. */
    public int moveCategory(Connection con, int fromId, int toId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE jobs SET category_id = ? WHERE category_id = ?")) {
            bind(ps, List.of(toId, fromId));
            return ps.executeUpdate();
        }
    }

    /** Deletes a category that no vacancy uses (FR-43). Returns false if it is in use or missing. */
    public boolean deleteUnusedCategory(Connection con, int categoryId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "DELETE FROM job_categories WHERE category_id = ?"
                + " AND NOT EXISTS (SELECT 1 FROM jobs WHERE category_id = ?)")) {
            bind(ps, List.of(categoryId, categoryId));
            return ps.executeUpdate() == 1;
        }
    }

    private static CategoryRow category(ResultSet rs) throws SQLException {
        CategoryRow row = new CategoryRow();
        row.categoryId = rs.getInt("category_id");
        row.name = rs.getString("category_name");
        row.description = rs.getString("description");
        row.jobs = rs.getInt("jobs");
        return row;
    }

    // ---------- helpers ----------

    /** A LIKE pattern that finds the text anywhere. %, _ and \ in the text are taken literally. */
    static String like(String text) {
        String value = text == null ? "" : text.trim();
        return "%" + value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
    }

    private static int count(Connection con, String sql, List<Object> values) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            bind(ps, values);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private static void bind(PreparedStatement ps, List<Object> values) throws SQLException {
        for (int i = 0; i < values.size(); i++) {
            ps.setObject(i + 1, values.get(i));
        }
    }

    private static LocalDate day(Timestamp time) {
        return time == null ? null : time.toLocalDateTime().toLocalDate();
    }

    /** One page of a list, with the total number of rows. */
    public static class Page<T> {
        private final List<T> items = new ArrayList<>();
        private final int total;
        private final int page;
        private final int pageCount;

        Page(int total, int requestedPage) {
            this.total = total;
            this.pageCount = Math.max(1, (total + PAGE_SIZE - 1) / PAGE_SIZE);
            this.page = Math.min(Math.max(1, requestedPage), pageCount);
        }

        int offset() {
            return (page - 1) * PAGE_SIZE;
        }

        public List<T> getItems() { return items; }
        public int getTotal() { return total; }
        public int getPage() { return page; }
        public int getPageCount() { return pageCount; }
    }

    /** One account in the Admin's list. */
    public static class UserRow {
        private int userId;
        private String fullName;
        private String email;
        private Role role;
        private AccountStatus status;
        private String companyName;
        private LocalDate joinedOn;
        private boolean invited;
        private int companyId;
        private String phone;
        private int applications;
        private int postedVacancies;

        public int getUserId() { return userId; }
        public String getFullName() { return fullName; }
        public String getEmail() { return email; }
        public Role getRole() { return role; }
        public AccountStatus getStatus() { return status; }
        public String getCompanyName() { return companyName; }
        public LocalDate getJoinedOn() { return joinedOn; }
        /** An HR Manager who has not chosen a password yet. */
        public boolean isInvited() { return invited; }
        public boolean isAdmin() { return role == Role.ADMIN; }
        public int getCompanyId() { return companyId; }
        public String getPhone() { return phone; }
        /** Applications sent, for a Job Seeker. */
        public int getApplications() { return applications; }
        /** Vacancies posted, for an Employer or HR Manager. */
        public int getPostedVacancies() { return postedVacancies; }
    }

    /** One company in the Admin's list. */
    public static class CompanyRow {
        private int companyId;
        private String name;
        private String industry;
        private String city;
        private boolean suspended;
        private LocalDate joinedOn;
        private int members;
        private int openJobs;
        private int applications;

        public int getCompanyId() { return companyId; }
        public String getName() { return name; }
        public String getIndustry() { return industry; }
        public String getCity() { return city; }
        public boolean isSuspended() { return suspended; }
        public LocalDate getJoinedOn() { return joinedOn; }
        public int getMembers() { return members; }
        public int getOpenJobs() { return openJobs; }
        public int getApplications() { return applications; }
    }

    /** One approved vacancy in the Admin's list. */
    public static class VacancyRow {
        private int jobId;
        private String title;
        private String state;
        private int companyId;
        private String companyName;
        private String categoryName;
        private boolean companySuspended;
        private LocalDate deadline;
        private LocalDate postedOn;
        private boolean expired;
        private int applications;

        public int getJobId() { return jobId; }
        public String getTitle() { return title; }
        /** PENDING_APPROVAL, OPEN, EXPIRED, CLOSED or REJECTED. */
        public String getState() { return state; }
        public int getCompanyId() { return companyId; }
        public String getCategoryName() { return categoryName; }
        public String getCompanyName() { return companyName; }
        public boolean isCompanySuspended() { return companySuspended; }
        public LocalDate getDeadline() { return deadline; }
        public LocalDate getPostedOn() { return postedOn; }
        public boolean isExpired() { return expired; }
        public int getApplications() { return applications; }
    }

    /** One job category with the number of vacancies that use it. */
    public static class CategoryRow {
        private int categoryId;
        private String name;
        private String description;
        private int jobs;

        public int getCategoryId() { return categoryId; }
        public String getName() { return name; }
        public String getDescription() { return description; }
        public int getJobs() { return jobs; }
        public boolean isDeletable() { return jobs == 0; }
    }
}
