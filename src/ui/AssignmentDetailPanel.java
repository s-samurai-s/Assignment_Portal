package ui;

import model.Assignment;
import model.LatePolicy;
import model.Submission;
import model.User;
import service.AssignmentService;
import service.SubmissionService;
import service.ValidationException;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.function.Consumer;

/** Student's right-hand panel: read-only details of one published assignment. */
class AssignmentDetailPanel extends JPanel {
    private static final int W = 320;
    private final AssignmentService assignments;
    private final SubmissionService submissions;
    private final User user;
    private final Consumer<Integer> onNavigate;
    private final Runnable onClose;
    private final Runnable onSubmitted;      // tells the list to refresh (to show the SUBMITTED badge)
    private Assignment current, previous, next;   // what is on screen now
    private File chosenFile;                      // file the student picked but has not submitted yet
    private final JPanel body = new Ui.VPanel(Color.WHITE);
    private final JPanel footer = new JPanel(new GridLayout(1, 2));

    AssignmentDetailPanel(AssignmentService assignments, SubmissionService submissions, User user,
                          Consumer<Integer> onNavigate, Runnable onClose, Runnable onSubmitted) {
        super(new BorderLayout());
        this.assignments = assignments;
        this.submissions = submissions;
        this.user = user;
        this.onNavigate = onNavigate;
        this.onClose = onClose;
        this.onSubmitted = onSubmitted;
        setBackground(Color.WHITE);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.setBorder(BorderFactory.createCompoundBorder(new MatteBorder(0, 0, 1, 0, Theme.BORDER), new EmptyBorder(12, 14, 12, 14)));
        Ui.Pill close = new Ui.Pill("\u2715", Ui.Kind.GHOST);
        close.setFont(Theme.font(Font.BOLD, 15));
        close.setBorder(new EmptyBorder(4, 10, 4, 10));
        close.addActionListener(e -> this.onClose.run());
        JPanel closeHolder = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        closeHolder.setOpaque(false);
        closeHolder.add(close);
        top.add(closeHolder, BorderLayout.WEST);
        add(top, BorderLayout.NORTH);

        add(Ui.scroll(body, Color.WHITE), BorderLayout.CENTER);
        footer.setBackground(Color.WHITE);
        footer.setBorder(new MatteBorder(1, 0, 0, 0, Theme.BORDER));
        add(footer, BorderLayout.SOUTH);
        show(null, null, null);
    }

    void show(Assignment a, Assignment prev, Assignment next) {
        this.current = a;
        this.previous = prev;
        this.next = next;
        this.chosenFile = null;
        redraw();
    }

