package com.sirahub.controller;

import com.sirahub.model.MessageThread;
import com.sirahub.model.SessionUser;
import com.sirahub.service.MessageFileStorage;
import com.sirahub.service.MessageService;
import com.sirahub.service.MessageService.OpenedFile;
import com.sirahub.service.MessageService.Outcome;
import com.sirahub.service.MessageService.Updates;
import com.sirahub.service.PostService;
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
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.SQLException;
import java.util.Locale;
import java.util.Map;

/**
 * Private messages (Phase 3 of the expansion). AccessFilter lets in signed-in,
 * active Job Seekers, Employers and HR Managers only.
 *
 * GET  /messages?q=&new=1&share=  conversations (searched), or connections to start one with
 * GET  /messages/with?id=&share=  the conversation with one member (marks it read)
 * GET  /messages/updates?id=&after=  new messages of an open conversation, for messages.js
 * GET  /messages/file?id=         a file or picture of a message the reader sent or received
 * POST /messages/send             id, body, file: only to a connection
 * POST /messages/unread           id: marks the conversation unread again
 *
 * share names a post to send: its address is put in the message box.
 */
@WebServlet(name = "MessageServlet", urlPatterns = {"/messages", "/messages/with", "/messages/send",
        "/messages/updates", "/messages/file", "/messages/unread"})
