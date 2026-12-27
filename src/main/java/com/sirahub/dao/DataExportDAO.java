package com.sirahub.dao;

import java.io.IOException;
import java.io.Writer;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Types;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Settings > Data privacy > Get a copy of your data: everything SiraHub keeps
 * about a member, as one JSON file. Secrets (password hash, tokens) and the
 * random names of stored files are left out. Every ? is the member's id.
 */
public class DataExportDAO {

    private static final Map<String, String> PARTS = new LinkedHashMap<>();

    static {
        PARTS.put("account",
                "SELECT full_name, email, email_verified_at, phone, role, account_status, created_at"
                + " FROM users WHERE user_id = ?");
        PARTS.put("settings",
                "SELECT theme, language, email_language, feed_order, profile_visibility, show_online,"
                + " read_receipts, updated_at FROM user_settings WHERE user_id = ?");
        PARTS.put("notification_settings",
                "SELECT type, in_app, email FROM notification_settings WHERE user_id = ? ORDER BY type");
        PARTS.put("profile",
                "SELECT headline, about, location, photo_path IS NOT NULL AS has_photo,"
                + " cover_path IS NOT NULL AS has_cover, open_to_work, open_roles, open_locations, open_workplaces,"
                + " open_audience, education, skills, experience_years, resume_path IS NOT NULL AS has_cv, updated_at"
                + " FROM seeker_profiles WHERE user_id = ?");
        PARTS.put("education",
                "SELECT institution, degree, field_of_study, start_year, end_year, description, created_at"
                + " FROM profile_education WHERE user_id = ? ORDER BY education_id");
        PARTS.put("experience",
                "SELECT job_title, organization, employment_type, location, start_date, end_date, description,"
                + " created_at FROM profile_experience WHERE user_id = ? ORDER BY experience_id");
        PARTS.put("links",
                "SELECT link_type, url, created_at FROM profile_links WHERE user_id = ? ORDER BY link_id");
        PARTS.put("other_sections",
                "SELECT kind, title, detail, start_date, end_date, url, description, created_at"
                + " FROM profile_items WHERE user_id = ? ORDER BY item_id");
        PARTS.put("posts",
                "SELECT post_id, kind, title, body, media_type, repost_of, group_id, created_at FROM posts"
                + " WHERE user_id = ? ORDER BY post_id");
        PARTS.put("likes",
                "SELECT post_id, created_at FROM post_likes WHERE user_id = ? ORDER BY created_at");
        PARTS.put("comments",
                "SELECT comment_id, post_id, parent_id, body, created_at FROM post_comments WHERE user_id = ?"
                + " ORDER BY comment_id");
        PARTS.put("connections",
                "SELECT u.full_name AS member, c.status, c.requester_id = ? AS sent_by_you, c.created_at,"
                + " c.accepted_at FROM connections c"
                + " JOIN users u ON u.user_id = IF(c.requester_id = ?, c.addressee_id, c.requester_id)"
                + " WHERE c.requester_id = ? OR c.addressee_id = ? ORDER BY c.connection_id");
        PARTS.put("messages",
                "SELECT u.full_name AS other_member, m.sender_id = ? AS sent_by_you, m.body, m.attachment_name,"
                + " m.attachment_type, m.attachment_size, m.created_at, m.read_at FROM messages m"
                + " JOIN users u ON u.user_id = IF(m.sender_id = ?, m.recipient_id, m.sender_id)"
                + " WHERE m.sender_id = ? OR m.recipient_id = ? ORDER BY m.message_id");
        PARTS.put("applications",
                "SELECT j.job_title, co.company_name, a.status, a.cover_letter, a.applied_at, a.updated_at"
                + " FROM applications a JOIN jobs j ON j.job_id = a.job_id"
                + " JOIN companies co ON co.company_id = j.company_id"
                + " WHERE a.seeker_id = ? ORDER BY a.application_id");
        PARTS.put("followed_companies",
                "SELECT co.company_name, f.created_at FROM company_follows f"
                + " JOIN companies co ON co.company_id = f.company_id WHERE f.user_id = ? ORDER BY f.created_at");
        PARTS.put("following",
                "SELECT u.full_name AS member, f.created_at FROM member_follows f"
                + " JOIN users u ON u.user_id = f.followee_id WHERE f.follower_id = ? ORDER BY f.created_at");
        PARTS.put("followers",
                "SELECT u.full_name AS member, f.created_at FROM member_follows f"
                + " JOIN users u ON u.user_id = f.follower_id WHERE f.followee_id = ? ORDER BY f.created_at");
        PARTS.put("groups",
                "SELECT g.name, g.privacy, m.role, m.status, m.requested_at, m.joined_at FROM group_members m"
                + " JOIN member_groups g ON g.group_id = m.group_id WHERE m.user_id = ? ORDER BY m.requested_at");
        PARTS.put("events_organised",
                "SELECT title, description, format, location, online_link, starts_at, ends_at, cancelled_at, created_at"
                + " FROM events WHERE organizer_id = ? ORDER BY event_id");
        PARTS.put("event_answers",
                "SELECT e.title, a.response, a.created_at FROM event_attendees a JOIN events e ON e.event_id = a.event_id"
                + " WHERE a.user_id = ? ORDER BY a.created_at");
        PARTS.put("notifications",
                "SELECT title, message, detail, link_url, is_read, created_at FROM notifications"
                + " WHERE user_id = ? AND hidden_at IS NULL ORDER BY notification_id");
    }

