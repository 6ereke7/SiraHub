package com.sirahub.service;

import com.sirahub.dao.CompanyDAO;
import com.sirahub.dao.UserDAO;
import com.sirahub.model.Company;
import com.sirahub.util.DBConnection;
import java.net.URI;
import java.net.URISyntaxException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/** The company profile of an Employer (FR-20, FR-21). */
public class CompanyService {

    /** A long description still fits the TEXT column in Amharic, which needs 3 bytes a letter. */
    static final int MAX_DESCRIPTION_LENGTH = 5000;

    /** Digits with the usual signs between them, for example +251 11 123 4567. */
    private static final Pattern PHONE = Pattern.compile("\\+?[0-9][0-9 ()/.-]{5,18}");

    private final CompanyDAO companyDAO = new CompanyDAO();
    private final UserDAO userDAO = new UserDAO();

    /** Returns the company, or null if the Employer has none yet. */
    public Company find(Integer companyId) throws SQLException {
        if (companyId == null) {
            return null;
        }
        try (Connection con = DBConnection.getConnection()) {
            return companyDAO.findById(con, companyId);
        }
    }

    /**
     * Saves the company profile. An Employer without a company gets one, in
     * the same transaction.
     *
     * @param companyId the Employer's own company from the database, or null
     * @param input the submitted fields by name
     */
    public void save(int userId, Integer companyId, Map<String, String> input)
            throws ValidationException, SQLException {

        Company company = read(input);
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                if (companyId == null) {
                    company.setCompanyId(companyDAO.insert(con, company.getName()));
                    if (!userDAO.setCompany(con, userId, company.getCompanyId())) {
                        throw new SQLException("The Employer already has a company, user_id=" + userId);
                    }
                } else {
                    company.setCompanyId(companyId);
                }
                companyDAO.update(con, company);
                con.commit();
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
    }

    /** The saved values as form fields. */
    public Map<String, String> toForm(Company company) {
        Map<String, String> form = new LinkedHashMap<>();
        form.put("companyName", company.getName());
        form.put("industry", company.getIndustry());
        form.put("description", company.getDescription());
        form.put("website", company.getWebsite());
        form.put("email", company.getEmail());
        form.put("phone", company.getPhone());
        form.put("address", company.getAddress());
        form.put("city", company.getCity());
        return form;
    }

    private static Company read(Map<String, String> input) throws ValidationException {
        FormInput form = new FormInput(input);
        Company company = new Company();
        company.setName(form.line("companyName", AuthService.MAX_COMPANY_LENGTH, true));
        company.setIndustry(form.line("industry", 100, false));
        company.setDescription(form.text("description", MAX_DESCRIPTION_LENGTH, false));
        company.setEmail(form.line("email", 100, false));
        company.setPhone(form.line("phone", 20, false));
        company.setAddress(form.line("address", 255, false));
        company.setCity(form.line("city", 100, false));

        String website = form.line("website", 255, false);
        if (website != null && !website.contains("://")) {
            website = "https://" + website;
        }
        if (website != null && (!isWebAddress(website) || website.length() > 255)) {
            form.error("website", "error.website");
        }
        company.setWebsite(website);

        if (company.getEmail() != null && !AuthService.EMAIL_PATTERN.matcher(company.getEmail()).matches()) {
            form.error("email", "error.email.invalid");
        }
        if (company.getPhone() != null && !PHONE.matcher(company.getPhone()).matches()) {
            form.error("phone", "error.phone");
        }
        form.throwIfInvalid();
        return company;
    }

    /** Only http and https: the address becomes a link, and a javascript: link would be dangerous. */
    private static boolean isWebAddress(String text) {
        try {
            URI uri = new URI(text);
            return ("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))
                    && uri.getHost() != null && uri.getHost().contains(".") && uri.getUserInfo() == null;
        } catch (URISyntaxException e) {
            return false;
        }
    }
}
