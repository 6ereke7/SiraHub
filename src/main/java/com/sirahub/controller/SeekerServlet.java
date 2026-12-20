package com.sirahub.controller;

import com.sirahub.model.SeekerProfile;
import com.sirahub.service.ApplicationService;
import com.sirahub.service.SeekerService;
import com.sirahub.service.ValidationException;
import com.sirahub.util.SessionUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;
import java.io.IOException;
import java.io.InputStream;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * The Job Seeker area: applications (FR-17), profile (FR-07) and CV (FR-13).
 * AccessFilter lets only Job Seekers in. Everything here belongs to the
 * signed-in user: no address contains the id of a person.
 *
 * GET       /seeker            the seeker's applications
 * GET, POST /seeker/profile    shows and changes the profile
 * GET       /seeker/cv         downloads the current CV
 * POST      /seeker/cv         uploads a CV, which replaces the current one
 * POST      /seeker/cv/delete  deletes the CV
 *
 * One application and the form to apply are in ApplicationServlet.
 */
@WebServlet(name = "SeekerServlet", urlPatterns = {"/seeker", "/seeker/profile", "/seeker/cv", "/seeker/cv/delete"})
@MultipartConfig(maxRequestSize = WebSupport.MAX_FORM_BYTES)
public class SeekerServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = Logger.getLogger(SeekerServlet.class.getName());

    private static final String HOME_VIEW = "/WEB-INF/views/seeker/home.jsp";
    private static final String PROFILE_VIEW = "/WEB-INF/views/seeker/profile.jsp";

    private static final List<String> PROFILE_FIELDS =
            List.of("fullName", "phone", "education", "experienceYears", "skills");

    private final transient SeekerService seekerService = new SeekerService();
    private final transient ApplicationService applicationService = new ApplicationService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        int userId = SessionUtil.currentUser(request).getUserId();
        try {
            SeekerProfile profile = seekerService.find(userId);
            switch (request.getServletPath()) {
                case "/seeker" -> {
                    request.setAttribute("profile", profile);
                    request.setAttribute("applications",
                            applicationService.findPageOfSeeker(userId, WebSupport.number(request, "page")));
                    WebSupport.show(request, response, HOME_VIEW);
                }
                case "/seeker/profile" -> showProfile(request, response, seekerService.toForm(profile));
                case "/seeker/cv" -> WebSupport.sendCv(response, profile.getCvFile(), profile.getFullName());
                default -> response.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        } catch (SQLException e) {
            throw new ServletException("The Job Seeker area could not be loaded because of a database error.", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        int userId = SessionUtil.currentUser(request).getUserId();
        String path = request.getServletPath();
        try {
            if (WebSupport.isRefused(request, response)) {
                showProfile(request, response, "/seeker/profile".equals(path)
                        ? WebSupport.read(request, PROFILE_FIELDS) : seekerService.toForm(seekerService.find(userId)));
                return;
            }
            switch (path) {
                case "/seeker/profile" -> saveProfile(request, response, userId);
                case "/seeker/cv" -> saveCv(request, response, userId);
                case "/seeker/cv/delete" -> {
                    seekerService.deleteCv(userId);
                    LOG.info("CV deleted, user_id=" + userId);
                    redirect(request, response, "cv-deleted");
                }
                default -> response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            }
        } catch (SQLException e) {
            throw new ServletException("The change could not be saved because of a database error.", e);
        }
    }

    private void saveProfile(HttpServletRequest request, HttpServletResponse response, int userId)
            throws ServletException, IOException, SQLException {
        Map<String, String> form = WebSupport.read(request, PROFILE_FIELDS);
        try {
            seekerService.save(userId, form);
            LOG.info("Job Seeker profile saved, user_id=" + userId);
            redirect(request, response, "saved");
        } catch (ValidationException e) {
            WebSupport.refuse(request, response, e);
            showProfile(request, response, form);
        }
    }

    private void saveCv(HttpServletRequest request, HttpServletResponse response, int userId)
            throws ServletException, IOException, SQLException {
        Part file = WebSupport.uploadedCv(request);
        try {
            if (file == null) {
                throw new ValidationException(Map.of("cv", "error.cv.choose"));
            }
            try (InputStream data = file.getInputStream()) {
                seekerService.saveCv(userId, file.getSubmittedFileName(), data);
            }
            LOG.info("CV saved, user_id=" + userId);
            redirect(request, response, "cv-saved");
        } catch (ValidationException e) {
            WebSupport.refuse(request, response, e);
            showProfile(request, response, seekerService.toForm(seekerService.find(userId)));
        }
    }

    private void showProfile(HttpServletRequest request, HttpServletResponse response, Map<String, String> form)
            throws ServletException, IOException, SQLException {
        request.setAttribute("profile", seekerService.find(SessionUtil.currentUser(request).getUserId()));
        request.setAttribute("form", form);
        WebSupport.show(request, response, PROFILE_VIEW);
    }

    private static void redirect(HttpServletRequest request, HttpServletResponse response, String notice)
            throws IOException {
        response.sendRedirect(request.getContextPath() + "/seeker/profile?notice=" + notice);
    }
}
