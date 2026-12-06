package ui;

import model.Assignment;
import model.Role;
import model.User;
import service.AssignmentService;
import service.SubmissionService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The "Assignments" screen: grouped list on the left, details/form on the right.
 * Presentation layer only - all data work is delegated to AssignmentService.
 */
class AssignmentsPage extends JPanel {
    private final AssignmentService service;
    private final SubmissionService submissions;
    private final User user;
    private final Role role;
    private final Ui.VPanel listBox = new Ui.VPanel(Theme.PAGE);
    private final List<Assignment> visible = new ArrayList<>();
    private final JLabel[] tabs = new JLabel[2];
    private Integer selectedId;
    private int tab = 0;
    private String query = "";

    private AssignmentFormPanel form;
    private AssignmentDetailPanel detail;

    AssignmentsPage(AssignmentService service, SubmissionService submissions, User user) {
        super(new BorderLayout());
        this.service = service;
        this.submissions = submissions;
        this.user = user;
        this.role = user.getRole();
        setBackground(Theme.PAGE);

        add(buildLeft(), BorderLayout.CENTER);

        JPanel right = new JPanel(new BorderLayout());
        right.setBackground(Color.WHITE);
        right.setBorder(new MatteBorder(0, 1, 0, 0, Theme.BORDER));
        right.setPreferredSize(new Dimension(470, 100));
        if (role == Role.TEACHER) {
            form = new AssignmentFormPanel(service, submissions, id -> { selectedId = id; rebuildList(); });
            right.add(form);
        } else {
            detail = new AssignmentDetailPanel(service, submissions, user, this::select, () -> select(null), this::rebuildList);
            right.add(detail);
        }
        add(right, BorderLayout.EAST);
        rebuildList();
    }

