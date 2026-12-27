package com.sirahub.service;

import com.sirahub.dao.GroupDAO;
import com.sirahub.dao.GroupDAO.GroupPerson;
import com.sirahub.dao.GroupDAO.Membership;
import com.sirahub.dao.NotificationDAO;
import com.sirahub.dao.PostDAO;
import com.sirahub.model.Group;
import com.sirahub.model.PostPage;
import com.sirahub.util.DBConnection;
import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Groups of members. Anyone in the network can create one and becomes its
 * owner. A public group is joined at once and its posts are readable by every
 * member; a private group is joined by request, which an owner or admin
 * accepts, and only its members read its posts. Owners and admins accept
 * requests and remove posts and members; the owner also names admins, hands
 * the group over, edits and deletes it.
 */
public class GroupService {

    public static final int MAX_NAME = 100;
    private static final int MIN_NAME = 3;
    public static final int MAX_DESCRIPTION = 2000;
    private static final int MIN_DESCRIPTION = 10;
    public static final int MAX_RULES = 2000;
    /** Groups one member may own. */
    public static final int MAX_OWNED = 20;
    private static final int LIST_LIMIT = 100;
    private static final int PEOPLE_LIMIT = 500;
    /** Members told about one new post. */
    private static final int POST_NOTICES = 500;

    private static final Set<String> PRIVACY = Set.of("Public", "Private");
    private static final Pattern CONTROL_CHARS = Pattern.compile("[\\p{Cntrl}&&[^\n\t]]");

    static final String REQUEST_KEY = "notify.group.request";
    static final String ACCEPTED_KEY = "notify.group.accepted";
    static final String POST_KEY = "notify.group.post";

    /** What happened to a change of membership. */
    public enum Outcome {
        JOINED, REQUESTED, WITHDRAWN, LEFT, ACCEPTED, DECLINED, REMOVED, PROMOTED, DEMOTED, OWNER, NOT_ALLOWED
    }

    private final GroupDAO groupDAO = new GroupDAO();
    private final PostDAO postDAO = new PostDAO();
    private final PostService postService = new PostService();
    private final NotificationDAO notificationDAO = new NotificationDAO();

