package com.sirahub.controller;

import com.sirahub.model.MemberProfile;
import com.sirahub.model.SessionUser;
import com.sirahub.service.JobService;
import com.sirahub.service.MemberProfileService;
import com.sirahub.service.NetworkService;
import com.sirahub.service.PostService;
import com.sirahub.util.SessionUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;

/**
 * Professional member profiles. AccessFilter lets every signed-in, active
 * member in, and nobody else. Changes are in MemberEditServlet, which only the
 * owner can use.
 *
 * GET /member?id=               the profile of an active Job Seeker (&view=public: the owner sees it as others do)
 * GET /member/photo?id=         their photo
 * GET /member/cover?id=         their cover picture
 * GET /member/activity?id=&page= all their posts that the reader may see
 */
@WebServlet(name = "MemberProfileServlet", urlPatterns = {"/member", "/member/photo", "/member/cover",
        "/member/activity"})
public class MemberProfileServlet extends HttpServlet {

    private static final com.sirahub.service.FollowService FOLLOWS = new com.sirahub.service.FollowService();

    private static final long serialVersionUID = 1L;

    private static final String VIEW = "/WEB-INF/views/member/profile.jsp";
    private static final String ACTIVITY = "/WEB-INF/views/member/activity.jsp";
    private static final int LATEST_JOBS = 3;

    private final transient MemberProfileService memberService = new MemberProfileService();
    private final transient JobService jobService = new JobService();
    private final transient NetworkService networkService = new NetworkService();
    private final transient PostService postService = new PostService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        SessionUser reader = SessionUtil.currentUser(request);
        int memberId = WebSupport.number(request, "id");
        try {
            switch (request.getServletPath()) {
                case "/member/photo" -> {
                    sendPicture(response, memberService.findPhoto(memberId));
                    return;
                }
                case "/member/cover" -> {
                    sendPicture(response, memberService.findCover(memberId));
                    return;
                }
                default -> {
                    // The profile or the activity page, below.
                }
            }
            if (request.getParameter("id") == null && reader.isJobSeeker()) {
                response.sendRedirect(request.getContextPath() + request.getServletPath() + "?id=" + reader.getUserId());
                return;
            }
            boolean preview = "public".equals(request.getParameter("view")) && reader.getUserId() == memberId;
            MemberProfile member = memberService.find(memberId, reader, preview);
            if (member == null) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            request.setAttribute("member", member);
            boolean self = reader.getUserId() == memberId;
            if (!self) {
                // The top bar shows the reader's own picture, not the one of the profile.
                request.setAttribute("navPhoto", reader.isJobSeeker() && memberService.hasPhoto(reader.getUserId()));
            }
            if ("/member/activity".equals(request.getServletPath())) {
                request.setAttribute("posts", postService.ofAuthor(reader.getUserId(), memberId,
                        WebSupport.number(request, "page")));
                MemberNav.prepare(request);
                WebSupport.show(request, response, ACTIVITY);
                return;
            }
            memberService.recordView(memberId, reader);
            request.setAttribute("followerCount", FOLLOWS.counts(memberId)[0]);
            memberService.addPageDetails(member, reader);
            request.setAttribute("latestJobs", jobService.findNewest(LATEST_JOBS));
            if (!reader.isAdmin() && !self) {
                // Connect, accept or withdraw: only between members of the network.
                request.setAttribute("relation", networkService.relation(reader.getUserId(), memberId));
                // Follow is separate from Connect: it only shows the member's posts.
                request.setAttribute("following", FOLLOWS.isFollowing(reader.getUserId(), memberId));
                request.setAttribute("canFollow", FOLLOWS.canFollow(reader.getUserId(), memberId));
                request.setAttribute("netNotice", NetworkServlet.notice(request.getParameter("net")));
            }
            String context = request.getContextPath() + "/member?id=" + memberId;
            request.setAttribute("profileAddress", request.getScheme() + "://" + request.getServerName()
                    + (isDefaultPort(request) ? "" : ":" + request.getServerPort()) + context);
            MemberNav.prepare(request);
            WebSupport.show(request, response, VIEW);
        } catch (SQLException e) {
            throw new ServletException("The profile could not be loaded because of a database error.", e);
        }
    }

    private static void sendPicture(HttpServletResponse response, Path picture) throws IOException {
        if (picture == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        // Stored pictures are always JPEGs that the server wrote itself.
        response.setContentType("image/jpeg");
        response.setContentLengthLong(Files.size(picture));
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("Content-Disposition", "inline");
        Files.copy(picture, response.getOutputStream());
    }

    private static boolean isDefaultPort(HttpServletRequest request) {
        int port = request.getServerPort();
        return "http".equals(request.getScheme()) && port == 80 || "https".equals(request.getScheme()) && port == 443;
    }
}
