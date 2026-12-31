package com.sirahub.controller;

import com.sirahub.model.Post;
import com.sirahub.model.SessionUser;
import com.sirahub.service.PostMediaStorage;
import com.sirahub.service.PostService;
import com.sirahub.service.PostService.Outcome;
import com.sirahub.service.PostService.MediaKind;
import com.sirahub.service.PostService.StoredMedia;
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
import java.io.OutputStream;
import java.nio.channels.Channels;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Updates and articles shared with connections. AccessFilter lets in signed-in,
 * active Job Seekers, Employers and HR Managers only.
 *
 * GET  /posts?page=&kind=article  the updates of the member and their connections, with the form
 * POST /posts/create              kind, title, body, photo or video, back=dashboard
 * POST /posts/delete              id: only the author's own post
 * GET  /posts/media?id=           the photo or video of a post the reader may see
 * GET  /posts/view?id=            one post with all its comments
 * POST /posts/like                id, on (1 like, 0 take back), back
 * POST /posts/repost              id, on (1 repost, 0 take back), back
 * POST /posts/comment             id, parent (0 or a comment), body, back
 * POST /posts/comment/delete      id: the reader's comment, or a comment on the reader's post
 *
 * The four actions return to "back" (a page of SiraHub) at the post. When
 * dashboard.js sends them (header X-SiraHub-Fetch), the answer is the updated post
 * itself, which the script puts in place.
 */
@WebServlet(name = "PostServlet", urlPatterns = {"/posts", "/posts/create", "/posts/delete", "/posts/media",
        "/posts/view", "/posts/like", "/posts/repost", "/posts/comment", "/posts/comment/delete"})
