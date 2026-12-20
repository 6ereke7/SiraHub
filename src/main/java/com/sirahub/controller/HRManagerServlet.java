package com.sirahub.controller;

import com.sirahub.model.Company;
import com.sirahub.service.CompanyService;
import com.sirahub.service.HRManagerService;
import com.sirahub.service.ValidationException;
import com.sirahub.util.SessionUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * The HR Manager accounts of an Employer's company (FR-22). AccessFilter lets
 * only Employers in. Nobody can register as an HR Manager (FR-06).
 *
 * GET, POST /employer/hr-managers         shows the accounts and creates one
 * POST      /employer/hr-managers/status  deactivates or reactivates one
 */
@WebServlet(name = "HRManagerServlet", urlPatterns = {"/employer/hr-managers", "/employer/hr-managers/status"})
public class HRManagerServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = Logger.getLogger(HRManagerServlet.class.getName());

    private static final String VIEW = "/WEB-INF/views/employer/hr-managers.jsp";

    private static final List<String> FIELDS = List.of("fullName", "email");

    private final transient HRManagerService hrManagerService = new HRManagerService();
    private final transient CompanyService companyService = new CompanyService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!"/employer/hr-managers".equals(request.getServletPath())) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        try {
            Company company = company(request, response);
            if (company != null) {
                show(request, response, company, Map.of());
            }
        } catch (SQLException e) {
            throw new ServletException("The HR Managers could not be loaded because of a database error.", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Map<String, String> form = WebSupport.read(request, FIELDS);
        try {
            Company company = company(request, response);
            if (company == null) {
                return;
            }
            boolean changingStatus = request.getServletPath().endsWith("/status");
            if (WebSupport.isRefused(request, response)) {
                show(request, response, company, changingStatus ? Map.of() : form);
                return;
            }
            boolean activate = "ACTIVE".equals(request.getParameter("status"));
            if (company.isSuspended() && (!changingStatus || activate)) {
                redirect(request, response, "suspended");
            } else if (changingStatus) {
                changeStatus(request, response, company, activate);
            } else {
                create(request, response, company, form);
            }
        } catch (SQLException e) {
            throw new ServletException("The HR Manager could not be saved because of a database error.", e);
        }
    }

    private void create(HttpServletRequest request, HttpServletResponse response, Company company,
            Map<String, String> form) throws ServletException, IOException, SQLException {
        try {
            int id = hrManagerService.create(company.getCompanyId(), form, request.getParameter("password"),
                    request.getParameter("confirmPassword"));
            LOG.info("HR Manager created, user_id=" + id + ", by user_id="
                    + SessionUtil.currentUser(request).getUserId());
            redirect(request, response, "created");
        } catch (ValidationException e) {
            WebSupport.refuse(request, response, e);
            show(request, response, company, form);
        }
    }

    private void changeStatus(HttpServletRequest request, HttpServletResponse response, Company company,
            boolean activate) throws IOException, SQLException {
        int id = WebSupport.number(request, "id");
        boolean changed = hrManagerService.setActive(company.getCompanyId(), id, activate);
        if (changed) {
            LOG.info("HR Manager " + (activate ? "reactivated" : "deactivated") + ", user_id=" + id + ", by user_id="
                    + SessionUtil.currentUser(request).getUserId());
        }
        redirect(request, response, !changed ? "unchanged" : activate ? "activated" : "deactivated");
    }

    /** Returns the Employer's company. Without one, sends them to their area and returns null. */
    private Company company(HttpServletRequest request, HttpServletResponse response)
            throws IOException, SQLException {
        Company company = companyService.find(SessionUtil.currentUser(request).getCompanyId());
        if (company == null) {
            response.sendRedirect(request.getContextPath() + "/employer");
        }
        return company;
    }

    private void show(HttpServletRequest request, HttpServletResponse response, Company company,
            Map<String, String> form) throws ServletException, IOException, SQLException {
        request.setAttribute("company", company);
        request.setAttribute("managers", hrManagerService.find(company.getCompanyId()));
        request.setAttribute("form", form);
        WebSupport.show(request, response, VIEW);
    }

    private static void redirect(HttpServletRequest request, HttpServletResponse response, String notice)
            throws IOException {
        response.sendRedirect(request.getContextPath() + "/employer/hr-managers?notice=" + notice);
    }
}
