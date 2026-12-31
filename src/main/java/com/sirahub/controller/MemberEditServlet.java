package com.sirahub.controller;

import com.sirahub.model.ProfileItem;
import com.sirahub.service.MemberProfileService;
import com.sirahub.service.MemberProfileService.Outcome;
import com.sirahub.service.ValidationException;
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
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Changes to the professional profile of the signed-in Job Seeker. The
 * addresses are below /seeker, so AccessFilter lets only Job Seekers in, and
 * every change uses the id of the signed-in user: nobody can change the
 * profile of someone else. Name, phone and CV stay on /seeker/profile.
 *
 * GET       /seeker/me                     the own profile
 * GET, POST /seeker/me/about               headline, about and location
 * GET, POST /seeker/me/photo               uploads a photo
 * POST      /seeker/me/photo/delete        removes it
 * GET, POST /seeker/me/cover               uploads a cover picture
 * POST      /seeker/me/cover/delete        removes it
 * GET, POST /seeker/me/open                "Open to work"
 * GET, POST /seeker/me/skills              the skills, and adds some
 * POST      /seeker/me/skills/delete       removes one (name=)
 * GET, POST /seeker/me/education?id=       adds an entry, or changes the one with this id
 * POST      /seeker/me/education/delete    deletes one
 * GET, POST /seeker/me/experience?id=      the same for positions
 * POST      /seeker/me/experience/delete
 * GET, POST /seeker/me/link?id=            the same for links
 * POST      /seeker/me/link/delete
 * GET, POST /seeker/me/item?kind=&id=      the same for projects, certifications, languages, honors, influences
 * POST      /seeker/me/item/delete
 * POST      /seeker/me/follow              follows a company (company=)
 * POST      /seeker/me/unfollow            stops following it
 * GET       /seeker/me/analytics           profile views, post impressions and search appearances
 */
@WebServlet(name = "MemberEditServlet", urlPatterns = {"/seeker/me", "/seeker/me/about", "/seeker/me/photo",
        "/seeker/me/photo/delete", "/seeker/me/cover", "/seeker/me/cover/delete", "/seeker/me/open",
        "/seeker/me/skills", "/seeker/me/skills/delete", "/seeker/me/education", "/seeker/me/education/delete",
        "/seeker/me/experience", "/seeker/me/experience/delete", "/seeker/me/link", "/seeker/me/link/delete",
        "/seeker/me/item", "/seeker/me/item/delete", "/seeker/me/follow", "/seeker/me/unfollow",
        "/seeker/me/analytics"})