@MultipartConfig(maxRequestSize = PostMediaStorage.MAX_VIDEO_BYTES + 1024 * 1024)
public class PostServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private static final String VIEW = "/WEB-INF/views/posts/home.jsp";
    private static final String ONE_VIEW = "/WEB-INF/views/posts/view.jsp";
    private static final String CARD_VIEW = "/WEB-INF/views/posts/card.jsp";
    private static final Set<String> ACTIONS = Set.of("/posts/like", "/posts/repost", "/posts/comment",
            "/posts/comment/delete");
    private static final Set<String> NOTICES = Set.of("posted", "deleted");
    private static final Pattern RANGE = Pattern.compile("bytes=(\\d{0,18})-(\\d{0,18})");

    private final transient PostService postService = new PostService();
    private final transient com.sirahub.service.GroupService groupService = new com.sirahub.service.GroupService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        SessionUser user = SessionUtil.currentUser(request);
        try {
            switch (request.getServletPath()) {
                case "/posts" -> {
                    String notice = request.getParameter("notice");
                    if (notice != null && NOTICES.contains(notice)) {
                        request.setAttribute("postNotice", notice);
                    }
                    show(request, response, Map.of("kind", "article".equals(request.getParameter("kind"))
                            ? "article" : "update"));
                }
                case "/posts/media" -> sendMedia(request, response, user.getUserId());
                case "/posts/view" -> {
                    Post post = postService.view(user.getUserId(), WebSupport.number(request, "id"));
                    if (post == null) {
                        response.sendError(HttpServletResponse.SC_NOT_FOUND);
                        return;
                    }
                    request.setAttribute("post", post);
                    MemberNav.prepare(request);
                    WebSupport.show(request, response, ONE_VIEW);
                }
                default -> response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            }
        } catch (SQLException e) {
            throw new ServletException("Updates could not be loaded because of a database error.", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String path = request.getServletPath();
        if (ACTIONS.contains(path)) {
            react(request, response, path);
            return;
        }
        if (!"/posts/create".equals(path) && !"/posts/delete".equals(path)) {
            response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }
        SessionUser user = SessionUtil.currentUser(request);
        try {
            if (isUpload(request)) {
                try {
                    request.getParts();
                } catch (IllegalStateException e) {
                    // Larger than the upload limit: nothing was read, so the form is shown again empty.
                    response.setStatus(HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE);
                    request.setAttribute("errors", Map.of("media", "error.post.video.size"));
                    show(request, response, Map.of("kind", "update"));
                    return;
                }
            }
            if (!CsrfUtil.isValid(request)) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN);
                return;
            }
            boolean toDashboard = "dashboard".equals(request.getParameter("back")) && user.isJobSeeker();
            if ("/posts/delete".equals(path)) {
                if (!postService.delete(WebSupport.number(request, "id"), user.getUserId())) {
                    response.sendError(HttpServletResponse.SC_NOT_FOUND);
                    return;
                }
                String back = request.getParameter("back");
                response.sendRedirect(request.getContextPath() + (toDashboard ? "/seeker?notice=deleted#updates"
                        : "mine".equals(back) ? "/posts/mine?notice=deleted"
                        : "mine-reposts".equals(back) ? "/posts/mine?tab=reposts&notice=removed"
                        : "/posts?notice=deleted"));
                return;
            }
            create(request, response, user, toDashboard);
        } catch (SQLException e) {
            throw new ServletException("The update could not be saved because of a database error.", e);
        }
    }

    /** Like, repost, comment or delete a comment; see the class comment. */
    private void react(HttpServletRequest request, HttpServletResponse response, String path)
            throws ServletException, IOException {
        if (!CsrfUtil.isValid(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        SessionUser user = SessionUtil.currentUser(request);
        int me = user.getUserId();
        int id = WebSupport.number(request, "id");
        boolean on = !"0".equals(request.getParameter("on"));
        try {
            boolean found;
            switch (path) {
                case "/posts/like" -> found = postService.like(me, user.getFullName(), id, on) == Outcome.DONE;
                case "/posts/repost" -> {
                    found = postService.repost(me, user.getFullName(), id, on) == Outcome.DONE;
                    if (found && on && isFetch(request)) {
                        // The new repost too, so the page can put it at the top of the feed at once.
                        request.setAttribute("newRepost", postService.repostOf(me, id));
                    }
                }
                case "/posts/comment" -> {
                    try {
                        found = postService.comment(me, user.getFullName(), id, WebSupport.number(request, "parent"),
                                request.getParameter("body")) != 0;
                    } catch (ValidationException e) {
                        refuse(request, response, e.getFieldErrors().get("comment"));
                        return;
                    }
                }
                default -> found = postService.deleteComment(me, id) != 0;
            }
            if (!found) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            int card = WebSupport.number(request, "card");
            if (isFetch(request)) {
                // The post as the page shows it: a repost of the post, or the post itself.
                Post post = postService.card(me, card != 0 ? card : id);
                if (post == null) {
                    response.setStatus(HttpServletResponse.SC_NO_CONTENT);
                    return;
                }
                request.setAttribute("p", post);
                // A post of a group: its owner and admins keep their Delete button on the updated card.
                Post shown = post.getTarget();
                if (shown.isInGroup()) {
                    com.sirahub.model.Group group = groupService.find(me, shown.getGroupId());
                    request.setAttribute("groupManager", group != null && group.isManager());
                }
                request.setAttribute("postReturn", back(request));
                request.setAttribute("postFull", "/posts/view".equals(stripQuery(back(request))));
                MemberNav.prepare(request);
                WebSupport.show(request, response, CARD_VIEW);
                return;
            }
            response.sendRedirect(request.getContextPath() + back(request) + "#post-" + (card != 0 ? card : id));
        } catch (SQLException e) {
            throw new ServletException("The post could not be changed because of a database error.", e);
        }
    }

    /** A comment that cannot be saved: the reason in plain text for dashboard.js, or the post's page. */
    private void refuse(HttpServletRequest request, HttpServletResponse response, String errorKey)
            throws IOException, ServletException, SQLException {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        if (isFetch(request)) {
            response.setContentType("text/plain;charset=UTF-8");
            response.getWriter().write(WebSupport.text(request, errorKey));
            return;
        }
        int me = SessionUtil.currentUser(request).getUserId();
        Post post = postService.view(me, WebSupport.number(request, "id"));
        if (post == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        request.setAttribute("post", post);
        request.setAttribute("commentError", errorKey);
        MemberNav.prepare(request);
        WebSupport.show(request, response, ONE_VIEW);
    }

    /** The page to return to: a page of SiraHub given by the form, or the updates. */
    private static String back(HttpServletRequest request) {
        String back = request.getParameter("back");
        return back != null && back.length() < 300 && NotificationServlet.isSafe(back) && !back.contains("#")
                ? back : "/posts";
    }

    private static String stripQuery(String path) {
        int q = path.indexOf('?');
        return q < 0 ? path : path.substring(0, q);
    }

    private static boolean isFetch(HttpServletRequest request) {
        return "1".equals(request.getHeader("X-SiraHub-Fetch"));
    }

    private void create(HttpServletRequest request, HttpServletResponse response, SessionUser user,
            boolean toDashboard) throws ServletException, IOException, SQLException {
        boolean article = "article".equals(request.getParameter("kind"));
        Map<String, String> form = new LinkedHashMap<>();
        form.put("kind", article ? "article" : "update");
        form.put("title", value(request.getParameter("title")));
        form.put("body", value(request.getParameter("body")));
        Part photo = chosen(request, "photo");
        Part video = chosen(request, "video");
        try {
            if (photo != null && video != null) {
                throw new ValidationException(Map.of("media", "error.post.media.both"));
            }
            Part part = photo != null ? photo : video;
            MediaKind kind = photo != null ? MediaKind.PHOTO : MediaKind.VIDEO;
            if (part == null) {
                postService.create(user.getUserId(), user.getFullName(), article, form.get("title"), form.get("body"), null, null, 0);
            } else {
                try (InputStream data = part.getInputStream()) {
                    postService.create(user.getUserId(), user.getFullName(), article, form.get("title"), form.get("body"), kind, data, 0);
                }
            }
        } catch (ValidationException e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            request.setAttribute("errors", e.getFieldErrors());
            show(request, response, form);
            return;
        }
        response.sendRedirect(request.getContextPath() + (toDashboard ? "/seeker?notice=posted#updates"
                : "/posts?notice=posted"));
    }

    private void show(HttpServletRequest request, HttpServletResponse response, Map<String, String> form)
            throws ServletException, IOException, SQLException {
        int me = SessionUtil.currentUser(request).getUserId();
        request.setAttribute("form", form);
        request.setAttribute("feed", postService.feed(me, WebSupport.number(request, "page")));
        MemberNav.prepare(request);
        WebSupport.show(request, response, VIEW);
    }

    /**
     * Sends a photo or video. Videos can be requested in parts (one byte range),
     * so that browsers can show the length and jump to any point.
     */
    private void sendMedia(HttpServletRequest request, HttpServletResponse response, int readerId)
            throws IOException, SQLException {
        StoredMedia media = postService.media(WebSupport.number(request, "id"), readerId);
        if (media == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        long size = Files.size(media.file());
        response.setContentType(media.contentType());
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("Content-Disposition", "inline");
        response.setHeader("Cache-Control", "private, max-age=3600");
        response.setHeader("Accept-Ranges", "bytes");
        long start = 0;
        long end = size - 1;
        String range = request.getHeader("Range");
        if (range != null && size > 0) {
            Matcher m = RANGE.matcher(range.trim());
            if (!m.matches() || (m.group(1).isEmpty() && m.group(2).isEmpty())) {
                tooFar(response, size);
                return;
            }
            if (m.group(1).isEmpty()) {
                // The last n bytes.
                start = Math.max(0, size - Long.parseLong(m.group(2)));
            } else {
                start = Long.parseLong(m.group(1));
                if (!m.group(2).isEmpty()) {
                    end = Math.min(end, Long.parseLong(m.group(2)));
                }
            }
            if (start > end || start >= size) {
                tooFar(response, size);
                return;
            }
            response.setStatus(HttpServletResponse.SC_PARTIAL_CONTENT);
            response.setHeader("Content-Range", "bytes " + start + "-" + end + "/" + size);
        }
        long length = end - start + 1;
        response.setContentLengthLong(Math.max(0, length));
        if (length <= 0) {
            return;
        }
        try (FileChannel channel = FileChannel.open(media.file(), StandardOpenOption.READ)) {
            OutputStream out = response.getOutputStream();
            long sent = 0;
            while (sent < length) {
                long done = channel.transferTo(start + sent, length - sent, Channels.newChannel(out));
                if (done <= 0) {
                    break;
                }
                sent += done;
            }
        }
    }

    private static void tooFar(HttpServletResponse response, long size) throws IOException {
        response.setHeader("Content-Range", "bytes */" + size);
        response.sendError(HttpServletResponse.SC_REQUESTED_RANGE_NOT_SATISFIABLE);
    }

    private static Part chosen(HttpServletRequest request, String name) throws ServletException, IOException {
        if (!isUpload(request)) {
            return null;
        }
        Part part = request.getPart(name);
        boolean chosen = part != null && part.getSubmittedFileName() != null
                && !part.getSubmittedFileName().isBlank();
        return chosen ? part : null;
    }

    private static boolean isUpload(HttpServletRequest request) {
        String type = request.getContentType();
        return type != null && type.toLowerCase(Locale.ROOT).startsWith("multipart/form-data");
    }

    private static String value(String text) {
        return text == null ? "" : text;
    }
}
