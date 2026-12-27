package com.sirahub.service;

import com.sirahub.dao.EventDAO;
import com.sirahub.dao.NotificationDAO;
import com.sirahub.model.Event;
import com.sirahub.model.NetworkMember;
import com.sirahub.util.DBConnection;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Events that members organise. Every Job Seeker, Employer and HR Manager may
 * create one; every member of the network sees them and may say they are
 * interested or attend. Only the organiser edits, cancels or deletes an event.
 * The online link is shown to the organiser and to members who attend.
 */
public class EventService {

    public static final int MAX_TITLE = 150;
    private static final int MIN_TITLE = 3;
    public static final int MAX_DESCRIPTION = 5000;
    private static final int MIN_DESCRIPTION = 10;
    public static final int MAX_LOCATION = 200;
    public static final int MAX_LINK = 255;
    /** Upcoming events one member may organise at once. */
    public static final int MAX_UPCOMING = 20;
    private static final int LIST_LIMIT = 60;
    private static final int RECOMMENDED = 6;
    private static final int PEOPLE_LIMIT = 500;

    public static final Set<String> FORMATS = Set.of("Online", "In person");
    public static final Set<String> RESPONSES = Set.of("Interested", "Attending");
    private static final Pattern CONTROL_CHARS = Pattern.compile("[\\p{Cntrl}&&[^\n\t]]");

    static final String ATTEND_KEY = "notify.event.attend";
    static final String CANCELLED_KEY = "notify.event.cancelled";
    private static final String BANNERS = "events";

    private final EventDAO eventDAO = new EventDAO();
    private final NotificationDAO notificationDAO = new NotificationDAO();

    /** What the Events page lists. */
    public record Overview(List<Event> recommended, List<Event> upcoming, List<Event> mine) {
    }

