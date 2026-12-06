package service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;

/**
 * Checks the teacher's input. This class has ONE job: checking.
 * If a rule changes (e.g. maximum marks), only this class needs editing.
 */
public class AssignmentValidator {
    public static final String DATE_PATTERN = "yyyy-MM-dd HH:mm";
    public static final double MAX_MARKS = 100;

    // STRICT means impossible dates like 2026-02-30 or 2026-02-45 are rejected.
    private static final DateTimeFormatter FORMAT =
            DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm").withResolverStyle(ResolverStyle.STRICT);

    /** Turns text into a date, or returns null if it is not a real date. */
    public LocalDateTime parseDeadline(String text) {
        try {
            return LocalDateTime.parse(text.trim(), FORMAT);
        } catch (DateTimeParseException | NullPointerException e) {
            return null;
        }
    }

    /** Turns text into a number, or returns null if it is not a number. */
    public Double parseMarks(String text) {
        try {
            double value = Double.parseDouble(text.trim());
            if (Double.isNaN(value) || Double.isInfinite(value)) return null;
            return value;
        } catch (NumberFormatException | NullPointerException e) {
            return null;
        }
    }

    /**
     * Checks every field and returns a list of problems (empty list = all good).
     * @param mustBeInFuture true when creating a new assignment
     */
    public List<String> validate(String title, String description, String course,
                                 String deadlineText, String marksText, boolean mustBeInFuture) {
        List<String> errors = new ArrayList<>();

        // Title
        if (isBlank(title)) {
            errors.add("Title is required.");
        } else if (title.trim().length() < 3 || title.trim().length() > 100) {
            errors.add("Title must be between 3 and 100 characters.");
        }

        // Description
        if (isBlank(description)) {
            errors.add("Description is required.");
        } else if (description.trim().length() > 500) {
            errors.add("Description must not exceed 500 characters.");
        }

        // Course
        if (isBlank(course)) {
            errors.add("Course name is required.");
        } else if (!course.trim().matches("[A-Za-z0-9 &\\-]{2,60}")) {
            errors.add("Course name may only contain letters, digits, spaces, '-' or '&' (2-60 characters).");
        }

        // Deadline
        if (isBlank(deadlineText)) {
            errors.add("Deadline is required (format: " + DATE_PATTERN + ").");
        } else {
            LocalDateTime deadline = parseDeadline(deadlineText);
            if (deadline == null) {
                errors.add("Deadline is not a real date/time. Use " + DATE_PATTERN + ", e.g. 2027-03-20 23:59.");
            } else if (mustBeInFuture && !deadline.isAfter(LocalDateTime.now())) {
                errors.add("Deadline must be in the future.");
            }
        }

        // Marks
        if (isBlank(marksText)) {
            errors.add("Total marks are required.");
        } else {
            Double marks = parseMarks(marksText);
            if (marks == null) {
                errors.add("Total marks must be a number.");
            } else if (marks <= 0 || marks > MAX_MARKS) {
                errors.add("Total marks must be greater than 0 and at most " + (int) MAX_MARKS + ".");
            }
        }
        return errors;
    }

    private boolean isBlank(String s) { return s == null || s.trim().isEmpty(); }
}
