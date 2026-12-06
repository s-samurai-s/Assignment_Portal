package ui;

import javax.swing.*;
import java.awt.Component;
import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Little helpers shared by the screens: pick a file, open a stored file, and save a copy of it. */
final class FileActions {
    private FileActions() { }

    /** Opens the "choose a file" window. Returns the file, or null if the user cancelled. */
    static File chooseFile(Component parent) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Choose a file");
        return chooser.showOpenDialog(parent) == JFileChooser.APPROVE_OPTION ? chooser.getSelectedFile() : null;
    }

    /** Opens a stored file with the program the computer normally uses for it (e.g. PDF viewer, Word). */
    static void open(Component parent, Path stored) {
        if (stored == null || !Files.exists(stored)) {
            JOptionPane.showMessageDialog(parent, "The file could not be found on disk.", "File missing",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }
        try {
            if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                throw new UnsupportedOperationException("This computer cannot open files from here.");
            }
            Desktop.getDesktop().open(stored.toFile());
        } catch (IOException | RuntimeException e) {
            JOptionPane.showMessageDialog(parent, "Could not open the file (" + e.getMessage() + ").\nUse \"Save copy\" instead.",
                    "Cannot open", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Lets the user save a copy of a stored file somewhere on their computer. */
    static void saveCopy(Component parent, Path stored) {
        if (stored == null || !Files.exists(stored)) {
            JOptionPane.showMessageDialog(parent, "The file could not be found on disk.", "File missing",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Save a copy as");
        chooser.setSelectedFile(new File(stored.getFileName().toString()));
        if (chooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) return;

        File target = chooser.getSelectedFile();
        if (target.exists() && JOptionPane.showConfirmDialog(parent, target.getName() + " already exists. Replace it?",
                "Confirm", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try {
            Files.copy(stored, target.toPath(), StandardCopyOption.REPLACE_EXISTING);
            JOptionPane.showMessageDialog(parent, "Saved to " + target.getPath());
        } catch (IOException e) {
            JOptionPane.showMessageDialog(parent, "Could not save the file: " + e.getMessage(), "Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }
}
