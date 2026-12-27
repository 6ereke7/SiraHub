package com.sirahub.controller;

import com.sirahub.service.EmailVerificationService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;

/**
 * GET /verify-email?token=...: the link of the verification email (Settings >
 * Verifications). Public, because the email may be opened on a device where
 * the member is not signed in. The token itself proves the address.
 */
@WebServlet(name = "VerifyEmailServlet", urlPatterns = "/verify-email")
public class VerifyEmailServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final transient EmailVerificationService verificationService = new EmailVerificationService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            boolean verified = verificationService.verify(request.getParameter("token"));
            request.setAttribute("verified", verified);
            if (!verified) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            }
        } catch (SQLException e) {
            throw new ServletException("The email address could not be verified because of a database error.", e);
        }
        // The token must not reach other sites through the Referer header.
        response.setHeader("Referrer-Policy", "no-referrer");
        WebSupport.show(request, response, "/WEB-INF/views/settings/verified.jsp");
    }
}
