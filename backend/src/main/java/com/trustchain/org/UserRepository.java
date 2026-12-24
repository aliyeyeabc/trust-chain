package com.trustchain.org;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Repository
public class UserRepository {

    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<UserAccount> mapper = (rs, rowNum) -> {
        UserAccount user = new UserAccount();
        user.setId(rs.getLong("id"));
        user.setOrgId(rs.getLong("org_id"));
        user.setUsername(rs.getString("username"));
        user.setPasswordHash(rs.getString("password_hash"));
        user.setDisplayName(rs.getString("display_name"));
        user.setRole(rs.getString("role"));
        user.setEnabled(rs.getBoolean("enabled"));
        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null) {
            user.setCreatedAt(createdAt.toInstant().atOffset(ZoneOffset.UTC));
        }
        return user;
    };

    public UserRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public UserAccount findByUsername(String username) {
        List<UserAccount> users = jdbcTemplate.query(
                "SELECT * FROM tc_user WHERE username = ?",
                mapper,
                username
        );
        return users.isEmpty() ? null : users.get(0);
    }

    public UserAccount findById(Long id) {
        List<UserAccount> users = jdbcTemplate.query(
                "SELECT * FROM tc_user WHERE id = ?",
                mapper,
                id
        );
        return users.isEmpty() ? null : users.get(0);
    }

    public List<UserAccount> findAll() {
        return jdbcTemplate.query("SELECT * FROM tc_user ORDER BY id", mapper);
    }

    public long countUsers() {
        Long count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM tc_user", Long.class);
        return count == null ? 0 : count;
    }

    public Long ensureDefaultOrg() {
        List<Long> ids = jdbcTemplate.query(
                "SELECT id FROM tc_org WHERE code = ?",
                (rs, rowNum) -> rs.getLong("id"),
                "default"
        );
        if (!ids.isEmpty()) {
            return ids.get(0);
        }
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO tc_org (code, name) VALUES (?, ?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            ps.setString(1, "default");
            ps.setString(2, "默认组织");
            return ps;
        }, keyHolder);
        return generatedId(keyHolder);
    }

    public Long insert(UserAccount user) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO tc_user (org_id, username, password_hash, display_name, role, enabled) VALUES (?, ?, ?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            ps.setLong(1, user.getOrgId());
            ps.setString(2, user.getUsername());
            ps.setString(3, user.getPasswordHash());
            ps.setString(4, user.getDisplayName());
            ps.setString(5, user.getRole());
            ps.setBoolean(6, user.isEnabled());
            return ps;
        }, keyHolder);
        return generatedId(keyHolder);
    }

    public void updateEnabled(Long id, boolean enabled) {
        jdbcTemplate.update("UPDATE tc_user SET enabled = ? WHERE id = ?", enabled, id);
    }

    public void saveRefreshToken(Long userId, String tokenHash, OffsetDateTime expiresAt) {
        jdbcTemplate.update(
                "INSERT INTO tc_refresh_token (user_id, token_hash, expires_at) VALUES (?, ?, ?)",
                userId,
                tokenHash,
                Timestamp.from(expiresAt.toInstant())
        );
    }

    public Long findValidRefreshUserId(String tokenHash) {
        List<Long> ids = jdbcTemplate.query(
                "SELECT user_id FROM tc_refresh_token WHERE token_hash = ? AND revoked = FALSE AND expires_at > NOW()",
                (rs, rowNum) -> rs.getLong("user_id"),
                tokenHash
        );
        return ids.isEmpty() ? null : ids.get(0);
    }

    public void revokeRefreshToken(String tokenHash) {
        jdbcTemplate.update("UPDATE tc_refresh_token SET revoked = TRUE WHERE token_hash = ?", tokenHash);
    }

    public void revokeAllRefreshTokens(Long userId) {
        jdbcTemplate.update("UPDATE tc_refresh_token SET revoked = TRUE WHERE user_id = ?", userId);
    }

    private Long generatedId(KeyHolder keyHolder) {
        if (keyHolder.getKeys() != null && keyHolder.getKeys().get("id") instanceof Number number) {
            return number.longValue();
        }
        Number key = keyHolder.getKey();
        if (key == null) {
            throw new IllegalStateException("未获取到生成的主键");
        }
        return key.longValue();
    }
}