    // ---------- left column ----------
    private JPanel buildLeft() {
        JPanel left = new JPanel(new BorderLayout());
        left.setOpaque(false);

        JPanel head = new JPanel();
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        head.setOpaque(false);
        head.setBorder(new EmptyBorder(24, 24, 0, 24));

        JPanel titleRow = new JPanel(new BorderLayout());
        titleRow.setOpaque(false);
        titleRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel titles = new JPanel();
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.setOpaque(false);
        titles.add(Ui.label("Assignments", 25, true, Theme.TEXT));
        titles.add(Box.createVerticalStrut(6));
        titles.add(Ui.label(role == Role.TEACHER
                ? "Create, edit and publish assignments for your course."
                : "Assignments published by your teacher. Select one to see the details.", 13, false, Theme.MUTED));
        titleRow.add(titles, BorderLayout.CENTER);
        if (role == Role.TEACHER) {
            Ui.Pill newBtn = new Ui.Pill("+ New assignment", Ui.Kind.PRIMARY);
            newBtn.addActionListener(e -> select(null));
            JPanel holder = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
            holder.setOpaque(false);
            holder.add(newBtn);
            titleRow.add(holder, BorderLayout.EAST);
        }
        head.add(titleRow);
        head.add(Box.createVerticalStrut(18));

        JPanel tabRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 26, 0));
        tabRow.setOpaque(false);
        tabRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        tabRow.setBorder(new MatteBorder(0, 0, 1, 0, Theme.BORDER));
        String[] names = {"Todo", "All Past Works"};
        for (int i = 0; i < 2; i++) {
            final int idx = i;
            tabs[i] = new JLabel(names[i]);
            tabs[i].setFont(Theme.font(Font.BOLD, 14));
            tabs[i].setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            tabs[i].addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { tab = idx; rebuildList(); }
            });
            tabRow.add(tabs[i]);
        }
        head.add(tabRow);
        head.add(Box.createVerticalStrut(14));

        JTextField search = Ui.field("Search");
        search.setBorder(BorderFactory.createCompoundBorder(new Ui.RoundBorder(new Color(0xCBD0D8), 36), new EmptyBorder(0, 8, 0, 8)));
        search.getDocument().addDocumentListener(new DocumentListener() {
            void changed() { query = search.getText().trim().toLowerCase(); rebuildList(); }
            @Override public void insertUpdate(DocumentEvent e) { changed(); }
            @Override public void removeUpdate(DocumentEvent e) { changed(); }
            @Override public void changedUpdate(DocumentEvent e) { changed(); }
        });
        Ui.stretch(search);
        head.add(search);
        head.add(Box.createVerticalStrut(14));
        left.add(head, BorderLayout.NORTH);

        listBox.setBorder(new EmptyBorder(0, 24, 20, 24));
        left.add(Ui.scroll(listBox, Theme.PAGE), BorderLayout.CENTER);
        return left;
    }

    private void updateTabs() {
        for (int i = 0; i < 2; i++) {
            Color c = i == tab ? Theme.PRIMARY : new Color(0, 0, 0, 0);
            tabs[i].setForeground(i == tab ? Theme.TEXT : Theme.MUTED);
            tabs[i].setBorder(BorderFactory.createCompoundBorder(new MatteBorder(0, 0, 3, 0, c), new EmptyBorder(4, 2, 9, 2)));
        }
    }

    // ---------- list ----------
    private void rebuildList() {
        updateTabs();
        listBox.removeAll();
        visible.clear();

        List<Assignment> all = new ArrayList<>(role == Role.TEACHER ? service.getAllAssignments() : service.getPublishedAssignments());
        all.removeIf(a -> !query.isEmpty() && !(a.getTitle().toLowerCase().contains(query) || a.getCourseName().toLowerCase().contains(query)));
        all.sort(Comparator.comparing(Assignment::getDeadline));

        LocalDate weekEnd = LocalDate.now().with(DayOfWeek.MONDAY).plusDays(6);
        List<Assignment> overdue = new ArrayList<>(), week = new ArrayList<>(), upcoming = new ArrayList<>();
        for (Assignment a : all) {
            if (a.isPastDeadline()) overdue.add(a);
            else if (!a.getDeadline().toLocalDate().isAfter(weekEnd)) week.add(a);
            else upcoming.add(a);
        }
        if (tab == 0) {
            addGroup("Overdue", overdue);
            addGroup(Ui.weekLabel(), week);
            addGroup("Upcoming", upcoming);
        } else {
            addGroup("Past deadlines", overdue);
        }
        if (visible.isEmpty()) {
            JLabel empty = Ui.label(Ui.html(role == Role.TEACHER
                    ? "No assignments here yet. Fill in the form on the right and press Add."
                    : "No published assignments to show.", 380), 13.5f, false, Theme.MUTED);
            empty.setBorder(new EmptyBorder(24, 0, 0, 0));
            listBox.add(empty);
        }
        listBox.revalidate();
        listBox.repaint();
    }

    private void addGroup(String title, List<Assignment> items) {
        if (items.isEmpty()) return;
        JLabel h = Ui.label(title, 15, true, Theme.TEXT);
        h.setBorder(new EmptyBorder(14, 0, 8, 0));
        listBox.add(h);
        for (Assignment a : items) {
            visible.add(a);
            Component card = buildCard(a);
            listBox.add(card);
            listBox.add(Box.createVerticalStrut(8));
        }
    }

    private JComponent buildCard(Assignment a) {
        boolean sel = selectedId != null && selectedId == a.getId();
        Ui.RoundPanel card = new Ui.RoundPanel(new BorderLayout(), sel ? Theme.SELECTED : Color.WHITE,
                sel ? Theme.SELECTED_LINE : Theme.BORDER, 14, 1f);
        card.setBorder(new EmptyBorder(12, 16, 12, 16));

        JPanel col = new JPanel();
        col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));
        col.setOpaque(false);
        col.add(Ui.label(a.getTitle(), 14.5f, true, Theme.TEXT));
        col.add(Box.createVerticalStrut(7));
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.add(Ui.statusBadge(a));
        if (role == Role.TEACHER && !a.isPublished()) row.add(new Ui.Badge("DRAFT", new Color(0xEDE4FB), new Color(0x6B3FB0)));
        // teachers: show how many files students have handed in for this assignment
        if (role == Role.TEACHER) {
            int n = submissions.getSubmissions(a.getId()).size();
            if (n > 0) row.add(new Ui.Badge(n + (n == 1 ? " SUBMISSION" : " SUBMISSIONS"), new Color(0xDDF3E8), new Color(0x1E7A4F)));
        }
        // students: show a green badge on assignments they already handed in
        if (role == Role.STUDENT && submissions.findSubmission(a.getId(), user.getUsername()).isPresent()) {
            row.add(new Ui.Badge("SUBMITTED", new Color(0xDDF3E8), new Color(0x1E7A4F)));
        }
        row.add(Ui.label("\u00B7 " + Ui.dueText(a) + "  \u00B7  " + Ui.formatMarks(a.getTotalMarks()) + " pts", 12, false, Theme.MUTED));
        col.add(row);
        card.add(col, BorderLayout.CENTER);

        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        card.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { select(a.getId()); }
        });
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, card.getPreferredSize().height));
        return card;
    }

    // ---------- selection ----------
    void select(Integer id) {
        selectedId = id;
        rebuildList();
        if (role == Role.TEACHER) {
            if (id == null) form.clear(); else form.load(service.getAssignment(id));
        } else if (id == null) {
            detail.show(null, null, null);
        } else {
            Assignment a = service.getAssignment(id);
            int i = indexOf(id);
            detail.show(a, i > 0 ? visible.get(i - 1) : null, i >= 0 && i < visible.size() - 1 ? visible.get(i + 1) : null);
        }
    }

    private int indexOf(int id) {
        for (int i = 0; i < visible.size(); i++) if (visible.get(i).getId() == id) return i;
        return -1;
    }
}