    /** Writes {"account": [...], "settings": [...], ...}; each part is a list of rows. */
    public void write(Connection con, int userId, Writer out) throws SQLException, IOException {
        out.write("{\n");
        boolean firstPart = true;
        for (Map.Entry<String, String> part : PARTS.entrySet()) {
            if (!firstPart) {
                out.write(",\n");
            }
            firstPart = false;
            out.write("  \"" + part.getKey() + "\": [");
            String sql = part.getValue();
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                int parameters = (int) sql.chars().filter(ch -> ch == '?').count();
                for (int i = 1; i <= parameters; i++) {
                    ps.setInt(i, userId);
                }
                try (ResultSet rs = ps.executeQuery()) {
                    writeRows(rs, out);
                }
            }
            out.write("]");
        }
        out.write("\n}\n");
    }

    private static void writeRows(ResultSet rs, Writer out) throws SQLException, IOException {
        ResultSetMetaData meta = rs.getMetaData();
        boolean firstRow = true;
        while (rs.next()) {
            out.write(firstRow ? "\n    {" : ",\n    {");
            firstRow = false;
            for (int i = 1; i <= meta.getColumnCount(); i++) {
                if (i > 1) {
                    out.write(", ");
                }
                out.write(quote(meta.getColumnLabel(i)));
                out.write(": ");
                Object value = rs.getObject(i);
                if (value == null) {
                    out.write("null");
                } else if (isNumber(meta.getColumnType(i))) {
                    out.write(value.toString());
                } else if (value instanceof Boolean flag) {
                    out.write(flag ? "true" : "false");
                } else {
                    out.write(quote(value.toString()));
                }
            }
            out.write("}");
        }
        if (!firstRow) {
            out.write("\n  ");
        }
    }

    private static boolean isNumber(int type) {
        return switch (type) {
            case Types.INTEGER, Types.BIGINT, Types.SMALLINT, Types.TINYINT, Types.DECIMAL, Types.NUMERIC,
                    Types.DOUBLE, Types.FLOAT, Types.REAL -> true;
            default -> false;
        };
    }

    /** A JSON string: quotes, backslashes and control characters escaped. */
    static String quote(String text) {
        StringBuilder sb = new StringBuilder(text.length() + 2).append('"');
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            switch (ch) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (ch < 0x20 || ch == 0x2028 || ch == 0x2029) {
                        sb.append(String.format("\\u%04x", (int) ch));
                    } else {
                        sb.append(ch);
                    }
                }
            }
        }
        return sb.append('"').toString();
    }
}