    /** Draws the panel again for the current assignment. */
    private void redraw() {
        Assignment a = current, prev = previous, next = this.next;
        body.removeAll();
        footer.removeAll();
        if (a == null) {
            body.setBorder(new EmptyBorder(60, 28, 20, 28));
            body.add(Ui.label("Select an assignment to see its details.", 14, false, Theme.MUTED));
        } else {
            body.setBorder(new EmptyBorder(22, 28, 20, 28));
            body.add(Ui.label("SDA \u00B7 BCS-3B \u00B7 Online Assignment Submission", 12, false, Theme.MUTED));
            body.add(Box.createVerticalStrut(6));
            body.add(Ui.label(Ui.html(a.getTitle(), W), 24, true, Theme.TITLE));
            body.add(Box.createVerticalStrut(6));
            body.add(Ui.label("Deadline: " + a.getDeadline().format(Ui.DUE_FORMAT), 13, true, Theme.TEXT));
            body.add(Box.createVerticalStrut(10));
            JPanel chips = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            chips.setOpaque(false);
            chips.setAlignmentX(Component.LEFT_ALIGNMENT);
            chips.add(new Ui.Badge(Ui.statusText(a), new Color(0xE8EAF0), Theme.TEXT));
            Ui.stretch(chips);
            body.add(chips);
            body.add(Box.createVerticalStrut(16));

            JLabel tab = Ui.label("Overview", 14, true, Theme.TEXT);
            tab.setBorder(BorderFactory.createCompoundBorder(new MatteBorder(0, 0, 3, 0, Theme.PRIMARY), new EmptyBorder(0, 0, 8, 0)));
            JPanel tabRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            tabRow.setOpaque(false);
            tabRow.setBorder(new MatteBorder(0, 0, 1, 0, Theme.BORDER));
            tabRow.add(tab);
            Ui.stretch(tabRow);
            body.add(tabRow);

            body.add(Ui.caption("Description"));
            body.add(Ui.label(Ui.html(a.getDescription(), W), 13.5f, false, Theme.TEXT));
            addAttachmentSection(a);    // teacher's file (if any)
            addSubmissionSection(a);    // student's own upload
            body.add(Box.createVerticalStrut(22));

            Ui.RoundPanel card = new Ui.RoundPanel(new BorderLayout(), Color.WHITE, Theme.PRIMARY, 16, 2f);
            card.setBorder(new EmptyBorder(14, 18, 14, 18));
            JPanel left = new JPanel();
            left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
            left.setOpaque(false);
            left.add(Ui.label("Total marks", 19, true, Theme.PRIMARY));
            left.add(Box.createVerticalStrut(2));
            left.add(Ui.label("Will be graded by your teacher", 12, false, Theme.MUTED));
            card.add(left, BorderLayout.CENTER);
            Ui.Badge marks = new Ui.Badge(Ui.formatMarks(a.getTotalMarks()) + " pts", Theme.SOFT, Theme.TEXT);
            marks.setFont(Theme.font(Font.BOLD, 15));
            JPanel marksHolder = new JPanel(new GridBagLayout());
            marksHolder.setOpaque(false);
            marksHolder.add(marks);
            card.add(marksHolder, BorderLayout.EAST);
            Ui.stretch(card);
            body.add(card);
            body.add(Box.createVerticalStrut(20));

            body.add(row("GRADES", Ui.formatMarks(a.getTotalMarks()) + " Maximum points"));
            body.add(row("DUE", a.getDeadline().format(Ui.DUE_FORMAT)));
            body.add(row("LATE POLICY", a.getLatePolicy().toString()));
            body.add(row("STATUS", Ui.statusText(a)));
            body.add(row("SUBMITTING", "A file upload"));
        }
        footer.add(navItem("\u2190 Previous", prev, false));
        footer.add(navItem("Next \u2192", next, true));
        body.revalidate(); body.repaint();
        footer.revalidate(); footer.repaint();
    }

    // ---------- teacher's attached file ----------
    private void addAttachmentSection(Assignment a) {
        if (a.getAttachmentPath() == null) return;
        body.add(Ui.caption("Attached by your teacher"));
        JPanel line = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        line.setOpaque(false);
        line.setAlignmentX(Component.LEFT_ALIGNMENT);
        line.add(Ui.label(Ui.shorten(a.getAttachmentName(), 28), 13.5f, true, Theme.TEXT));
        Ui.Pill download = new Ui.Pill("Download", Ui.Kind.SECONDARY);
        download.addActionListener(e -> FileActions.saveCopy(this, assignments.getAttachmentFile(a)));
        line.add(download);
        Ui.stretch(line);
        body.add(line);
    }

