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
 * GET, POST /employer/hr-managers         shows the accounts and invites a new HR Manager
 * POST      /employer/hr-managers/invite  sends a new invitation link to one who has not joined yet
 * POST      /employer/hr-managers/status  deactivates or reactivates one
 *
 * Every change names the company from the Employer's own session, so nobody
 * can see or change the HR Managers of another company.
 */
@WebServlet(name = "HRManagerServlet",
        urlPatterns = {"/employer/hr-managers", "/employer/hr-managers/invite", "/employer/hr-managers/status"})
public class HRManagerServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = Logger.getLogger(HRManagerServlet.class.getName());

    private static final String VIEW = "/WEB-INF/views/employer/hr-managers.jsp";

    private static final List<String> FIELDS = List.of("fullName", "email");

    /** A link that could not be emailed waits here to be shown to the Employer once. */
    private static final String SESSION_LINK = "sirahub.inviteLink";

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
            boolean resending = request.getServletPath().endsWith("/invite");
            if (WebSupport.isRefused(request, response)) {
                show(request, response, company, changingStatus ? Map.of() : form);
                return;
            }
            boolean activate = "ACTIVE".equals(request.getParameter("status"));
            if (company.isSuspended() && (!changingStatus || activate)) {
                redirect(request, response, "suspended");
            } else if (resending) {
                resend(request, response, company);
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
            HRManagerService.Invitation invitation = hrManagerService.invite(company.getCompanyId(),
                    company.getName(), SessionUtil.currentUser(request).getFullName(), form,
                    siteUrl(request), lang(request));
            LOG.info("HR Manager invited, user_id=" + invitation.userId() + ", by user_id="
                    + SessionUtil.currentUser(request).getUserId());
            done(request, response, invitation, form.get("email"));
        } catch (ValidationException e) {
            WebSupport.refuse(request, response, e);
            show(request, response, company, form);
        }
    }

    private void resend(HttpServletRequest request, HttpServletResponse response, Company company)
            throws IOException, SQLException {
        int id = WebSupport.number(request, "id");
        HRManagerService.Invitation invitation = hrManagerService.resend(company.getCompanyId(),
                company.getName(), SessionUtil.currentUser(request).getFullName(), id,
                siteUrl(request), lang(request));
        if (invitation == null) {
            redirect(request, response, "unchanged");
            return;
        }
        LOG.info("HR Manager invitation sent again, user_id=" + id + ", by user_id="
                + SessionUtil.currentUser(request).getUserId());
        done(request, response, invitation, null);
    }

    /** Tells the Employer that the email went out, or shows them the link to pass on. */
    private static void done(HttpServletRequest request, HttpServletResponse response,
            HRManagerService.Invitation invitation, String email) throws IOException {
        if (invitation.emailed()) {
            redirect(request, response, "invited");
        } else {
            request.getSession().setAttribute(SESSION_LINK, invitation.link());
            redirect(request, response, "link");
        }
    }

    /** SiraHub's own address, from this request; used only when site.url is not set. */
    private static String siteUrl(HttpServletRequest request) {
        String port = (request.getServerPort() == 80 && "http".equals(request.getScheme()))
                || (request.getServerPort() == 443 && "https".equals(request.getScheme()))
                ? "" : ":" + request.getServerPort();
        return request.getScheme() + "://" + request.getServerName() + port + request.getContextPath();
    }

    private static String lang(HttpServletRequest request) {
        return com.sirahub.util.LanguageUtil.current(request);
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
        request.setAttribute("inviteHours", HRManagerService.INVITE_HOURS);
        jakarta.servlet.http.HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute(SESSION_LINK) != null) {
            request.setAttribute("inviteLink", session.getAttribute(SESSION_LINK));
            session.removeAttribute(SESSION_LINK);
            response.setHeader("Cache-Control", "no-store");
        }
        WebSupport.show(request, response, VIEW);
    }

    private static void redirect(HttpServletRequest request, HttpServletResponse response, String notice)
            throws IOException {
        response.sendRedirect(request.getContextPath() + "/employer/hr-managers?notice=" + notice);
    }
}
