package repository;

import model.Submission;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Stores submissions in the "submissions" table (replaces the text file). */
public class SqlSubmissionRepository implements SubmissionRepository {
    private static final String SELECT = "SELECT assignment_id, student_username, student_name, file_path, "
            + "submitted_at, late, marks, feedback, released FROM submissions ";
    private final Database db;

    public SqlSubmissionRepository(Database db) { this.db = db; }

    @Override
    public void save(Submission s) {
        // primary key (assignment, student): a re-submission replaces the old row (and clears the old grade)
        String sql = "INSERT OR REPLACE INTO submissions (assignment_id, student_username, student_name, file_path, "
                + "submitted_at, late, marks, feedback, released) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = db.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, s.getAssignmentId());
            ps.setString(2, s.getStudentUsername());
            ps.setString(3, s.getStudentName());
            ps.setString(4, s.getFilePath());
            ps.setString(5, s.getSubmittedAt().toString());
            ps.setInt(6, s.isLate() ? 1 : 0);
            if (s.getMarks() == null) ps.setNull(7, java.sql.Types.REAL); else ps.setDouble(7, s.getMarks());
            ps.setString(8, s.getFeedback());
            ps.setInt(9, s.isReleased() ? 1 : 0);
            ps.executeUpdate();
        } catch (SQLException e) { throw fail(e); }
    }

    @Override
    public void update(Submission s) {
        String sql = "UPDATE submissions SET marks = ?, feedback = ?, released = ? "
                + "WHERE assignment_id = ? AND student_username = ?";
        try (Connection c = db.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (s.getMarks() == null) ps.setNull(1, java.sql.Types.REAL); else ps.setDouble(1, s.getMarks());
            ps.setString(2, s.getFeedback());
            ps.setInt(3, s.isReleased() ? 1 : 0);
            ps.setInt(4, s.getAssignmentId());
            ps.setString(5, s.getStudentUsername());
            ps.executeUpdate();
        } catch (SQLException e) { throw fail(e); }
    }

    @Override
    public Optional<Submission> find(int assignmentId, String studentUsername) {
        List<Submission> r = query("WHERE assignment_id = ? AND student_username = ?", assignmentId, studentUsername);
        return r.isEmpty() ? Optional.empty() : Optional.of(r.get(0));
    }

    @Override public List<Submission> findByAssignment(int assignmentId) { return query("WHERE assignment_id = ?", assignmentId); }
    @Override public List<Submission> findByStudent(String username) { return query("WHERE student_username = ?", username); }
    @Override public List<Submission> findAll() { return query(""); }

    @Override
    public void deleteByAssignment(int assignmentId) {
        try (Connection c = db.connect();
             PreparedStatement ps = c.prepareStatement("DELETE FROM submissions WHERE assignment_id = ?")) {
            ps.setInt(1, assignmentId);
            ps.executeUpdate();
        } catch (SQLException e) { throw fail(e); }
    }

    private List<Submission> query(String where, Object... params) {
        List<Submission> result = new ArrayList<>();
        try (Connection c = db.connect(); PreparedStatement ps = c.prepareStatement(SELECT + where)) {
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Submission s = new Submission(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4),
                            LocalDateTime.parse(rs.getString(5)), rs.getInt(6) == 1);
                    double marks = rs.getDouble(7);
                    if (!rs.wasNull()) s.setGrade(marks, rs.getString(8), rs.getInt(9) == 1);
                    result.add(s);
                }
            }
        } catch (SQLException e) { throw fail(e); }
        return result;
    }

    private static IllegalStateException fail(SQLException e) {
        return new IllegalStateException("Database error: " + e.getMessage(), e);
    }
}
