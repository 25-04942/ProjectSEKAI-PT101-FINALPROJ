package frontend;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.Area;
import java.awt.geom.RoundRectangle2D;

/** Scrollable vertical list of speech bubbles and result cards. */
public final class ChatPanel extends JPanel implements Scrollable {
    private static final long serialVersionUID = 1L;

    public ChatPanel() {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setOpaque(false);
        setBorder(new EmptyBorder(10, 8, 10, 10));
    }

    @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
    @Override public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 18; }
    @Override public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return 90; }
    @Override public boolean getScrollableTracksViewportWidth() { return true; }
    @Override public boolean getScrollableTracksViewportHeight() { return false; }

    /** Rounded speech bubble or framed info/verdict card. */
    public static final class Bubble extends JPanel {
        private static final long serialVersionUID = 1L;
        public final JTextArea area = new JTextArea();
        final boolean say;
        final Color accent;
        JLabel titleL;

        public Bubble(boolean say, String title, Color accent, String text) {
            this.say = say;
            this.accent = accent;
            setLayout(new BorderLayout(0, 2));
            setOpaque(false);
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setBorder(new EmptyBorder(9, say ? 28 : 22, 9, 16));
            if (title != null) {
                titleL = new JLabel(title);
                titleL.setFont(AeroTheme.sans(Font.BOLD, 12));
                titleL.setForeground(accent.darker());
                add(titleL, BorderLayout.NORTH);
            }
            area.setEditable(false);
            area.setOpaque(false);
            area.setLineWrap(true);
            area.setWrapStyleWord(true);
            area.setFocusable(false);
            area.setFont(say ? AeroTheme.sans(Font.PLAIN, 14) : AeroTheme.mono(12));
            area.setForeground(AeroTheme.INK);
            area.setBorder(null);
            area.setText(text);
            add(area, BorderLayout.CENTER);
        }

        /** Measures wrapped text width directly so BoxLayout sizes bubbles accurately. */
        @Override
        public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            int w = getWidth();
            Container p = getParent();
            if (w <= 0 && p != null) w = p.getWidth() - p.getInsets().left - p.getInsets().right;
            if (w <= 0) return d;
            Insets in = getInsets();
            area.setSize(Math.max(40, w - in.left - in.right), Short.MAX_VALUE);
            int h = area.getPreferredSize().height + in.top + in.bottom
                    + (titleL != null ? titleL.getPreferredSize().height + 2 : 0);
            return new Dimension(w, h);
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Short.MAX_VALUE, getPreferredSize().height);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = AeroTheme.smooth(g0);
            int x = say ? 14 : 4, w = getWidth() - x - 6, h = getHeight() - 4;
            Color rim = say ? AeroTheme.SKY : accent;
            Color low = say ? new Color(0xCDEBFF) : AeroTheme.mix(accent, Color.WHITE, 0.86);
            g.setColor(new Color(10, 92, 158, 35));
            g.fillRoundRect(x + 2, 4, w, h, 22, 22);
            g.setPaint(new GradientPaint(0, 2, Color.WHITE, 0, 2 + h, low));
            Area shape = new Area(new RoundRectangle2D.Double(x, 2, w, h, 22, 22));
            if (say) shape.add(new Area(new Polygon(new int[]{x + 2, x - 12, x + 2}, new int[]{16, 27, 38}, 3)));
            g.fill(shape);
            g.setColor(AeroTheme.alpha(rim, 200));
            g.setStroke(new BasicStroke(1.5f));
            g.draw(shape);
            g.setColor(new Color(255, 255, 255, 185));
            g.fillRoundRect(x + 5, 4, w - 10, Math.min(12, h / 3), 12, 12);
            if (!say) AeroTheme.gel(g, x, 2, 9, h, 8, accent);
            if (w > 60 && h > 28) {
                AeroTheme.bubble(g, x + w - 22, 5, 13);
                AeroTheme.sparkle(g, x + w - 28, 12, 6, 165);
            }
            g.dispose();
        }
    }
}