@MultipartConfig(maxRequestSize = WebSupport.MAX_FORM_BYTES)
public class MemberEditServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = Logger.getLogger(MemberEditServlet.class.getName());

    private static final String VIEWS = "/WEB-INF/views/member/";

    private static final List<String> FORMS = List.of("about", "photo", "cover", "open", "skills", "education",
            "experience", "link", "item", "follow", "unfollow");

    private static final List<String> INTRO_FIELDS = List.of("headline", "about", "location");
    private static final List<String> EDUCATION_FIELDS =
            List.of("institution", "degree", "fieldOfStudy", "startYear", "endYear", "description");
    private static final List<String> EXPERIENCE_FIELDS = List.of("jobTitle", "organization", "employmentType",
            "location", "startMonth", "endMonth", "current", "description");
    private static final List<String> LINK_FIELDS = List.of("type", "url");
    private static final List<String> OPEN_FIELDS = List.of("open", "roles", "locations", "placeOn-site",
            "placeHybrid", "placeRemote", "audience");
    private static final List<String> SKILL_FIELDS = List.of("skill");
    private static final List<String> ITEM_FIELDS =
            List.of("title", "detail", "startMonth", "endMonth", "url", "description");

    private final transient MemberProfileService memberService = new MemberProfileService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        int userId = SessionUtil.currentUser(request).getUserId();
        int id = WebSupport.number(request, "id");
        try {
            switch (request.getServletPath()) {
                case "/seeker/me" -> response.sendRedirect(request.getContextPath() + "/member?id=" + userId);
                case "/seeker/me/about" -> show(request, response, "about", memberService.introForm(userId));
                case "/seeker/me/photo", "/seeker/me/cover" ->
                        show(request, response, form(request.getServletPath()), Map.of());
                case "/seeker/me/open" -> show(request, response, "open", memberService.openForm(userId));
                case "/seeker/me/skills" -> show(request, response, "skills", Map.of());
                case "/seeker/me/analytics" -> {
                    request.setAttribute("analytics", memberService.analytics(userId));
                    show(request, response, "analytics", Map.of());
                }
                case "/seeker/me/education" -> {
                    var entry = memberService.findEducation(userId, id);
                    if (id == 0 || entry != null) {
                        show(request, response, "education", entry == null ? Map.of() : memberService.toForm(entry));
                    } else {
                        response.sendError(HttpServletResponse.SC_NOT_FOUND);
                    }
                }
                case "/seeker/me/experience" -> {
                    var entry = memberService.findExperience(userId, id);
                    if (id == 0 || entry != null) {
                        show(request, response, "experience", entry == null ? Map.of() : memberService.toForm(entry));
                    } else {
                        response.sendError(HttpServletResponse.SC_NOT_FOUND);
                    }
                }
                case "/seeker/me/link" -> {
                    var link = memberService.findLink(userId, id);
                    if (id == 0 || link != null) {
                        show(request, response, "link", link == null ? Map.of() : memberService.toForm(link));
                    } else {
                        response.sendError(HttpServletResponse.SC_NOT_FOUND);
                    }
                }
                case "/seeker/me/item" -> {
                    ProfileItem item = id == 0 ? null : memberService.findItem(userId, id);
                    ProfileItem.Kind kind = item != null ? item.getKind()
                            : id == 0 ? ProfileItem.Kind.ofKey(request.getParameter("kind")) : null;
                    if (kind == null) {
                        response.sendError(HttpServletResponse.SC_NOT_FOUND);
                        return;
                    }
                    request.setAttribute("kind", kind.getKey());
                    show(request, response, "item", item == null ? Map.of() : memberService.toForm(item));
                }
                default -> response.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        } catch (SQLException e) {
            throw new ServletException("The profile could not be loaded because of a database error.", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        int userId = SessionUtil.currentUser(request).getUserId();
        String path = request.getServletPath();
        String form = form(path);
        if (form == null) {
            response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }
        try {
            ProfileItem.Kind kind = "item".equals(form) ? itemKind(request, userId) : null;
            if ("item".equals(form) && kind == null && !path.endsWith("/delete")) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            if (kind != null) {
                request.setAttribute("kind", kind.getKey());
            }
            if (WebSupport.isRefused(request, response)) {
                if (response.getStatus() == HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE) {
                    request.setAttribute("formError", "error.photo.size");
                }
                if (isFormless(form, path)) {
                    response.sendError(response.getStatus());
                } else {
                    show(request, response, form, path.endsWith("/delete") ? Map.of() : read(request, form));
                }
                return;
            }
            int id = WebSupport.number(request, "id");
            Outcome outcome = switch (path) {
                case "/seeker/me/about" -> save(request, response, form, () -> {
                    memberService.saveIntro(userId, read(request, form));
                    return Outcome.DONE;
                });
                case "/seeker/me/photo" -> save(request, response, form, () -> {
                    memberService.savePhoto(userId, upload(request, "photo"));
                    return Outcome.DONE;
                });
                case "/seeker/me/cover" -> save(request, response, form, () -> {
                    memberService.saveCover(userId, upload(request, "cover"));
                    return Outcome.DONE;
                });
                case "/seeker/me/open" -> save(request, response, form, () -> {
                    memberService.saveOpen(userId, read(request, form));
                    return Outcome.DONE;
                });
                case "/seeker/me/skills" -> save(request, response, form,
                        () -> memberService.addSkills(userId, read(request, form)));
                case "/seeker/me/education" -> save(request, response, form,
                        () -> memberService.saveEducation(userId, id, read(request, form)));
                case "/seeker/me/experience" -> save(request, response, form,
                        () -> memberService.saveExperience(userId, id, read(request, form)));
                case "/seeker/me/link" -> save(request, response, form,
                        () -> memberService.saveLink(userId, id, read(request, form)));
                case "/seeker/me/item" -> save(request, response, form,
                        () -> memberService.saveItem(userId, kind, id, read(request, form)));
                case "/seeker/me/photo/delete" -> {
                    memberService.deletePhoto(userId);
                    yield Outcome.DONE;
                }
                case "/seeker/me/cover/delete" -> {
                    memberService.deleteCover(userId);
                    yield Outcome.DONE;
                }
                case "/seeker/me/skills/delete" -> memberService.removeSkill(userId, request.getParameter("name"));
                case "/seeker/me/education/delete" -> memberService.deleteEducation(userId, id);
                case "/seeker/me/experience/delete" -> memberService.deleteExperience(userId, id);
                case "/seeker/me/item/delete" -> memberService.deleteItem(userId, id);
                case "/seeker/me/follow" -> memberService.follow(userId, WebSupport.number(request, "company"));
                case "/seeker/me/unfollow" -> memberService.unfollow(userId, WebSupport.number(request, "company"));
                default -> memberService.deleteLink(userId, id);
            };
            if (outcome == null) {
                // The form was shown again with its mistakes.
                return;
            }
            if (outcome == Outcome.NOT_FOUND) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
            } else if (outcome == Outcome.LIMIT) {
                response.setStatus(HttpServletResponse.SC_CONFLICT);
                request.setAttribute("formError", "member.limit." + ("item".equals(form) ? "item" : form));
                show(request, response, form, read(request, form));
            } else {
                String done = notice(form, path);
                LOG.info("Member profile changed: " + done + ", user_id=" + userId);
                response.sendRedirect(request.getContextPath() + "/member?id=" + userId + "&notice=" + done
                        + "#" + anchor(form, kind));
            }
        } catch (SQLException e) {
            throw new ServletException("The profile could not be saved because of a database error.", e);
        }
    }

    private interface Save {
        Outcome run() throws ValidationException, SQLException, IOException, ServletException;
    }

    /** Runs a change. Mistakes in the form show the form again, and then this returns null. */
    private Outcome save(HttpServletRequest request, HttpServletResponse response, String form, Save save)
            throws ServletException, IOException, SQLException {
        try {
            return save.run();
        } catch (ValidationException e) {
            WebSupport.refuse(request, response, e);
            show(request, response, form, isUpload(form) ? Map.of() : read(request, form));
            return null;
        }
    }

    /** The chosen picture. A form without one is refused with a message at the field. */
    private static InputStream upload(HttpServletRequest request, String field)
            throws ValidationException, IOException, ServletException {
        Part part = request.getContentType() != null && request.getContentType().startsWith("multipart/form-data")
                ? request.getPart(field) : null;
        if (part == null || part.getSubmittedFileName() == null || part.getSubmittedFileName().isBlank()) {
            throw new ValidationException(Map.of(field, "error.photo.choose"));
        }
        return part.getInputStream();
    }

    /** The kind of an item form: from the entry being changed, or from "kind" for a new one. */
    private ProfileItem.Kind itemKind(HttpServletRequest request, int userId) throws SQLException {
        int id = WebSupport.number(request, "id");
        if (id != 0) {
            ProfileItem item = memberService.findItem(userId, id);
            return item == null ? null : item.getKind();
        }
        return ProfileItem.Kind.ofKey(request.getParameter("kind"));
    }

    private void show(HttpServletRequest request, HttpServletResponse response, String form,
            Map<String, String> values) throws ServletException, IOException, SQLException {
        if (isFormless(form, request.getServletPath())) {
            // Following has no page of its own.
            response.sendRedirect(request.getContextPath() + "/member?id="
                    + SessionUtil.currentUser(request).getUserId() + "#following");
            return;
        }
        int userId = SessionUtil.currentUser(request).getUserId();
        request.setAttribute("form", values);
        request.setAttribute("entryId", WebSupport.number(request, "id"));
        if ("photo".equals(form)) {
            request.setAttribute("hasPhoto", memberService.hasPhoto(userId));
        } else if ("cover".equals(form)) {
            request.setAttribute("hasCover", memberService.hasCover(userId));
        } else if ("skills".equals(form)) {
            request.setAttribute("skills", memberService.skills(userId));
        }
        MemberNav.prepare(request);
        WebSupport.show(request, response, VIEWS + form + ".jsp");
    }

    private static boolean isUpload(String form) {
        return "photo".equals(form) || "cover".equals(form);
    }

    private static boolean isFormless(String form, String path) {
        return "follow".equals(form) || "unfollow".equals(form) || "/seeker/me/skills/delete".equals(path);
    }

    /** The name of the form behind an address, for example "education" for /seeker/me/education/delete. */
    private static String form(String path) {
        String rest = path.startsWith("/seeker/me/") ? path.substring("/seeker/me/".length()) : "";
        String name = rest.endsWith("/delete") ? rest.substring(0, rest.length() - "/delete".length()) : rest;
        return FORMS.contains(name) ? name : null;
    }

    private static String notice(String form, String path) {
        return switch (form) {
            case "follow" -> "follow-saved";
            case "unfollow" -> "follow-deleted";
            default -> path.endsWith("/delete") ? form + "-deleted" : form + "-saved";
        };
    }

    /** Where the profile page opens after a change. */
    private static String anchor(String form, ProfileItem.Kind kind) {
        return switch (form) {
            case "photo", "about", "cover", "open" -> "top";
            case "item" -> kind == null ? "top" : kind.getKey();
            case "follow", "unfollow" -> "following";
            default -> form;
        };
    }

    private static Map<String, String> read(HttpServletRequest request, String form) {
        return WebSupport.read(request, switch (form) {
            case "about" -> INTRO_FIELDS;
            case "education" -> EDUCATION_FIELDS;
            case "experience" -> EXPERIENCE_FIELDS;
            case "link" -> LINK_FIELDS;
            case "open" -> OPEN_FIELDS;
            case "skills" -> SKILL_FIELDS;
            case "item" -> ITEM_FIELDS;
            default -> List.of();
        });
    }
}
