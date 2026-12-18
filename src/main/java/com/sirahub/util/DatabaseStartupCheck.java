package com.sirahub.util;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.util.logging.Level;
import java.util.logging.Logger;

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
                    + " that src/main/resources/db.properties exists after copying db.properties.example;"
                    + " that db.url, db.user and db.password match your MySQL server;"
                    + " and that the WAR was rebuilt after changing db.properties.", e);
        }
    }
}
