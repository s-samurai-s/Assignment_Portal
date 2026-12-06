package ui;

import model.Assignment;
import model.PlagiarismMatch;
import model.PlagiarismReport;
import model.User;
import service.AssignmentService;
import service.PlagiarismService;
import service.SubmissionService;
import service.ValidationException;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * The teacher's "Plagiarism Check" tab: pick an assignment, press Run check, and see every pair of
 * students ranked by how much of their work matches. Presentation only - PlagiarismService does the work.
 */
class PlagiarismPage extends JPanel {
    private static final Color HIGH_COLOR = Theme.DANGER;
    private static final Color MEDIUM_COLOR = new Color(0x9A6B00);
    private static final Color LOW_COLOR = new Color(0x1E7A4F);

    private static class Choice {
        final int id;
        final String label;
        Choice(int id, String label) { this.id = id; this.label = label; }
        @Override public String toString() { return label; }
    }

    private final AssignmentService assignments;
    private final SubmissionService submissionService;
    private final PlagiarismService plagiarism;
    private final User user;

    private final JComboBox<Choice> assignmentBox = new JComboBox<>();
    private final JLabel summary = Ui.label(" ", 13, false, Theme.MUTED);
    private final JLabel skippedLabel = Ui.label(" ", 12, false, Theme.MUTED);
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Student A", "File A", "Student B", "File B", "Similarity", "Level"}, 0) {
        @Override public boolean isCellEditable(int row, int col) { return false; }
    };
    private final JTable table = buildTable();
    private final List<PlagiarismMatch> shown = new ArrayList<>();
    private boolean updatingBox;

    PlagiarismPage(AssignmentService assignments, SubmissionService submissionService,
                   PlagiarismService plagiarism, User user) {
        super(new BorderLayout());
        this.assignments = assignments;
        this.submissionService = submissionService;
        this.plagiarism = plagiarism;
        this.user = user;
        setBackground(Theme.PAGE);

        add(buildHead(), BorderLayout.NORTH);
        add(buildTableArea(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);
        refresh();
    }

    // ---------- layout ----------
    private JPanel buildHead() {
        JPanel head = new JPanel();
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        head.setOpaque(false);
        head.setBorder(new EmptyBorder(24, 24, 0, 24));
        head.add(Ui.label("Plagiarism check", 25, true, Theme.TEXT));
        head.add(Box.createVerticalStrut(6));
        head.add(Ui.label("Compares every student's submission with every other student's.  High = " + PlagiarismMatch.HIGH_FROM
                + "% or more of the text matches, Medium = " + PlagiarismMatch.MEDIUM_FROM + "-" + (PlagiarismMatch.HIGH_FROM - 1) + "%.", 13, false, Theme.MUTED));
        head.add(Box.createVerticalStrut(18));

        JPanel controls = new JPanel(new BorderLayout(12, 0));
        controls.setOpaque(false);
        controls.setAlignmentX(Component.LEFT_ALIGNMENT);
        assignmentBox.setFont(Theme.font(Font.PLAIN, 13));
        assignmentBox.setBackground(Color.WHITE);
        assignmentBox.setPreferredSize(new Dimension(300, 36));
        assignmentBox.addActionListener(e -> { if (!updatingBox) clearResults("Press Run check to compare the submissions."); });
        controls.add(assignmentBox, BorderLayout.CENTER);
        Ui.Pill run = new Ui.Pill("Run check", Ui.Kind.PRIMARY);
        run.addActionListener(e -> runCheck());
        controls.add(run, BorderLayout.EAST);
        Ui.stretch(controls);
        head.add(controls);
        head.add(Box.createVerticalStrut(14));
        return head;
    }

    private JComponent buildTableArea() {
        JScrollPane scroll = Ui.scroll(table, Color.WHITE);
        scroll.setColumnHeaderView(table.getTableHeader());
        scroll.setBorder(new MatteBorder(1, 1, 1, 1, Theme.BORDER));
        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.setBorder(new EmptyBorder(0, 24, 0, 24));
        holder.add(scroll, BorderLayout.CENTER);
        return holder;
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout(12, 0));
        footer.setOpaque(false);
        footer.setBorder(new EmptyBorder(12, 24, 18, 24));

        JPanel texts = new JPanel(new BorderLayout(0, 4));   // each line gets the full width
        texts.setOpaque(false);
        texts.add(summary, BorderLayout.NORTH);
        texts.add(skippedLabel, BorderLayout.CENTER);
        footer.add(texts, BorderLayout.CENTER);

        Ui.Pill openA = new Ui.Pill("Open file A", Ui.Kind.SECONDARY);
        Ui.Pill openB = new Ui.Pill("Open file B", Ui.Kind.SECONDARY);
        openA.addActionListener(e -> withSelected(m -> FileActions.open(this, submissionService.getFile(m.getFirst()))));
        openB.addActionListener(e -> withSelected(m -> FileActions.open(this, submissionService.getFile(m.getSecond()))));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(openA);
        buttons.add(openB);
        footer.add(buttons, BorderLayout.EAST);
        return footer;
    }

    private JTable buildTable() {
        JTable t = new JTable(model);
        t.setRowHeight(38);
        t.setFont(Theme.font(Font.PLAIN, 13));
        t.setShowVerticalLines(false);
        t.setGridColor(Theme.BORDER);
        t.setIntercellSpacing(new Dimension(0, 1));
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setSelectionBackground(Theme.SELECTED);
        t.setSelectionForeground(Theme.TEXT);
        t.setFillsViewportHeight(true);
        t.getTableHeader().setReorderingAllowed(false);
        t.getTableHeader().setPreferredSize(new Dimension(100, 36));
        t.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable tbl, Object v, boolean sel, boolean focus, int r, int c) {
                super.getTableCellRendererComponent(tbl, v, false, false, r, c);
                setFont(Theme.font(Font.BOLD, 12));
                setForeground(Theme.MUTED);
                setBackground(Theme.SOFT);
                setBorder(BorderFactory.createCompoundBorder(new MatteBorder(0, 0, 1, 0, Theme.BORDER), new EmptyBorder(0, 12, 0, 12)));
                return this;
            }
        });
        t.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable tbl, Object v, boolean sel, boolean focus, int r, int c) {
                super.getTableCellRendererComponent(tbl, v, sel, false, r, c);
                setBorder(new EmptyBorder(0, 12, 0, 12));
                boolean scoreColumn = c >= 4 && r < shown.size();
                setFont(Theme.font(scoreColumn ? Font.BOLD : Font.PLAIN, 13));
                setForeground(Theme.TEXT);
                if (scoreColumn) {
                    switch (shown.get(r).getLevel()) {
                        case HIGH:   setForeground(HIGH_COLOR); break;
                        case MEDIUM: setForeground(MEDIUM_COLOR); break;
                        default:     setForeground(LOW_COLOR);
                    }
                }
                return this;
            }
        });
        int[] widths = {150, 190, 150, 190, 90, 150};
        for (int i = 0; i < widths.length; i++) t.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        t.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) withSelected(m -> FileActions.open(PlagiarismPage.this, submissionService.getFile(m.getFirst())));
            }
        });
        return t;
    }

    // ---------- data ----------
    /** Reloads the assignment drop-down (called whenever the tab is opened). */
    void refresh() {
        Choice keep = (Choice) assignmentBox.getSelectedItem();
        updatingBox = true;
        assignmentBox.removeAllItems();
        for (Assignment a : assignments.getAllAssignments()) {
            Choice c = new Choice(a.getId(), "#" + a.getId() + "  " + Ui.shorten(a.getTitle(), 36)
                    + "  (" + submissionService.getSubmissions(a.getId()).size() + " submitted)");
            assignmentBox.addItem(c);
            if (keep != null && keep.id == a.getId()) assignmentBox.setSelectedItem(c);
        }
        updatingBox = false;
        if (assignmentBox.getItemCount() == 0) clearResults("There are no assignments yet.");
        else if (keep == null) clearResults("Choose an assignment and press Run check.");
    }

    private void clearResults(String message) {
        model.setRowCount(0);
        shown.clear();
        summary.setText(message);
        skippedLabel.setText(" ");
    }

    private void runCheck() {
        Choice c = (Choice) assignmentBox.getSelectedItem();
        if (c == null) { clearResults("There are no assignments yet."); return; }
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        try {
            show(plagiarism.check(user, c.id));
        } catch (ValidationException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Cannot run check", JOptionPane.ERROR_MESSAGE);
        } finally {
            setCursor(Cursor.getDefaultCursor());
        }
    }

    private void show(PlagiarismReport report) {
        model.setRowCount(0);
        shown.clear();
        int high = 0, medium = 0;
        for (PlagiarismMatch m : report.getMatches()) {
            shown.add(m);
            String level = m.getLevel() + (m.isIdenticalFile() ? " (identical file)" : "");
            model.addRow(new Object[]{m.getFirst().getStudentName(), m.getFirst().getFileName(),
                    m.getSecond().getStudentName(), m.getSecond().getFileName(), m.getPercent() + "%", level});
            if (m.getLevel() == PlagiarismMatch.Level.HIGH) high++;
            else if (m.getLevel() == PlagiarismMatch.Level.MEDIUM) medium++;
        }
        if (report.getFilesCompared() < 2) {
            summary.setText("Need at least two readable submissions to compare (found " + report.getFilesCompared() + ").");
        } else {
            summary.setText(report.getFilesCompared() + " submissions compared  \u00B7  " + high + " high  \u00B7  " + medium
                    + " medium");
        }
        skippedLabel.setText(report.getSkipped().isEmpty() ? " "
                : Ui.html("Note: " + String.join("; ", report.getSkipped()), 560));
    }

    private void withSelected(Consumer<PlagiarismMatch> action) {
        int row = table.getSelectedRow();
        if (row < 0 || row >= shown.size()) {
            JOptionPane.showMessageDialog(this, "Select a pair first.");
            return;
        }
        action.accept(shown.get(row));
    }
}
