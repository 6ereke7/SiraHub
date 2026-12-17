package com.sirahub.util;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Checks once, when SiraHub starts, that the database pool works, and writes
 * the result to the Tomcat log. SiraHub still starts if the check fails.
 * The password is never written to the log.
 *
 * Nothing is needed at shutdown: Tomcat closes the pool itself, and the
 * MySQL driver belongs to Tomcat, not to this application.
 */
@WebListener
public class DatabaseStartupCheck implements ServletContextListener {

    private static final Logger LOG = Logger.getLogger(DatabaseStartupCheck.class.getName());

    @Override
    public void contextInitialized(ServletContextEvent event) {
        try (Connection con = DBConnection.getConnection()) {
            DatabaseMetaData meta = con.getMetaData();
            String server = meta.getDatabaseProductName() + " " + meta.getDatabaseProductVersion();
            LOG.info("SiraHub database connection OK: " + server);
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "SiraHub could not connect to the database. Check that MySQL is running;"
                    + " that SIRAHUB_DB_URL, SIRAHUB_DB_USER and SIRAHUB_DB_PASSWORD are set;"
                    + " that Tomcat's PROPERTY_SOURCE is set to EnvironmentPropertySource;"
                    + " and that the MySQL driver jar is in Tomcat's lib folder.", e);
        }
    }
}
