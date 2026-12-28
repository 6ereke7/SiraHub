package com.sirahub.controller;

import com.sirahub.service.AdminService;
import com.sirahub.service.ApprovalService;
import com.sirahub.service.JobService;
import com.sirahub.util.LanguageUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;

/**
 * The first page an Admin sees after login. AccessFilter lets only Admins in.
 */
@WebServlet(name = "AdminServlet", urlPatterns = "/admin")
public class AdminServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private static final String ADMIN_VIEW = "/WEB-INF/views/admin/home.jsp";

    private final transient AdminService adminService = new AdminService();
    private final transient ApprovalService approvalService = new ApprovalService();
    private final transient JobService jobService = new JobService();
    private final transient com.sirahub.service.ReportService reportService = new com.sirahub.service.ReportService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            request.setAttribute("usersByRole", adminService.countUsersByRole());
            request.setAttribute("pendingJobs", approvalService.countPending());
            request.setAttribute("openJobs", jobService.countOpen());
            // Companies, vacancies, applications and interviews of all time (FR-37).
            reportService.dashboard().forEach(request::setAttribute);
        } catch (SQLException e) {
            throw new ServletException("The admin page could not be loaded because of a database error.", e);
        }
        LanguageUtil.choose(request, response);
        request.getRequestDispatcher(ADMIN_VIEW).forward(request, response);
    }
}
