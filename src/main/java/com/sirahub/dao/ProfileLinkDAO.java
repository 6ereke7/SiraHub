package com.sirahub.dao;

import com.sirahub.model.LinkType;
import com.sirahub.model.ProfileLink;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** The links of professional profiles. Every query names the owner. */
public class ProfileLinkDAO {

    private static final String COLUMNS = "SELECT link_id, user_id, link_type, url FROM profile_links";

    private static final String FIND_BY_USER = COLUMNS + " WHERE user_id = ? ORDER BY link_id";

    private static final String FIND_OWN = COLUMNS + " WHERE user_id = ? AND link_id = ?";

    private static final String COUNT = "SELECT COUNT(*) FROM profile_links WHERE user_id = ?";

    private static final String INSERT = "INSERT INTO profile_links (link_type, url, user_id) VALUES (?, ?, ?)";

    private static final String UPDATE =
            "UPDATE profile_links SET link_type = ?, url = ? WHERE user_id = ? AND link_id = ?";

    private static final String DELETE = "DELETE FROM profile_links WHERE user_id = ? AND link_id = ?";

    public List<ProfileLink> findByUser(Connection con, int userId) throws SQLException {
        List<ProfileLink> links = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(FIND_BY_USER)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    links.add(map(rs));
                }
            }
        }
        return links;
    }

    /** Finds a link of this user, or returns null. */
    public ProfileLink findOwn(Connection con, int userId, int linkId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(FIND_OWN)) {
            ps.setInt(1, userId);
            ps.setInt(2, linkId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public int count(Connection con, int userId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(COUNT)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public void insert(Connection con, ProfileLink link) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(INSERT)) {
            ps.setString(1, link.getType().getDbValue());
            ps.setString(2, link.getUrl());
            ps.setInt(3, link.getUserId());
            ps.executeUpdate();
        }
    }

    /** Returns false if the user has no such link. */
    public boolean update(Connection con, ProfileLink link) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(UPDATE)) {
            ps.setString(1, link.getType().getDbValue());
            ps.setString(2, link.getUrl());
            ps.setInt(3, link.getUserId());
            ps.setInt(4, link.getLinkId());
            return ps.executeUpdate() == 1;
        }
    }

    /** Returns false if the user has no such link. */
    public boolean delete(Connection con, int userId, int linkId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(DELETE)) {
            ps.setInt(1, userId);
            ps.setInt(2, linkId);
            return ps.executeUpdate() == 1;
        }
    }

    private static ProfileLink map(ResultSet rs) throws SQLException {
        ProfileLink link = new ProfileLink();
        link.setLinkId(rs.getInt("link_id"));
        link.setUserId(rs.getInt("user_id"));
        link.setType(LinkType.fromDbValue(rs.getString("link_type")));
        link.setUrl(rs.getString("url"));
        return link;
    }
}
