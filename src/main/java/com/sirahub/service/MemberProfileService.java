package com.sirahub.service;

import com.sirahub.dao.ConnectionDAO;
import com.sirahub.dao.FollowDAO;
import com.sirahub.dao.MemberDAO;
import com.sirahub.dao.ProfileItemDAO;
import com.sirahub.dao.StatsDAO;
import com.sirahub.dao.ProfileEducationDAO;
import com.sirahub.dao.ProfileExperienceDAO;
import com.sirahub.dao.ProfileLinkDAO;
import com.sirahub.dao.SeekerProfileDAO;
import com.sirahub.model.Interview;
import com.sirahub.model.LinkType;
import com.sirahub.model.MemberProfile;
import com.sirahub.model.ProfileEducation;
import com.sirahub.model.ProfileAnalytics;
import com.sirahub.model.ProfileExperience;
import com.sirahub.model.ProfileItem;
import com.sirahub.model.ProfileLink;
import com.sirahub.model.ProfileStats;
import com.sirahub.model.SeekerProfile;
import com.sirahub.model.SessionUser;
import com.sirahub.util.DBConnection;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.Map;

/**
 * Professional member profiles of Job Seekers (Phase 1 of the expansion).
 *
 * Every signed-in member may read the profile of an active Job Seeker.
 * Email and phone are only shown to the owner and to the Employers and HR
 * Managers of a company the person applied to. Only the owner changes the
 * profile: every change method takes the id of the signed-in user, never an
 * id from the address, and every entry is looked up together with its owner.
 */
public class MemberProfileService {

    /** What became of a change. */
    public enum Outcome {
        DONE,
        /** The entry does not exist, or it belongs to someone else. */
        NOT_FOUND,
        /** The profile already has the largest allowed number of these entries. */
        LIMIT
    }

    static final int MAX_EDUCATION = 10;
    static final int MAX_EXPERIENCE = 15;
    static final int MAX_LINKS = 5;
    static final int MAX_ITEMS = 20;
    static final int MAX_SKILLS = 60;

    private static final int MAX_SKILL_LENGTH = 50;
    private static final int MAX_SKILLS_TEXT = 2000;
    private static final int PROFILE_POSTS = 2;
    private static final int FOLLOWING_SHOWN = 10;
    private static final int COMPANIES_SUGGESTED = 3;
    /** The kinds of employment of a position, as in profile_experience.employment_type. */
    public static final List<String> EMPLOYMENT_TYPES = List.of("Full-time", "Part-time", "Contract", "Internship",
            "Self-employed", "Freelance", "Volunteer");
    private static final List<String> WORKPLACES = List.of("On-site", "Hybrid", "Remote");

    private static final int MAX_HEADLINE_LENGTH = 150;
    private static final int MAX_ABOUT_LENGTH = 2600;
    private static final int MAX_NAME_LENGTH = 150;
    private static final int MAX_PLACE_LENGTH = 100;
    private static final int MAX_DESCRIPTION_LENGTH = 2000;
    private static final int MAX_URL_LENGTH = 255;
    private static final int FIRST_YEAR = 1950;
    /** Studies may end a few years from now. */
    private static final int YEARS_AHEAD = 10;

    private final SeekerProfileDAO profileDAO = new SeekerProfileDAO();
    private final ProfileEducationDAO educationDAO = new ProfileEducationDAO();
    private final ProfileExperienceDAO experienceDAO = new ProfileExperienceDAO();
    private final ProfileLinkDAO linkDAO = new ProfileLinkDAO();
    private final MemberDAO memberDAO = new MemberDAO();
    private final ProfileItemDAO itemDAO = new ProfileItemDAO();
    private final FollowDAO followDAO = new FollowDAO();
    private final StatsDAO statsDAO = new StatsDAO();
    private final ConnectionDAO connectionDAO = new ConnectionDAO();
    private final com.sirahub.dao.SettingsDAO settingsDAO = new com.sirahub.dao.SettingsDAO();
    private final PostService postService = new PostService();

