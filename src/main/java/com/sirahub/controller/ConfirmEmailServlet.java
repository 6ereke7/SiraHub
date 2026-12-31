package com.sirahub.controller;

import com.sirahub.dao.SecurityDAO.EmailChange;
import com.sirahub.service.EmailChangeService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;

/**
 * GET /confirm-email?token=...: the link sent to a new email address (Settings >
 * Security > Email address). Public, because the email may be opened on another
 * device. The token proves that the member can read the new address.
 */
@WebServlet(name = "ConfirmEmailServlet", urlPatterns = "/confirm-email")
public class ConfirmEmailServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final transient EmailChangeService emailChangeService = new EmailChangeService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            EmailChange result = emailChangeService.confirm(request.getParameter("token"));
            request.setAttribute("result", result.name());
            if (result != EmailChange.CHANGED) {
                response.setStatus(result == EmailChange.TAKEN ? HttpServletResponse.SC_CONFLICT
                        : HttpServletResponse.SC_BAD_REQUEST);
            }
        } catch (SQLException e) {
            throw new ServletException("The email address could not be changed because of a database error.", e);
        }
        // The token must not reach other sites through the Referer header.
        response.setHeader("Referrer-Policy", "no-referrer");
        WebSupport.show(request, response, "/WEB-INF/views/settings/email-confirmed.jsp");
    }
}
