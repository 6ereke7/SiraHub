package com.sirahub.controller;

import com.sirahub.service.AccountService;
import com.sirahub.service.ValidationException;
import com.sirahub.util.SessionUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.logging.Logger;

/**
 * GET, POST /account/password: changes the password of the signed-in user
 * (FR-07). AccessFilter lets every role in, but no visitors.
 */
@WebServlet(name = "AccountServlet", urlPatterns = "/account/password")
public class AccountServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = Logger.getLogger(AccountServlet.class.getName());

    private static final String VIEW = "/WEB-INF/views/account/password.jsp";

    private final transient AccountService accountService = new AccountService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        WebSupport.show(request, response, VIEW);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (WebSupport.isRefused(request, response)) {
            WebSupport.show(request, response, VIEW);
            return;
        }
        int userId = SessionUtil.currentUser(request).getUserId();
        try {
            accountService.changePassword(userId, request.getParameter("currentPassword"),
                    request.getParameter("password"), request.getParameter("confirmPassword"));
            LOG.info("Password changed, user_id=" + userId);
            response.sendRedirect(request.getContextPath() + "/account/password?notice=saved");
        } catch (ValidationException e) {
            WebSupport.refuse(request, response, e);
            WebSupport.show(request, response, VIEW);
        } catch (SQLException e) {
            throw new ServletException("The password could not be saved because of a database error.", e);
        }
    }
}
