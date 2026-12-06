package ui;

import model.User;
import service.AssignmentService;
import service.PlagiarismService;
import service.SubmissionService;

import javax.swing.*;
import java.awt.Dimension;

/** The main window shown after a successful login. */
public class AppWindow extends JFrame {
    public AppWindow(AssignmentService assignments, SubmissionService submissions, PlagiarismService plagiarism,
                     User user, Runnable onLogout) {
        super("Online Assignment Submission System");
        // Logout = close this window, then show the login window again
        setContentPane(new ShellPanel(assignments, submissions, plagiarism, user, () -> {
            dispose();
            onLogout.run();
        }));
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1000, 620));
        setSize(1320, 800);
        setLocationRelativeTo(null);
    }
}
