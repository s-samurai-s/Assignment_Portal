package repository;

import model.Assignment;
import model.LatePolicy;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Saves assignments in a text file so they are still there after closing the program.
 * It works like the in-memory version, but also writes the file after every change.
 * One assignment = one line, with the values separated by TAB characters.
 */
public class FileAssignmentRepository extends InMemoryAssignmentRepository {
    private final Path file;

    public FileAssignmentRepository(String fileName) {
        this.file = Paths.get(fileName);
        loadFromFile();
    }

    @Override
    public Assignment save(Assignment a) {
        Assignment saved = super.save(a);
        writeToFile();
        return saved;
    }

    @Override
    public boolean update(Assignment a) {
        boolean ok = super.update(a);
        if (ok) writeToFile();
        return ok;
    }

    @Override
    public boolean deleteById(int id) {
        boolean ok = super.deleteById(id);
        if (ok) writeToFile();
        return ok;
    }

    // ---------- reading the file ----------
    private void loadFromFile() {
        if (!Files.exists(file)) return;
        try {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                if (line.isBlank()) continue;
                String[] p = line.split("\t", -1);
                Assignment a = new Assignment(
                        Integer.parseInt(p[0]), decode(p[1]), decode(p[2]), decode(p[3]),
                        LocalDateTime.parse(p[4]), Double.parseDouble(p[5]),
                        LatePolicy.valueOf(p[6]), Boolean.parseBoolean(p[7]));
                // 9th column (attachment) is missing in old files, so check the length first
                if (p.length > 8 && !p[8].isEmpty()) a.setAttachmentPath(decode(p[8]));
                addExisting(a);
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("Could not read " + file + ": " + e.getMessage());
        }
    }

    // ---------- writing the file ----------
    private void writeToFile() {
        List<String> lines = new ArrayList<>();
        for (Assignment a : findAll()) {
            lines.add(String.join("\t",
                    String.valueOf(a.getId()), encode(a.getTitle()), encode(a.getDescription()),
                    encode(a.getCourseName()), a.getDeadline().toString(),
                    String.valueOf(a.getTotalMarks()), a.getLatePolicy().name(),
                    String.valueOf(a.isPublished()),
                    a.getAttachmentPath() == null ? "" : encode(a.getAttachmentPath())));
        }
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());   // e.g. data/assignments/
            Files.write(file, lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Could not save data: " + e.getMessage(), e);
        }
    }

    // A tab or new line inside the text would break the file format, so we replace them.
    private static String encode(String s) {
        return s.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n").replace("\r", "");
    }

    private static String decode(String s) {
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char next = s.charAt(++i);
                result.append(next == 't' ? '\t' : next == 'n' ? '\n' : next);
            } else {
                result.append(c);
            }
        }
        return result.toString();
    }
}
