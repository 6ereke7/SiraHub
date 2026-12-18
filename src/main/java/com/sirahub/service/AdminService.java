package com.sirahub.service;

import com.sirahub.dao.UserDAO;
import com.sirahub.model.Role;
import com.sirahub.util.DBConnection;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Map;

/** Information for the Admin pages. */
public class AdminService {

    private final UserDAO userDAO = new UserDAO();

    /** Returns the number of accounts of each role, including roles without accounts. */
    public Map<Role, Integer> countUsersByRole() throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return userDAO.countByRole(con);
        }
    }
}
