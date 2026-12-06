package ui;

import model.Assignment;
import model.LatePolicy;
import service.AssignmentService;
import service.AssignmentValidator;
import service.SubmissionService;
import service.ValidationException;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.function.Consumer;

/**
 * Teacher's right-hand panel: the create / update / delete form with input validation.
 * SRP: collects input and shows messages; all rules live in AssignmentService / AssignmentValidator.
 */
class AssignmentFormPanel extends JPanel {
    private final AssignmentService service;
    private final SubmissionService submissions;
    private final Consumer<Integer> onChanged;   // tells the list which record is now selected (null = none)
    private Integer editingId;
    private String editingTitle = "";            // title of the assignment being edited (for the Submissions window)
    private File pendingFile;                    // file picked but not saved yet
    private boolean removeRequested;             // teacher pressed "Remove" on the current attachment
    private boolean hasAttachment;               // the loaded assignment already has an attachment

    private final JLabel heading = Ui.label("New assignment", 21, true, Theme.TITLE);
    private final JLabel sub = Ui.label("Fill in the details, then press Add.", 12.5f, false, Theme.MUTED);
    private final JTextField titleField = Ui.field("e.g. Lab 3 - UML Class Diagram");
    private final JTextArea descArea = new JTextArea(5, 20);
    private final JTextField courseField = Ui.field("e.g. SDA");
    private final JTextField deadlineField = Ui.field(AssignmentValidator.DATE_PATTERN);
    private final JTextField marksField = Ui.field("1 - 100");
    private final JComboBox<LatePolicy> policyBox = new JComboBox<>(LatePolicy.values());
    private final JCheckBox publishedBox = new JCheckBox("Publish to students");
    private final JLabel status = new JLabel(" ");
    private final JLabel attachmentLabel = Ui.label("No file attached", 12.5f, false, Theme.MUTED);

    AssignmentFormPanel(AssignmentService service, SubmissionService submissions, Consumer<Integer> onChanged) {
        super(new BorderLayout());
        this.service = service;
        this.submissions = submissions;
        this.onChanged = onChanged;
        setBackground(Color.WHITE);

        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(24, 26, 14, 26));
        header.add(heading);
        header.add(Box.createVerticalStrut(4));
        header.add(sub);
        add(header, BorderLayout.NORTH);

