package com.sirahub.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;

/**
 * GET /help: how the member pages work, and how to reach the SiraHub team.
 * AccessFilter lets in every signed-in, active member.
 */
@WebServlet(name = "HelpServlet", urlPatterns = "/help")
public class HelpServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            MemberNav.prepare(request);
        } catch (SQLException e) {
            throw new ServletException("The help page could not be loaded because of a database error.", e);
        }
        WebSupport.show(request, response, "/WEB-INF/views/help/home.jsp");
    }
}
