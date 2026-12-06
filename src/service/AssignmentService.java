package service;

import model.Assignment;
import model.LatePolicy;
import repository.AssignmentRepository;
import repository.FileStore;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * The "brain" between the screens and the storage.
 * It validates input, then asks the repository to save/load.
 * It knows nothing about Swing (screens).
 */
public class AssignmentService {
    private final AssignmentRepository repository;
    private final AssignmentValidator validator;
    private final FileStore fileStore;

    public AssignmentService(AssignmentRepository repository, AssignmentValidator validator) {
        this(repository, validator, new FileStore("data"));
    }

    public AssignmentService(AssignmentRepository repository, AssignmentValidator validator, FileStore fileStore) {
        this.repository = repository;
        this.validator = validator;
        this.fileStore = fileStore;
    }

    // ---------- CREATE ----------
    public Assignment createAssignment(String title, String description, String course, String deadlineText,
                                       String marksText, LatePolicy policy, boolean published)
            throws ValidationException {
        throwIfInvalid(validator.validate(title, description, course, deadlineText, marksText, true));

        Assignment a = new Assignment(0, title.trim(), description.trim(), course.trim(),
                validator.parseDeadline(deadlineText), validator.parseMarks(marksText), policy, published);
        return repository.save(a);
    }

    // ---------- READ ----------
    public List<Assignment> getAllAssignments() {
        return repository.findAll();
    }

    /** What a student is allowed to see: published assignments only. */
    public List<Assignment> getPublishedAssignments() {
        List<Assignment> result = new ArrayList<>();
        for (Assignment a : repository.findAll()) {
            if (a.isPublished()) result.add(a);
        }
        return result;
    }

    public Assignment getAssignment(int id) {
        return repository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Assignment " + id + " not found."));
    }

    // ---------- UPDATE ----------
    public Assignment updateAssignment(int id, String title, String description, String course, String deadlineText,
                                       String marksText, LatePolicy policy, boolean published)
            throws ValidationException {
        Assignment existing = getAssignment(id);
        // Past deadlines are allowed here, because a teacher may edit an old assignment.
        throwIfInvalid(validator.validate(title, description, course, deadlineText, marksText, false));

        existing.setTitle(title.trim());
        existing.setDescription(description.trim());
        existing.setCourseName(course.trim());
        existing.setDeadline(validator.parseDeadline(deadlineText));
        existing.setTotalMarks(validator.parseMarks(marksText));
        existing.setLatePolicy(policy);
        existing.setPublished(published);
        repository.update(existing);
        return existing;
    }

    // ---------- DELETE ----------
    public void deleteAssignment(int id) {
        if (!repository.deleteById(id)) {
            throw new NoSuchElementException("Assignment " + id + " not found.");
        }
        fileStore.deleteFolder(FileStore.ASSIGNMENT_FILES + "/" + id);   // remove the attached file too
    }

    // ---------- ATTACHMENT (teacher's file) ----------
    /** Returns a message if the file cannot be attached, or null if it is fine. */
    public String checkAttachment(File file) {
        return fileStore.problemWith(file);
    }

    /** Attaches a file to the assignment (replaces the old one, if any). */
    public void attachFile(int id, File file) throws ValidationException, IOException {
        String problem = fileStore.problemWith(file);
        if (problem != null) throw new ValidationException(List.of(problem));

        Assignment a = getAssignment(id);
        fileStore.deleteFolder(FileStore.ASSIGNMENT_FILES + "/" + id);
        a.setAttachmentPath(fileStore.save(FileStore.ASSIGNMENT_FILES + "/" + id, file));
        repository.update(a);
    }

    public void removeAttachment(int id) {
        Assignment a = getAssignment(id);
        fileStore.deleteFolder(FileStore.ASSIGNMENT_FILES + "/" + id);
        a.setAttachmentPath(null);
        repository.update(a);
    }

    /** The real file on disk, or null if the assignment has no attachment. */
    public Path getAttachmentFile(Assignment a) {
        return a.getAttachmentPath() == null ? null : fileStore.resolve(a.getAttachmentPath());
    }

    private void throwIfInvalid(List<String> errors) throws ValidationException {
        if (!errors.isEmpty()) throw new ValidationException(errors);
    }
}
