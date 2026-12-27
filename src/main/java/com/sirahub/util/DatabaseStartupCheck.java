package com.sirahub.util;

import com.mysql.cj.jdbc.AbandonedConnectionCleanupThread;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Enumeration;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebListener
public class DatabaseStartupCheck implements ServletContextListener {

    private static final Logger LOG = Logger.getLogger(DatabaseStartupCheck.class.getName());

    @Override
    public void contextInitialized(ServletContextEvent event) {
        // A preview copy with made-up test data says so on its pages (common/preview-banner.jspf).
        event.getServletContext().setAttribute("previewMode",
                "true".equalsIgnoreCase(com.sirahub.util.AppSettings.get("site.preview")));
        try (Connection con = DBConnection.getConnection()) {
            DatabaseMetaData meta = con.getMetaData();
            String server = meta.getDatabaseProductName() + " " + meta.getDatabaseProductVersion();
            LOG.info("SiraHub database connection OK: " + server);
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "SiraHub could not connect to the database. Check that MySQL is running;"
                    + " that src/main/resources/db.properties exists after copying db.properties.example;"
                    + " that db.url, db.user and db.password match your MySQL server;"
                    + " and that the WAR was rebuilt after changing db.properties.", e);
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        ClassLoader webappClassLoader = getClass().getClassLoader();
        Enumeration<Driver> drivers = DriverManager.getDrivers();
        while (drivers.hasMoreElements()) {
            Driver driver = drivers.nextElement();
            if (driver.getClass().getClassLoader() == webappClassLoader) {
                try {
                    DriverManager.deregisterDriver(driver);
                } catch (SQLException e) {
                    LOG.log(Level.WARNING, "Could not deregister JDBC driver.", e);
                }
            }
        }
        AbandonedConnectionCleanupThread.checkedShutdown();
    }
}
