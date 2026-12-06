package ui;

import model.Assignment;
import model.Role;
import model.Submission;
import model.User;
import service.AssignmentService;
import service.SubmissionService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The "Submissions" tab.
 * Teacher: every file students have handed in, with a filter per assignment.
 * Student: only their own submissions.
 * Presentation layer only - what each person may see is decided by SubmissionService.
 */
class SubmissionsPage extends JPanel {
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    /** One entry of the "assignment" drop-down (id == null means "all assignments"). */
    private static class Choice {
        final Integer id;
        final String label;
        Choice(Integer id, String label) { this.id = id; this.label = label; }
        @Override public String toString() { return label; }
    }

    private final AssignmentService assignments;
    private final SubmissionService submissionService;
    private final User user;
    private final boolean teacher;

    private final JComboBox<Choice> assignmentBox = new JComboBox<>();
    private final JTextField search;
    private final JLabel summary = Ui.label(" ", 13, false, Theme.MUTED);
    private final DefaultTableModel model;
    private final JTable table;
    private final List<Submission> shown = new ArrayList<>();   // what the table rows currently hold
    private boolean updatingBox;
    private String query = "";

    SubmissionsPage(AssignmentService assignments, SubmissionService submissionService, User user) {
        super(new BorderLayout());
        this.assignments = assignments;
        this.submissionService = submissionService;
        this.user = user;
        this.teacher = user.getRole() == Role.TEACHER;
        setBackground(Theme.PAGE);

        String[] columns = teacher
                ? new String[]{"Assignment", "Course", "Student", "File", "Submitted at", "Marks", "Status"}
                : new String[]{"Assignment", "Course", "File", "Submitted at", "Marks", "Status"};
        model = new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
        table = buildTable();
        search = Ui.field(teacher ? "Search student, file or assignment" : "Search file or assignment");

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

        head.add(Ui.label(teacher ? "Submissions" : "My submissions", 25, true, Theme.TEXT));
        head.add(Box.createVerticalStrut(6));
        head.add(Ui.label(teacher
                ? "Everything your students have handed in. Select a row to open the file or save a copy."
                : "The work you have handed in. Go to Assignments to submit or re-submit.", 13, false, Theme.MUTED));
        head.add(Box.createVerticalStrut(18));

        JPanel filters = new JPanel(new BorderLayout(12, 0));
        filters.setOpaque(false);
        filters.setAlignmentX(Component.LEFT_ALIGNMENT);
        search.setBorder(BorderFactory.createCompoundBorder(new Ui.RoundBorder(new Color(0xCBD0D8), 36), new EmptyBorder(0, 8, 0, 8)));
        search.getDocument().addDocumentListener(new DocumentListener() {
            void changed() { query = search.getText().trim().toLowerCase(); reloadRows(); }
            @Override public void insertUpdate(DocumentEvent e) { changed(); }
            @Override public void removeUpdate(DocumentEvent e) { changed(); }
            @Override public void changedUpdate(DocumentEvent e) { changed(); }
        });
        filters.add(search, BorderLayout.CENTER);
        if (teacher) {
            assignmentBox.setFont(Theme.font(Font.PLAIN, 13));
            assignmentBox.setBackground(Color.WHITE);
            assignmentBox.setPreferredSize(new Dimension(260, 36));
            assignmentBox.addActionListener(e -> { if (!updatingBox) reloadRows(); });
            filters.add(assignmentBox, BorderLayout.EAST);
        }
        Ui.stretch(filters);
        head.add(filters);
        head.add(Box.createVerticalStrut(14));
        return head;
    }

