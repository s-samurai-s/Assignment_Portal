import repository.AssignmentRepository;
import repository.Database;
import repository.FileStore;
import repository.SqlAssignmentRepository;
import repository.SqlSubmissionRepository;
import repository.SqlUserRepository;
import service.AssignmentService;
import service.AssignmentValidator;
import service.AuthService;
import service.PlagiarismService;
import service.SubmissionService;
import ui.AppWindow;
import ui.LoginFrame;

import javax.swing.*;

/**
 * Starting point of the program.
 * This is the ONLY place that chooses the real classes (file storage) and connects them together.
 */
public class Main {
    private static AssignmentService assignmentService;
    private static SubmissionService submissionService;
    private static PlagiarismService plagiarismService;
    private static AuthService authService;

    public static void main(String[] args) {
        // Everything lives in "data": the SQL database (accounts, assignments, submissions)
        // plus the uploaded files, kept in separate assignments/ and submissions/ folders.
        Database db = new Database("data/portal.db");
        FileStore fileStore = new FileStore("data");   // uploaded files are copied into this folder
        AssignmentRepository repository = new SqlAssignmentRepository(db);
        assignmentService = new AssignmentService(repository, new AssignmentValidator(), fileStore);
        submissionService = new SubmissionService(new SqlSubmissionRepository(db), assignmentService, fileStore);
        plagiarismService = new PlagiarismService(submissionService);
        authService = new AuthService(new SqlUserRepository(db));

        SwingUtilities.invokeLater(Main::showLogin);
    }

    /** Opens the login window. After a correct login it opens the main window. */
    private static void showLogin() {
        new LoginFrame(authService, user ->
                new AppWindow(assignmentService, submissionService, plagiarismService, user, Main::showLogin).setVisible(true)
        ).setVisible(true);
    }
}
