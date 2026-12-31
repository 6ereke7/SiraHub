package com.sirahub.controller;

import com.sirahub.service.AdminToolsService;
import com.sirahub.util.CsrfUtil;
import com.sirahub.util.LanguageUtil;
import com.sirahub.util.SessionUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;

/**
 * The Admin views registered companies and suspends or reactivates them
 * (FR-41). AccessFilter lets only Admins in.
 *
 * GET  /admin/companies?q=&status=ACTIVE|SUSPENDED&page=
 * GET  /admin/company?id=       one company: profile, members, vacancies and the Admin actions recorded for it
 * POST /admin/companies/status   id, status=SUSPENDED|ACTIVE
 */
@WebServlet(name = "AdminCompanyServlet", urlPatterns = {"/admin/companies", "/admin/company", "/admin/companies/status"})
public class AdminCompanyServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private static final String VIEW = "/WEB-INF/views/admin/companies.jsp";
    private static final String DETAIL_VIEW = "/WEB-INF/views/admin/company.jsp";

    private final transient AdminToolsService adminTools = new AdminToolsService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if ("/admin/company".equals(request.getServletPath())) {
            showDetail(request, response);
            return;
        }
        if (!"/admin/companies".equals(request.getServletPath())) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        String query = AdminTools.text(request, "q");
        Boolean suspended = suspended(request.getParameter("status"));
        try {
            request.setAttribute("companies",
                    adminTools.companies(query, suspended, AdminTools.number(request, "page")));
        } catch (SQLException e) {
            throw new ServletException("The companies could not be loaded because of a database error.", e);
        }
        request.setAttribute("q", query);
        request.setAttribute("statusFilter", suspended == null ? "" : suspended ? "SUSPENDED" : "ACTIVE");
        request.setAttribute("filterQuery", filterQuery(request));
        LanguageUtil.choose(request, response);
        request.getRequestDispatcher(VIEW).forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!"/admin/companies/status".equals(request.getServletPath())) {
            response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }
        if (!CsrfUtil.isValid(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        Boolean suspend = suspended(request.getParameter("to"));
        String notice;
        try {
            notice = suspend != null && adminTools.changeCompanyStatus(
                    SessionUtil.currentUser(request).getUserId(), AdminTools.number(request, "id"), suspend)
                    ? (suspend ? "suspended" : "reactivated") : "unchanged";
        } catch (SQLException e) {
            throw new ServletException("The company could not be changed because of a database error.", e);
        }
        if ("detail".equals(request.getParameter("back"))) {
            response.sendRedirect(request.getContextPath() + "/admin/company?id=" + AdminTools.number(request, "id")
                    + "&notice=" + notice);
            return;
        }
        String back = filterQuery(request);
        response.sendRedirect(request.getContextPath() + "/admin/companies?" + back + (back.isEmpty() ? "" : "&")
                + "notice=" + notice);
    }

    private void showDetail(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        int id = AdminTools.number(request, "id");
        try {
            com.sirahub.model.Company company = adminTools.company(id);
            if (company == null) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            request.setAttribute("company", company);
            request.setAttribute("members", adminTools.members(id));
            request.setAttribute("vacancies", adminTools.vacanciesOfCompany(id));
            request.setAttribute("actions", adminTools.actions(com.sirahub.dao.AuditDAO.Target.COMPANY, id,
                    AdminTools.number(request, "page")));
        } catch (SQLException e) {
            throw new ServletException("The company could not be loaded because of a database error.", e);
        }
        LanguageUtil.choose(request, response);
        request.getRequestDispatcher(DETAIL_VIEW).forward(request, response);
    }

    private static String filterQuery(HttpServletRequest request) {
        StringBuilder query = new StringBuilder();
        String q = AdminTools.text(request, "q");
        Boolean suspended = suspended(request.getParameter("status"));
        int page = AdminTools.number(request, "page");
        if (!q.isEmpty()) {
            query.append("&q=").append(URLEncoder.encode(q, StandardCharsets.UTF_8));
        }
        if (suspended != null) {
            query.append("&status=").append(suspended ? "SUSPENDED" : "ACTIVE");
        }
        if (page > 1) {
            query.append("&page=").append(page);
        }
        return query.isEmpty() ? "" : query.substring(1);
    }

    private static Boolean suspended(String value) {
        if ("SUSPENDED".equals(value)) {
            return Boolean.TRUE;
        }
        return "ACTIVE".equals(value) ? Boolean.FALSE : null;
    }
}
