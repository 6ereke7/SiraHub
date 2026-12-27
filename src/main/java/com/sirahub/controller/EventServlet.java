package com.sirahub.controller;

import com.sirahub.model.Event;
import com.sirahub.model.SessionUser;
import com.sirahub.service.EventService;
import com.sirahub.service.ValidationException;
import com.sirahub.util.CsrfUtil;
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
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Events. AccessFilter lets in signed-in, active Job Seekers, Employers and HR Managers.
 *
 * GET  /events?q=&format=&when=   recommended, upcoming (searched and filtered), and the reader's own
 * GET  /events/new, /events/edit?id=
 * GET  /events/view?id=           one event; the organiser also sees who answered
 * GET  /events/banner?id=         the banner photo
 * POST /events/create, /events/update (id): with an optional banner photo
 * POST /events/cancel, /events/delete      id: the organiser only
 * POST /events/respond            id, response = Interested, Attending or none
 */
@WebServlet(name = "EventServlet", urlPatterns = {"/events", "/events/new", "/events/edit", "/events/view",
        "/events/banner", "/events/create", "/events/update", "/events/cancel", "/events/delete", "/events/respond"})
@MultipartConfig(maxFileSize = 5L * 1024 * 1024 + 1024, maxRequestSize = 6L * 1024 * 1024)
public class EventServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private static final String VIEWS = "/WEB-INF/views/events/";
    private static final List<String> FIELDS = List.of("title", "description", "format", "location", "onlineLink",
            "startsAt", "endsAt");
    private static final Set<String> NOTICES = Set.of("created", "updated", "cancelled", "deleted", "interested",
            "attending", "none");
    private static final Map<String, Integer> WHEN = Map.of("week", 7, "month", 31);

    private final transient EventService eventService = new EventService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        SessionUser user = SessionUtil.currentUser(request);
        int me = user.getUserId();
        try {
            String notice = request.getParameter("notice");
            if (notice != null && NOTICES.contains(notice)) {
                request.setAttribute("notice", notice);
            }
            switch (request.getServletPath()) {
                case "/events" -> {
                    String query = request.getParameter("q");
                    query = query == null ? "" : query.strip();
                    if (query.length() > 100) {
                        query = query.substring(0, 100);
                    }
                    String format = request.getParameter("format");
                    format = format != null && EventService.FORMATS.contains(format) ? format : "";
                    String when = request.getParameter("when");
                    when = when != null && WHEN.containsKey(when) ? when : "";
                    request.setAttribute("query", query);
                    request.setAttribute("format", format);
                    request.setAttribute("when", when);
                    request.setAttribute("events", eventService.overview(me, query, format, WHEN.getOrDefault(when, 0)));
                    MemberNav.prepare(request);
                    WebSupport.show(request, response, VIEWS + "home.jsp");
                }
                case "/events/new" -> form(request, response, null, Map.of("format", "Online"));
                case "/events/edit" -> {
                    Event event = eventService.find(me, WebSupport.number(request, "id"));
                    if (event == null || !event.isMine() || event.isCancelled()) {
                        response.sendError(HttpServletResponse.SC_NOT_FOUND);
                        return;
                    }
                    form(request, response, event, Map.of("title", event.getTitle(),
                            "description", event.getDescription(), "format", event.getFormat(),
                            "location", nullToEmpty(event.getLocation()), "onlineLink", nullToEmpty(event.getOnlineLink()),
                            "startsAt", event.getStartsInput(), "endsAt", event.getEndsInput()));
                }
                case "/events/view" -> {
                    Event event = eventService.find(me, WebSupport.number(request, "id"));
                    if (event == null) {
                        response.sendError(HttpServletResponse.SC_NOT_FOUND);
                        return;
                    }
                    request.setAttribute("event", event);
                    if (event.isMine()) {
                        request.setAttribute("attendees", eventService.people(event.getEventId(), "Attending"));
                        request.setAttribute("interestedPeople", eventService.people(event.getEventId(), "Interested"));
                    }
                    MemberNav.prepare(request);
                    WebSupport.show(request, response, VIEWS + "view.jsp");
                }
                case "/events/banner" -> {
                    Path file = eventService.banner(WebSupport.number(request, "id"));
                    if (file == null) {
                        response.sendError(HttpServletResponse.SC_NOT_FOUND);
                        return;
                    }
                    response.setContentType("image/jpeg");
                    response.setHeader("X-Content-Type-Options", "nosniff");
                    response.setHeader("Cache-Control", "private, max-age=3600");
                    response.setContentLengthLong(Files.size(file));
                    Files.copy(file, response.getOutputStream());
                }
                default -> response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            }
        } catch (SQLException e) {
            throw new ServletException("Events could not be loaded because of a database error.", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String path = request.getServletPath();
        boolean save = "/events/create".equals(path) || "/events/update".equals(path);
        if (!save && !Set.of("/events/cancel", "/events/delete", "/events/respond").contains(path)) {
            response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }
        SessionUser user = SessionUtil.currentUser(request);
        int me = user.getUserId();
        try {
            if (save) {
                save(request, response, user, "/events/create".equals(path));
                return;
            }
            if (!CsrfUtil.isValid(request)) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN);
                return;
            }
            int eventId = WebSupport.number(request, "id");
            String back = request.getContextPath() + "/events/view?id=" + eventId;
            switch (path) {
                case "/events/cancel" -> {
                    if (!eventService.cancel(me, user.getFullName(), eventId)) {
                        response.sendError(HttpServletResponse.SC_NOT_FOUND);
                        return;
                    }
                    response.sendRedirect(back + "&notice=cancelled");
                }
                case "/events/delete" -> {
                    if (!eventService.delete(me, eventId)) {
                        response.sendError(HttpServletResponse.SC_NOT_FOUND);
                        return;
                    }
                    response.sendRedirect(request.getContextPath() + "/events?notice=deleted");
                }
                default -> {
                    String answer = request.getParameter("response");
                    String chosen = "none".equals(answer) ? null : answer;
                    if (!eventService.respond(me, user.getFullName(), eventId, chosen)) {
                        response.sendError(HttpServletResponse.SC_CONFLICT);
                        return;
                    }
                    String notice = chosen == null ? "none" : chosen.toLowerCase(java.util.Locale.ROOT);
                    response.sendRedirect("list".equals(request.getParameter("back"))
                            ? request.getContextPath() + "/events?notice=" + notice + "#event-" + eventId
                            : back + "&notice=" + notice);
                }
            }
        } catch (SQLException e) {
            throw new ServletException("The event could not be changed because of a database error.", e);
        }
    }

    private void save(HttpServletRequest request, HttpServletResponse response, SessionUser user, boolean create)
            throws ServletException, IOException, SQLException {
        int eventId = WebSupport.number(request, "id");
        Event event = create ? null : eventService.find(user.getUserId(), eventId);
        if (WebSupport.isRefused(request, response)) {
            if ("error.cv.size".equals(request.getAttribute("formError"))) {
                request.setAttribute("formError", "register.fix");
                request.setAttribute("errors", Map.of("banner", "error.post.photo.size"));
            }
            form(request, response, event, Map.of("format", "Online"));
            return;
        }
        Map<String, String> input = WebSupport.read(request, FIELDS);
        if (!create && (event == null || !event.isMine() || event.isCancelled())) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        Part banner = request.getPart("banner");
        boolean chosen = banner != null && banner.getSubmittedFileName() != null
                && !banner.getSubmittedFileName().isBlank() && banner.getSize() > 0;
        try (InputStream data = chosen ? banner.getInputStream() : null) {
            if (create) {
                eventId = eventService.create(user.getUserId(), input, data);
            } else if (!eventService.update(user.getUserId(), eventId, input, data,
                    request.getParameter("removeBanner") != null)) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
        } catch (ValidationException e) {
            WebSupport.refuse(request, response, e);
            form(request, response, event, input);
            return;
        }
        response.sendRedirect(request.getContextPath() + "/events/view?id=" + eventId
                + "&notice=" + (create ? "created" : "updated"));
    }

    private void form(HttpServletRequest request, HttpServletResponse response, Event event, Map<String, String> form)
            throws ServletException, IOException, SQLException {
        request.setAttribute("event", event);
        request.setAttribute("form", form);
        MemberNav.prepare(request);
        WebSupport.show(request, response, VIEWS + "form.jsp");
    }

    private static String nullToEmpty(String text) {
        return text == null ? "" : text;
    }
}
