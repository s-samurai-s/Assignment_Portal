package repository;

import model.Submission;
import java.util.List;
import java.util.Optional;

/** The contract for storing submissions (same idea as AssignmentRepository). */
public interface SubmissionRepository {
    /** Saves a submission. If this student already submitted for this assignment, it is replaced. */
    void save(Submission submission);
    /** Saves changes made to a submission that is already stored (e.g. marks and feedback). */
    void update(Submission submission);
    Optional<Submission> find(int assignmentId, String studentUsername);
    List<Submission> findByAssignment(int assignmentId);
    List<Submission> findByStudent(String studentUsername);
    List<Submission> findAll();
    void deleteByAssignment(int assignmentId);
}
