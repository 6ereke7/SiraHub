package com.sirahub.service;

import com.sirahub.dao.ConnectionDAO;
import com.sirahub.dao.JobDAO;
import com.sirahub.dao.MemberDAO;
import com.sirahub.dao.NotificationDAO;
import com.sirahub.dao.PostDAO;
import com.sirahub.model.ActivityItem;
import com.sirahub.model.Job;
import com.sirahub.model.MemberCounts;
import com.sirahub.model.MemberProfile;
import com.sirahub.model.NetworkMember;
import com.sirahub.model.Notification;
import com.sirahub.model.Post;
import com.sirahub.model.ProfileEducation;
import com.sirahub.model.ProfileExperience;
import com.sirahub.model.Recommendation;
import com.sirahub.util.DBConnection;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The personal dashboard: what waits for a member, vacancies that suit a Job
 * Seeker, and recent activity. Everything comes from the database: open
 * vacancies of real companies and the member's own notifications.
 */
public class DashboardService {

    /** How many open vacancies are compared with the profile. */
    private static final int CANDIDATES = 200;
    private static final int MAX_MATCHES = 3;
    /** Short or very common words of a headline say nothing about a vacancy. */
    private static final int MIN_WORD_LENGTH = 4;
    private static final Set<String> COMMON_WORDS = Set.of("with", "from", "student", "and", "the", "for",
            "looking", "seeking", "experienced", "junior", "senior", "about", "work", "working");
    private static final Pattern WORDS = Pattern.compile("[\\s,;|/()\\-]+");
    /** How long a changed profile stays in the activity of the member's connections. */
    private static final int PROFILE_DAYS = 30;
    /** Notifications about a member link to the network or to the conversation with that member. */
    private static final Pattern MEMBER_LINK = Pattern.compile("/(?:network\\?from=|messages/with\\?id=)([0-9]{1,9})");

    private final JobDAO jobDAO = new JobDAO();
    private final MemberDAO memberDAO = new MemberDAO();
    private final NotificationDAO notificationDAO = new NotificationDAO();
    private final PostDAO postDAO = new PostDAO();
    private final ConnectionDAO connectionDAO = new ConnectionDAO();

