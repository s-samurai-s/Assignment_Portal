package repository;

import model.Role;
import model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/** Stores user accounts in the "users" table. */
public class SqlUserRepository implements UserRepository {
    private final Database db;

    public SqlUserRepository(Database db) { this.db = db; }

    @Override
    public boolean exists(String username) {
        return find(username).isPresent();
    }

    @Override
    public int count() {
        try (Connection c = db.connect(); PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM users");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) { throw fail(e); }
    }

    @Override
    public void add(User u, String passwordHash) {
        String sql = "INSERT INTO users (username, password_hash, full_name, role) VALUES (?, ?, ?, ?)";
        try (Connection c = db.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, u.getUsername());
            ps.setString(2, passwordHash);
            ps.setString(3, u.getFullName());
            ps.setString(4, u.getRole().name());
            ps.executeUpdate();
        } catch (SQLException e) { throw fail(e); }
    }

    @Override
    public Optional<User> find(String username) {
        String sql = "SELECT username, full_name, role FROM users WHERE username = ?";
        try (Connection c = db.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                return Optional.of(new User(rs.getString(1), "", rs.getString(2), Role.valueOf(rs.getString(3))));
            }
        } catch (SQLException e) { throw fail(e); }
    }

    @Override
    public Optional<String> findHash(String username) {
        String sql = "SELECT password_hash FROM users WHERE username = ?";
        try (Connection c = db.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(rs.getString(1)) : Optional.empty();
            }
        } catch (SQLException e) { throw fail(e); }
    }

    private static IllegalStateException fail(SQLException e) {
        return new IllegalStateException("Database error: " + e.getMessage(), e);
    }
}
