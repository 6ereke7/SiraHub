package com.sirahub.model;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The kinds of notification SiraHub makes, and how Settings > Notifications
 * groups them. A member turns each type on or off in SiraHub (in_app) and by
 * email; table notification_settings keeps what the member changed.
 *
 * Only notifications that SiraHub really makes are listed: there are no games,
 * news or reports in SiraHub, so those settings do not exist.
 */
public final class NotificationTypes {

    /** The type of recruitment news (applications, interviews, vacancies). Always shown in SiraHub. */
    public static final String JOBS = "jobs";

    /** One page of Settings > Notifications. */
    public record Category(String id, String section, List<String> types) {
    }

    /** The pages, in the order of the settings list, by section. */
    public static final List<Category> CATEGORIES = List.of(
            new Category("posts", "activity", List.of("like", "comment", "repost", "mention")),
            new Category("network", "activity", List.of("invite", "connected", "follow")),
            new Category("milestones", "activity", List.of("milestone")),
            new Category("messages", "activity", List.of("message")),
            new Category("groups", "networking", List.of("group_request", "group_accepted", "group_post")),
            new Category("events", "networking", List.of("event_attend", "event_cancelled")),
            new Category("pages", "networking", List.of("company_job")),
            new Category("profile", "networking", List.of("profile_view")),
            new Category("jobs", "jobs", List.of(JOBS)));

    public static final List<String> SECTIONS = List.of("activity", "networking", "jobs");

    /** Which type each stored title key is. Titles without a key are recruitment news. */
    private static final Map<String, String> TYPE_OF_KEY = new LinkedHashMap<>();

    static {
        TYPE_OF_KEY.put("notify.like", "like");
        TYPE_OF_KEY.put("notify.comment", "comment");
        TYPE_OF_KEY.put("notify.reply", "comment");
        TYPE_OF_KEY.put("notify.repost", "repost");
        TYPE_OF_KEY.put("notify.mention", "mention");
        TYPE_OF_KEY.put("notify.connection.request", "invite");
        TYPE_OF_KEY.put("notify.connection.accepted", "connected");
        TYPE_OF_KEY.put("notify.follow", "follow");
        TYPE_OF_KEY.put("notify.milestone", "milestone");
        TYPE_OF_KEY.put("notify.message", "message");
        TYPE_OF_KEY.put("notify.group.request", "group_request");
        TYPE_OF_KEY.put("notify.group.accepted", "group_accepted");
        TYPE_OF_KEY.put("notify.group.post", "group_post");
        TYPE_OF_KEY.put("notify.event.attend", "event_attend");
        TYPE_OF_KEY.put("notify.event.cancelled", "event_cancelled");
        TYPE_OF_KEY.put("notify.company.job", "company_job");
        TYPE_OF_KEY.put("notify.profile.view", "profile_view");
        // Recruitment news: always shown in SiraHub, emailed with the member's "jobs" email choice.
        TYPE_OF_KEY.put("notify.vacancy.approved", JOBS);
        TYPE_OF_KEY.put("notify.vacancy.rejected", JOBS);
        TYPE_OF_KEY.put("notify.vacancy.closed", JOBS);
        TYPE_OF_KEY.put("notify.vacancy.reopened", JOBS);
        TYPE_OF_KEY.put("notify.vacancy.deleted", JOBS);
        TYPE_OF_KEY.put("notify.vacancy.deleted.reason", JOBS);
        TYPE_OF_KEY.put("notify.account.role.EMPLOYER", JOBS);
        TYPE_OF_KEY.put("notify.account.role.HR_MANAGER", JOBS);
    }

    /** The Admin changed the account's role (Employer and HR Manager of the same company). */
    public static final String ROLE_EMPLOYER = "notify.account.role.EMPLOYER";
    public static final String ROLE_HR_MANAGER = "notify.account.role.HR_MANAGER";

    /** Title keys of the "My posts" filter of the notification list. */
    public static final List<String> MY_POST_KEYS = List.of("notify.like", "notify.comment", "notify.reply",
            "notify.repost");

    /** The Admin approved, rejected, closed, reopened or deleted a vacancy: recruitment news in the reader's language. */
    public static final String VACANCY_APPROVED = "notify.vacancy.approved";
    public static final String VACANCY_REJECTED = "notify.vacancy.rejected";
    public static final String VACANCY_CLOSED = "notify.vacancy.closed";
    public static final String VACANCY_REOPENED = "notify.vacancy.reopened";
    public static final String VACANCY_DELETED = "notify.vacancy.deleted";
    public static final String VACANCY_DELETED_REASON = "notify.vacancy.deleted.reason";

    /** Title keys of the "Jobs" filter, besides recruitment news. */
    public static final List<String> JOB_KEYS = List.of("notify.company.job", VACANCY_APPROVED, VACANCY_REJECTED,
            VACANCY_CLOSED, VACANCY_REOPENED, VACANCY_DELETED, VACANCY_DELETED_REASON);

    public static final String MENTION_KEY = "notify.mention";

    private NotificationTypes() {
    }

    /** The type of a stored title: a known key's type, or "jobs" for recruitment news. */
    public static String typeOf(String title) {
        if (title == null || !title.startsWith("notify.")) {
            return JOBS;
        }
        String type = TYPE_OF_KEY.get(title);
        return type == null ? "other" : type;
    }

    public static Category category(String id) {
        for (Category c : CATEGORIES) {
            if (c.id().equals(id)) {
                return c;
            }
        }
        return null;
    }

    /**
     * Whether a role gets this page: company pages are followed by Job Seekers
     * only, and only Job Seekers have a profile that others view.
     */
    public static boolean applies(Category category, Role role) {
        if (role == Role.ADMIN) {
            return false;
        }
        return switch (category.id()) {
            case "pages", "profile" -> role == Role.JOB_SEEKER;
            default -> true;
        };
    }

    public static boolean isKnownType(String type) {
        return CATEGORIES.stream().anyMatch(c -> c.types().contains(type));
    }
}