    private JComponent buildTableArea() {
        JScrollPane scroll = Ui.scroll(table, Color.WHITE);
        scroll.setColumnHeaderView(table.getTableHeader());   // show the column titles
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
        footer.setBorder(new EmptyBorder(14, 24, 18, 24));
        footer.add(summary, BorderLayout.CENTER);

        Ui.Pill open = new Ui.Pill("Open file", Ui.Kind.PRIMARY);
        Ui.Pill save = new Ui.Pill("Download", Ui.Kind.SECONDARY);
        open.addActionListener(e -> withSelected(s -> FileActions.open(this, submissionService.getFileFor(user, s))));
        save.addActionListener(e -> withSelected(s -> FileActions.saveCopy(this, submissionService.getFileFor(user, s))));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(open);
        buttons.add(save);
        if (teacher) {
            Ui.Pill grade = new Ui.Pill("Grade", Ui.Kind.PRIMARY);
            grade.addActionListener(e -> withSelected(this::gradeDialog));
            buttons.add(grade);
        }
        footer.add(buttons, BorderLayout.EAST);
        return footer;
    }

    private JTable buildTable() {
        JTable t = new JTable(model);
        t.setRowHeight(38);
        t.setFont(Theme.font(Font.PLAIN, 13));
        t.setForeground(Theme.TEXT);
        t.setShowVerticalLines(false);
        t.setShowHorizontalLines(true);
        t.setGridColor(Theme.BORDER);
        t.setIntercellSpacing(new Dimension(0, 1));
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setSelectionBackground(Theme.SELECTED);
        t.setSelectionForeground(Theme.TEXT);
        t.setFillsViewportHeight(true);
        t.getTableHeader().setReorderingAllowed(false);

        // header: soft grey, small bold text, same left padding as the cells below it
        t.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable tbl, Object value, boolean sel,
                                                                    boolean focus, int row, int col) {
                super.getTableCellRendererComponent(tbl, value, false, false, row, col);
                setFont(Theme.font(Font.BOLD, 12));
                setForeground(Theme.MUTED);
                setBackground(Theme.SOFT);
                setBorder(BorderFactory.createCompoundBorder(new MatteBorder(0, 0, 1, 0, Theme.BORDER), new EmptyBorder(0, 12, 0, 12)));
                return this;
            }
        });
        t.getTableHeader().setPreferredSize(new Dimension(100, 36));

        // body cells: padding, and a coloured "Status" column
        int statusCol = model.getColumnCount() - 1;
        t.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable tbl, Object value, boolean sel,
                                                                    boolean focus, int row, int col) {
                super.getTableCellRendererComponent(tbl, value, sel, false, row, col);
                setBorder(new EmptyBorder(0, 12, 0, 12));
                boolean late = col == statusCol && "LATE".equals(value);
                setFont(Theme.font(col == statusCol ? Font.BOLD : Font.PLAIN, 13));
                setForeground(late ? Theme.DANGER : col == statusCol ? new Color(0x1E7A4F) : Theme.TEXT);
                return this;
            }
        });

        // column widths: the assignment title and the file name need the most room
        int[] widths = teacher ? new int[]{240, 80, 130, 180, 130, 90, 70} : new int[]{280, 90, 200, 140, 80, 80};
        for (int i = 0; i < widths.length; i++) t.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);

        // double-click = open the file
        t.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) withSelected(s -> FileActions.open(SubmissionsPage.this, submissionService.getFileFor(user, s)));
            }
        });
        return t;
    }

    // ---------- data ----------
    /** Reloads everything from the services. Called whenever the tab is opened. */
    void refresh() {
        if (teacher) {
            // rebuild the drop-down, keeping the current choice if that assignment still exists
            Integer keep = selectedAssignmentId();
            updatingBox = true;
            assignmentBox.removeAllItems();
            assignmentBox.addItem(new Choice(null, "All assignments"));
            for (Assignment a : assignments.getAllAssignments()) {
                Choice c = new Choice(a.getId(), "#" + a.getId() + "  " + Ui.shorten(a.getTitle(), 28));
                assignmentBox.addItem(c);
                if (keep != null && keep == a.getId()) assignmentBox.setSelectedItem(c);
            }
            updatingBox = false;
        }
        reloadRows();
    }

    private Integer selectedAssignmentId() {
        Choice c = (Choice) assignmentBox.getSelectedItem();
        return c == null ? null : c.id;
    }

    private void reloadRows() {
        Map<Integer, Assignment> byId = new HashMap<>();
        for (Assignment a : assignments.getAllAssignments()) byId.put(a.getId(), a);
        Integer onlyAssignment = teacher ? selectedAssignmentId() : null;

        model.setRowCount(0);
        shown.clear();
        int late = 0;
        for (Submission s : submissionService.getVisibleSubmissions(user)) {
            if (onlyAssignment != null && s.getAssignmentId() != onlyAssignment) continue;
            Assignment a = byId.get(s.getAssignmentId());
            String title = a == null ? "(deleted assignment)" : a.getTitle();
            String course = a == null ? "-" : a.getCourseName();
            if (!query.isEmpty() && !(title.toLowerCase().contains(query) || s.getFileName().toLowerCase().contains(query)
                    || s.getStudentName().toLowerCase().contains(query))) continue;

            String status = s.isLate() ? "LATE" : "On time";
            if (s.isLate()) late++;
            if (teacher) {
                String marks = s.getMarks() == null ? "-" : Ui.formatMarks(s.getMarks()) + (s.isReleased() ? "" : " (hidden)");
                model.addRow(new Object[]{title, course, s.getStudentName(), s.getFileName(), s.getSubmittedAt().format(WHEN), marks, status});
            } else {
                String marks = s.isReleased() && s.getMarks() != null ? Ui.formatMarks(s.getMarks()) : "-";
                model.addRow(new Object[]{title, course, s.getFileName(), s.getSubmittedAt().format(WHEN), marks, status});
            }
            shown.add(s);
        }
        if (shown.isEmpty()) {
            summary.setText(teacher ? "No submissions yet." : "You have not submitted anything yet.");
        } else {
            summary.setText(shown.size() + (shown.size() == 1 ? " submission" : " submissions")
                    + (late > 0 ? "  \u00B7  " + late + " late" : ""));
        }
    }

    // ---------- actions ----------
    /** Small pop-up where the teacher enters marks and feedback and decides whether the student can see them. */
    private void gradeDialog(Submission s) {
        JTextField marks = new JTextField(s.getMarks() == null ? "" : Ui.formatMarks(s.getMarks()), 8);
        JTextArea feedback = new JTextArea(s.getFeedback(), 4, 28);
        feedback.setLineWrap(true);
        feedback.setWrapStyleWord(true);
        JCheckBox release = new JCheckBox("Release to student", s.isReleased());
        double max = assignments.getAssignment(s.getAssignmentId()).getTotalMarks();

        JPanel form = new JPanel(new BorderLayout(0, 8));
        form.add(new JLabel(s.getStudentName() + " - " + s.getFileName() + "   (marks out of " + Ui.formatMarks(max) + ")"), BorderLayout.NORTH);
        JPanel mid = new JPanel(new BorderLayout(0, 6));
        JPanel marksRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        marksRow.add(new JLabel("Marks:"));
        marksRow.add(marks);
        mid.add(marksRow, BorderLayout.NORTH);
        mid.add(new JScrollPane(feedback), BorderLayout.CENTER);
        form.add(mid, BorderLayout.CENTER);
        form.add(release, BorderLayout.SOUTH);

        if (JOptionPane.showConfirmDialog(this, form, "Grade submission", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        try {
            submissionService.grade(user, s, marks.getText(), feedback.getText(), release.isSelected());
            reloadRows();
        } catch (service.ValidationException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Not saved", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void withSelected(java.util.function.Consumer<Submission> action) {
        int row = table.getSelectedRow();
        if (row < 0 || row >= shown.size()) {
            JOptionPane.showMessageDialog(this, "Select a submission first.");
            return;
        }
        try {
            action.accept(shown.get(row));
        } catch (SecurityException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Access denied", JOptionPane.ERROR_MESSAGE);
        }
    }
}