        add(Ui.scroll(buildBody(), Color.WHITE), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);
    }

    private JPanel buildBody() {
        Ui.VPanel body = new Ui.VPanel(Color.WHITE);
        body.setBorder(new EmptyBorder(0, 26, 12, 26));

        descArea.setLineWrap(true);
        descArea.setWrapStyleWord(true);
        descArea.setFont(Theme.font(Font.PLAIN, 13.5f));
        descArea.setForeground(Theme.TEXT);
        descArea.setBorder(new EmptyBorder(8, 12, 8, 12));
        JScrollPane descScroll = new JScrollPane(descArea);
        descScroll.setBorder(new Ui.RoundBorder(Theme.BORDER, 12));
        descScroll.setBackground(Color.WHITE);
        descScroll.getViewport().setBackground(Color.WHITE);
        descArea.setBackground(Color.WHITE);
        descScroll.setPreferredSize(new Dimension(100, 104));

        policyBox.setFont(Theme.font(Font.PLAIN, 13.5f));
        policyBox.setBackground(Color.WHITE);
        publishedBox.setFont(Theme.font(Font.PLAIN, 13.5f));
        publishedBox.setForeground(Theme.TEXT);
        publishedBox.setOpaque(false);
        publishedBox.setFocusPainted(false);

        body.add(Ui.caption("Title *"));       addStretched(body, titleField);
        body.add(Ui.caption("Description *")); addStretched(body, descScroll);
        body.add(Ui.caption("Course *"));      addStretched(body, courseField);
        body.add(Ui.caption("Deadline * (" + AssignmentValidator.DATE_PATTERN + ")")); addStretched(body, deadlineField);
        JLabel hint = Ui.label("Example: 2026-12-20 23:59  (must be a real date, e.g. 45 February is rejected)", 11, false, Theme.MUTED);
        hint.setBorder(new EmptyBorder(4, 2, 0, 0));
        body.add(hint);
        body.add(Ui.caption("Total marks * (1 - 100)")); addStretched(body, marksField);
        body.add(Ui.caption("Late policy"));   addStretched(body, policyBox);
        body.add(Ui.caption("Attachment (optional)"));
        body.add(buildAttachmentRow());
        body.add(Box.createVerticalStrut(14));
        publishedBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(publishedBox);
        return body;
    }

    private void addStretched(JPanel p, JComponent c) { Ui.stretch(c); p.add(c); }

    /** "Choose file" and "Remove" buttons with the name of the attached file. */
    private JPanel buildAttachmentRow() {
        Ui.Pill choose = new Ui.Pill("Choose file", Ui.Kind.SECONDARY);
        Ui.Pill remove = new Ui.Pill("Remove", Ui.Kind.GHOST);
        Ui.Pill download = new Ui.Pill("Download", Ui.Kind.GHOST);
        choose.addActionListener(e -> onChooseFile());
        remove.addActionListener(e -> onRemoveFile());
        download.addActionListener(e -> {
            if (editingId == null || !hasAttachment || pendingFile != null || removeRequested) {
                JOptionPane.showMessageDialog(this, "Only a saved attachment can be downloaded.");
                return;
            }
            FileActions.saveCopy(this, service.getAttachmentFile(service.getAssignment(editingId)));
        });

        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        row.setOpaque(false);
        row.add(choose);
        row.add(remove);
        row.add(download);
        row.add(attachmentLabel);
        Ui.stretch(row);
        return row;
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel();
        footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));
        footer.setBackground(Color.WHITE);
        footer.setBorder(BorderFactory.createCompoundBorder(new MatteBorder(1, 0, 0, 0, Theme.BORDER), new EmptyBorder(12, 22, 12, 22)));

        Ui.Pill add = new Ui.Pill("Add", Ui.Kind.PRIMARY);
        Ui.Pill update = new Ui.Pill("Update", Ui.Kind.SECONDARY);
        Ui.Pill delete = new Ui.Pill("Delete", Ui.Kind.DANGER);
        Ui.Pill clear = new Ui.Pill("Clear", Ui.Kind.GHOST);
        add.addActionListener(e -> onAdd());
        update.addActionListener(e -> onUpdate());
        delete.addActionListener(e -> onDelete());
        clear.addActionListener(e -> { clear(); onChanged.accept(null); });

        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.add(add); row.add(update); row.add(delete); row.add(clear);
        footer.add(row);

        Ui.Pill viewSubmissions = new Ui.Pill("View submissions", Ui.Kind.SECONDARY);
        viewSubmissions.addActionListener(e -> onViewSubmissions());
        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        row2.setOpaque(false);
        row2.setAlignmentX(Component.LEFT_ALIGNMENT);
        row2.add(viewSubmissions);
        footer.add(Box.createVerticalStrut(8));
        footer.add(row2);

        status.setFont(Theme.font(Font.PLAIN, 12));
        status.setBorder(new EmptyBorder(8, 8, 0, 0));
        status.setAlignmentX(Component.LEFT_ALIGNMENT);
        footer.add(status);
        return footer;
    }

    // ---------- called by the page ----------
    void load(Assignment a) {
        editingId = a.getId();
        heading.setText("Edit assignment #" + a.getId());
        sub.setText("Change the details and press Update, or press Delete to remove it.");
        titleField.setText(a.getTitle());
        descArea.setText(a.getDescription());
        descArea.setCaretPosition(0);
        courseField.setText(a.getCourseName());
        deadlineField.setText(a.getDeadline().format(java.time.format.DateTimeFormatter.ofPattern(AssignmentValidator.DATE_PATTERN)));
        marksField.setText(Ui.formatMarks(a.getTotalMarks()));
        policyBox.setSelectedItem(a.getLatePolicy());
        publishedBox.setSelected(a.isPublished());
        editingTitle = a.getTitle();
        hasAttachment = a.getAttachmentPath() != null;
        pendingFile = null;
        removeRequested = false;
        showAttachmentName(hasAttachment ? a.getAttachmentName() : null);
        status.setText(" ");
    }

    void clear() {
        editingId = null;
        heading.setText("New assignment");
        sub.setText("Fill in the details, then press Add.");
        titleField.setText(""); descArea.setText(""); courseField.setText("");
        deadlineField.setText(""); marksField.setText("");
        policyBox.setSelectedIndex(0); publishedBox.setSelected(false);
        editingTitle = "";
        hasAttachment = false;
        pendingFile = null;
        removeRequested = false;
        showAttachmentName(null);
        status.setText(" ");
    }

    // ---------- CRUD actions ----------
    private void onAdd() {
        try {
            Assignment a = service.createAssignment(titleField.getText(), descArea.getText(), courseField.getText(),
                    deadlineField.getText(), marksField.getText(), (LatePolicy) policyBox.getSelectedItem(), publishedBox.isSelected());
            String attachError = saveAttachmentChange(a.getId());
            load(service.getAssignment(a.getId()));
            if (attachError == null) success("Assignment #" + a.getId() + " created.");
            else error("Created, but the file was not attached: " + attachError);
            onChanged.accept(a.getId());
        } catch (ValidationException ex) { showErrors(ex.getErrors()); }
    }

    private void onUpdate() {
        if (editingId == null) { error("Select an assignment from the list first."); return; }
        try {
            service.updateAssignment(editingId, titleField.getText(), descArea.getText(), courseField.getText(),
                    deadlineField.getText(), marksField.getText(), (LatePolicy) policyBox.getSelectedItem(), publishedBox.isSelected());
            String attachError = saveAttachmentChange(editingId);
            int id = editingId;
            load(service.getAssignment(id));
            if (attachError == null) success("Assignment #" + id + " updated.");
            else error("Updated, but the file was not saved: " + attachError);
            onChanged.accept(id);
        } catch (ValidationException ex) { showErrors(ex.getErrors());
        } catch (NoSuchElementException ex) { error(ex.getMessage()); clear(); onChanged.accept(null); }
    }

    private void onDelete() {
        if (editingId == null) { error("Select an assignment from the list first."); return; }
        int c = JOptionPane.showConfirmDialog(this, "Delete assignment #" + editingId + " and all its submissions? This cannot be undone.",
                "Confirm delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (c != JOptionPane.YES_OPTION) return;
        int id = editingId;
        try {
            service.deleteAssignment(id);
            submissions.deleteForAssignment(id);
            clear();
            success("Assignment #" + id + " deleted.");
            onChanged.accept(null);
        } catch (NoSuchElementException ex) { error(ex.getMessage()); clear(); onChanged.accept(null); }
    }

    // ---------- attachment ----------
    private void onChooseFile() {
        File f = FileActions.chooseFile(this);
        if (f == null) return;
        String problem = service.checkAttachment(f);
        if (problem != null) { error(problem); return; }
        pendingFile = f;
        removeRequested = false;
        showAttachmentName(f.getName() + " (saved when you press Add / Update)");
    }

    private void onRemoveFile() {
        if (pendingFile != null) {                    // just forget the file that was picked
            pendingFile = null;
            showAttachmentName(null);
        } else if (hasAttachment) {                   // remove the saved attachment on the next Update
            removeRequested = true;
            showAttachmentName(null);
            attachmentLabel.setText("Will be removed when you press Update");
        }
    }

    /** Saves the picked file (or removes the old one). Returns an error text, or null if all went well. */
    private String saveAttachmentChange(int id) {
        try {
            if (pendingFile != null) service.attachFile(id, pendingFile);
            else if (removeRequested) service.removeAttachment(id);
            return null;
        } catch (ValidationException ex) {
            return ex.getMessage();
        } catch (IOException ex) {
            return ex.getMessage();
        }
    }

    private void showAttachmentName(String name) {
        attachmentLabel.setText(name == null ? "No file attached" : Ui.shorten(name, 34));
    }

    private void onViewSubmissions() {
        if (editingId == null) { error("Click an assignment in the list first."); return; }
        new SubmissionsDialog(this, editingTitle, submissions, editingId).setVisible(true);
    }

    private void showErrors(List<String> errors) {
        StringBuilder sb = new StringBuilder("Please fix the following:\n\n");
        for (String e : errors) sb.append("\u2022 ").append(e).append('\n');
        JOptionPane.showMessageDialog(this, sb.toString(), "Invalid input", JOptionPane.ERROR_MESSAGE);
        error(errors.size() + " validation error(s) - record not saved.");
    }

    private void success(String m) { status.setForeground(new Color(0x1E7A4F)); status.setText(m); }
    private void error(String m) { status.setForeground(Theme.DANGER); status.setText(m); }
}
