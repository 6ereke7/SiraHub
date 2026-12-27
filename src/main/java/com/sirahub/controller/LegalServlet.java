package com.sirahub.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * GET /privacy and /terms: the Privacy Policy and the User Agreement, linked
 * from Settings. Public, so they can be read before registering.
 */
@WebServlet(name = "LegalServlet", urlPatterns = {"/privacy", "/terms"})
public class LegalServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String page = "/privacy".equals(request.getServletPath()) ? "privacy" : "terms";
        WebSupport.show(request, response, "/WEB-INF/views/legal/" + page + ".jsp");
    }
}
