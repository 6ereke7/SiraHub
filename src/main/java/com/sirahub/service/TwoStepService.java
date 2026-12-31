package com.sirahub.service;

import com.sirahub.dao.SecurityDAO;
import com.sirahub.dao.UserDAO;
import com.sirahub.model.User;
import com.sirahub.util.DBConnection;
import com.sirahub.util.PasswordUtil;
import com.sirahub.util.Tokens;
import com.sirahub.util.Totp;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Two-step login (Settings > Security): after the password, a 6-digit code from
 * an authenticator app on the member's phone (Totp). Ten one-time recovery
 * codes let the member in when the phone is lost; only their hashes are stored.
 */
public class TwoStepService {

    /** Recovery codes made at a time. */
    public static final int RECOVERY_CODES = 10;
    /** Letters and digits of a recovery code, without the ones easily confused (0/o, 1/l/i). */
    private static final String CODE_CHARS = "abcdefghjkmnpqrstuvwxyz23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final SecurityDAO securityDAO = new SecurityDAO();
    private final UserDAO userDAO = new UserDAO();

    /** True if the account signs in with a code after the password. */
    public boolean isOn(int userId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return securityDAO.findTotpSecret(con, userId) != null;
        }
    }

    /** Recovery codes not used yet. */
    public int codesLeft(int userId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return securityDAO.countCodes(con, userId);
        }
    }

    /** Checks the password before showing a new secret. */
    public void checkPassword(int userId, String password) throws ValidationException, SQLException {
        try (Connection con = DBConnection.getConnection()) {
            requirePassword(con, userId, password);
        }
    }

    /**
     * Turns two-step login on with the secret shown to the member, once the code from their app matches it.
     *
     * @return the recovery codes, to show once
     */
    public List<String> enable(int userId, String secret, String code) throws ValidationException, SQLException {
        long step = Totp.verify(secret, code, Instant.now());
        if (step < 0) {
            throw new ValidationException(Map.of("code", "error.twostep.code"));
        }
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                if (!securityDAO.enableTotp(con, userId, secret, step)) {
                    con.rollback();
                    throw new ValidationException(Map.of("code", "error.twostep.already"));
                }
                List<String> codes = newCodes(con, userId);
                con.commit();
                return codes;
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
    }

    /** Turns two-step login off; needs the password and a code (or a recovery code). */
    public void disable(int userId, String password, String code) throws ValidationException, SQLException {
        try (Connection con = DBConnection.getConnection()) {
            requirePassword(con, userId, password);
            if (!useCode(con, userId, code)) {
                throw new ValidationException(Map.of("code", "error.twostep.code"));
            }
            securityDAO.disableTotp(con, userId);
        }
    }

    /** Replaces the recovery codes; needs the password. */
    public List<String> replaceCodes(int userId, String password) throws ValidationException, SQLException {
        try (Connection con = DBConnection.getConnection()) {
            requirePassword(con, userId, password);
            if (securityDAO.findTotpSecret(con, userId) == null) {
                throw new ValidationException(Map.of("password", "error.twostep.off"));
            }
            return newCodes(con, userId);
        }
    }

    /** The second step of a login: true if the code from the app, or an unused recovery code, is right. */
    public boolean verifyLogin(int userId, String code) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return useCode(con, userId, code);
        }
    }

    /** Uses up a code from the app (each only once) or a recovery code. */
    private boolean useCode(Connection con, int userId, String typed) throws SQLException {
        String secret = securityDAO.findTotpSecret(con, userId);
        if (secret == null) {
            return false;
        }
        String clean = Totp.clean(typed);
        if (clean.matches("\\d{" + Totp.DIGITS + "}")) {
            long step = Totp.verify(secret, clean, Instant.now());
            return step >= 0 && securityDAO.useStep(con, userId, step);
        }
        String recovery = clean.toLowerCase(Locale.ROOT);
        return recovery.length() == 8 && securityDAO.useCode(con, userId, Tokens.hash(recovery));
    }

    private List<String> newCodes(Connection con, int userId) throws SQLException {
        List<String> codes = new ArrayList<>();
        List<String> hashes = new ArrayList<>();
        while (codes.size() < RECOVERY_CODES) {
            StringBuilder code = new StringBuilder();
            for (int i = 0; i < 8; i++) {
                code.append(CODE_CHARS.charAt(RANDOM.nextInt(CODE_CHARS.length())));
            }
            String hash = Tokens.hash(code.toString());
            if (!hashes.contains(hash)) {
                hashes.add(hash);
                codes.add(code.substring(0, 4) + "-" + code.substring(4));
            }
        }
        securityDAO.replaceCodes(con, userId, hashes);
        return codes;
    }

    private void requirePassword(Connection con, int userId, String password) throws ValidationException, SQLException {
        User user = userDAO.findById(con, userId);
        if (password == null || password.isEmpty()) {
            throw new ValidationException(Map.of("password", "error.currentPassword.required"));
        }
        if (user == null || !PasswordUtil.matches(password, user.getPasswordHash())) {
            throw new ValidationException(Map.of("password", "error.currentPassword.wrong"));
        }
    }
}