    /**
     * Returns the profile as this reader may see it, or null if the person is
     * not an active Job Seeker.
     */
    public MemberProfile find(int memberId, SessionUser reader) throws SQLException {
        return find(memberId, reader, false);
    }

    /**
     * The same, for the profile page. With "preview", the owner sees the
     * profile as another Job Seeker would: without contact details, analytics
     * and edit buttons, and with "Open to work" only if everyone may see it.
     */
    public MemberProfile find(int memberId, SessionUser reader, boolean preview) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            SeekerProfile profile = profileDAO.findMember(con, memberId);
            if (profile == null) {
                return null;
            }
            MemberProfile member = new MemberProfile();
            member.setProfile(profile);
            member.setExperience(experienceDAO.findByUser(con, memberId));
            member.setEducation(educationDAO.findByUser(con, memberId));
            member.setLinks(linkDAO.findByUser(con, memberId));
            member.setItems(itemDAO.findByUser(con, memberId));
            boolean self = reader.getUserId() == memberId;
            boolean owner = self && !preview;
            member.setOwner(owner);
            member.setPreview(self && preview);
            member.setContactVisible(owner || !self && isCompanyOfApplication(con, reader, memberId));
            // Settings > Visibility > Profile: shared only with connections. Companies the member
            // applied to still see everything, so recruitment is not affected.
            if (!self && !member.isContactVisible() && settingsDAO.connectionsOnly(con, memberId)
                    && !connectionDAO.areConnected(con, reader.getUserId(), memberId)) {
                member.setLimited(true);
                member.setExperience(List.of());
                member.setEducation(List.of());
                member.setLinks(List.of());
                member.setItems(List.of());
                profile.setAbout(null);
                profile.setSkills(null);
            }
            if (!member.isContactVisible()) {
                // What the page may not show is not handed to it.
                profile.setEmail(null);
                profile.setPhone(null);
                profile.setCvFile(null);
            }
            boolean recruiter = !self && (reader.isEmployer() || reader.isHrManager());
            member.setOpenVisible(profile.isOpenToWork()
                    && (owner || recruiter || "Everyone".equals(profile.getOpenAudience())));
            if (!member.isOpenVisible()) {
                profile.setOpenToWork(false);
                profile.setOpenRoles(null);
                profile.setOpenLocations(null);
                profile.setOpenWorkplaces(List.of());
            }
            return member;
        }
    }

    /**
     * Adds what only the profile page shows: connections, the newest posts the
     * reader may see, the companies followed and, for the owner, analytics and
     * companies to follow.
     */
    public void addPageDetails(MemberProfile member, SessionUser reader) throws SQLException {
        int memberId = member.getUserId();
        member.setPosts(postService.latestOfAuthor(reader.getUserId(), memberId, PROFILE_POSTS));
        try (Connection con = DBConnection.getConnection()) {
            member.setConnections(connectionDAO.countConnected(con, memberId));
            member.setFollowing(followDAO.findFollowed(con, reader.getUserId(), memberId, FOLLOWING_SHOWN));
            member.setFollowingCount(followDAO.countFollowed(con, memberId));
            if (member.isOwner()) {
                member.setCompaniesToFollow(followDAO.findSuggested(con, memberId, COMPANIES_SUGGESTED));
                member.setStats(new ProfileStats(
                        statsDAO.countViews(con, memberId, ProfileStats.VIEW_DAYS),
                        statsDAO.countImpressions(con, memberId, ProfileStats.IMPRESSION_DAYS),
                        statsDAO.countAppearances(con, memberId, ProfileStats.SEARCH_DAYS)));
            }
        }
    }

    /**
     * Counts a view of the profile by another signed-in member: once per viewer
     * and day. The member hears about the first view of each day from each
     * member of the network (administrators are not named).
     */
    public void recordView(int memberId, com.sirahub.model.SessionUser viewer) throws SQLException {
        int viewerId = viewer.getUserId();
        if (memberId == viewerId) {
            return;
        }
        try (Connection con = DBConnection.getConnection()) {
            if (statsDAO.recordView(con, memberId, viewerId) && !viewer.isAdmin()) {
                new com.sirahub.dao.NotificationDAO().insertMemberNews(con, memberId, viewerId, "notify.profile.view",
                        viewer.getFullName(), "/seeker/me/analytics");
            }
        }
    }

    /** A new current position started in the last 90 days is a milestone that connections and followers hear about. */
    private static final int MILESTONE_DAYS = 90;

    /** The "Show all" page of the analytics. Only for the owner: the caller passes the signed-in user. */
    public ProfileAnalytics analytics(int userId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            List<Integer> views = new ArrayList<>();
            List<Integer> impressions = new ArrayList<>();
            List<Integer> searches = new ArrayList<>();
            for (int days : ProfileAnalytics.PERIODS) {
                views.add(statsDAO.countViews(con, userId, days));
                impressions.add(statsDAO.countImpressions(con, userId, days));
                searches.add(statsDAO.countAppearances(con, userId, days));
            }
            int longest = ProfileAnalytics.PERIODS.get(ProfileAnalytics.PERIODS.size() - 1);
            return new ProfileAnalytics(List.of(
                    new ProfileAnalytics.Row("views", views),
                    new ProfileAnalytics.Row("impressions", impressions),
                    new ProfileAnalytics.Row("searches", searches)),
                    statsDAO.viewerRoles(con, userId, longest));
        }
    }

    /** The photo of an active Job Seeker, or null. */
    public Path findPhoto(int memberId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            SeekerProfile profile = profileDAO.findMember(con, memberId);
            return profile == null ? null : PhotoStorage.find(profile.getPhotoFile());
        }
    }

    /** Employers and HR Managers see contact details only of people who applied to their company. */
    private boolean isCompanyOfApplication(Connection con, SessionUser reader, int memberId) throws SQLException {
        Integer companyId = reader.getCompanyId();
        return (reader.isEmployer() || reader.isHrManager()) && companyId != null
                && memberDAO.hasAppliedTo(con, memberId, companyId);
    }

    // ----- Headline, about and location -------------------------------------------------------------

    public Map<String, String> introForm(int userId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            SeekerProfile profile = profileDAO.find(con, userId);
            Map<String, String> form = new LinkedHashMap<>();
            form.put("headline", profile.getHeadline());
            form.put("about", profile.getAbout());
            form.put("location", profile.getLocation());
            return form;
        }
    }

    public void saveIntro(int userId, Map<String, String> input) throws ValidationException, SQLException {
        FormInput form = new FormInput(input);
        SeekerProfile profile = new SeekerProfile();
        profile.setUserId(userId);
        profile.setHeadline(form.line("headline", MAX_HEADLINE_LENGTH, false));
        profile.setAbout(form.text("about", MAX_ABOUT_LENGTH, false));
        profile.setLocation(form.line("location", MAX_PLACE_LENGTH, false));
        form.throwIfInvalid();
        change(userId, con -> {
            profileDAO.updateIntro(con, profile);
            return Outcome.DONE;
        });
    }

    // ----- Photo ------------------------------------------------------------------------------------

    /** Has a photo now? For the photo page. */
    public boolean hasPhoto(int userId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return profileDAO.find(con, userId).getPhotoFile() != null;
        }
    }

    /** Stores a new photo, which replaces the current one. */
    public void savePhoto(int userId, InputStream data) throws ValidationException, IOException, SQLException {
        String stored = PhotoStorage.store(data);
        try {
            changePhoto(userId, stored);
        } catch (SQLException | RuntimeException e) {
            PhotoStorage.delete(stored);
            throw e;
        }
    }

    public void deletePhoto(int userId) throws SQLException {
        changePhoto(userId, null);
    }

    private void changePhoto(int userId, String newFile) throws SQLException {
        String[] oldFile = new String[1];
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                oldFile[0] = profileDAO.lockPhoto(con, userId);
                profileDAO.updatePhoto(con, userId, newFile);
                con.commit();
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
        // Only after the database no longer names it.
        PhotoStorage.delete(oldFile[0]);
    }

    // ----- Education --------------------------------------------------------------------------------

    /** The entry of this user, or null. An id of 0 means a new entry. */
    public ProfileEducation findEducation(int userId, int educationId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return educationDAO.findOwn(con, userId, educationId);
        }
    }

    public Map<String, String> toForm(ProfileEducation entry) {
        Map<String, String> form = new LinkedHashMap<>();
        form.put("institution", entry.getInstitution());
        form.put("degree", entry.getDegree());
        form.put("fieldOfStudy", entry.getFieldOfStudy());
        form.put("startYear", entry.getStartYear() == null ? "" : entry.getStartYear().toString());
        form.put("endYear", entry.getEndYear() == null ? "" : entry.getEndYear().toString());
        form.put("description", entry.getDescription());
        return form;
    }

    /** Adds an entry, or changes it when educationId is not 0. */
    public Outcome saveEducation(int userId, int educationId, Map<String, String> input)
            throws ValidationException, SQLException {
        FormInput form = new FormInput(input);
        ProfileEducation entry = new ProfileEducation();
        entry.setUserId(userId);
        entry.setEducationId(educationId);
        entry.setInstitution(form.line("institution", MAX_NAME_LENGTH, true));
        entry.setDegree(form.line("degree", MAX_NAME_LENGTH, false));
        entry.setFieldOfStudy(form.line("fieldOfStudy", MAX_NAME_LENGTH, false));
        entry.setStartYear(year(form, "startYear"));
        entry.setEndYear(year(form, "endYear"));
        if (entry.getStartYear() != null && entry.getEndYear() != null && entry.getEndYear() < entry.getStartYear()) {
            form.error("endYear", "error.period");
        }
        entry.setDescription(form.text("description", MAX_DESCRIPTION_LENGTH, false));
        form.throwIfInvalid();
        return change(userId, con -> {
            if (educationId != 0) {
                return educationDAO.update(con, entry) ? Outcome.DONE : Outcome.NOT_FOUND;
            }
            if (educationDAO.count(con, userId) >= MAX_EDUCATION) {
                return Outcome.LIMIT;
            }
            educationDAO.insert(con, entry);
            return Outcome.DONE;
        });
    }

    public Outcome deleteEducation(int userId, int educationId) throws SQLException {
        return change(userId, con -> educationDAO.delete(con, userId, educationId) ? Outcome.DONE : Outcome.NOT_FOUND);
    }

    // ----- Experience -------------------------------------------------------------------------------

    public ProfileExperience findExperience(int userId, int experienceId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return experienceDAO.findOwn(con, userId, experienceId);
        }
    }

    public Map<String, String> toForm(ProfileExperience entry) {
        Map<String, String> form = new LinkedHashMap<>();
        form.put("jobTitle", entry.getJobTitle());
        form.put("organization", entry.getOrganization());
        form.put("employmentType", entry.getEmploymentType());
        form.put("location", entry.getLocation());
        form.put("startMonth", YearMonth.from(entry.getStartDate()).toString());
        form.put("endMonth", entry.isCurrent() ? "" : YearMonth.from(entry.getEndDate()).toString());
        form.put("current", entry.isCurrent() ? "on" : "");
        form.put("description", entry.getDescription());
        return form;
    }

    /** Adds a position, or changes it when experienceId is not 0. */
    public Outcome saveExperience(int userId, int experienceId, Map<String, String> input)
            throws ValidationException, SQLException {
        FormInput form = new FormInput(input);
        ProfileExperience entry = new ProfileExperience();
        entry.setUserId(userId);
        entry.setExperienceId(experienceId);
        entry.setJobTitle(form.line("jobTitle", MAX_NAME_LENGTH, true));
        entry.setOrganization(form.line("organization", MAX_NAME_LENGTH, true));
        entry.setEmploymentType(choice(form, input, "employmentType", EMPLOYMENT_TYPES, false));
        entry.setLocation(form.line("location", MAX_PLACE_LENGTH, false));
        YearMonth start = month(form, "startMonth", true);
        boolean current = "on".equals(input.get("current"));
        YearMonth end = current ? null : month(form, "endMonth", true);
        YearMonth now = YearMonth.now(Interview.ZONE);
        if (start != null && start.isAfter(now)) {
            form.error("startMonth", "error.month.future");
        }
        if (end != null && end.isAfter(now)) {
            form.error("endMonth", "error.month.future");
        }
        if (start != null && end != null && end.isBefore(start)) {
            form.error("endMonth", "error.period");
        }
        entry.setStartDate(start == null ? null : start.atDay(1));
        entry.setEndDate(end == null ? null : end.atDay(1));
        entry.setDescription(form.text("description", MAX_DESCRIPTION_LENGTH, false));
        form.throwIfInvalid();
        return change(userId, con -> {
            if (experienceId != 0) {
                return experienceDAO.update(con, entry) ? Outcome.DONE : Outcome.NOT_FOUND;
            }
            if (experienceDAO.count(con, userId) >= MAX_EXPERIENCE) {
                return Outcome.LIMIT;
            }
            experienceDAO.insert(con, entry);
            if (entry.isCurrent() && entry.getStartDate() != null
                    && !entry.getStartDate().isBefore(java.time.LocalDate.now().minusDays(MILESTONE_DAYS))) {
                milestone(con, userId, entry);
            }
            return Outcome.DONE;
        });
    }

    /** Tells the member's connections and followers about a new position. */
    private static void milestone(Connection con, int userId, ProfileExperience entry) throws SQLException {
        com.sirahub.dao.MemberFollowDAO follows = new com.sirahub.dao.MemberFollowDAO();
        com.sirahub.model.NetworkMember me = new com.sirahub.dao.ConnectionDAO().findMember(con, userId);
        if (me == null) {
            return;
        }
        String position = entry.getJobTitle() + (entry.getOrganization() == null || entry.getOrganization().isBlank()
                ? "" : ", " + entry.getOrganization());
        com.sirahub.dao.NotificationDAO notifications = new com.sirahub.dao.NotificationDAO();
        String page = "/member?id=" + userId + "#experience";
        for (int id : follows.findAudience(con, userId)) {
            notifications.insertMemberNews(con, id, userId, "notify.milestone", me.getFullName(),
                    position.length() > 200 ? position.substring(0, 200) : position, page);
        }
    }

    public Outcome deleteExperience(int userId, int experienceId) throws SQLException {
        return change(userId, con -> experienceDAO.delete(con, userId, experienceId) ? Outcome.DONE : Outcome.NOT_FOUND);
    }

    // ----- Links ------------------------------------------------------------------------------------

    public ProfileLink findLink(int userId, int linkId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return linkDAO.findOwn(con, userId, linkId);
        }
    }

    public Map<String, String> toForm(ProfileLink link) {
        Map<String, String> form = new LinkedHashMap<>();
        form.put("type", link.getType().name());
        form.put("url", link.getUrl());
        return form;
    }

    /** Adds a link, or changes it when linkId is not 0. */
    public Outcome saveLink(int userId, int linkId, Map<String, String> input)
            throws ValidationException, SQLException {
        FormInput form = new FormInput(input);
        ProfileLink link = new ProfileLink();
        link.setUserId(userId);
        link.setLinkId(linkId);
        String type = form.line("type", 20, true);
        for (LinkType value : LinkType.values()) {
            if (value.name().equals(type)) {
                link.setType(value);
            }
        }
        if (type != null && link.getType() == null) {
            form.error("type", "error.link.type");
        }
        link.setUrl(form.line("url", MAX_URL_LENGTH, true));
        if (link.getUrl() != null && !isWebAddress(link.getUrl())) {
            form.error("url", "error.website");
        }
        form.throwIfInvalid();
        return change(userId, con -> {
            if (linkId != 0) {
                return linkDAO.update(con, link) ? Outcome.DONE : Outcome.NOT_FOUND;
            }
            if (linkDAO.count(con, userId) >= MAX_LINKS) {
                return Outcome.LIMIT;
            }
            linkDAO.insert(con, link);
            return Outcome.DONE;
        });
    }

    public Outcome deleteLink(int userId, int linkId) throws SQLException {
        return change(userId, con -> linkDAO.delete(con, userId, linkId) ? Outcome.DONE : Outcome.NOT_FOUND);
    }

    // ----- Cover picture ---------------------------------------------------------------------------

    /** The cover picture of an active Job Seeker, or null. */
    public Path findCover(int memberId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            SeekerProfile profile = profileDAO.findMember(con, memberId);
            return profile == null ? null : PhotoStorage.findCover(profile.getCoverFile());
        }
    }

    public boolean hasCover(int userId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return profileDAO.find(con, userId).getCoverFile() != null;
        }
    }

    /** Stores a new cover picture, which replaces the current one. */
    public void saveCover(int userId, InputStream data) throws ValidationException, IOException, SQLException {
        String stored = PhotoStorage.storeCover(data);
        try {
            changeCover(userId, stored);
        } catch (SQLException | RuntimeException e) {
            PhotoStorage.deleteCover(stored);
            throw e;
        }
    }

    public void deleteCover(int userId) throws SQLException {
        changeCover(userId, null);
    }

    private void changeCover(int userId, String newFile) throws SQLException {
        String[] oldFile = new String[1];
        change(userId, con -> {
            oldFile[0] = profileDAO.findCover(con, userId);
            profileDAO.updateCover(con, userId, newFile);
            return Outcome.DONE;
        });
        PhotoStorage.deleteCover(oldFile[0]);
    }

    // ----- Open to work -----------------------------------------------------------------------------

    public Map<String, String> openForm(int userId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            SeekerProfile profile = profileDAO.find(con, userId);
            Map<String, String> form = new LinkedHashMap<>();
            form.put("open", profile.isOpenToWork() ? "on" : "");
            form.put("roles", profile.getOpenRoles());
            form.put("locations", profile.getOpenLocations());
            for (String place : WORKPLACES) {
                form.put("place" + place, profile.getOpenWorkplaces().contains(place) ? "on" : "");
            }
            form.put("audience", profile.getOpenAudience());
            return form;
        }
    }

    public void saveOpen(int userId, Map<String, String> input) throws ValidationException, SQLException {
        FormInput form = new FormInput(input);
        SeekerProfile profile = new SeekerProfile();
        profile.setUserId(userId);
        profile.setOpenToWork("on".equals(input.get("open")));
        profile.setOpenRoles(form.line("roles", MAX_HEADLINE_LENGTH, profile.isOpenToWork()));
        profile.setOpenLocations(form.line("locations", MAX_HEADLINE_LENGTH, false));
        List<String> places = new ArrayList<>();
        for (String place : WORKPLACES) {
            if ("on".equals(input.get("place" + place))) {
                places.add(place);
            }
        }
        profile.setOpenWorkplaces(places);
        String audience = input.getOrDefault("audience", "");
        if (!"Recruiters".equals(audience) && !"Everyone".equals(audience)) {
            form.error("audience", "error.required");
        }
        profile.setOpenAudience(audience);
        form.throwIfInvalid();
        change(userId, con -> {
            profileDAO.updateOpen(con, profile);
            return Outcome.DONE;
        });
    }

    // ----- Skills -----------------------------------------------------------------------------------

    /** The skills of the user, as the profile shows them. */
    public List<String> skills(int userId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            MemberProfile member = new MemberProfile();
            member.setProfile(profileDAO.find(con, userId));
            return member.getSkills();
        }
    }

    /**
     * Adds one or more skills, separated by commas. A skill the profile has
     * already is not added twice.
     */
    public Outcome addSkills(int userId, Map<String, String> input) throws ValidationException, SQLException {
        FormInput form = new FormInput(input);
        String text = form.line("skill", MAX_SKILLS_TEXT, true);
        List<String> added = new ArrayList<>();
        if (text != null) {
            for (String part : text.split("[,;]+")) {
                String skill = part.strip();
                if (skill.codePointCount(0, skill.length()) > MAX_SKILL_LENGTH) {
                    form.error("skill", "error.skill.long");
                } else if (!skill.isEmpty()) {
                    added.add(skill);
                }
            }
            if (added.isEmpty()) {
                form.error("skill", "error.required");
            }
        }
        form.throwIfInvalid();
        return change(userId, con -> {
            MemberProfile member = new MemberProfile();
            member.setProfile(profileDAO.find(con, userId));
            List<String> skills = new ArrayList<>(member.getSkills());
            Set<String> known = new HashSet<>();
            skills.forEach(skill -> known.add(skill.toLowerCase(Locale.ROOT)));
            for (String skill : added) {
                if (known.add(skill.toLowerCase(Locale.ROOT))) {
                    skills.add(skill);
                }
            }
            String joined = String.join(", ", skills);
            if (skills.size() > MAX_SKILLS || joined.length() > MAX_SKILLS_TEXT) {
                return Outcome.LIMIT;
            }
            profileDAO.updateSkills(con, userId, joined);
            return Outcome.DONE;
        });
    }

    /** Removes the skill with this name (letter case ignored). */
    public Outcome removeSkill(int userId, String name) throws SQLException {
        String wanted = name == null ? "" : name.strip().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
        return change(userId, con -> {
            MemberProfile member = new MemberProfile();
            member.setProfile(profileDAO.find(con, userId));
            List<String> skills = new ArrayList<>(member.getSkills());
            if (!skills.removeIf(skill -> skill.toLowerCase(Locale.ROOT).equals(wanted))) {
                return Outcome.NOT_FOUND;
            }
            profileDAO.updateSkills(con, userId, skills.isEmpty() ? null : String.join(", ", skills));
            return Outcome.DONE;
        });
    }

    // ----- Projects, certifications, languages, honors and influences --------------------------------

    public ProfileItem findItem(int userId, int itemId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return itemDAO.findOwn(con, userId, itemId);
        }
    }

    public Map<String, String> toForm(ProfileItem item) {
        Map<String, String> form = new LinkedHashMap<>();
        form.put("title", item.getTitle());
        form.put("detail", item.getDetail());
        form.put("startMonth", item.getStartDate() == null ? "" : YearMonth.from(item.getStartDate()).toString());
        form.put("endMonth", item.getEndDate() == null ? "" : YearMonth.from(item.getEndDate()).toString());
        form.put("url", item.getUrl());
        form.put("description", item.getDescription());
        return form;
    }

    /** Adds an entry of this kind, or changes it when itemId is not 0. */
    public Outcome saveItem(int userId, ProfileItem.Kind kind, int itemId, Map<String, String> input)
            throws ValidationException, SQLException {
        FormInput form = new FormInput(input);
        ProfileItem item = new ProfileItem();
        item.setUserId(userId);
        item.setItemId(itemId);
        item.setKind(kind);
        item.setTitle(form.line("title", MAX_NAME_LENGTH, true));
        switch (kind) {
            case LANGUAGE -> item.setDetail(choice(form, input, "detail", ProfileItem.PROFICIENCIES, false));
            case INFLUENCE -> item.setDetail(choice(form, input, "detail", ProfileItem.INFLUENCE_TYPES, true));
            case CERTIFICATION, HONOR -> item.setDetail(form.line("detail", MAX_NAME_LENGTH, false));
            default -> item.setDetail(null);
        }
        boolean dated = kind == ProfileItem.Kind.PROJECT || kind == ProfileItem.Kind.CERTIFICATION
                || kind == ProfileItem.Kind.HONOR;
        YearMonth start = dated ? month(form, "startMonth", false) : null;
        YearMonth end = kind == ProfileItem.Kind.PROJECT || kind == ProfileItem.Kind.CERTIFICATION
                ? month(form, "endMonth", false) : null;
        YearMonth now = YearMonth.now(Interview.ZONE);
        if (start != null && start.isAfter(now)) {
            form.error("startMonth", "error.month.future");
        }
        if (end != null && kind == ProfileItem.Kind.PROJECT && end.isAfter(now)) {
            form.error("endMonth", "error.month.future");
        }
        if (start != null && end != null && end.isBefore(start)) {
            form.error("endMonth", "error.period");
        }
        if (end != null && start == null) {
            form.error("startMonth", "error.required");
        }
        item.setStartDate(start == null ? null : start.atDay(1));
        item.setEndDate(end == null ? null : end.atDay(1));
        if (kind != ProfileItem.Kind.LANGUAGE && kind != ProfileItem.Kind.HONOR) {
            item.setUrl(form.line("url", MAX_URL_LENGTH, false));
            if (item.getUrl() != null && !isWebAddress(item.getUrl())) {
                form.error("url", "error.website");
            }
        }
        if (kind != ProfileItem.Kind.LANGUAGE && kind != ProfileItem.Kind.INFLUENCE) {
            item.setDescription(form.text("description", MAX_DESCRIPTION_LENGTH, false));
        }
        form.throwIfInvalid();
        return change(userId, con -> {
            if (itemId != 0) {
                return itemDAO.update(con, item) ? Outcome.DONE : Outcome.NOT_FOUND;
            }
            if (itemDAO.count(con, userId, kind) >= MAX_ITEMS) {
                return Outcome.LIMIT;
            }
            itemDAO.insert(con, item);
            return Outcome.DONE;
        });
    }

    public Outcome deleteItem(int userId, int itemId) throws SQLException {
        return change(userId, con -> itemDAO.delete(con, userId, itemId) ? Outcome.DONE : Outcome.NOT_FOUND);
    }

    // ----- Following companies ----------------------------------------------------------------------

    public Outcome follow(int userId, int companyId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return followDAO.follow(con, userId, companyId) ? Outcome.DONE : Outcome.NOT_FOUND;
        }
    }

    public Outcome unfollow(int userId, int companyId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return followDAO.unfollow(con, userId, companyId) ? Outcome.DONE : Outcome.NOT_FOUND;
        }
    }

    // ----- Helpers ----------------------------------------------------------------------------------

    private interface Change {
        Outcome run(Connection con) throws SQLException;
    }

    /**
     * Runs a change in one transaction. The profile row is locked first, so
     * two clicks at the same moment cannot pass the limit together.
     */
    private Outcome change(int userId, Change change) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                profileDAO.lockPhoto(con, userId);
                Outcome outcome = change.run(con);
                con.commit();
                return outcome;
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
    }

    /** One of the allowed values, or null when the field is empty and not required. */
    private static String choice(FormInput form, Map<String, String> input, String field, List<String> allowed,
            boolean required) {
        String value = input.getOrDefault(field, "").strip();
        if (value.isEmpty()) {
            if (required) {
                form.error(field, "error.required");
            }
            return null;
        }
        if (!allowed.contains(value)) {
            form.error(field, "error.choice");
            return null;
        }
        return value;
    }

    private static Integer year(FormInput form, String field) {
        String value = form.line(field, 10, false);
        if (value == null) {
            return null;
        }
        int last = LocalDate.now(Interview.ZONE).getYear() + YEARS_AHEAD;
        if (!value.matches("[0-9]{4}") || Integer.parseInt(value) < FIRST_YEAR || Integer.parseInt(value) > last) {
            form.error(field, "error.year");
            return null;
        }
        return Integer.parseInt(value);
    }

    /** Reads "2024-06", which is what a month field sends. */
    private static YearMonth month(FormInput form, String field, boolean required) {
        String value = form.line(field, 10, required);
        if (value == null) {
            return null;
        }
        try {
            YearMonth month = YearMonth.parse(value);
            if (month.getYear() >= FIRST_YEAR) {
                return month;
            }
        } catch (DateTimeParseException e) {
            // Reported below.
        }
        form.error(field, "error.month");
        return null;
    }

    /** Only http and https: the address becomes a link, and a javascript: link would be dangerous. */
    private static boolean isWebAddress(String text) {
        try {
            URI uri = new URI(text);
            return ("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))
                    && uri.getHost() != null && uri.getHost().contains(".") && uri.getUserInfo() == null;
        } catch (URISyntaxException e) {
            return false;
        }
    }
}
