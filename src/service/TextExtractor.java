package service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Gets the readable text out of a submitted file.
 * Supports plain-text files (txt, java, py, md, csv, html ...) and Word (.docx).
 * Anything else (PDF, images, zip ...) returns null, meaning "cannot read the text".
 */
public final class TextExtractor {
    private TextExtractor() { }

    /** @return the text, or null if this kind of file cannot be read as text */
    public static String extract(Path file) throws IOException {
        String name = file.getFileName().toString().toLowerCase();
        if (name.endsWith(".docx")) return fromDocx(file);

        byte[] bytes = Files.readAllBytes(file);
        // a NUL byte in the first part of the file means it is binary (PDF, image, zip ...), not text
        for (int i = 0; i < Math.min(bytes.length, 4096); i++) {
            if (bytes[i] == 0) return null;
        }
        if (name.endsWith(".pdf") || name.endsWith(".doc") || name.endsWith(".zip")) return null;
        return new String(bytes, StandardCharsets.UTF_8);
    }

    /** A .docx is a zip file; the words are inside word/document.xml. */
    private static String fromDocx(Path file) throws IOException {
        try (ZipFile zip = new ZipFile(file.toFile())) {
            ZipEntry entry = zip.getEntry("word/document.xml");
            if (entry == null) return null;
            String xml;
            try (InputStream in = zip.getInputStream(entry)) {
                xml = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
            return xml.replace("</w:p>", "\n").replaceAll("<[^>]+>", "")
                    .replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
                    .replace("&quot;", "\"").replace("&apos;", "'");
        } catch (java.util.zip.ZipException e) {
            return null;   // not really a docx
        }
    }
}
