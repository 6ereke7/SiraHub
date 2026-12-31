package com.sirahub.controller;

import com.sirahub.dao.AdminDAO.CategoryRow;
import com.sirahub.service.AdminToolsService;
import com.sirahub.service.ValidationException;
import com.sirahub.util.CsrfUtil;
import com.sirahub.util.LanguageUtil;
import com.sirahub.util.SessionUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * The Admin adds, edits and deletes job categories (FR-43). A category that a
 * vacancy uses cannot be deleted. AccessFilter lets only Admins in.
 *
 * GET  /admin/categories          the list and the form for a new category
 * POST /admin/categories          adds one
 * GET  /admin/category?id=        the form to change one
 * POST /admin/category            saves the change
 * POST /admin/category/delete     id, moveTo: deletes an unused one, or moves its vacancies to moveTo first
 */
@WebServlet(name = "AdminCategoryServlet",
        urlPatterns = {"/admin/categories", "/admin/category", "/admin/category/delete"})
public class AdminCategoryServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private static final String LIST_VIEW = "/WEB-INF/views/admin/categories.jsp";
    private static final String EDIT_VIEW = "/WEB-INF/views/admin/category.jsp";

    private final transient AdminToolsService adminTools = new AdminToolsService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            switch (request.getServletPath()) {
                case "/admin/categories" -> showList(request, response);
                case "/admin/category" -> {
                    CategoryRow category = adminTools.category(AdminTools.number(request, "id"));
                    if (category == null) {
                        response.sendError(HttpServletResponse.SC_NOT_FOUND);
                        return;
                    }
                    Map<String, String> form = new HashMap<>();
                    form.put("name", category.getName());
                    form.put("description", category.getDescription() == null ? "" : category.getDescription());
                    request.setAttribute("form", form);
                    showEdit(request, response, category);
                }
                default -> response.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        } catch (SQLException e) {
            throw new ServletException("The categories could not be loaded because of a database error.", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            String path = request.getServletPath();
            if (!CsrfUtil.isValid(request)) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN);
                return;
            }
            switch (path) {
                case "/admin/categories" -> save(request, response, 0);
                case "/admin/category" -> {
                    int id = AdminTools.number(request, "id");
                    CategoryRow category = adminTools.category(id);
                    if (category == null) {
                        response.sendError(HttpServletResponse.SC_NOT_FOUND);
                        return;
                    }
                    save(request, response, id);
                }
                case "/admin/category/delete" -> {
                    AdminToolsService.DeleteResult result = adminTools.deleteCategory(
                            SessionUtil.currentUser(request).getUserId(), AdminTools.number(request, "id"),
                            AdminTools.number(request, "moveTo"));
                    response.sendRedirect(request.getContextPath() + "/admin/categories?notice="
                            + switch (result) {
                                case DONE -> "deleted";
                                case IN_USE -> "inuse";
                                case MISSING -> "missing";
                                case BAD_TARGET -> "badtarget";
                            });
                }
                default -> response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            }
        } catch (SQLException e) {
            throw new ServletException("The category could not be saved because of a database error.", e);
        }
    }

    private void save(HttpServletRequest request, HttpServletResponse response, int id)
            throws ServletException, IOException, SQLException {
        Map<String, String> form = new HashMap<>();
        form.put("name", value(request, "name"));
        form.put("description", value(request, "description"));
        try {
            if (!adminTools.saveCategory(SessionUtil.currentUser(request).getUserId(), id, form)) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            response.sendRedirect(request.getContextPath() + "/admin/categories?notice=" + (id == 0 ? "added" : "saved"));
        } catch (ValidationException e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            request.setAttribute("form", form);
            request.setAttribute("errors", e.getFieldErrors());
            if (id == 0) {
                showList(request, response);
            } else {
                showEdit(request, response, adminTools.category(id));
            }
        }
    }

    private void showList(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException, SQLException {
        request.setAttribute("categories", adminTools.categories());
        String notice = request.getParameter("notice");
        if (notice != null && notice.matches("added|saved|deleted|inuse|missing|badtarget")) {
            request.setAttribute("notice", notice.toLowerCase(Locale.ROOT));
        }
        LanguageUtil.choose(request, response);
        request.getRequestDispatcher(LIST_VIEW).forward(request, response);
    }

    private static void showEdit(HttpServletRequest request, HttpServletResponse response, CategoryRow category)
            throws ServletException, IOException {
        request.setAttribute("category", category);
        LanguageUtil.choose(request, response);
        request.getRequestDispatcher(EDIT_VIEW).forward(request, response);
    }

    private static String value(HttpServletRequest request, String name) {
        String value = request.getParameter(name);
        return value == null ? "" : value;
    }
}
