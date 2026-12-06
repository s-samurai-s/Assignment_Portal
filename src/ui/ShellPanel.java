package ui;

import model.Role;
import model.User;
import service.AssignmentService;
import service.PlagiarismService;
import service.SubmissionService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * App frame: top header with the user pill, icon rail, sidebar, and the page that is open.
 * The sidebar and the icon rail both switch between the same pages: Assignments, Submissions,
 * and (teachers only) Plagiarism Check - the only parts that belong to this scenario.
 */
public class ShellPanel extends JPanel {
    private static final String ASSIGNMENTS = "Assignments";
    private static final String SUBMISSIONS = "Submissions";
    private static final String PLAGIARISM = "Plagiarism Check";

    private final User user;
    private final Runnable onLogout;

    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final SubmissionsPage submissionsPage;
    private PlagiarismPage plagiarismPage;   // teachers only
    private final Map<String, Ui.RoundPanel> sidebarRows = new LinkedHashMap<>();
    private final Map<String, RailIcon> railIcons = new LinkedHashMap<>();

    public ShellPanel(AssignmentService assignments, SubmissionService submissions, PlagiarismService plagiarism,
                      User user, Runnable onLogout) {
        super(new BorderLayout());
        this.user = user;
        this.onLogout = onLogout;
        setBackground(Color.WHITE);

        submissionsPage = new SubmissionsPage(assignments, submissions, user);
        content.add(new AssignmentsPage(assignments, submissions, user), ASSIGNMENTS);
        content.add(submissionsPage, SUBMISSIONS);
        if (user.getRole() == Role.TEACHER) {
            plagiarismPage = new PlagiarismPage(assignments, submissions, plagiarism, user);
            content.add(plagiarismPage, PLAGIARISM);
        }

        add(buildHeader(), BorderLayout.NORTH);
        JPanel west = new JPanel(new BorderLayout());
        west.add(buildRail(), BorderLayout.WEST);
        west.add(buildSidebar(), BorderLayout.CENTER);
        add(west, BorderLayout.WEST);
        add(content, BorderLayout.CENTER);
        showPage(ASSIGNMENTS);
    }

    /** Opens one of the pages and highlights its entry in the sidebar and the icon rail. */
    private void showPage(String name) {
        if (name.equals(SUBMISSIONS)) submissionsPage.refresh();   // always show the latest files
        if (name.equals(PLAGIARISM) && plagiarismPage != null) plagiarismPage.refresh();
        cards.show(content, name);
        for (Map.Entry<String, Ui.RoundPanel> e : sidebarRows.entrySet()) styleRow(e.getValue(), e.getKey().equals(name));
        for (Map.Entry<String, RailIcon> e : railIcons.entrySet()) e.getValue().setSelected(e.getKey().equals(name));
    }

    /** The tabs this person can open, in order (the same list is used by the sidebar and the rail). */
    private String[] pageKeys() {
        return user.getRole() == Role.TEACHER
                ? new String[]{ASSIGNMENTS, SUBMISSIONS, PLAGIARISM}
                : new String[]{ASSIGNMENTS, SUBMISSIONS};
    }

    private String labelOf(String page) {
        return page.equals(SUBMISSIONS) ? submissionsLabel() : page;
    }

    /** What the Submissions tab is called for this person. */
    private String submissionsLabel() {
        return user.getRole() == Role.TEACHER ? "Submissions" : "My Submissions";
    }

