package fr.insa.crusche.webui;

import fr.ascol.database.DatabaseManager;
import org.mindrot.jbcrypt.BCrypt;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

public final class InvitationService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private InvitationService() {
    }

    public static String create(String email, String login, String role, int workshopId) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        DatabaseManager.update("""
            INSERT INTO user_invitation
                (token_hash, email, login, role, workshop_id, expires_at)
            VALUES (?, ?, ?, ?, ?, ?)
            """, hash(token), email, login, role, workshopId,
            Timestamp.from(Instant.now().plus(7, ChronoUnit.DAYS)));
        return token;
    }

    public static Map<String, Object> findValid(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        List<Map<String, Object>> rows = DatabaseManager.query("""
            SELECT id, email, login, role, workshop_id
            FROM user_invitation
            WHERE token_hash = ? AND used_at IS NULL AND expires_at > CURRENT_TIMESTAMP
            """, hash(token));
        return rows.isEmpty() ? null : rows.get(0);
    }

    public static void complete(String token, String name, String firstName, String password) {
        try (Connection connection = DatabaseManager.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int invitationId;
                String login;
                String role;
                int workshopId;
                try (PreparedStatement select = connection.prepareStatement("""
                        SELECT id, login, role, workshop_id
                        FROM user_invitation
                        WHERE token_hash = ? AND used_at IS NULL
                          AND expires_at > CURRENT_TIMESTAMP
                        FOR UPDATE
                        """)) {
                    select.setString(1, hash(token));
                    try (ResultSet result = select.executeQuery()) {
                        if (!result.next()) {
                            throw new IllegalArgumentException("Invitation invalide ou expirée");
                        }
                        invitationId = result.getInt("id");
                        login = result.getString("login");
                        role = result.getString("role");
                        workshopId = result.getInt("workshop_id");
                    }
                }
                try (PreparedStatement insert = connection.prepareStatement("""
                        INSERT INTO app_user
                            (name, first_name, login, password_hash, role, workshop_id)
                        VALUES (?, ?, ?, ?, ?, ?)
                        """)) {
                    insert.setString(1, name);
                    insert.setString(2, firstName);
                    insert.setString(3, login);
                    insert.setString(4, BCrypt.hashpw(password, BCrypt.gensalt()));
                    insert.setString(5, role);
                    insert.setInt(6, workshopId);
                    insert.executeUpdate();
                }
                try (PreparedStatement update = connection.prepareStatement("""
                        UPDATE user_invitation
                        SET used_at = CURRENT_TIMESTAMP
                        WHERE id = ? AND used_at IS NULL
                        """)) {
                    update.setInt(1, invitationId);
                    if (update.executeUpdate() != 1) {
                        throw new IllegalStateException(
                            I18n.t("Cette invitation a déjà été utilisée"));
                    }
                }
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException(
                I18n.t("Impossible de finaliser l'inscription"), exception);
        }
    }

    private static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("Impossible de sécuriser le token d'invitation", e);
        }
    }
}
