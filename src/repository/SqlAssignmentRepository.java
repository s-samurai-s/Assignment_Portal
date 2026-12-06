package repository;

import model.Assignment;
import model.LatePolicy;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Stores assignments in the "assignments" table (replaces the text file). */
public class SqlAssignmentRepository implements AssignmentRepository {
    private static final String COLUMNS = "id, title, description, course_name, deadline, total_marks, "
            + "late_policy, published, attachment_path";
    private final Database db;

    public SqlAssignmentRepository(Database db) { this.db = db; }

    @Override
    public Assignment save(Assignment a) {
        String sql = "INSERT INTO assignments (title, description, course_name, deadline, total_marks, "
                + "late_policy, published, attachment_path) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = db.connect(); PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, a);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) a.setId(keys.getInt(1));
            }
            return a;
        } catch (SQLException e) { throw fail(e); }
    }

    @Override
    public Optional<Assignment> findById(int id) {
        try (Connection c = db.connect();
             PreparedStatement ps = c.prepareStatement("SELECT " + COLUMNS + " FROM assignments WHERE id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(read(rs)) : Optional.empty();
            }
        } catch (SQLException e) { throw fail(e); }
    }

    @Override
    public List<Assignment> findAll() {
        List<Assignment> result = new ArrayList<>();
        try (Connection c = db.connect(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT " + COLUMNS + " FROM assignments ORDER BY id")) {
            while (rs.next()) result.add(read(rs));
        } catch (SQLException e) { throw fail(e); }
        return result;
    }

    @Override
    public boolean update(Assignment a) {
        String sql = "UPDATE assignments SET title = ?, description = ?, course_name = ?, deadline = ?, "
                + "total_marks = ?, late_policy = ?, published = ?, attachment_path = ? WHERE id = ?";
        try (Connection c = db.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, a);
            ps.setInt(9, a.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { throw fail(e); }
    }

    @Override
    public boolean deleteById(int id) {
        try (Connection c = db.connect(); PreparedStatement ps = c.prepareStatement("DELETE FROM assignments WHERE id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { throw fail(e); }
    }

    private static void bind(PreparedStatement ps, Assignment a) throws SQLException {
        ps.setString(1, a.getTitle());
        ps.setString(2, a.getDescription());
        ps.setString(3, a.getCourseName());
        ps.setString(4, a.getDeadline().toString());
        ps.setDouble(5, a.getTotalMarks());
        ps.setString(6, a.getLatePolicy().name());
        ps.setInt(7, a.isPublished() ? 1 : 0);
        ps.setString(8, a.getAttachmentPath());
    }

    private static Assignment read(ResultSet rs) throws SQLException {
        Assignment a = new Assignment(rs.getInt("id"), rs.getString("title"), rs.getString("description"),
                rs.getString("course_name"), LocalDateTime.parse(rs.getString("deadline")),
                rs.getDouble("total_marks"), LatePolicy.valueOf(rs.getString("late_policy")),
                rs.getInt("published") == 1);
        a.setAttachmentPath(rs.getString("attachment_path"));
        return a;
    }

    private static IllegalStateException fail(SQLException e) {
        return new IllegalStateException("Database error: " + e.getMessage(), e);
    }
}
