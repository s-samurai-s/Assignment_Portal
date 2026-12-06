package service;

import model.Assignment;
import model.LatePolicy;
import model.Role;
import model.Submission;
import model.User;
import repository.FileStore;
import repository.SubmissionRepository;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Rules for students handing in their work. */
public class SubmissionService {
    private final SubmissionRepository repository;
    private final AssignmentService assignmentService;
    private final FileStore fileStore;

    public SubmissionService(SubmissionRepository repository, AssignmentService assignmentService, FileStore fileStore) {
        this.repository = repository;
        this.assignmentService = assignmentService;
        this.fileStore = fileStore;
    }

    /**
     * A student submits (or re-submits) a file for an assignment.
     * Rules: only students, only published assignments, a valid file,
     * and after the deadline it depends on the assignment's late policy.
     */
    public synchronized Submission submit(User student, int assignmentId, File file) throws ValidationException, IOException {
        if (student.getRole() != Role.STUDENT) {
            throw new ValidationException(List.of("Only students can submit assignments."));
        }
        Assignment a = assignmentService.getAssignment(assignmentId);
        if (!a.isPublished()) {
            throw new ValidationException(List.of("This assignment is not available."));
        }
        String problem = fileStore.problemWith(file);
        if (problem != null) {
            throw new ValidationException(List.of(problem));
        }

        boolean late = a.isPastDeadline();
        if (late && a.getLatePolicy() == LatePolicy.BLOCK) {
            throw new ValidationException(List.of("The deadline has passed and late submissions are not accepted."));
        }

        // If the student is re-submitting, delete the old file first
        Optional<Submission> old = repository.find(assignmentId, student.getUsername());
        old.ifPresent(o -> fileStore.deleteFile(o.getFilePath()));

        String path = fileStore.save(FileStore.SUBMISSION_FILES + "/" + assignmentId + "/" + student.getUsername(), file);
        Submission s = new Submission(assignmentId, student.getUsername(), student.getFullName(),
                path, LocalDateTime.now(), late);
        repository.save(s);
        return s;
    }

    public String checkFile(File file) { return fileStore.problemWith(file); }

    public Optional<Submission> findSubmission(int assignmentId, String studentUsername) {
        return repository.find(assignmentId, studentUsername);
    }

    /** For the teacher: everything handed in for one assignment. */
    public List<Submission> getSubmissions(int assignmentId) {
        return repository.findByAssignment(assignmentId);
    }

    /**
     * Role-based access: a teacher sees every submission, a student sees only their own.
     * Newest first.
     */
    public List<Submission> getVisibleSubmissions(User viewer) {
        List<Submission> result = viewer.getRole() == Role.TEACHER
                ? repository.findAll()
                : repository.findByStudent(viewer.getUsername());
        result.sort(Comparator.comparing(Submission::getSubmittedAt).reversed());
        return result;
    }

    public Path getFile(Submission s) { return fileStore.resolve(s.getFilePath()); }

    /** Access check for downloads: a teacher may fetch any file, a student only their own. */
    public Path getFileFor(User viewer, Submission s) {
        if (viewer.getRole() != Role.TEACHER && !s.getStudentUsername().equals(viewer.getUsername())) {
            throw new SecurityException("You are not allowed to access this file.");
        }
        return getFile(s);
    }

    /** Teacher gives marks and feedback; released = student can see them. */
    public synchronized void grade(User teacher, Submission s, String marksText, String feedback, boolean released)
            throws ValidationException {
        if (teacher.getRole() != Role.TEACHER) {
            throw new ValidationException(List.of("Only teachers can grade."));
        }
        double max = assignmentService.getAssignment(s.getAssignmentId()).getTotalMarks();
        Double marks = null;
        if (marksText != null && !marksText.isBlank()) {
            try {
                marks = Double.parseDouble(marksText.trim());
            } catch (NumberFormatException e) {
                throw new ValidationException(List.of("Marks must be a number."));
            }
            if (marks < 0 || marks > max) {
                throw new ValidationException(List.of("Marks must be between 0 and " + (int) max + "."));
            }
        }
        if (marks == null && released) {
            throw new ValidationException(List.of("Enter marks before releasing them."));
        }
        s.setGrade(marks, feedback == null ? "" : feedback.trim(), released);
        repository.update(s);
    }

    /** Called when an assignment is deleted. */
    public void deleteForAssignment(int assignmentId) {
        repository.deleteByAssignment(assignmentId);
        fileStore.deleteFolder(FileStore.SUBMISSION_FILES + "/" + assignmentId);
    }
}
