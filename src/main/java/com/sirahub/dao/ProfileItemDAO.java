package com.sirahub.dao;

import com.sirahub.model.ProfileItem;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Projects, certifications, languages, honors and influences of profiles. Every query names the owner. */
public class ProfileItemDAO {

    private static final String COLUMNS =
            "SELECT item_id, user_id, kind, title, detail, start_date, end_date, url, description FROM profile_items";

    /** Ongoing entries first, then the latest; entries without dates in the order they were added. */
    private static final String FIND_BY_USER = COLUMNS + " WHERE user_id = ?"
            + " ORDER BY kind, start_date IS NULL, end_date IS NOT NULL, end_date DESC, start_date DESC, item_id";

    private static final String FIND_OWN = COLUMNS + " WHERE user_id = ? AND item_id = ?";

    private static final String COUNT = "SELECT COUNT(*) FROM profile_items WHERE user_id = ? AND kind = ?";

    private static final String INSERT =
            "INSERT INTO profile_items (kind, title, detail, start_date, end_date, url, description, user_id)"
            + " VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String UPDATE =
            "UPDATE profile_items SET kind = ?, title = ?, detail = ?, start_date = ?, end_date = ?, url = ?,"
            + " description = ? WHERE user_id = ? AND item_id = ?";

    private static final String DELETE = "DELETE FROM profile_items WHERE user_id = ? AND item_id = ?";

    public List<ProfileItem> findByUser(Connection con, int userId) throws SQLException {
        List<ProfileItem> items = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(FIND_BY_USER)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(map(rs));
                }
            }
        }
        return items;
    }

    /** Finds an entry of this user, or returns null. */
    public ProfileItem findOwn(Connection con, int userId, int itemId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(FIND_OWN)) {
            ps.setInt(1, userId);
            ps.setInt(2, itemId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public int count(Connection con, int userId, ProfileItem.Kind kind) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(COUNT)) {
            ps.setInt(1, userId);
            ps.setString(2, kind.getColumn());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public void insert(Connection con, ProfileItem item) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(INSERT)) {
            set(ps, item);
            ps.setInt(8, item.getUserId());
            ps.executeUpdate();
        }
    }

    /** Returns false if the user has no such entry. The kind of an entry never changes. */
    public boolean update(Connection con, ProfileItem item) throws SQLException {
        ProfileItem old = findOwn(con, item.getUserId(), item.getItemId());
        if (old == null || old.getKind() != item.getKind()) {
            return false;
        }
        try (PreparedStatement ps = con.prepareStatement(UPDATE)) {
            set(ps, item);
            ps.setInt(8, item.getUserId());
            ps.setInt(9, item.getItemId());
            return ps.executeUpdate() == 1;
        }
    }

    /** Returns false if the user has no such entry. */
    public boolean delete(Connection con, int userId, int itemId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(DELETE)) {
            ps.setInt(1, userId);
            ps.setInt(2, itemId);
            return ps.executeUpdate() == 1;
        }
    }

    private static void set(PreparedStatement ps, ProfileItem item) throws SQLException {
        ps.setString(1, item.getKind().getColumn());
        ps.setString(2, item.getTitle());
        ps.setString(3, item.getDetail());
        ps.setObject(4, item.getStartDate());
        ps.setObject(5, item.getEndDate());
        ps.setString(6, item.getUrl());
        ps.setString(7, item.getDescription());
    }

    private static ProfileItem map(ResultSet rs) throws SQLException {
        ProfileItem item = new ProfileItem();
        item.setItemId(rs.getInt("item_id"));
        item.setUserId(rs.getInt("user_id"));
        item.setKind(ProfileItem.Kind.ofColumn(rs.getString("kind")));
        item.setTitle(rs.getString("title"));
        item.setDetail(rs.getString("detail"));
        item.setStartDate(rs.getObject("start_date", LocalDate.class));
        item.setEndDate(rs.getObject("end_date", LocalDate.class));
        item.setUrl(rs.getString("url"));
        item.setDescription(rs.getString("description"));
        return item;
    }
}
