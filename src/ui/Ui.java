package ui;

import model.Assignment;
import model.LatePolicy;

import javax.swing.*;
import javax.swing.border.AbstractBorder;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

/** Small reusable widgets and text helpers shared by all screens. */
final class Ui {
    private Ui() { }

    static final DateTimeFormatter DUE_FORMAT = DateTimeFormatter.ofPattern("MMM dd, yyyy, hh:mm a", Locale.ENGLISH);
    static final DateTimeFormatter DAY_FORMAT = DateTimeFormatter.ofPattern("MMM dd", Locale.ENGLISH);

    // ---------- text helpers ----------
    static JLabel label(String text, float size, boolean bold, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.font(bold ? Font.BOLD : Font.PLAIN, size));
        l.setForeground(color);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    static JLabel caption(String text) {
        JLabel l = label(text.toUpperCase(), 11, true, Theme.MUTED);
        l.setBorder(new EmptyBorder(14, 0, 5, 0));
        return l;
    }

    /** 10.0 is shown as 10, 15.5 stays 15.5 */
    static String formatMarks(double d) {
        return d == Math.rint(d) ? String.valueOf((long) d) : String.valueOf(d);
    }

    /** Cuts long text (like file names) so it fits on screen. */
    static String shorten(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max - 3) + "...";
    }

    static String html(String text, int width) {
        String esc = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>");
        return "<html><body style='width:" + width + "px'>" + esc + "</body></html>";
    }

    static void stretch(JComponent c) {
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
    }

    static void antialias(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    }

    // ---------- assignment wording ----------
    static String dueText(Assignment a) {
        long d = ChronoUnit.DAYS.between(LocalDate.now(), a.getDeadline().toLocalDate());
        if (d < 0) return "Due " + (-d) + (d == -1 ? " day back" : " days back");
        if (d == 0) return a.isPastDeadline() ? "Was due earlier today" : "Due Today";
        if (d == 1) return "Due Tomorrow";
        return "Due " + a.getDeadline().format(DUE_FORMAT);
    }

    static String statusText(Assignment a) {
        if (!a.isPastDeadline()) return "Open";
        return a.getLatePolicy() == LatePolicy.BLOCK ? "Overdue - closed" : "Late - will be flagged";
    }

    static Component statusBadge(Assignment a) {
        if (!a.isPastDeadline()) return new Badge("OPEN", new Color(0xDDF3E8), new Color(0x1E7A4F));
        return a.getLatePolicy() == LatePolicy.BLOCK
                ? new Badge("OVERDUE", new Color(0xFDF0C0), new Color(0x9A6B00))
                : new Badge("LATE OK", new Color(0xE8EAF0), new Color(0x4B5563));
    }

    static String weekLabel() {
        LocalDate start = LocalDate.now().with(DayOfWeek.MONDAY);
        return start.format(DAY_FORMAT) + " - " + start.plusDays(6).format(DAY_FORMAT) + ", " + start.plusDays(6).getYear() + " (This week)";
    }

    // ---------- widgets ----------
    static class RoundPanel extends JPanel {
        private Color fill, line;
        private final int arc;
        private final float stroke;
        RoundPanel(LayoutManager lm, Color fill, Color line, int arc, float stroke) {
            super(lm);
            this.fill = fill; this.line = line; this.arc = arc; this.stroke = stroke;
            setOpaque(false);
        }
        void setFill(Color c) { fill = c; repaint(); }
        void setLine(Color c) { line = c; repaint(); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            antialias(g2);
            int o = Math.round(stroke / 2f);
            if (fill != null) { g2.setColor(fill); g2.fillRoundRect(o, o, getWidth() - 1 - 2 * o, getHeight() - 1 - 2 * o, arc, arc); }
            if (line != null) { g2.setColor(line); g2.setStroke(new BasicStroke(stroke)); g2.drawRoundRect(o, o, getWidth() - 1 - 2 * o, getHeight() - 1 - 2 * o, arc, arc); }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    enum Kind { PRIMARY, SECONDARY, DANGER, GHOST }

    static class Pill extends JButton {
        private final Kind kind;
        Pill(String text, Kind kind) {
            super(text);
            this.kind = kind;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setFont(Theme.font(Font.BOLD, 12.5f));
            setBorder(new EmptyBorder(8, 18, 8, 18));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            antialias(g2);
            boolean hover = getModel().isRollover() || getModel().isPressed();
            Color fill = null, line = null, fg;
            switch (kind) {
                case PRIMARY:   fill = hover ? Theme.PRIMARY_DARK : Theme.PRIMARY; fg = Color.WHITE; break;
                case SECONDARY: fill = hover ? new Color(0xE6E9ED) : Theme.SOFT; line = Theme.BORDER; fg = Theme.TEXT; break;
                case DANGER:    fill = hover ? new Color(0xFBEAE8) : Color.WHITE; line = Theme.DANGER; fg = Theme.DANGER; break;
                default:        fill = hover ? Theme.SOFT : null; fg = Theme.MUTED; break;
            }
            setForeground(fg);
            int h = getHeight() - 1;
            if (fill != null) { g2.setColor(fill); g2.fillRoundRect(0, 0, getWidth() - 1, h, h, h); }
            if (line != null) { g2.setColor(line); g2.drawRoundRect(0, 0, getWidth() - 1, h, h, h); }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    static class Badge extends JLabel {
        private final Color fill;
        Badge(String text, Color fill, Color fg) {
            super(text);
            this.fill = fill;
            setForeground(fg);
            setFont(Theme.font(Font.BOLD, 10.5f));
            setBorder(new EmptyBorder(3, 9, 3, 9));
            setOpaque(false);
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            antialias(g2);
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
            g2.dispose();
            super.paintComponent(g);
        }
    }

    static class RoundBorder extends AbstractBorder {
        private final Color color;
        private final int arc;
        RoundBorder(Color color, int arc) { this.color = color; this.arc = arc; }
        @Override public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
            Graphics2D g2 = (Graphics2D) g.create();
            antialias(g2);
            g2.setColor(color);
            g2.drawRoundRect(x, y, w - 1, h - 1, arc, arc);
            g2.dispose();
        }
        @Override public Insets getBorderInsets(Component c) { return new Insets(8, 12, 8, 12); }
    }

    /** Panel that always matches the scroll pane's width (so content wraps instead of scrolling sideways). */
    static class VPanel extends JPanel implements Scrollable {
        VPanel(Color bg) {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBackground(bg);
        }
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 18; }
        @Override public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return Math.max(40, r.height - 30); }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }

    static JTextField field(String hint) {
        JTextField f = new JTextField() {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (hint != null && getText().isEmpty()) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    antialias(g2);
                    g2.setColor(new Color(0x9CA3AF));
                    g2.setFont(getFont());
                    Insets in = getInsets();
                    g2.drawString(hint, in.left, in.top + g2.getFontMetrics().getAscent());
                    g2.dispose();
                }
            }
        };
        f.setFont(Theme.font(Font.PLAIN, 13.5f));
        f.setForeground(Theme.TEXT);
        f.setBorder(new RoundBorder(Theme.BORDER, 12));
        return f;
    }

    static JScrollPane scroll(Component c, Color bg) {
        JScrollPane sp = new JScrollPane(c, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setBorder(null);
        sp.getViewport().setBackground(bg);
        sp.getVerticalScrollBar().setUnitIncrement(18);
        return sp;
    }
}