    public MemberCounts counts(int userId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return memberDAO.counts(con, userId);
        }
    }

    /**
     * Open vacancies for a Job Seeker who has not applied for them yet. The
     * ones that share skills or titles with the profile come first, the newest
     * first among equals. Without anything to compare, the newest come first.
     */
    public List<Recommendation> recommend(int seekerId, MemberProfile member, int limit) throws SQLException {
        List<Job> jobs;
        try (Connection con = DBConnection.getConnection()) {
            jobs = jobDAO.findOpenNotAppliedBy(con, seekerId, CANDIDATES);
        }
        List<String> terms = terms(member);
        List<Scored> scored = new ArrayList<>();
        for (int i = 0; i < jobs.size(); i++) {
            scored.add(score(jobs.get(i), terms, i));
        }
        scored.sort(Comparator.comparingInt((Scored s) -> -s.points).thenComparingInt(s -> s.order));
        List<Recommendation> result = new ArrayList<>();
        for (Scored s : scored.subList(0, Math.min(limit, scored.size()))) {
            result.add(new Recommendation(s.job, s.matches));
        }
        return result;
    }

    /**
     * The member's newest notifications, the newest vacancies, and the updates
     * and profile changes of their connections, together, newest first. Each
     * line about a member carries that member for the picture.
     */
    public List<ActivityItem> activity(int userId, int limit) throws SQLException {
        List<ActivityItem> items = new ArrayList<>();
        try (Connection con = DBConnection.getConnection()) {
            for (Notification n : notificationDAO.findPage(con, userId, limit, 0)) {
                items.add(ActivityItem.of(n));
            }
            for (Job job : jobDAO.findNewestWithAge(con, limit)) {
                items.add(ActivityItem.of(job));
            }
            for (Post post : postDAO.findOfConnections(con, userId, limit)) {
                items.add(ActivityItem.of(post));
            }
            for (NetworkMember member : connectionDAO.findRecentlyChanged(con, userId, PROFILE_DAYS, limit)) {
                items.add(ActivityItem.profileOf(member));
            }
            items.sort(Comparator.comparingLong(ActivityItem::getMinutesAgo));
            List<ActivityItem> shown = new ArrayList<>(items.subList(0, Math.min(limit, items.size())));
            for (ActivityItem item : shown) {
                describe(con, item);
            }
            return shown;
        }
    }

    /** Where a line leads, and for a notification about a member, that member. */
    private void describe(Connection con, ActivityItem item) throws SQLException {
        switch (item.getKind()) {
            case "note" -> {
                String link = item.getNotification().getLink();
                if (isSafe(link)) {
                    item.setHref(link);
                    Matcher m = MEMBER_LINK.matcher(link);
                    if (m.matches()) {
                        // Null when the member is no longer active: the line then shows a bell.
                        item.setPerson(connectionDAO.findMember(con, Integer.parseInt(m.group(1))));
                    }
                }
            }
            case "job" -> item.setHref("/seeker/apply?job=" + item.getJob().getJobId());
            case "post" -> item.setHref("/posts#post-" + item.getPost().getPostId());
            default -> item.setHref(item.getPerson().isHasProfile() ? "/member?id=" + item.getPerson().getUserId()
                    : "/network");
        }
    }

    /** Stored links are written by SiraHub itself; still, only a page of this site is followed. */
    private static boolean isSafe(String link) {
        return link != null && link.startsWith("/") && !link.startsWith("//")
                && link.chars().noneMatch(c -> c == '\\' || c < 0x21 || c == 0x7f);
    }

    private record Scored(Job job, int points, List<String> matches, int order) {
    }

    private static Scored score(Job job, List<String> terms, int order) {
        String title = lower(job.getTitle());
        String category = lower(job.getCategoryName());
        String rest = lower(job.getRequirements()) + " " + lower(job.getResponsibilities()) + " "
                + lower(job.getDescription());
        int points = 0;
        List<String> matches = new ArrayList<>();
        for (String term : terms) {
            String t = term.toLowerCase(Locale.ROOT);
            int p = (contains(title, t) ? 3 : 0) + (contains(category, t) ? 2 : 0) + (contains(rest, t) ? 1 : 0);
            if (p > 0) {
                points += p;
                if (matches.size() < MAX_MATCHES) {
                    matches.add(term);
                }
            }
        }
        return new Scored(job, points, matches, order);
    }

    /** Skills, titles of positions, fields of study and the longer words of the headline. */
    private static List<String> terms(MemberProfile member) {
        Set<String> terms = new LinkedHashSet<>(member.getSkills());
        for (ProfileExperience e : member.getExperience()) {
            add(terms, e.getJobTitle());
        }
        for (ProfileEducation e : member.getEducation()) {
            add(terms, e.getFieldOfStudy());
        }
        String headline = member.getProfile().getHeadline();
        if (headline != null) {
            for (String word : WORDS.split(headline)) {
                if (word.codePointCount(0, word.length()) >= MIN_WORD_LENGTH
                        && !COMMON_WORDS.contains(word.toLowerCase(Locale.ROOT))) {
                    terms.add(word);
                }
            }
        }
        terms.removeIf(t -> t.isBlank() || t.length() > 60);
        // "Payroll" from the skills and "payroll" from the headline are one term: keep the first spelling.
        Set<String> seen = new java.util.HashSet<>();
        terms.removeIf(t -> !seen.add(t.toLowerCase(Locale.ROOT)));
        return new ArrayList<>(terms);
    }

    private static void add(Set<String> terms, String value) {
        if (value != null && !value.isBlank()) {
            terms.add(value.strip());
        }
    }

    /** Whole words only, so that "Java" does not match "JavaScript" and "Art" not "Party". */
    private static boolean contains(String text, String term) {
        int from = 0;
        while (true) {
            int at = text.indexOf(term, from);
            if (at < 0) {
                return false;
            }
            int end = at + term.length();
            boolean startOk = at == 0 || !Character.isLetterOrDigit(text.codePointBefore(at));
            boolean endOk = end >= text.length() || !Character.isLetterOrDigit(text.codePointAt(end));
            if (startOk && endOk) {
                return true;
            }
            from = at + 1;
        }
    }

    private static String lower(String text) {
        return text == null ? "" : text.toLowerCase(Locale.ROOT);
    }
}
