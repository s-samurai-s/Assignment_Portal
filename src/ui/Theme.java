package ui;

import java.awt.Color;
import java.awt.Font;

/** Colours and fonts in one place (SRP: look-and-feel decisions live here only). */
final class Theme {
    private Theme() { }
    static final Color PRIMARY  = new Color(0x0B93D6);
    static final Color PRIMARY_DARK = new Color(0x087CB5);
    static final Color TITLE    = new Color(0x0A7CA8);
    static final Color TEXT     = new Color(0x1F2A3D);
    static final Color MUTED    = new Color(0x6B7280);
    static final Color BORDER   = new Color(0xE3E6EB);
    static final Color PAGE     = new Color(0xF4F5F7);
    static final Color SELECTED = new Color(0xE3F1FA);
    static final Color SELECTED_LINE = new Color(0x7CC4EA);
    static final Color SOFT     = new Color(0xF1F3F5);
    static final Color DANGER   = new Color(0xC0392B);
    static final Color PURPLE   = new Color(0x9B5DE5);

    static Font font(int style, float size) {
        return new Font("Segoe UI", style, Math.round(size)).deriveFont(style, size);
    }
}