    // ---------- the student's own submission ----------
    private void addSubmissionSection(Assignment a) {
        body.add(Ui.caption("Your submission"));

        Optional<Submission> existing = submissions.findSubmission(a.getId(), user.getUsername());
        boolean closed = a.isPastDeadline() && a.getLatePolicy() == LatePolicy.BLOCK;

        // 1. What has been handed in so far
        String info;
        if (existing.isPresent()) {
            Submission s = existing.get();
            info = "Submitted: " + s.getFileName() + "\n" + s.getSubmittedAt().format(DateTimeFormatter.ofPattern("MMM dd, yyyy, hh:mm a"))
                    + (s.isLate() ? "  (late)" : "");
        } else {
            info = closed ? "Not submitted. The deadline has passed." : "Nothing submitted yet.";
        }
        body.add(Ui.label(Ui.html(info, W), 13.5f, false, Theme.TEXT));
        body.add(Box.createVerticalStrut(10));
        if (existing.isPresent()) {
            Submission mine = existing.get();
            JPanel dl = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
            dl.setOpaque(false);
            dl.setAlignmentX(Component.LEFT_ALIGNMENT);
            Ui.Pill download = new Ui.Pill("Download my file", Ui.Kind.SECONDARY);
            download.addActionListener(e -> FileActions.saveCopy(this, submissions.getFileFor(user, mine)));
            dl.add(download);
            Ui.stretch(dl);
            body.add(dl);
            body.add(Box.createVerticalStrut(10));
            if (mine.isReleased() && mine.getMarks() != null) {   // marks only appear once the teacher releases them
                body.add(Ui.label("Marks: " + Ui.formatMarks(mine.getMarks()) + " / " + Ui.formatMarks(a.getTotalMarks()),
                        13.5f, true, Theme.PRIMARY));
                if (!mine.getFeedback().isEmpty()) {
                    body.add(Ui.label(Ui.html("Feedback: " + mine.getFeedback(), W), 13, false, Theme.TEXT));
                }
                body.add(Box.createVerticalStrut(10));
            }
        }

        if (closed) return;   // late work is blocked, so no upload buttons

        // 2. Choose a file + submit
        JPanel line = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        line.setOpaque(false);
        line.setAlignmentX(Component.LEFT_ALIGNMENT);
        Ui.Pill choose = new Ui.Pill("Choose file", Ui.Kind.SECONDARY);
        JLabel fileName = Ui.label(chosenFile == null ? "No file chosen" : Ui.shorten(chosenFile.getName(), 24),
                12.5f, false, Theme.MUTED);
        choose.addActionListener(e -> {
            File f = FileActions.chooseFile(this);
            if (f == null) return;
            String problem = submissions.checkFile(f);
            if (problem != null) {
                JOptionPane.showMessageDialog(this, problem, "Cannot use this file", JOptionPane.ERROR_MESSAGE);
                return;
            }
            chosenFile = f;
            fileName.setText(Ui.shorten(f.getName(), 24));
        });
        line.add(choose);
        line.add(fileName);
        Ui.stretch(line);
        body.add(line);
        body.add(Box.createVerticalStrut(10));

        Ui.Pill submit = new Ui.Pill(existing.isPresent() ? "Re-submit" : "Submit assignment", Ui.Kind.PRIMARY);
        submit.addActionListener(e -> doSubmit(a));
        JPanel submitRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        submitRow.setOpaque(false);
        submitRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        submitRow.add(submit);
        if (a.isPastDeadline()) {
            submitRow.add(Ui.label("Late - will be flagged", 12, false, Theme.DANGER));
        }
        Ui.stretch(submitRow);
        body.add(submitRow);
    }

    private void doSubmit(Assignment a) {
        if (chosenFile == null) {
            JOptionPane.showMessageDialog(this, "Please choose a file first.");
            return;
        }
        try {
            submissions.submit(user, a.getId(), chosenFile);
            JOptionPane.showMessageDialog(this, "Your assignment was submitted.");
            chosenFile = null;
            redraw();
            onSubmitted.run();
        } catch (ValidationException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Not submitted", JOptionPane.ERROR_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Could not save the file: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private JPanel row(String key, String value) {
        JPanel r = new JPanel(new BorderLayout(14, 0));
        r.setOpaque(false);
        r.setBorder(new EmptyBorder(6, 0, 6, 0));
        JLabel k = Ui.label("\u2022 " + key, 11, true, Theme.MUTED);
        k.setPreferredSize(new Dimension(110, 18));
        r.add(k, BorderLayout.WEST);
        r.add(Ui.label(value, 13.5f, false, Theme.TEXT), BorderLayout.CENTER);
        Ui.stretch(r);
        return r;
    }

    private JPanel navItem(String caption, Assignment target, boolean right) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(12, 20, 12, 20));
        JLabel c = Ui.label(caption, 11, false, Theme.MUTED);
        JLabel n = Ui.label(target == null ? " " : target.getTitle(), 13.5f, true, target == null ? Theme.MUTED : Theme.TEXT);
        if (right) { c.setHorizontalAlignment(SwingConstants.RIGHT); n.setHorizontalAlignment(SwingConstants.RIGHT); }
        p.add(c, BorderLayout.NORTH);
        p.add(n, BorderLayout.CENTER);
        if (target != null) {
            p.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            p.addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { onNavigate.accept(target.getId()); }
            });
        }
        return p;
    }
}
