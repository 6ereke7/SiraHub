package com.sirahub.controller;

import com.sirahub.model.SessionUser;
import com.sirahub.model.NotificationTypes;
import com.sirahub.model.User;
import com.sirahub.model.UserSettings;
import com.sirahub.service.AccountClosureService;
import com.sirahub.service.AuthService;
import com.sirahub.service.EmailVerificationService;
import com.sirahub.service.MailException;
import com.sirahub.service.SettingsService;
import com.sirahub.service.ValidationException;
import com.sirahub.util.DBConnection;
import com.sirahub.util.LanguageUtil;
import com.sirahub.util.RememberMe;
import com.sirahub.util.SessionUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Settings & Privacy. AccessFilter lets every signed-in role in; each page
 * shows only what applies to the role.
 *
 * GET  /settings                    the list of sections (with Account preferences beside it on wide screens)
 * GET  /settings/{section}          account, security, visibility, privacy, notifications
 * GET, POST /settings/{choice}      one choice: dark-mode, language, email-language, feed,
 *                                   profile-visibility, active-status, read-receipts
 * GET, POST /settings/name          name and phone number
 * GET  /settings/notifications      the kinds of notification, in three sections
 * GET, POST /settings/notifications/{category}  shown in SiraHub and by email, for each type
 * GET, POST /settings/verification  sends the email verification link
 * GET, POST /settings/data          a copy of the member's data (the POST downloads it)
 * GET, POST /settings/hibernate     hides the account until the next sign-in
 * GET, POST /settings/close         closes a Job Seeker's account
 */
