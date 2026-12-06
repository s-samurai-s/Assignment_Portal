package repository;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.stream.Stream;

/**
 * Copies uploaded files into the "data" folder, which is split into two separate areas:
 *
 *   data/assignments/files/<assignmentId>/<file>              teacher's attachments
 *   data/submissions/files/<assignmentId>/<student>/<file>    students' submissions
 *
 * The rest of the program only keeps the short relative path, e.g. "assignments/files/3/lab.pdf".
 */
public class FileStore {
    public static final long MAX_BYTES = 10L * 1024 * 1024;   // 10 MB limit
    public static final String ASSIGNMENT_FILES = "assignments/files";
    public static final String SUBMISSION_FILES = "submissions/files";

    /** Common file types accepted for assignments and submissions. */
    public static final java.util.Set<String> ALLOWED_TYPES = java.util.Set.of(
            "pdf", "doc", "docx", "txt", "rtf", "odt", "ppt", "pptx", "xls", "xlsx", "csv", "zip",
            "png", "jpg", "jpeg", "java", "py", "c", "cpp", "h", "js", "html", "css", "md");

    private final Path root;

    public FileStore(String rootFolder) {
        this.root = Paths.get(rootFolder);
    }

    /** Returns a message describing what is wrong with the file, or null if it is fine. */
    public String problemWith(File file) {
        if (file == null || !file.isFile()) return "Please choose a file that exists.";
        if (file.length() == 0) return "The file is empty.";
        String name = file.getName().toLowerCase();
        String ext = name.contains(".") ? name.substring(name.lastIndexOf('.') + 1) : "";
        if (!ALLOWED_TYPES.contains(ext)) return "This file type is not allowed (use pdf, doc/docx, txt, zip, images or source code).";
        if (file.length() > MAX_BYTES) return "The file is too big (maximum 10 MB).";
        return null;
    }

    /** Copies the file into the given folder and returns its relative path. */
    public String save(String folder, File source) throws IOException {
        Path targetFolder = root.resolve(folder);
        Files.createDirectories(targetFolder);
        // keep only safe characters in the file name
        String safeName = source.getName().replaceAll("[^A-Za-z0-9._ -]", "_");
        Path target = targetFolder.resolve(safeName);
        Files.copy(source.toPath(), target, StandardCopyOption.REPLACE_EXISTING);
        return folder + "/" + safeName;
    }

    /** Finds the real file on disk for a relative path. */
    public Path resolve(String relativePath) {
        return root.resolve(relativePath);
    }

    public void deleteFile(String relativePath) {
        if (relativePath == null) return;
        try {
            Files.deleteIfExists(resolve(relativePath));
        } catch (IOException e) {
            System.err.println("Could not delete " + relativePath + ": " + e.getMessage());
        }
    }

    /** Deletes a whole folder (used when an assignment is deleted). */
    public void deleteFolder(String folder) {
        Path path = root.resolve(folder);
        if (!Files.exists(path)) return;
        try (Stream<Path> all = Files.walk(path)) {
            all.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
        } catch (IOException e) {
            System.err.println("Could not delete folder " + folder + ": " + e.getMessage());
        }
    }
}
