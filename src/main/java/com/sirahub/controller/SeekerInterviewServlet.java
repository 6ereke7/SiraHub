package com.sirahub.controller;

import com.sirahub.service.InterviewService;
import com.sirahub.util.SessionUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;

/**
 * GET /seeker/interviews: the interviews of the signed-in Job Seeker with
 * date, time, mode and place or link (FR-19). AccessFilter lets only Job
 * Seekers in. The evaluation is never read here.
 */
@WebServlet(name = "SeekerInterviewServlet", urlPatterns = "/seeker/interviews")
public class SeekerInterviewServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private static final String VIEW = "/WEB-INF/views/seeker/interviews.jsp";

    private final transient InterviewService interviewService = new InterviewService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            request.setAttribute("interviews", interviewService.findPageOfSeeker(
                    SessionUtil.currentUser(request).getUserId(), WebSupport.number(request, "page")));
            WebSupport.show(request, response, VIEW);
        } catch (SQLException e) {
            throw new ServletException("The interviews could not be loaded because of a database error.", e);
        }
    }
}