    public Group find(int readerId, int groupId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return groupDAO.findOne(con, readerId, groupId);
        }
    }

    public List<Group> mine(int readerId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return groupDAO.findMine(con, readerId, "Member", LIST_LIMIT);
        }
    }

    public List<Group> requested(int readerId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return groupDAO.findMine(con, readerId, "Requested", LIST_LIMIT);
        }
    }

    public List<Group> discover(int readerId, String text) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return groupDAO.discover(con, readerId, text == null ? "" : text.strip(), LIST_LIMIT);
        }
    }

    /** Members ("Member") or waiting requests ("Requested") of a group. */
    public List<GroupPerson> people(int groupId, String status) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return groupDAO.findPeople(con, groupId, status, PEOPLE_LIMIT);
        }
    }

    /** The discussion of a group, or null if the reader may not read it. */
    public PostPage posts(int readerId, Group group, int page) throws SQLException {
        return group == null || !group.isReadable() ? null : postService.ofGroup(readerId, group.getGroupId(), page);
    }

    /** Checks and saves a new group with the member as owner. Returns its id. */
    public int create(int ownerId, Map<String, String> input) throws ValidationException, SQLException {
        Map<String, String> form = check(input);
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                if (groupDAO.countOwned(con, ownerId) >= MAX_OWNED) {
                    con.rollback();
                    throw new ValidationException(Map.of("name", "error.group.limit"));
                }
                int id = groupDAO.insert(con, ownerId, form.get("name"), form.get("description"), form.get("rules"),
                        form.get("privacy"));
                con.commit();
                return id;
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
    }

    /** Saves the owner's changes. Returns false if the reader is not the owner. */
    public boolean update(int readerId, int groupId, Map<String, String> input)
            throws ValidationException, SQLException {
        Map<String, String> form = check(input);
        try (Connection con = DBConnection.getConnection()) {
            Membership me = groupDAO.lockMembership(con, groupId, readerId);
            if (me == null || !me.isOwner()) {
                return false;
            }
            return groupDAO.update(con, groupId, form.get("name"), form.get("description"), form.get("rules"),
                    form.get("privacy"));
        }
    }

    /** Deletes the group with its posts and their files. Only the owner may. */
    public boolean delete(int readerId, int groupId) throws SQLException {
        List<String> files;
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                Membership me = groupDAO.lockMembership(con, groupId, readerId);
                if (me == null || !me.isOwner()) {
                    con.rollback();
                    return false;
                }
                files = postDAO.groupMedia(con, groupId);
                groupDAO.delete(con, groupId);
                con.commit();
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
        files.forEach(PostMediaStorage::delete);
        return true;
    }

    /** Joins a public group, or asks to join a private one (its owners and admins hear about it). */
    public Outcome join(int me, String myName, int groupId) throws SQLException {
        return inTransaction(con -> {
            Group group = groupDAO.findOne(con, me, groupId);
            if (group == null || group.getMyStatus() != null) {
                return Outcome.NOT_ALLOWED;
            }
            if (!group.isPrivate()) {
                groupDAO.join(con, groupId, me, "Member", "Member");
                return Outcome.JOINED;
            }
            groupDAO.join(con, groupId, me, "Member", "Requested");
            String page = "/groups/view?id=" + groupId + "&tab=requests";
            for (int manager : groupDAO.findManagers(con, groupId)) {
                notificationDAO.insertMemberNews(con, manager, me, REQUEST_KEY, myName, group.getName(), page);
            }
            return Outcome.REQUESTED;
        });
    }

    /** Takes back the reader's own request to join. */
    public Outcome withdraw(int me, int groupId) throws SQLException {
        return inTransaction(con -> {
            Membership mine = groupDAO.lockMembership(con, groupId, me);
            if (mine == null || mine.isMember()) {
                return Outcome.NOT_ALLOWED;
            }
            groupDAO.remove(con, groupId, me);
            return Outcome.WITHDRAWN;
        });
    }

    /** Leaves a group. The owner cannot leave: they hand the group over or delete it. */
    public Outcome leave(int me, int groupId) throws SQLException {
        return inTransaction(con -> {
            Membership mine = groupDAO.lockMembership(con, groupId, me);
            if (mine == null || !mine.isMember() || mine.isOwner()) {
                return Outcome.NOT_ALLOWED;
            }
            groupDAO.remove(con, groupId, me);
            return Outcome.LEFT;
        });
    }

    /**
     * An owner or admin manages another member: accept or decline a request,
     * remove a member; the owner also names or unnames admins and hands over
     * ownership. Admins cannot remove the owner or other admins.
     */
    public Outcome manage(int me, String myName, int groupId, int otherId, String action) throws SQLException {
        if (me == otherId) {
            return Outcome.NOT_ALLOWED;
        }
        return inTransaction(con -> {
            Membership mine = groupDAO.lockMembership(con, groupId, me);
            Membership other = groupDAO.lockMembership(con, groupId, otherId);
            if (mine == null || !mine.isManager() || other == null) {
                return Outcome.NOT_ALLOWED;
            }
            switch (action) {
                case "accept" -> {
                    if (other.isMember() || !groupDAO.accept(con, groupId, otherId)) {
                        return Outcome.NOT_ALLOWED;
                    }
                    Group group = groupDAO.findOne(con, otherId, groupId);
                    notificationDAO.insertMemberNews(con, otherId, me, ACCEPTED_KEY, myName,
                            group == null ? "" : group.getName(), "/groups/view?id=" + groupId);
                    return Outcome.ACCEPTED;
                }
                case "decline" -> {
                    if (other.isMember()) {
                        return Outcome.NOT_ALLOWED;
                    }
                    groupDAO.remove(con, groupId, otherId);
                    return Outcome.DECLINED;
                }
                case "remove" -> {
                    if (!other.isMember() || other.isOwner() || ("Admin".equals(other.role()) && !mine.isOwner())) {
                        return Outcome.NOT_ALLOWED;
                    }
                    groupDAO.remove(con, groupId, otherId);
                    return Outcome.REMOVED;
                }
                case "promote", "demote" -> {
                    if (!mine.isOwner() || !other.isMember() || other.isOwner()) {
                        return Outcome.NOT_ALLOWED;
                    }
                    boolean promote = "promote".equals(action);
                    groupDAO.setRole(con, groupId, otherId, promote ? "Admin" : "Member");
                    return promote ? Outcome.PROMOTED : Outcome.DEMOTED;
                }
                case "owner" -> {
                    if (!mine.isOwner() || !other.isMember()) {
                        return Outcome.NOT_ALLOWED;
                    }
                    groupDAO.setRole(con, groupId, otherId, "Owner");
                    groupDAO.setRole(con, groupId, me, "Admin");
                    groupDAO.setOwner(con, groupId, otherId);
                    return Outcome.OWNER;
                }
                default -> {
                    return Outcome.NOT_ALLOWED;
                }
            }
        });
    }

    /**
     * A member writes in the group's discussion; the other members hear about
     * it. Returns the new post's id, or 0 if the reader is not a member.
     */
    public int post(int me, String myName, int groupId, String body)
            throws ValidationException, SQLException, IOException {
        Group group;
        try (Connection con = DBConnection.getConnection()) {
            group = groupDAO.findOne(con, me, groupId);
        }
        if (group == null || !group.isMember()) {
            return 0;
        }
        int postId = postService.create(me, myName, false, null, body, null, null, groupId);
        try (Connection con = DBConnection.getConnection()) {
            String page = PostService.page(postId);
            for (int member : groupDAO.findMemberIds(con, groupId, me, POST_NOTICES)) {
                notificationDAO.insertMemberNews(con, member, me, POST_KEY, myName, group.getName(), page);
            }
        }
        return postId;
    }

    /** Removes a post of the group: its author may, and so may an owner or admin. */
    public boolean deletePost(int me, int groupId, int postId) throws SQLException {
        String stored;
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                Membership mine = groupDAO.lockMembership(con, groupId, me);
                boolean author = postDAO.findAuthor(con, postId) == me;
                if (!author && (mine == null || !mine.isManager())) {
                    con.rollback();
                    return false;
                }
                stored = postDAO.deleteInGroup(con, postId, groupId);
                con.commit();
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
        if (stored == null) {
            return false;
        }
        if (!stored.isEmpty()) {
            PostMediaStorage.delete(stored);
        }
        return true;
    }

    // ----- Checks ------------------------------------------------------------------------------------

    private static Map<String, String> check(Map<String, String> input) throws ValidationException {
        String name = clean(input.get("name"), true);
        String description = clean(input.get("description"), false);
        String rules = clean(input.get("rules"), false);
        String privacy = input.get("privacy");
        Map<String, String> errors = new java.util.LinkedHashMap<>();
        int nameLength = name.codePointCount(0, name.length());
        if (nameLength < MIN_NAME) {
            errors.put("name", "error.group.name.empty");
        } else if (nameLength > MAX_NAME) {
            errors.put("name", "error.group.name.long");
        } else if (CONTROL_CHARS.matcher(name).find()) {
            errors.put("name", "error.post.characters");
        }
        int length = description.codePointCount(0, description.length());
        if (length < MIN_DESCRIPTION) {
            errors.put("description", "error.group.description.empty");
        } else if (length > MAX_DESCRIPTION) {
            errors.put("description", "error.group.description.long");
        } else if (CONTROL_CHARS.matcher(description).find()) {
            errors.put("description", "error.post.characters");
        }
        if (rules.codePointCount(0, rules.length()) > MAX_RULES) {
            errors.put("rules", "error.group.rules.long");
        } else if (CONTROL_CHARS.matcher(rules).find()) {
            errors.put("rules", "error.post.characters");
        }
        if (privacy == null || !PRIVACY.contains(privacy)) {
            errors.put("privacy", "error.group.privacy");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        return Map.of("name", name, "description", description, "rules", rules, "privacy", privacy);
    }

    private static String clean(String text, boolean oneLine) {
        String t = text == null ? "" : text.strip().replace("\r\n", "\n").replace('\r', '\n');
        return oneLine ? t.replaceAll("\\s*\\n\\s*", " ") : t;
    }

    @FunctionalInterface
    private interface Work {
        Outcome run(Connection con) throws SQLException;
    }

    private static Outcome inTransaction(Work work) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                Outcome outcome = work.run(con);
                if (outcome == Outcome.NOT_ALLOWED) {
                    con.rollback();
                } else {
                    con.commit();
                }
                return outcome;
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
    }
}
