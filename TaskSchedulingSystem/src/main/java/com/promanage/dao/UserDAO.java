package com.promanage.dao;

import com.promanage.model.AppUser;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * UserDAO — handles all database operations for the users table.
 */
@Repository
public class UserDAO {

    private final JdbcTemplate jdbc;

    public UserDAO(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final RowMapper<AppUser> USER_MAPPER = (rs, rowNum) -> {
        AppUser u = new AppUser();
        u.setId          (rs.getInt   ("id"));
        u.setUsername    (rs.getString("username"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setRole        (rs.getString("role"));
        u.setFullName    (rs.getString("full_name"));
        return u;
    };

    /** Find user by username (used during login). */
    public AppUser findByUsername(String username) {
        List<AppUser> users = jdbc.query(
            "SELECT * FROM users WHERE username = ?",
            USER_MAPPER, username
        );
        return users.isEmpty() ? null : users.get(0);
    }

    /** Check if a username already exists. */
    public boolean existsByUsername(String username) {
        Integer count = jdbc.queryForObject(
            "SELECT COUNT(*) FROM users WHERE username = ?",
            Integer.class, username
        );
        return count != null && count > 0;
    }

    /** Register a new user (role defaults to VIEWER). */
    public void save(String username, String passwordHash, String fullName, String role) {
        jdbc.update(
            "INSERT INTO users (username, password_hash, full_name, role) VALUES (?,?,?,?)",
            username, passwordHash, fullName, role
        );
    }
}