    /**
     * The Events page: recommended for the reader, upcoming events matching the
     * search and filters, and the reader's own events.
     *
     * @param format "Online", "In person", or "" for both
     * @param days   only events starting within so many days, or 0
     */
    public Overview overview(int readerId, String text, String format, int days) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            boolean searching = !text.isEmpty() || !format.isEmpty() || days > 0;
            return new Overview(searching ? List.of() : eventDAO.findRecommended(con, readerId, RECOMMENDED),
                    eventDAO.findUpcoming(con, readerId, text, format, days, LIST_LIMIT),
                    searching ? List.of() : eventDAO.findMine(con, readerId, LIST_LIMIT));
        }
    }

    public Event find(int readerId, int eventId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return eventDAO.findOne(con, readerId, eventId);
        }
    }

    /** Who attends or is interested; for the organiser. */
    public List<NetworkMember> people(int eventId, String response) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return eventDAO.findPeople(con, eventId, response, PEOPLE_LIMIT);
        }
    }

    /**
     * Checks and saves a new event.
     *
     * @param banner the banner photo, or null without one
     * @return the new event's id
     */
    public int create(int organizerId, Map<String, String> input, InputStream banner)
            throws ValidationException, SQLException, IOException {
        Event event = check(input, true);
        String stored = banner == null ? null : PostMediaStorage.storePhotoIn(banner, BANNERS);
        try (Connection con = DBConnection.getConnection()) {
            if (eventDAO.countUpcomingOwn(con, organizerId) >= MAX_UPCOMING) {
                throw new ValidationException(Map.of("title", "error.event.limit"));
            }
            int id = eventDAO.insert(con, organizerId, event, stored);
            stored = null;
            return id;
        } finally {
            if (stored != null) {
                PostMediaStorage.deleteIn(stored, BANNERS);
            }
        }
    }

    /**
     * Saves the organiser's changes; a new banner replaces the old one, and
     * removeBanner takes it away. Returns false if the event is not theirs or is cancelled.
     */
    public boolean update(int organizerId, int eventId, Map<String, String> input, InputStream banner,
            boolean removeBanner) throws ValidationException, SQLException, IOException {
        Event event = check(input, false);
        String stored = banner == null ? null : PostMediaStorage.storePhotoIn(banner, BANNERS);
        String old = null;
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                EventDAO.Own own = eventDAO.lockOwn(con, organizerId, eventId);
                if (own == null || own.cancelled()) {
                    con.rollback();
                    return false;
                }
                eventDAO.update(con, organizerId, eventId, event);
                if (stored != null || removeBanner) {
                    eventDAO.setBanner(con, organizerId, eventId, stored);
                    old = own.bannerPath();
                }
                con.commit();
                stored = null;
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        } finally {
            if (stored != null) {
                PostMediaStorage.deleteIn(stored, BANNERS);
            }
        }
        if (old != null) {
            PostMediaStorage.deleteIn(old, BANNERS);
        }
        return true;
    }

    /** Cancels the organiser's event; everyone who answered hears about it. */
    public boolean cancel(int organizerId, String organizerName, int eventId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                EventDAO.Own own = eventDAO.lockOwn(con, organizerId, eventId);
                if (own == null || !eventDAO.cancel(con, organizerId, eventId)) {
                    con.rollback();
                    return false;
                }
                for (int id : eventDAO.findResponderIds(con, eventId)) {
                    if (id != organizerId) {
                        notificationDAO.insertMemberNews(con, id, organizerId, CANCELLED_KEY, organizerName,
                                own.title(), page(eventId));
                    }
                }
                con.commit();
                return true;
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
    }

    /** Deletes the organiser's event with its answers and banner. */
    public boolean delete(int organizerId, int eventId) throws SQLException {
        String banner;
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                EventDAO.Own own = eventDAO.lockOwn(con, organizerId, eventId);
                if (own == null) {
                    con.rollback();
                    return false;
                }
                banner = own.bannerPath();
                eventDAO.delete(con, organizerId, eventId);
                con.commit();
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
        if (banner != null) {
            PostMediaStorage.deleteIn(banner, BANNERS);
        }
        return true;
    }

    /**
     * The reader is interested, attends, or takes the answer back (response
     * null). Not for the organiser, or for an event that is cancelled or over.
     * The organiser hears once from each member who attends.
     */
    public boolean respond(int readerId, String readerName, int eventId, String response) throws SQLException {
        if (response != null && !RESPONSES.contains(response)) {
            return false;
        }
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                Event event = eventDAO.findOne(con, readerId, eventId);
                if (event == null || event.isMine() || (response != null && (event.isCancelled() || event.isPast()))) {
                    con.rollback();
                    return false;
                }
                if (response == null) {
                    eventDAO.unrespond(con, eventId, readerId);
                } else {
                    eventDAO.respond(con, eventId, readerId, response);
                    int organizer = event.getOrganizer().getUserId();
                    if ("Attending".equals(response)
                            && !notificationDAO.hasFrom(con, organizer, readerId, ATTEND_KEY, page(eventId))) {
                        notificationDAO.insertMemberNews(con, organizer, readerId, ATTEND_KEY, readerName,
                                event.getTitle(), page(eventId));
                    }
                }
                con.commit();
                return true;
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
    }

    /** The banner file of an event, or null. */
    public Path banner(int eventId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return PostMediaStorage.findIn(eventDAO.findBanner(con, eventId), BANNERS);
        }
    }

    public static String page(int eventId) {
        return "/events/view?id=" + eventId;
    }

    // ----- Checks ------------------------------------------------------------------------------------

    private static Event check(Map<String, String> input, boolean isNew) throws ValidationException {
        Map<String, String> errors = new LinkedHashMap<>();
        Event e = new Event();
        String title = oneLine(input.get("title"));
        int titleLength = title.codePointCount(0, title.length());
        if (titleLength < MIN_TITLE) {
            errors.put("title", "error.event.title.empty");
        } else if (titleLength > MAX_TITLE) {
            errors.put("title", "error.event.title.long");
        } else if (CONTROL_CHARS.matcher(title).find()) {
            errors.put("title", "error.post.characters");
        }
        String description = text(input.get("description"));
        int length = description.codePointCount(0, description.length());
        if (length < MIN_DESCRIPTION) {
            errors.put("description", "error.event.description.empty");
        } else if (length > MAX_DESCRIPTION) {
            errors.put("description", "error.event.description.long");
        } else if (CONTROL_CHARS.matcher(description).find()) {
            errors.put("description", "error.post.characters");
        }
        String format = input.get("format");
        if (format == null || !FORMATS.contains(format)) {
            errors.put("format", "error.event.format");
            format = "Online";
        }
        String location = oneLine(input.get("location"));
        String link = oneLine(input.get("onlineLink"));
        if ("Online".equals(format)) {
            if (!isWebAddress(link)) {
                errors.put("onlineLink", "error.event.link");
            }
        } else if (location.isEmpty()) {
            errors.put("location", "error.event.location.empty");
        } else if (location.length() > MAX_LOCATION) {
            errors.put("location", "error.event.location.long");
        }
        LocalDateTime starts = dateTime(input.get("startsAt"));
        LocalDateTime ends = dateTime(input.get("endsAt"));
        LocalDateTime now = LocalDateTime.now();
        if (starts == null) {
            errors.put("startsAt", "error.event.start");
        } else if (isNew && starts.isBefore(now)) {
            errors.put("startsAt", "error.event.start.past");
        } else if (starts.isAfter(now.plusYears(2))) {
            errors.put("startsAt", "error.event.start.far");
        }
        String endText = input.get("endsAt");
        if (endText != null && !endText.isBlank() && ends == null) {
            errors.put("endsAt", "error.event.end");
        } else if (ends != null && starts != null && !ends.isAfter(starts)) {
            errors.put("endsAt", "error.event.end.before");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        e.setTitle(title);
        e.setDescription(description);
        e.setFormat(format);
        e.setLocation(location);
        e.setOnlineLink(link);
        e.setStartsAt(starts);
        e.setEndsAt(ends);
        return e;
    }

    /** A complete http or https address of at most 255 characters. */
    static boolean isWebAddress(String link) {
        if (link.isEmpty() || link.length() > MAX_LINK) {
            return false;
        }
        try {
            URI uri = new URI(link);
            String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
            return ("http".equals(scheme) || "https".equals(scheme)) && uri.getHost() != null
                    && !uri.getHost().isEmpty();
        } catch (URISyntaxException ex) {
            return false;
        }
    }

    private static LocalDateTime dateTime(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.parse(value.strip()).withSecond(0).withNano(0);
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    private static String oneLine(String text) {
        return text == null ? "" : text.strip().replaceAll("\\s*\\R\\s*", " ");
    }

    private static String text(String text) {
        return text == null ? "" : text.strip().replace("\r\n", "\n").replace('\r', '\n');
    }
}
