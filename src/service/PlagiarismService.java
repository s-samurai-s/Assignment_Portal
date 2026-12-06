package service;

import model.PlagiarismMatch;
import model.PlagiarismReport;
import model.Role;
import model.Submission;
import model.User;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * The plagiarism check: compares every student's submission for one assignment with every other
 * student's. Teachers only. It reads files through SubmissionService and leaves the maths to
 * SimilarityCalculator (SRP).
 */
public class PlagiarismService {
    private final SubmissionService submissions;

    public PlagiarismService(SubmissionService submissions) {
        this.submissions = submissions;
    }

    public PlagiarismReport check(User teacher, int assignmentId) throws ValidationException {
        if (teacher.getRole() != Role.TEACHER) {
            throw new ValidationException(List.of("Only teachers can run the plagiarism check."));
        }

        // Read every submission once. Files that cannot be read are skipped, and listed in the report.
        List<Loaded> loaded = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        for (Submission s : submissions.getSubmissions(assignmentId)) {
            Path file = submissions.getFile(s);
            try {
                if (!Files.exists(file)) { skipped.add(describe(s) + " - file is missing on disk"); continue; }
                loaded.add(new Loaded(s, TextExtractor.extract(file), hash(file)));
            } catch (IOException e) {
                skipped.add(describe(s) + " - could not be read (" + e.getMessage() + ")");
            }
        }

        // Compare every pair once.
        List<PlagiarismMatch> matches = new ArrayList<>();
        for (int i = 0; i < loaded.size(); i++) {
            for (int j = i + 1; j < loaded.size(); j++) {
                Loaded a = loaded.get(i), b = loaded.get(j);
                boolean identical = Arrays.equals(a.hash, b.hash);
                if (identical) {
                    matches.add(new PlagiarismMatch(a.submission, b.submission, 100, true));
                } else if (a.text != null && b.text != null) {
                    matches.add(new PlagiarismMatch(a.submission, b.submission,
                            SimilarityCalculator.percentSimilar(a.text, b.text), false));
                }
            }
        }
        // Files whose text we cannot read (PDF etc.) can only be caught if they are identical, so say so.
        for (Loaded l : loaded) {
            if (l.text == null) skipped.add(describe(l.submission)
                    + " - text cannot be read (only an exact copy would be detected)");
        }

        matches.sort(Comparator.comparingInt(PlagiarismMatch::getPercent).reversed());
        return new PlagiarismReport(loaded.size(), matches, skipped);
    }

    private static String describe(Submission s) { return s.getStudentName() + " (" + s.getFileName() + ")"; }

    private static byte[] hash(Path file) throws IOException {
        try {
            return MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** One submission with its text and fingerprint, read once. */
    private static class Loaded {
        final Submission submission;
        final String text;     // null = not readable as text
        final byte[] hash;
        Loaded(Submission submission, String text, byte[] hash) {
            this.submission = submission; this.text = text; this.hash = hash;
        }
    }
}