    // ---------- header ----------
    private JPanel buildHeader() {
        JPanel h = new JPanel(new BorderLayout(16, 0));
        h.setBackground(Color.WHITE);
        h.setBorder(BorderFactory.createCompoundBorder(new MatteBorder(0, 0, 1, 0, Theme.BORDER), new EmptyBorder(10, 20, 10, 24)));

        JComponent burger = new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                Ui.antialias(g2);
                g2.setColor(Theme.TEXT);
                g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                for (int i = 0; i < 3; i++) g2.drawLine(4, 8 + i * 6, 24, 8 + i * 6);
                g2.dispose();
            }
        };
        burger.setPreferredSize(new Dimension(30, 34));
        h.add(burger, BorderLayout.WEST);

        JPanel titles = new JPanel();
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.setOpaque(false);
        titles.add(Ui.label("SDA - Software Design and Analysis", 16, true, Theme.TEXT));
        titles.add(Box.createVerticalStrut(3));
        titles.add(Ui.label("Undergraduate  \u00B7  BCS-3B  \u00B7  Scenario 8: Online Assignment Submission and Plagiarism Check", 12, false, Theme.MUTED));
        h.add(titles, BorderLayout.CENTER);

        // Purple pill: shows who is logged in. Click it to log out.
        Ui.RoundPanel pill = new Ui.RoundPanel(new FlowLayout(FlowLayout.CENTER, 14, 9), Theme.PURPLE, null, 40, 1f);
        JLabel pillText = new JLabel(user.getFullName() + "  \u25BE");
        pillText.setForeground(Color.WHITE);
        pillText.setFont(Theme.font(Font.PLAIN, 13.5f));
        pill.add(pillText);
        pill.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        JPopupMenu menu = new JPopupMenu();
        JMenuItem logout = new JMenuItem("Logout");
        logout.setFont(Theme.font(Font.PLAIN, 13));
        logout.addActionListener(e -> onLogout.run());
        menu.add(logout);
        pill.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { menu.show(pill, 0, pill.getHeight() + 4); }
        });
        JPanel pillHolder = new JPanel(new GridBagLayout());
        pillHolder.setOpaque(false);
        pillHolder.add(pill);
        h.add(pillHolder, BorderLayout.EAST);
        return h;
    }

    // ---------- icon rail ----------
    private JPanel buildRail() {
        JPanel rail = new JPanel();
        rail.setLayout(new BoxLayout(rail, BoxLayout.Y_AXIS));
        rail.setBackground(Color.WHITE);
        rail.setBorder(BorderFactory.createCompoundBorder(new MatteBorder(0, 0, 0, 1, Theme.BORDER), new EmptyBorder(14, 10, 14, 10)));
        rail.setPreferredSize(new Dimension(66, 100));

        String[] pages = pageKeys();
        for (int i = 0; i < pages.length; i++) {
            final String page = pages[i];
            RailIcon icon = new RailIcon(i);
            icon.setToolTipText(labelOf(page));
            icon.setAlignmentX(Component.CENTER_ALIGNMENT);
            icon.addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { showPage(page); }
            });
            railIcons.put(page, icon);
            rail.add(icon);
            rail.add(Box.createVerticalStrut(12));
        }
        return rail;
    }

    private static class RailIcon extends JComponent {
        private final int kind;          // 0 = assignments (document), 1 = submissions (inbox tray), 2 = plagiarism (magnifier)
        private boolean selected;
        RailIcon(int kind) {
            this.kind = kind;
            Dimension d = new Dimension(44, 44);
            setPreferredSize(d); setMaximumSize(d); setMinimumSize(d);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }
        void setSelected(boolean s) { selected = s; repaint(); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Ui.antialias(g2);
            if (selected) { g2.setColor(Theme.PRIMARY); g2.fillRoundRect(0, 0, 43, 43, 12, 12); }
            g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(selected ? Color.WHITE : new Color(0x4B5563));
            if (kind == 0) {
                g2.drawRoundRect(13, 11, 18, 22, 4, 4);
                g2.drawLine(18, 18, 26, 18);
                g2.drawLine(18, 24, 26, 24);
            } else if (kind == 2) {
                g2.drawOval(11, 10, 17, 17);
                g2.drawLine(25, 25, 33, 33);
            } else {
                g2.drawPolyline(new int[]{10, 14, 30, 34}, new int[]{25, 12, 12, 25}, 4);       // tray back
                g2.drawPolyline(new int[]{10, 10, 34, 34}, new int[]{25, 32, 32, 25}, 4);       // tray bottom
                g2.drawPolyline(new int[]{10, 16, 18, 26, 28, 34}, new int[]{25, 25, 28, 28, 25, 25}, 6);   // notch
            }
            g2.dispose();
        }
    }

    // ---------- sidebar ----------
    private JPanel buildSidebar() {
        JPanel side = new JPanel();
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBackground(Color.WHITE);
        side.setBorder(BorderFactory.createCompoundBorder(new MatteBorder(0, 0, 0, 1, Theme.BORDER), new EmptyBorder(22, 12, 12, 12)));
        side.setPreferredSize(new Dimension(190, 100));

        String[] pages = pageKeys();
        for (int i = 0; i < pages.length; i++) {
            final String page = pages[i];
            Ui.RoundPanel row = new Ui.RoundPanel(new BorderLayout(), null, null, 12, 1.5f);
            row.setBorder(new EmptyBorder(8, 12, 8, 12));
            row.add(Ui.label(labelOf(page), 13.5f, false, new Color(0x4B5563)), BorderLayout.CENTER);
            row.setAlignmentX(Component.LEFT_ALIGNMENT);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
            row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            row.addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { showPage(page); }
            });
            sidebarRows.put(page, row);
            side.add(row);
            side.add(Box.createVerticalStrut(5));
        }
        return side;
    }

    private static void styleRow(Ui.RoundPanel row, boolean active) {
        row.setFill(active ? new Color(0xD7ECF8) : null);
        row.setLine(active ? Theme.PRIMARY : null);
        ((JLabel) row.getComponent(0)).setForeground(active ? Theme.TEXT : new Color(0x4B5563));
    }
}
