package repository;

import model.Submission;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Keeps submissions in a list and saves them to a text file (one line each, TAB separated). */
public class FileSubmissionRepository implements SubmissionRepository {
    private final Path file;
    private final List<Submission> submissions = new ArrayList<>();

    public FileSubmissionRepository(String fileName) {
        this.file = Paths.get(fileName);
        load();
    }

    @Override
    public void save(Submission s) {
        // remove the old one first, so a student only has one submission per assignment
        submissions.removeIf(old -> old.getAssignmentId() == s.getAssignmentId()
                && old.getStudentUsername().equals(s.getStudentUsername()));
        submissions.add(s);
        write();
    }

    @Override
    public void update(Submission s) { write(); }   // the object is already changed in the list; just save

    @Override
    public Optional<Submission> find(int assignmentId, String studentUsername) {
        for (Submission s : submissions) {
            if (s.getAssignmentId() == assignmentId && s.getStudentUsername().equals(studentUsername)) {
                return Optional.of(s);
            }
        }
        return Optional.empty();
    }

    @Override
    public List<Submission> findByAssignment(int assignmentId) {
        List<Submission> result = new ArrayList<>();
        for (Submission s : submissions) {
            if (s.getAssignmentId() == assignmentId) result.add(s);
        }
        return result;
    }

    @Override
    public List<Submission> findByStudent(String studentUsername) {
        List<Submission> result = new ArrayList<>();
        for (Submission s : submissions) {
            if (s.getStudentUsername().equals(studentUsername)) result.add(s);
        }
        return result;
    }

    @Override
    public List<Submission> findAll() { return new ArrayList<>(submissions); }

    @Override
    public void deleteByAssignment(int assignmentId) {
        if (submissions.removeIf(s -> s.getAssignmentId() == assignmentId)) write();
    }

    private void load() {
        if (!Files.exists(file)) return;
        try {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                if (line.isBlank()) continue;
                String[] p = line.split("\t", -1);
                Submission s = new Submission(Integer.parseInt(p[0]), p[1], p[2], p[3],
                        LocalDateTime.parse(p[4]), Boolean.parseBoolean(p[5]));
                // columns 7-9 (marks, released, feedback) are missing in old files
                if (p.length > 8 && !p[6].isEmpty()) {
                    s.setGrade(Double.parseDouble(p[6]), p[8].replace("\\n", "\n"), Boolean.parseBoolean(p[7]));
                }
                submissions.add(s);
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("Could not read " + file + ": " + e.getMessage());
        }
    }

    private void write() {
        List<String> lines = new ArrayList<>();
        for (Submission s : submissions) {
            lines.add(String.join("\t", String.valueOf(s.getAssignmentId()), s.getStudentUsername(),
                    s.getStudentName().replace("\t", " "), s.getFilePath(),
                    s.getSubmittedAt().toString(), String.valueOf(s.isLate()),
                    s.getMarks() == null ? "" : String.valueOf(s.getMarks()), String.valueOf(s.isReleased()),
                    s.getFeedback().replace("\t", " ").replace("\r", "").replace("\n", "\\n")));
        }
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());   // e.g. data/submissions/
            Files.write(file, lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Could not save submissions: " + e.getMessage(), e);
        }
    }
}
