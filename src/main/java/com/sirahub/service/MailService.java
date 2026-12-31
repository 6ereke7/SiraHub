package com.sirahub.service;

import com.sirahub.util.AppSettings;
import jakarta.mail.Address;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.io.UnsupportedEncodingException;
import java.util.Date;
import java.util.Properties;

/**
 * Sends email through the mail server set in sirahub.properties.
 */
public class MailService {

    private static final String TIMEOUT_MS = "10000";

    /** True if every setting needed to send an email is filled in. */
    public boolean isConfigured() {
        return !AppSettings.get("mail.host").isEmpty()
                && !AppSettings.get("mail.from").isEmpty()
                && (AppSettings.get("mail.user").isEmpty() || !AppSettings.get("mail.password").isEmpty());
    }

    /**
     * Opens the connection and logs in, so a wrong address or password is
     * noticed before anybody is told that an email is on its way.
     */
    public Connection connect() throws MailException {
        boolean login = !AppSettings.get("mail.user").isEmpty();
        String port = AppSettings.get("mail.port");
        // Anything but an explicit "false" keeps the connection encrypted.
        String encrypt = String.valueOf(!"false".equalsIgnoreCase(AppSettings.get("mail.starttls")));

        Properties properties = new Properties();
        properties.put("mail.smtp.host", AppSettings.get("mail.host"));
        properties.put("mail.smtp.port", port.isEmpty() ? "587" : port);
        properties.put("mail.smtp.auth", String.valueOf(login));
        properties.put("mail.smtp.starttls.enable", encrypt);
        properties.put("mail.smtp.starttls.required", encrypt);
        properties.put("mail.smtp.ssl.checkserveridentity", "true");
        properties.put("mail.smtp.connectiontimeout", TIMEOUT_MS);
        properties.put("mail.smtp.timeout", TIMEOUT_MS);
        properties.put("mail.smtp.writetimeout", TIMEOUT_MS);

        Session session = Session.getInstance(properties);
        try {
            Transport transport = session.getTransport("smtp");
            if (login) {
                transport.connect(AppSettings.get("mail.user"), AppSettings.get("mail.password"));
            } else {
                transport.connect();
            }
            return new Connection(session, transport);
        } catch (MessagingException e) {
            throw new MailException("Could not connect to the mail server.", e);
        }
    }

    /** An open connection to the mail server. */
    public static final class Connection implements AutoCloseable {

        private final Session session;
        private final Transport transport;

        private Connection(Session session, Transport transport) {
            this.session = session;
            this.transport = transport;
        }

        /** Sends a plain text email. */
        public void send(String to, String subject, String text) throws MailException {
            try {
                Address[] recipients = {new InternetAddress(to, true)};
                MimeMessage message = new MimeMessage(session);
                message.setFrom(new InternetAddress(AppSettings.get("mail.from"), "SiraHUB", "UTF-8"));
                message.setRecipients(Message.RecipientType.TO, recipients);
                message.setSubject(subject, "UTF-8");
                message.setText(text, "UTF-8");
                message.setSentDate(new Date());
                message.saveChanges();
                transport.sendMessage(message, recipients);
            } catch (MessagingException | UnsupportedEncodingException e) {
                throw new MailException("The email could not be sent.", e);
            }
        }

        @Override
        public void close() {
            try {
                transport.close();
            } catch (MessagingException e) {
                // The email was already sent or has already failed.
            }
        }
    }
}