@WebServlet(name = "SettingsServlet", urlPatterns = {"/settings", "/settings/*"})
public class SettingsServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = Logger.getLogger(SettingsServlet.class.getName());

    private static final String VIEWS = "/WEB-INF/views/settings/";

    /** A setting with a few options, shown as radio buttons on its own page. */
    public record Choice(String path, String parent, List<String> values) {
    }

    private static final Map<String, Choice> CHOICES = Map.of(
            "dark-mode", new Choice("dark-mode", "account", UserSettings.THEMES),
            "language", new Choice("language", "account", List.of("en", "am", "device")),
            "email-language", new Choice("email-language", "account", List.of("page", "en", "am")),
            "feed", new Choice("feed", "account", List.of("Relevant", "Recent")),
            "profile-visibility", new Choice("profile-visibility", "visibility", UserSettings.PROFILE_VISIBILITIES),
            "active-status", new Choice("active-status", "visibility", List.of("on", "off")),
            "read-receipts", new Choice("read-receipts", "privacy", List.of("on", "off")));

    private static final List<String> SECTIONS = List.of("account", "security", "visibility", "privacy",
            "notifications");

    private final transient SettingsService settingsService = new SettingsService();
    private final transient EmailVerificationService verificationService = new EmailVerificationService();
    private final transient AccountClosureService closureService = new AccountClosureService();
    private final transient AuthService authService = new AuthService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String page = page(request);
        SessionUser user = SessionUtil.currentUser(request);
        if (!allowed(page, user)) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        try {
            prepare(request, user, page);
            switch (page) {
                case "" -> show(request, response, "index", "home.jsp");
                case "name" -> {
                    User account = settingsService.account(user.getUserId());
                    request.setAttribute("form", Map.of("fullName", nullToEmpty(account.getFullName()),
                            "phone", nullToEmpty(account.getPhone())));
                    show(request, response, "name", "name.jsp");
                }
                case "verification" -> {
                    request.setAttribute("mailAvailable", verificationService.isAvailable());
                    show(request, response, "verification", "verification.jsp");
                }
                case "data" -> show(request, response, "data", "data.jsp");
                case String p when p.startsWith("notifications/") -> {
                    request.setAttribute("category",
                            NotificationTypes.category(p.substring("notifications/".length())));
                    request.setAttribute("choices", settingsService.notificationChoices(user.getUserId()));
                    request.setAttribute("emailAvailable", com.sirahub.service.NotificationMailer.isAvailable());
                    show(request, response, "notifications", "notify.jsp");
                }
                case "hibernate" -> show(request, response, "hibernate", "hibernate.jsp");
                case "close" -> show(request, response, "close", "close.jsp");
                default -> {
                    if (SECTIONS.contains(page)) {
                        show(request, response, page, "home.jsp");
                    } else {
                        request.setAttribute("choice", CHOICES.get(page));
                        request.setAttribute("current", currentValue(page, settings(request)));
                        show(request, response, page, "choice.jsp");
                    }
                }
            }
        } catch (SQLException e) {
            throw new ServletException("The settings could not be loaded because of a database error.", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String page = page(request);
        SessionUser user = SessionUtil.currentUser(request);
        if (!allowed(page, user) || "".equals(page) || SECTIONS.contains(page)) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        if (WebSupport.isRefused(request, response)) {
            try {
                prepare(request, user, page);
            } catch (SQLException e) {
                throw new ServletException("The settings could not be loaded because of a database error.", e);
            }
            if (page.startsWith("notifications/")) {
                // The form expired: show the page again with the saved choices.
                response.sendRedirect(request.getContextPath() + "/settings/" + page + "?notice=expired");
                return;
            }
            show(request, response, page, CHOICES.containsKey(page) ? "choice.jsp" : page + ".jsp");
            return;
        }
        String base = request.getContextPath() + "/settings/" + page;
        try {
            switch (page) {
                case "name" -> saveName(request, response, user, base);
                case String p when p.startsWith("notifications/") -> {
                    NotificationTypes.Category category =
                            NotificationTypes.category(p.substring("notifications/".length()));
                    java.util.Set<String> inApp = new java.util.HashSet<>();
                    java.util.Set<String> email = new java.util.HashSet<>();
                    for (String type : category.types()) {
                        if (checked(request, "app-" + type)) {
                            inApp.add(type);
                        }
                        if (checked(request, "email-" + type) && com.sirahub.service.NotificationMailer.isAvailable()) {
                            email.add(type);
                        }
                    }
                    settingsService.saveNotificationChoices(user.getUserId(), category, inApp, email);
                    response.sendRedirect(base + "?saved=1");
                }
                case "verification" -> sendVerification(request, response, user, base);
                case "data" -> download(response, user);
                case "hibernate" -> hibernate(request, response, user);
                case "close" -> close(request, response, user);
                default -> saveChoice(request, response, page, base);
            }
        } catch (SQLException e) {
            throw new ServletException("The settings could not be saved because of a database error.", e);
        }
    }

    // ----- Pages -------------------------------------------------------------------------------------

    /** The part after /settings/, or "" for /settings itself. */
    private static String page(HttpServletRequest request) {
        String info = request.getPathInfo();
        return info == null || "/".equals(info) ? "" : info.substring(1);
    }

    /** Which pages each role has. Administrators have no network, posts or member notifications. */
    private static boolean allowed(String page, SessionUser user) {
        boolean member = !user.isAdmin();
        return switch (page) {
            case "", "account", "security", "privacy", "name", "verification", "dark-mode", "language",
                    "email-language", "data" -> true;
            case "visibility", "notifications", "feed", "active-status", "read-receipts", "hibernate", "close" -> member;
            case "profile-visibility" -> user.isJobSeeker();
            default -> {
                if (!page.startsWith("notifications/")) {
                    yield false;
                }
                NotificationTypes.Category category = NotificationTypes.category(page.substring("notifications/".length()));
                yield category != null && NotificationTypes.applies(category, user.getRole());
            }
        };
    }

    private void prepare(HttpServletRequest request, SessionUser user, String page) throws SQLException {
        MemberNav.prepare(request);
        request.setAttribute("settings", settings(request));
        request.setAttribute("account", settingsService.account(user.getUserId()));
        request.setAttribute("settingsPage", page);
        request.setAttribute("isMember", !user.isAdmin());
        request.setAttribute("notifyCategories", NotificationTypes.CATEGORIES.stream()
                .filter(c -> NotificationTypes.applies(c, user.getRole())).toList());
        request.setAttribute("notifySections", NotificationTypes.SECTIONS);
    }

    private static void show(HttpServletRequest request, HttpServletResponse response, String section, String view)
            throws ServletException, IOException {
        request.setAttribute("section", section.isEmpty() ? "index" : section);
        WebSupport.show(request, response, VIEWS + view);
    }

    private UserSettings settings(HttpServletRequest request) throws SQLException {
        UserSettings settings = SessionUtil.settings(request);
        if (settings == null || settings.getUserId() != SessionUtil.currentUser(request).getUserId()) {
            settings = settingsService.load(SessionUtil.currentUser(request).getUserId());
            SessionUtil.storeSettings(request, settings);
        }
        return settings;
    }

    private void store(HttpServletRequest request, UserSettings settings) throws SQLException {
        settingsService.save(settings);
        SessionUtil.storeSettings(request, settings);
    }

    private static String currentValue(String page, UserSettings s) {
        return switch (page) {
            case "dark-mode" -> s.getTheme();
            case "language" -> s.getLanguage() == null ? "device" : s.getLanguage();
            case "email-language" -> s.getEmailLanguage() == null ? "page" : s.getEmailLanguage();
            case "feed" -> s.getFeedOrder();
            case "profile-visibility" -> s.getProfileVisibility();
            case "active-status" -> s.isShowOnline() ? "on" : "off";
            default -> s.isReadReceipts() ? "on" : "off";
        };
    }

    // ----- Saving ------------------------------------------------------------------------------------

    private void saveChoice(HttpServletRequest request, HttpServletResponse response, String page, String base)
            throws SQLException, IOException {
        Choice choice = CHOICES.get(page);
        String value = request.getParameter("value");
        if (choice == null || value == null || !choice.values().contains(value)) {
            response.sendRedirect(base);
            return;
        }
        UserSettings s = settings(request);
        switch (page) {
            case "dark-mode" -> s.setTheme(value);
            case "language" -> s.setLanguage("device".equals(value) ? null : value);
            case "email-language" -> s.setEmailLanguage("page".equals(value) ? null : value);
            case "feed" -> s.setFeedOrder(value);
            case "profile-visibility" -> s.setProfileVisibility(value);
            case "active-status" -> s.setShowOnline("on".equals(value));
            default -> s.setReadReceipts("on".equals(value));
        }
        store(request, s);
        // A chosen language is used at once: the address picks it, which also sets this browser's cookie.
        String language = "language".equals(page) && !"device".equals(value) ? "&lang=" + value : "";
        response.sendRedirect(base + "?saved=1" + language);
    }

    private void saveName(HttpServletRequest request, HttpServletResponse response, SessionUser user, String base)
            throws ServletException, IOException, SQLException {
        Map<String, String> input = WebSupport.read(request, List.of("fullName", "phone"));
        try {
            settingsService.saveName(user.getUserId(), input);
        } catch (ValidationException e) {
            WebSupport.refuse(request, response, e);
            request.setAttribute("form", input);
            prepare(request, user, "name");
            show(request, response, "name", "name.jsp");
            return;
        }
        // AccessFilter reads the account again on the next page, which brings the new name everywhere.
        response.sendRedirect(base + "?saved=1");
    }

    private void sendVerification(HttpServletRequest request, HttpServletResponse response, SessionUser user,
            String base) throws IOException, SQLException {
        if (!verificationService.isAvailable()) {
            response.sendRedirect(base + "?notice=unavailable");
            return;
        }
        try {
            EmailVerificationService.Outcome outcome =
                    verificationService.sendLink(user.getUserId(), LanguageUtil.current(request));
            response.sendRedirect(base + "?notice=" + switch (outcome) {
                case SENT -> "sent";
                case TOO_SOON -> "wait";
                case ALREADY_VERIFIED -> "verified";
            });
        } catch (MailException e) {
            LOG.log(Level.SEVERE, "Verification email not sent, user_id=" + user.getUserId(), e);
            response.sendRedirect(base + "?notice=failed");
        }
    }

    /** The member's data as a JSON file. */
    private void download(HttpServletResponse response, SessionUser user) throws IOException, SQLException {
        response.setContentType("application/json;charset=UTF-8");
        response.setHeader("Content-Disposition",
                "attachment; filename=\"sirahub-data-" + LocalDate.now() + ".json\"");
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        try (Connection con = DBConnection.getConnection(); Writer out = response.getWriter()) {
            new com.sirahub.dao.DataExportDAO().write(con, user.getUserId(), out);
        }
        LOG.info("Data copy downloaded, user_id=" + user.getUserId());
    }

    private void hibernate(HttpServletRequest request, HttpServletResponse response, SessionUser user)
            throws ServletException, IOException, SQLException {
        try {
            settingsService.hibernate(user.getUserId(), request.getParameter("password"));
        } catch (ValidationException e) {
            WebSupport.refuse(request, response, e);
            prepare(request, user, "hibernate");
            show(request, response, "hibernate", "hibernate.jsp");
            return;
        }
        LOG.info("Account hibernated, user_id=" + user.getUserId());
        leave(request, response, user, "hibernated");
    }

    private void close(HttpServletRequest request, HttpServletResponse response, SessionUser user)
            throws ServletException, IOException, SQLException {
        if (!user.isJobSeeker()) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        boolean closed;
        try {
            closed = closureService.close(user.getUserId(), request.getParameter("password"),
                    request.getParameter("confirm") != null);
        } catch (ValidationException e) {
            WebSupport.refuse(request, response, e);
            prepare(request, user, "close");
            show(request, response, "close", "close.jsp");
            return;
        }
        if (!closed) {
            response.sendError(HttpServletResponse.SC_CONFLICT);
            return;
        }
        leave(request, response, user, "closed");
    }

    /** Signs out of the account just hibernated or closed; another account of this browser may take over. */
    private void leave(HttpServletRequest request, HttpServletResponse response, SessionUser user, String notice)
            throws ServletException, IOException {
        String cookie = RememberMe.read(request);
        if (cookie != null && RememberMe.userId(cookie) == user.getUserId()) {
            RememberMe.forget(request, response);
        }
        SessionUtil.forget(request, user.getUserId());
        boolean switched = AccountServlet.switchToNext(request, authService);
        response.sendRedirect(request.getContextPath()
                + (switched ? "/account/accounts?notice=" : "/login?notice=") + notice);
    }

    private static boolean checked(HttpServletRequest request, String name) {
        return request.getParameter(name) != null;
    }

    private static String nullToEmpty(String text) {
        return text == null ? "" : text;
    }
}
