package ui;

import model.Submission;
import service.SubmissionService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Teacher's pop-up: who has handed in what for one assignment. */
class SubmissionsDialog extends JDialog {
    private final SubmissionService submissionService;
    private final List<Submission> submissions;
    private final JTable table;

    SubmissionsDialog(Component parent, String assignmentTitle, SubmissionService submissionService, int assignmentId) {
        super(SwingUtilities.getWindowAncestor(parent), "Submissions", ModalityType.APPLICATION_MODAL);
        this.submissionService = submissionService;
        this.submissions = submissionService.getSubmissions(assignmentId);

        DefaultTableModel model = new DefaultTableModel(new String[]{"Student", "File", "Submitted at", "Status"}, 0) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
        DateTimeFormatter format = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        for (Submission s : submissions) {
            model.addRow(new Object[]{s.getStudentName(), s.getFileName(),
                    s.getSubmittedAt().format(format), s.isLate() ? "LATE" : "On time"});
        }
        table = new JTable(model);
        table.setRowHeight(26);
        table.setFont(Theme.font(Font.PLAIN, 13));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JPanel top = new JPanel(new BorderLayout());
        top.setBorder(new EmptyBorder(16, 20, 10, 20));
        top.add(Ui.label(Ui.html(assignmentTitle, 520), 17, true, Theme.TITLE), BorderLayout.NORTH);
        top.add(Ui.label(submissions.size() + " submission(s). Select a row and press Download.", 12.5f, false, Theme.MUTED),
                BorderLayout.SOUTH);

        Ui.Pill save = new Ui.Pill("Download", Ui.Kind.PRIMARY);
        save.addActionListener(e -> saveSelected());
        Ui.Pill close = new Ui.Pill("Close", Ui.Kind.SECONDARY);
        close.addActionListener(e -> dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setBorder(new EmptyBorder(10, 20, 14, 20));
        buttons.add(save);
        buttons.add(close);

        JScrollPane scroll = Ui.scroll(table, Color.WHITE);
        scroll.setBorder(new EmptyBorder(0, 20, 0, 20));
        setLayout(new BorderLayout());
        add(top, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        setSize(640, 400);
        setLocationRelativeTo(parent);
    }

    private void saveSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a submission first.");
            return;
        }
        FileActions.saveCopy(this, submissionService.getFile(submissions.get(row)));
    }
}
