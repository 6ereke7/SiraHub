package com.sirahub.controller;

import com.sirahub.dao.MyPostDAO;
import com.sirahub.model.SessionUser;
import com.sirahub.service.PostService;
import com.sirahub.service.ValidationException;
import com.sirahub.util.CsrfUtil;
import com.sirahub.util.SessionUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * My Posts: the member's own collection of posts and reposts, and the form to
 * change the text of their own post. AccessFilter lets in signed-in, active
 * Job Seekers, Employers and HR Managers (the /posts area); every query is
 * limited to the signed-in member's own rows.
 *
 * GET  /posts/mine?tab=all|posts|reposts&page=
 * GET  /posts/edit?id=     the form, for the member's own post (not a repost)
 * POST /posts/edit         id, title (articles), body
 *
 * Deleting a post and removing a repost use /posts/delete and /posts/repost
 * (PostServlet) with back=mine.
 */
@WebServlet(name = "MyPostsServlet", urlPatterns = {"/posts/mine", "/posts/edit"})
public class MyPostsServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private static final String LIST_VIEW = "/WEB-INF/views/posts/mine.jsp";
    private static final String EDIT_VIEW = "/WEB-INF/views/posts/edit.jsp";
    private static final Set<String> NOTICES = Set.of("deleted", "edited", "removed");

    private final transient PostService postService = new PostService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        SessionUser user = SessionUtil.currentUser(request);
        try {
            if ("/posts/mine".equals(request.getServletPath())) {
                MyPostDAO.Tab tab = tab(request.getParameter("tab"));
                request.setAttribute("tab", tab.name().toLowerCase(java.util.Locale.ROOT));
                request.setAttribute("collection",
                        postService.collection(user.getUserId(), tab, WebSupport.number(request, "page")));
                String notice = request.getParameter("notice");
                if (notice != null && NOTICES.contains(notice)) {
                    request.setAttribute("notice", notice);
                }
                MemberNav.prepare(request);
                WebSupport.show(request, response, LIST_VIEW);
                return;
            }
            MyPostDAO.MyPost post = postService.findOwn(user.getUserId(), WebSupport.number(request, "id"));
            if (post == null) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            Map<String, String> form = new HashMap<>();
            form.put("title", post.getTitle() == null ? "" : post.getTitle());
            form.put("body", post.getBody());
            showEdit(request, response, post, form);
        } catch (SQLException e) {
            throw new ServletException("Your posts could not be loaded because of a database error.", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!"/posts/edit".equals(request.getServletPath())) {
            response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }
        if (!CsrfUtil.isValid(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        int me = SessionUtil.currentUser(request).getUserId();
        int id = WebSupport.number(request, "id");
        Map<String, String> form = new HashMap<>();
        form.put("title", value(request, "title"));
        form.put("body", value(request, "body"));
        try {
            if (!postService.edit(me, id, form.get("title"), form.get("body"))) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            response.sendRedirect(request.getContextPath() + "/posts/mine?tab=posts&notice=edited#mine-" + id);
        } catch (ValidationException e) {
            try {
                MyPostDAO.MyPost post = postService.findOwn(me, id);
                if (post == null) {
                    response.sendError(HttpServletResponse.SC_NOT_FOUND);
                    return;
                }
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                request.setAttribute("errors", e.getFieldErrors());
                showEdit(request, response, post, form);
            } catch (SQLException ex) {
                throw new ServletException("Your post could not be loaded because of a database error.", ex);
            }
        } catch (SQLException e) {
            throw new ServletException("Your post could not be saved because of a database error.", e);
        }
    }

    private static void showEdit(HttpServletRequest request, HttpServletResponse response, MyPostDAO.MyPost post,
            Map<String, String> form) throws ServletException, IOException, SQLException {
        request.setAttribute("post", post);
        request.setAttribute("form", form);
        request.setAttribute("maxLength", "Article".equals(post.getKind()) ? PostService.MAX_ARTICLE : PostService.MAX_UPDATE);
        MemberNav.prepare(request);
        WebSupport.show(request, response, EDIT_VIEW);
    }

    private static MyPostDAO.Tab tab(String value) {
        if ("posts".equals(value)) {
            return MyPostDAO.Tab.POSTS;
        }
        return "reposts".equals(value) ? MyPostDAO.Tab.REPOSTS : MyPostDAO.Tab.ALL;
    }

    private static String value(HttpServletRequest request, String name) {
        String value = request.getParameter(name);
        return value == null ? "" : value;
    }
}
