package com.sirahub.controller;

import com.sirahub.model.SessionUser;
import com.sirahub.service.CompanyService;
import com.sirahub.service.DashboardService;
import com.sirahub.service.MemberProfileService;
import com.sirahub.util.SessionUtil;
import jakarta.servlet.http.HttpServletRequest;
import java.sql.SQLException;

/**
 * The member menu of the dashboards and of the network, message and
 * notification pages: sets "counts" with the connection requests, unread
 * messages and unread notifications of the signed-in user. For a Job Seeker
 * it also sets "member" (photo, headline, completion), unless the page did.
 */
final class MemberNav {

    private static final DashboardService DASHBOARD = new DashboardService();
    private static final MemberProfileService MEMBERS = new MemberProfileService();
    private static final CompanyService COMPANIES = new CompanyService();

    private MemberNav() {
    }

    /** For the Employer and HR Manager start pages, which use "counts" for their own figures. */
    static void links(HttpServletRequest request) throws SQLException {
        request.setAttribute("memberCounts", DASHBOARD.counts(SessionUtil.currentUser(request).getUserId()));
    }

    static void prepare(HttpServletRequest request) throws SQLException {
        SessionUser user = SessionUtil.currentUser(request);
        request.setAttribute("counts", DASHBOARD.counts(user.getUserId()));
        if (user.isJobSeeker() && request.getAttribute("member") == null) {
            request.setAttribute("member", MEMBERS.find(user.getUserId(), user));
        }
        company(request, user);
    }

    /**
     * For every page in the signed-in layout (common/app-header.jspf): the
     * counts of the menu, unless the page set them, and for an Employer or HR
     * Manager the company named in the top bar.
     */
    static void page(HttpServletRequest request) throws SQLException {
        SessionUser user = SessionUtil.currentUser(request);
        if (user == null) {
            return;
        }
        if (request.getAttribute("counts") == null) {
            prepare(request);
        } else {
            company(request, user);
        }
    }

    private static void company(HttpServletRequest request, SessionUser user) throws SQLException {
        Integer companyId = user.getCompanyId();
        if ((user.isEmployer() || user.isHrManager()) && companyId != null && companyId > 0
                && request.getAttribute("workCompany") == null) {
            request.setAttribute("workCompany", COMPANIES.find(companyId));
        }
    }
}
