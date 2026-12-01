package frontend;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Path2D;

/** Top Frutiger Aero banner with light ribbons, bubbles, glass star badges, and title plate. */
public final class BannerPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    public BannerPanel() {
        setPreferredSize(new Dimension(900, 110));
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = AeroTheme.smooth(g0);
        int w = getWidth(), h = getHeight();
        Color[] band = {AeroTheme.TEAL, AeroTheme.RED, AeroTheme.GOLD, AeroTheme.LIME};

        g.setPaint(new GradientPaint(0, 0, new Color(0x0868B8), 0, h, new Color(0x8EDCF8)));
        g.fillRect(0, 0, w, h);

        // Sun-flare bloom & soft bokeh orbs
        g.setPaint(new RadialGradientPaint(w * 0.82f, 18f, 220f, new float[]{0f, 1f},
                new Color[]{new Color(255, 255, 255, 130), new Color(255, 255, 255, 0)}));
        g.fillRect(0, 0, w, h);
        AeroTheme.bokeh(g, 195, 76, 18, Color.WHITE, 45);
        AeroTheme.bokeh(g, w - 195, 32, 22, AeroTheme.AQUA, 55);
        AeroTheme.bokeh(g, w * 0.25, 22, 14, AeroTheme.TEAL, 45);

        for (int i = 0; i < 4; i++) {
            Path2D r = new Path2D.Double();
            double y = 46 + i * 15;
            r.moveTo(0, y);
            r.curveTo(w * 0.25, y - 52, w * 0.6, y + 46, w, y - 40);
            r.lineTo(w, y - 27);
            r.curveTo(w * 0.6, y + 60, w * 0.25, y - 40, 0, y + 12);
            r.closePath();
            g.setColor(AeroTheme.alpha(band[i], 105));
            g.fill(r);
        }

        for (int i = 0; i < 16; i++) {
            AeroTheme.bubble(g, (i * 211 + 30) % Math.max(1, w), (i * 47) % h - 6, 10 + (i * 13) % 30);
        }

        AeroTheme.droplet(g, 24, 78, 18, 13);
        AeroTheme.droplet(g, w - 46, 76, 18, 13);
        AeroTheme.droplet(g, 148, 86, 13, 10);
        AeroTheme.droplet(g, w - 165, 84, 13, 10);

        g.setPaint(new GradientPaint(0, h - 22, new Color(255, 255, 255, 0), 0, h, new Color(255, 255, 255, 150)));
        g.fillRect(0, h - 22, w, 22);

        for (int i = 0; i < 4; i++) {
            for (int side = 0; side < 2; side++) {
                int bx = side == 0 ? 44 + i * 40 : w - 44 - i * 40;
                AeroTheme.gel(g, bx - 15, 14, 30, 30, 30, band[i]);
                g.setFont(AeroTheme.sans(Font.BOLD, 14));
                g.setColor(i == 2 ? AeroTheme.INK : Color.WHITE);
                g.drawString("\u2605", bx - g.getFontMetrics().stringWidth("\u2605") / 2, 35);
            }
        }

        int cx = w / 2;
        g.setFont(AeroTheme.sans(Font.BOLD, 22));
        g.setColor(Color.WHITE);
        int[][] np = {{230, 30}, {280, 88}, {w - 250, 34}, {w - 300, 88}};
        for (int i = 0; i < np.length; i++) {
            g.drawString(i % 2 == 0 ? "\u266A" : "\u266B", np[i][0], np[i][1]);
        }

        // Sparkle glints flanking the badges and title plate
        AeroTheme.sparkle(g, 22, 22, 9, 210);
        AeroTheme.sparkle(g, 204, 52, 11, 220);
        AeroTheme.sparkle(g, w - 22, 22, 9, 210);
        AeroTheme.sparkle(g, w - 204, 52, 11, 220);
        AeroTheme.sparkle(g, cx - 314, 24, 12, 230);
        AeroTheme.sparkle(g, cx + 314, 86, 12, 230);

        g.setPaint(new GradientPaint(0, 12, new Color(255, 255, 255, 215), 0, 98, new Color(255, 255, 255, 125)));
        g.fillRoundRect(cx - 300, 12, 600, 86, 34, 34);
        g.setColor(new Color(255, 255, 255, 130));
        g.fillRoundRect(cx - 292, 15, 584, 34, 28, 28);
        Shape prevClip = g.getClip();
        g.clip(new java.awt.geom.RoundRectangle2D.Double(cx - 300, 12, 600, 86, 34, 34));
        Polygon sheen = new Polygon(new int[]{cx - 280, cx - 190, cx - 235, cx - 325}, new int[]{12, 12, 98, 98}, 4);
        g.setColor(new Color(255, 255, 255, 70));
        g.fill(sheen);
        g.setClip(prevClip);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(cx - 300, 12, 600, 86, 34, 34);

        center(g, "Project S.E.K.A.I.", cx, 51, AeroTheme.sans(Font.BOLD, 26), Color.WHITE);
        center(g, "Project S.E.K.A.I.", cx, 50, AeroTheme.sans(Font.BOLD, 26), new Color(0x06477E));
        center(g, "Safe Execution and Kernel Allocation Interface", cx, 74, AeroTheme.sans(Font.BOLD, 14), AeroTheme.INK);
        for (int i = 0; i < 4; i++) AeroTheme.gel(g, cx - 54 + i * 28, 82, 12, 12, 12, band[i]);
        g.dispose();
    }

    private static void center(Graphics2D g, String s, int cx, int y, Font f, Color c) {
        g.setFont(f);
        g.setColor(c);
        g.drawString(s, cx - g.getFontMetrics().stringWidth(s) / 2, y);
    }
}