@MultipartConfig(maxRequestSize = MessageFileStorage.MAX_FILE_BYTES + 1024 * 1024)
public class MessageServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private static final String VIEW = "/WEB-INF/views/messages/home.jsp";
    private static final String UPDATES_VIEW = "/WEB-INF/views/messages/updates.jsp";

    private final transient MessageService messageService = new MessageService();
    private final transient PostService postService = new PostService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        int me = SessionUtil.currentUser(request).getUserId();
        try {
            switch (request.getServletPath()) {
                case "/messages" -> {
                    share(request, me);
                    show(request, response, null);
                }
                case "/messages/with" -> {
                    MessageThread thread = messageService.open(me, WebSupport.number(request, "id"));
                    if (thread == null) {
                        response.sendError(HttpServletResponse.SC_NOT_FOUND);
                        return;
                    }
                    int post = share(request, me);
                    if (post != 0 && thread.isCanSend()) {
                        request.setAttribute("form", Map.of("body", postAddress(request, post)));
                    }
                    request.setAttribute("notConnected", "not-connected".equals(request.getParameter("notice")));
                    show(request, response, thread);
                }
                case "/messages/updates" -> {
                    Updates updates = messageService.updates(me, WebSupport.number(request, "id"),
                            WebSupport.number(request, "after"));
                    if (updates == null) {
                        response.sendError(HttpServletResponse.SC_NOT_FOUND);
                        return;
                    }
                    request.setAttribute("updates", updates);
                    request.setAttribute("otherId", WebSupport.number(request, "id"));
                    WebSupport.show(request, response, UPDATES_VIEW);
                }
                case "/messages/file" -> sendFile(request, response, me);
                default -> response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            }
        } catch (SQLException e) {
            throw new ServletException("Messages could not be loaded because of a database error.", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String path = request.getServletPath();
        if (!"/messages/send".equals(path) && !"/messages/unread".equals(path)) {
            response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }
        if (isUpload(request)) {
            try {
                request.getParts();
            } catch (IllegalStateException e) {
                // Larger than the limit: nothing was read, not even the CSRF token.
                response.setStatus(HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE);
                if (isFetch(request)) {
                    plain(response, WebSupport.text(request, "error.message.file.size"));
                } else {
                    request.setAttribute("tooLarge", true);
                    try {
                        show(request, response, null);
                    } catch (SQLException ex) {
                        throw new ServletException("Messages could not be loaded because of a database error.", ex);
                    }
                }
                return;
            }
        }
        if (!CsrfUtil.isValid(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        SessionUser user = SessionUtil.currentUser(request);
        int otherId = WebSupport.number(request, "id");
        try {
            if ("/messages/unread".equals(path)) {
                if (!messageService.markUnread(user.getUserId(), otherId)) {
                    response.sendError(HttpServletResponse.SC_NOT_FOUND);
                    return;
                }
                response.sendRedirect(request.getContextPath() + "/messages?notice=unread");
                return;
            }
            send(request, response, user, otherId);
        } catch (SQLException e) {
            throw new ServletException("The message could not be sent because of a database error.", e);
        }
    }

    private void send(HttpServletRequest request, HttpServletResponse response, SessionUser user, int otherId)
            throws ServletException, IOException, SQLException {
        String body = request.getParameter("body");
        Part file = chosen(request);
        try {
            Outcome outcome;
            if (file == null) {
                outcome = messageService.send(user.getUserId(), user.getFullName(), otherId, body);
            } else {
                try (InputStream data = file.getInputStream()) {
                    outcome = messageService.send(user.getUserId(), user.getFullName(), otherId, body, data,
                            file.getSubmittedFileName());
                }
            }
            switch (outcome) {
                case SENT -> {
                    if (isFetch(request)) {
                        response.setStatus(HttpServletResponse.SC_NO_CONTENT);
                    } else {
                        response.sendRedirect(request.getContextPath() + "/messages/with?id=" + otherId + "#latest");
                    }
                }
                case NOT_CONNECTED -> {
                    if (isFetch(request)) {
                        response.setStatus(HttpServletResponse.SC_CONFLICT);
                        plain(response, WebSupport.text(request, "msg.closed"));
                    } else {
                        response.sendRedirect(request.getContextPath() + "/messages/with?id=" + otherId
                                + "&notice=not-connected");
                    }
                }
                default -> response.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        } catch (ValidationException e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            Map<String, String> errors = e.getFieldErrors();
            if (isFetch(request)) {
                plain(response, WebSupport.text(request, errors.values().iterator().next()));
                return;
            }
            MessageThread thread = messageService.open(user.getUserId(), otherId);
            if (thread == null) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            request.setAttribute("errors", errors);
            request.setAttribute("form", Map.of("body", body == null ? "" : body));
            show(request, response, thread);
        }
    }

    /** The page: the conversation list, and the open conversation if there is one. */
    private void show(HttpServletRequest request, HttpServletResponse response, MessageThread thread)
            throws SQLException, ServletException, IOException {
        int me = SessionUtil.currentUser(request).getUserId();
        String words = request.getParameter("q");
        boolean starting = "1".equals(request.getParameter("new"));
        request.setAttribute("q", words == null ? "" : words.strip());
        request.setAttribute("starting", starting);
        request.setAttribute("conversations", messageService.conversations(me, words));
        if (starting || thread == null) {
            request.setAttribute("contacts", messageService.contacts(me));
        }
        request.setAttribute("thread", thread);
        request.setAttribute("notice", "unread".equals(request.getParameter("notice")) ? "unread" : null);
        MemberNav.prepare(request);
        WebSupport.show(request, response, VIEW);
    }

    /** The post named by "share", if the reader may read it; also tells the page. */
    private int share(HttpServletRequest request, int me) throws SQLException {
        int post = postService.shareable(me, WebSupport.number(request, "share"));
        if (post != 0) {
            request.setAttribute("sharePost", post);
        }
        return post;
    }

    /** The full address of a post's page, as the reader's browser reaches SiraHub. */
    private static String postAddress(HttpServletRequest request, int postId) {
        StringBuffer url = request.getRequestURL();
        String base = url.substring(0, url.length() - request.getRequestURI().length());
        return base + request.getContextPath() + PostService.page(postId);
    }

    /**
     * Sends a file of a message. Pictures (stored again by SiraHub as JPEG) are
     * shown; every other file is a download and never shown inside the site.
     */
    private void sendFile(HttpServletRequest request, HttpServletResponse response, int me)
            throws IOException, SQLException {
        OpenedFile opened = messageService.attachment(me, WebSupport.number(request, "id"));
        if (opened == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        boolean download = !opened.image() || "1".equals(request.getParameter("download"));
        String encoded = URLEncoder.encode(opened.name(), StandardCharsets.UTF_8).replace("+", "%20");
        String ascii = opened.name().replaceAll("[^\\x20-\\x7e]|[\"\\\\]", "_");
        response.setContentType(opened.contentType());
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("Content-Security-Policy", "default-src 'none'; sandbox");
        response.setHeader("Cache-Control", "private, max-age=3600");
        response.setHeader("Content-Disposition", (download ? "attachment" : "inline")
                + "; filename=\"" + ascii + "\"; filename*=UTF-8''" + encoded);
        response.setContentLengthLong(Files.size(opened.file()));
        Files.copy(opened.file(), response.getOutputStream());
    }

    private static Part chosen(HttpServletRequest request) throws ServletException, IOException {
        if (!isUpload(request)) {
            return null;
        }
        Part part = request.getPart("file");
        boolean chosen = part != null && part.getSubmittedFileName() != null && !part.getSubmittedFileName().isBlank()
                && part.getSize() > 0;
        return chosen ? part : null;
    }

    private static boolean isUpload(HttpServletRequest request) {
        String type = request.getContentType();
        return type != null && type.toLowerCase(Locale.ROOT).startsWith("multipart/form-data");
    }

    private static boolean isFetch(HttpServletRequest request) {
        return "1".equals(request.getHeader("X-SiraHub-Fetch"));
    }

    private static void plain(HttpServletResponse response, String text) throws IOException {
        response.setContentType("text/plain;charset=UTF-8");
        response.getWriter().write(text);
    }
}
