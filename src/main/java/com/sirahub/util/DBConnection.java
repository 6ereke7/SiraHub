package com.sirahub.util;

import java.sql.Connection;
import java.sql.SQLException;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;

/**
 * Gives DAO classes connections from the pool that Tomcat creates from
 * META-INF/context.xml.
 *
 * Always use try-with-resources, so the connection goes back to the pool:
 *
 *     try (Connection con = DBConnection.getConnection();
 *          PreparedStatement ps = con.prepareStatement(sql)) {
 *         ...
 *     }
 */
public final class DBConnection {

    /** JNDI name of the pool defined in META-INF/context.xml. */
    public static final String JNDI_NAME = "java:comp/env/jdbc/SiraHubDB";

    private static volatile DataSource dataSource;

    private DBConnection() {
    }

    /** Returns the pool, looking it up only once. */
    public static DataSource getDataSource() {
        DataSource ds = dataSource;
        if (ds == null) {
            synchronized (DBConnection.class) {
                ds = dataSource;
                if (ds == null) {
                    try {
                        ds = (DataSource) new InitialContext().lookup(JNDI_NAME);
                    } catch (NamingException e) {
                        throw new IllegalStateException("Database pool " + JNDI_NAME
                                + " was not found. Check META-INF/context.xml.", e);
                    }
                    dataSource = ds;
                }
            }
        }
        return ds;
    }

    /** Borrows a connection from the pool. Closing it returns it to the pool. */
    public static Connection getConnection() throws SQLException {
        return getDataSource().getConnection();
    }
}
