package com.sirahub.controller;

import com.sirahub.model.NetworkMember;
import com.sirahub.model.SessionUser;
import com.sirahub.service.FollowService;
import com.sirahub.service.NetworkService;
import com.sirahub.service.NetworkService.Outcome;
import com.sirahub.util.CsrfUtil;
import com.sirahub.util.SessionUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;

/**
 * My Network (Phase 2 of the expansion). AccessFilter lets in signed-in,
 * active Job Seekers, Employers and HR Managers only.
 *
 * GET  /network?q=          requests, connections and member search
 * POST /network/connect     id = the other member; sends a request, or accepts theirs
 * POST /network/accept      id
 * POST /network/decline     id
 * POST /network/withdraw    id
 * POST /network/remove      id
 * POST /network/follow      id, back: follow a member (see their posts); no answer needed
 * POST /network/unfollow    id, back
 * GET  /network/follows?tab=followers|following  who follows the member, and whom they follow
 *
 * After a change the member returns to the page they came from: the profile
 * (back=profile) or My Network, with their search kept.
 */
@WebServlet(name = "NetworkServlet", urlPatterns = {"/network", "/network/connect", "/network/accept",
        "/network/decline", "/network/withdraw", "/network/remove", "/network/follow", "/network/unfollow",
        "/network/follows"})
public class NetworkServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private static final String VIEW = "/WEB-INF/views/network/home.jsp";

    private final transient NetworkService networkService = new NetworkService();
    private final transient FollowService followService = new FollowService();

    /** People you may know on My Network. */
    private static final int SUGGESTIONS = 8;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if ("/network/follows".equals(request.getServletPath())) {
            follows(request, response);
            return;
        }
        if (!"/network".equals(request.getServletPath())) {
            response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }
        SessionUser user = SessionUtil.currentUser(request);
        String query = request.getParameter("q");
        query = query == null ? "" : query.strip();
        try {
            request.setAttribute("network", networkService.overview(user.getUserId(), query));
            request.setAttribute("query", query);
            request.setAttribute("queryTooShort", !query.isEmpty() && !NetworkService.isSearchable(query));
            request.setAttribute("notice", notice(request.getParameter("notice")));
            request.setAttribute("suggestions", followService.suggestions(user.getUserId(), SUGGESTIONS));
            request.setAttribute("followCounts", followService.counts(user.getUserId()));
            MemberNav.prepare(request);
            WebSupport.show(request, response, VIEW);
        } catch (SQLException e) {
            throw new ServletException("My Network could not be loaded because of a database error.", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if ("/network".equals(request.getServletPath())) {
            response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }
        if (!CsrfUtil.isValid(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        SessionUser user = SessionUtil.currentUser(request);
        int me = user.getUserId();
        int otherId = WebSupport.number(request, "id");
        String path = request.getServletPath();
        if ("/network/follow".equals(path) || "/network/unfollow".equals(path)) {
            follow(request, response, user, otherId, "/network/follow".equals(path));
            return;
        }
        try {
            Outcome outcome = switch (request.getServletPath()) {
                case "/network/connect" -> networkService.connect(me, user.getFullName(), otherId);
                case "/network/accept" -> networkService.accept(me, user.getFullName(), otherId);
                case "/network/decline" -> networkService.decline(me, otherId);
                case "/network/withdraw" -> networkService.withdraw(me, otherId);
                default -> networkService.remove(me, otherId);
            };
            if (outcome == Outcome.NOT_FOUND) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            response.sendRedirect(request.getContextPath() + back(request, me, otherId, outcome));
        } catch (SQLException e) {
            throw new ServletException("The connection could not be changed because of a database error.", e);
        }
    }

    /** Only two places to return to, so the address can never lead off the site. */
    private String back(HttpServletRequest request, int me, int otherId, Outcome outcome) throws SQLException {
        String notice = outcome.name().toLowerCase(java.util.Locale.ROOT).replace('_', '-');
        // From a notification card or a list of suggestions: back to that page of SiraHub.
        String page = request.getParameter("back");
        if (NotificationServlet.isSafe(page) && (page.startsWith("/notifications") || page.startsWith("/network/follows"))) {
            return page;
        }
        if ("profile".equals(request.getParameter("back"))) {
            NetworkMember other = networkService.relation(me, otherId);
            if (other != null && other.isHasProfile()) {
                return "/member?id=" + otherId + "&net=" + notice + "#connect";
            }
        }
        String query = request.getParameter("q");
        String search = query == null || query.isBlank() ? ""
                : "&q=" + URLEncoder.encode(query.strip(), StandardCharsets.UTF_8);
        return "/network?notice=" + notice + search;
    }

    /**
     * Follows or unfollows. From a script (header X-SiraHub-Fetch) the answer is
     * only the status: 204 done, 403 not allowed. Otherwise back to the page of
     * SiraHub in "back", or to My Network.
     */
    private void follow(HttpServletRequest request, HttpServletResponse response, SessionUser user, int otherId,
            boolean follow) throws ServletException, IOException {
        FollowService.Outcome outcome;
        try {
            outcome = follow ? followService.follow(user.getUserId(), user.getFullName(), otherId)
                    : followService.unfollow(user.getUserId(), otherId);
        } catch (SQLException e) {
            throw new ServletException("The follow could not be changed because of a database error.", e);
        }
        if (request.getHeader("X-SiraHub-Fetch") != null) {
            response.setStatus(outcome == FollowService.Outcome.NOT_ALLOWED
                    ? HttpServletResponse.SC_FORBIDDEN : HttpServletResponse.SC_NO_CONTENT);
            return;
        }
        if (outcome == FollowService.Outcome.NOT_ALLOWED) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        String back = request.getParameter("back");
        response.sendRedirect(request.getContextPath() + (NotificationServlet.isSafe(back) ? back
                : "/network?notice=" + outcome.name().toLowerCase(java.util.Locale.ROOT)));
    }

    /** Followers or following of the signed-in member. */
    private void follows(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        SessionUser user = SessionUtil.currentUser(request);
        boolean following = "following".equals(request.getParameter("tab"));
        try {
            request.setAttribute("followTab", following ? "following" : "followers");
            request.setAttribute("people", following ? followService.following(user.getUserId(), user.getUserId())
                    : followService.followers(user.getUserId(), user.getUserId()));
            request.setAttribute("followCounts", followService.counts(user.getUserId()));
            MemberNav.prepare(request);
            WebSupport.show(request, response, "/WEB-INF/views/network/follows.jsp");
        } catch (SQLException e) {
            throw new ServletException("Followers could not be loaded because of a database error.", e);
        }
    }

    /** A known notice, or null: the text comes from the messages, never from the address. */
    static String notice(String value) {
        if (value == null) {
            return null;
        }
        if ("followed".equals(value) || "unfollowed".equals(value)) {
            return value;
        }
        for (Outcome outcome : Outcome.values()) {
            if (outcome != Outcome.NOT_FOUND && outcome.name().toLowerCase(java.util.Locale.ROOT).replace('_', '-').equals(value)) {
                return value;
            }
        }
        return null;
    }
}
