package com.sirahub.controller;

import com.sirahub.model.SessionUser;
import com.sirahub.model.NotificationTypes;
import com.sirahub.model.User;
import com.sirahub.model.UserSettings;
import com.sirahub.service.AccountClosureService;
import com.sirahub.service.AuthService;
import com.sirahub.service.EmailChangeService;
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
 * GET, POST /settings/email         changes the email address (a link to the new address confirms it)
 * GET, POST /settings/two-step      turns two-step login on or off, makes new recovery codes
 * GET, POST /settings/devices       the devices signed in to the account; signs one or all others out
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
    private final transient com.sirahub.service.DeviceService deviceService = new com.sirahub.service.DeviceService();
    private final transient com.sirahub.service.TwoStepService twoStepService = new com.sirahub.service.TwoStepService();
    private final transient com.sirahub.service.EmailChangeService emailChangeService =
            new com.sirahub.service.EmailChangeService();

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
                case "email" -> showEmail(request, response, user);
                case "two-step" -> showTwoStep(request, response, user);
                case "devices" -> showDevices(request, response, user);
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
            try {
                switch (page) {
                    case "email" -> showEmail(request, response, user);
                    case "two-step" -> showTwoStep(request, response, user);
                    case "devices" -> showDevices(request, response, user);
                    default -> show(request, response, page, CHOICES.containsKey(page) ? "choice.jsp" : page + ".jsp");
                }
            } catch (SQLException e) {
                throw new ServletException("The settings could not be loaded because of a database error.", e);
            }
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
                case "email" -> changeEmail(request, response, user, base);
                case "two-step" -> changeTwoStep(request, response, user, base);
                case "devices" -> signOutDevices(request, response, user, base);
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
                    "email-language", "data", "email", "two-step", "devices" -> true;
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

    // ----- Security: email address, two-step login, signed-in devices --------------------------------

    /** Session key of the secret shown while two-step login is being turned on; saved only once a code matches. */
    private static final String NEW_SECRET = "sirahub.newTotpSecret";

    private void showEmail(HttpServletRequest request, HttpServletResponse response, SessionUser user)
            throws ServletException, IOException, SQLException {
        request.setAttribute("pendingEmail", emailChangeService.pending(user.getUserId()));
        request.setAttribute("mailAvailable", emailChangeService.isAvailable());
        show(request, response, "email", "email.jsp");
    }

    private void changeEmail(HttpServletRequest request, HttpServletResponse response, SessionUser user, String base)
            throws ServletException, IOException, SQLException {
        if ("cancel".equals(request.getParameter("action"))) {
            emailChangeService.cancel(user.getUserId());
            response.sendRedirect(base + "?notice=cancelled");
            return;
        }
        if (!emailChangeService.isAvailable()) {
            response.sendRedirect(base + "?notice=unavailable");
            return;
        }
        try {
            EmailChangeService.Outcome outcome = emailChangeService.request(user.getUserId(),
                    request.getParameter("email"), request.getParameter("password"), LanguageUtil.current(request));
            response.sendRedirect(base + "?notice=" + (outcome == EmailChangeService.Outcome.SENT ? "sent" : "wait"));
        } catch (ValidationException e) {
            WebSupport.refuse(request, response, e);
            request.setAttribute("form", Map.of("email", nullToEmpty(request.getParameter("email"))));
            prepare(request, user, "email");
            showEmail(request, response, user);
        } catch (MailException e) {
            LOG.log(Level.SEVERE, "Email change link not sent, user_id=" + user.getUserId(), e);
            response.sendRedirect(base + "?notice=failed");
        }
    }

    private void showTwoStep(HttpServletRequest request, HttpServletResponse response, SessionUser user)
            throws ServletException, IOException, SQLException {
        boolean on = twoStepService.isOn(user.getUserId());
        request.setAttribute("twoStepOn", on);
        if (on) {
            request.setAttribute("codesLeft", twoStepService.codesLeft(user.getUserId()));
        }
        Object secret = request.getSession().getAttribute(NEW_SECRET);
        if (!on && secret instanceof String s && request.getAttribute("recoveryCodes") == null) {
            request.setAttribute("newSecret", com.sirahub.util.Totp.grouped(s));
            request.setAttribute("newSecretUri", com.sirahub.util.Totp.uri(s,
                    settingsService.account(user.getUserId()).getEmail()));
        }
        show(request, response, "two-step", "two-step.jsp");
    }

    private void changeTwoStep(HttpServletRequest request, HttpServletResponse response, SessionUser user,
            String base) throws ServletException, IOException, SQLException {
        String action = String.valueOf(request.getParameter("action"));
        int userId = user.getUserId();
        try {
            switch (action) {
                case "start" -> {
                    twoStepService.checkPassword(userId, request.getParameter("password"));
                    request.getSession().setAttribute(NEW_SECRET, com.sirahub.util.Totp.newSecret());
                    response.sendRedirect(base);
                }
                case "confirm" -> {
                    Object secret = request.getSession().getAttribute(NEW_SECRET);
                    if (!(secret instanceof String s)) {
                        response.sendRedirect(base);
                        return;
                    }
                    List<String> codes = twoStepService.enable(userId, s, request.getParameter("code"));
                    request.getSession().removeAttribute(NEW_SECRET);
                    LOG.info("Two-step login turned on, user_id=" + userId);
                    com.sirahub.service.AccountEvents.record(userId, "twostep.on");
                    // The codes are shown on this answer only, never stored in plain text.
                    showCodes(request, response, user, codes, "on");
                }
                case "codes" -> {
                    List<String> codes = twoStepService.replaceCodes(userId, request.getParameter("password"));
                    LOG.info("New two-step recovery codes, user_id=" + userId);
                    showCodes(request, response, user, codes, "codes");
                }
                case "off" -> {
                    try {
                        twoStepService.disable(userId, request.getParameter("offPassword"), request.getParameter("code"));
                    } catch (ValidationException e) {
                        // The page has two password fields; this form's is called offPassword.
                        java.util.Map<String, String> errors = new java.util.HashMap<>(e.getFieldErrors());
                        if (errors.containsKey("password")) {
                            errors.put("offPassword", errors.remove("password"));
                        }
                        throw new ValidationException(errors);
                    }
                    LOG.info("Two-step login turned off, user_id=" + userId);
                    com.sirahub.service.AccountEvents.record(userId, "twostep.off");
                    response.sendRedirect(base + "?notice=off");
                }
                case "cancel" -> {
                    request.getSession().removeAttribute(NEW_SECRET);
                    response.sendRedirect(base);
                }
                default -> response.sendRedirect(base);
            }
        } catch (ValidationException e) {
            WebSupport.refuse(request, response, e);
            request.setAttribute("failedAction", action);
            prepare(request, user, "two-step");
            showTwoStep(request, response, user);
        }
    }

    private void showCodes(HttpServletRequest request, HttpServletResponse response, SessionUser user,
            List<String> codes, String notice) throws ServletException, IOException, SQLException {
        request.setAttribute("recoveryCodes", codes);
        request.setAttribute("codesNotice", notice);
        response.setHeader("Cache-Control", "no-store");
        prepare(request, user, "two-step");
        showTwoStep(request, response, user);
    }

    private void showDevices(HttpServletRequest request, HttpServletResponse response, SessionUser user)
            throws ServletException, IOException, SQLException {
        request.setAttribute("devices", deviceService.list(user.getUserId()));
        request.setAttribute("currentDevice", deviceService.currentId(request, user.getUserId()));
        show(request, response, "devices", "devices.jsp");
    }

    private void signOutDevices(HttpServletRequest request, HttpServletResponse response, SessionUser user,
            String base) throws IOException, SQLException {
        int userId = user.getUserId();
        if ("others".equals(request.getParameter("action"))) {
            int count = deviceService.revokeOthers(request, userId);
            LOG.info("Signed out of " + count + " other devices, user_id=" + userId);
            if (count > 0) {
                com.sirahub.service.AccountEvents.record(userId, "device.signout");
            }
            response.sendRedirect(base + "?notice=others");
            return;
        }
        int id = WebSupport.number(request, "id");
        if (id == deviceService.currentId(request, userId)) {
            // This browser signs out with the usual Log out button.
            response.sendRedirect(base);
            return;
        }
        boolean done = deviceService.revoke(userId, id);
        LOG.info("Device signed out from Settings, user_id=" + userId + ", done=" + done);
        if (done) {
            com.sirahub.service.AccountEvents.record(userId, "device.signout");
        }
        response.sendRedirect(base + "?notice=" + (done ? "revoked" : "gone"));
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
        com.sirahub.service.AccountEvents.record(user.getUserId(), "account.hibernated");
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
        com.sirahub.service.AccountEvents.record(user.getUserId(), "account.closed");
        leave(request, response, user, "closed");
    }

    /** Signs out of the account just hibernated or closed; another account of this browser may take over. */
    private void leave(HttpServletRequest request, HttpServletResponse response, SessionUser user, String notice)
            throws ServletException, IOException {
        String cookie = RememberMe.read(request);
        if (cookie != null && RememberMe.userId(cookie) == user.getUserId()) {
            RememberMe.forget(request, response);
        }
        try {
            deviceService.signOutHere(request, user.getUserId());
        } catch (SQLException e) {
            throw new ServletException("The device could not be signed out because of a database error.", e);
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
