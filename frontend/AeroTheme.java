package frontend;

import javax.swing.*;
import javax.swing.border.AbstractBorder;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;

/** Squad palette and Frutiger Aero custom Swing painting utilities and widgets. */
public final class AeroTheme {

    private AeroTheme() {}

    // ----- Squad colours (D = darker shade, T = light tint) -----
    public static final Color
            TEAL = new Color(0x39C5BB), TEAL_D = new Color(0x1A9A90), TEAL_T = new Color(0xCFF4F0),
            RED = new Color(0xD6385A), RED_D = new Color(0xA82444), RED_T = new Color(0xF9D3DB),
            GOLD = new Color(0xF4C430), GOLD_D = new Color(0xD99E00), GOLD_T = new Color(0xFFF0B8),
            LIME = new Color(0x6CC24A), LIME_D = new Color(0x3F9A2A), LIME_T = new Color(0xD9F2CC),
            INK = new Color(0x0C2E4E), CREAM = new Color(0xEAF7FF);

    public static final Color SKY = new Color(0x2E9BE6);
    public static final Color AQUA = new Color(0x6FD3F7);
    public static final Color DEEP = new Color(0x0A5C9E);

    public static Font mono(int size) { return new Font(Font.MONOSPACED, Font.BOLD, size); }
    public static Font sans(int style, int size) { return new Font(Font.SANS_SERIF, style, size); }

    public static JLabel label(String t, Color bg, Color fg, int style, int size) {
        JLabel l = bg == null ? new JLabel(t, SwingConstants.CENTER) : new Tile(t);
        if (bg != null) l.setBackground(bg);
        l.setForeground(fg);
        l.setFont(sans(style, size));
        return l;
    }

    public static JButton button(String t, Color bg, Color fg) {
        JButton b = new Button(t);
        b.setBackground(bg);
        b.setForeground(fg);
        b.setFont(sans(Font.BOLD, 12));
        b.setFocusPainted(false);
        return b;
    }

    public static Color mix(Color a, Color b, double t) {
        return new Color(
                (int) (a.getRed() + (b.getRed() - a.getRed()) * t),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    public static Color alpha(Color c, int a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
    }

    public static Graphics2D smooth(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        return g;
    }

    /** Glossy "gel" surface: vertical colour gradient, bright upper half, thin darker rim. */
    public static void gel(Graphics2D g, int x, int y, int w, int h, int arc, Color c) {
        if (w < 2 || h < 2) return;
        g.setPaint(new LinearGradientPaint(0, y, 0, y + h, new float[]{0f, 0.5f, 1f},
                new Color[]{mix(c, Color.WHITE, 0.30), c, mix(c, Color.WHITE, 0.45)}));
        g.fillRoundRect(x, y, w, h, arc, arc);
        g.setPaint(new GradientPaint(0, y, new Color(255, 255, 255, 200), 0, y + h * 0.5f, new Color(255, 255, 255, 45)));
        g.fillRoundRect(x + 2, y + 1, w - 4, Math.max(1, h / 2 - 1), Math.max(0, arc - 3), Math.max(0, arc - 3));
        g.setStroke(new BasicStroke(1f));
        g.setColor(new Color(255, 255, 255, 130));
        g.drawRoundRect(x + 1, y + 1, Math.max(0, w - 3), Math.max(0, h - 3), Math.max(0, arc - 2), Math.max(0, arc - 2));
        g.setColor(mix(c, DEEP, 0.45));
        g.drawRoundRect(x, y, w - 1, h - 1, arc, arc);
    }

    /** Soap bubble: faint iridescent body, bright rim, and dual specular highlights. */
    public static void bubble(Graphics2D g, double x, double y, double d) {
        Ellipse2D e = new Ellipse2D.Double(x, y, d, d);
        g.setPaint(new RadialGradientPaint((float) (x + d / 2), (float) (y + d / 2), (float) (d / 2),
                new float[]{0f, 0.68f, 0.90f, 1f},
                new Color[]{new Color(255, 255, 255, 10), new Color(180, 240, 255, 35),
                        new Color(140, 225, 255, 95), new Color(255, 255, 255, 175)}));
        g.fill(e);
        g.setColor(new Color(255, 255, 255, 135));
        g.setStroke(new BasicStroke(1f));
        g.draw(e);
        g.setColor(new Color(255, 255, 255, 220));
        g.fill(new Ellipse2D.Double(x + d * 0.19, y + d * 0.14, d * 0.28, d * 0.18));
        g.setColor(new Color(210, 250, 255, 175));
        g.fill(new Ellipse2D.Double(x + d * 0.66, y + d * 0.69, d * 0.12, d * 0.09));
    }

    /** Crisp 4-point Frutiger Aero star sparkle decal with soft center halo. */
    public static void sparkle(Graphics2D g, double cx, double cy, double r, int alpha) {
        if (r < 2 || alpha <= 0) return;
        int a = Math.min(255, alpha);
        g.setPaint(new RadialGradientPaint((float) cx, (float) cy, (float) r,
                new float[]{0f, 1f}, new Color[]{new Color(255, 255, 255, a / 2), new Color(255, 255, 255, 0)}));
        g.fill(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
        double inner = r * 0.22;
        Path2D star = new Path2D.Double();
        star.moveTo(cx, cy - r);
        star.quadTo(cx + inner * 0.4, cy - inner * 0.4, cx + r, cy);
        star.quadTo(cx + inner * 0.4, cy + inner * 0.4, cx, cy + r);
        star.quadTo(cx - inner * 0.4, cy + inner * 0.4, cx - r, cy);
        star.quadTo(cx - inner * 0.4, cy - inner * 0.4, cx, cy - r);
        star.closePath();
        g.setColor(new Color(255, 255, 255, a));
        g.fill(star);
    }

    /** Glossy water droplet / dew drop decal with bottom refraction glow and top highlight. */
    public static void droplet(Graphics2D g, double x, double y, double w, double h) {
        g.setColor(new Color(10, 92, 158, 36));
        g.fill(new Ellipse2D.Double(x + 1.5, y + 2.5, w, h));
        Ellipse2D drop = new Ellipse2D.Double(x, y, w, h);
        g.setPaint(new GradientPaint((float) x, (float) y, new Color(255, 255, 255, 65),
                (float) x, (float) (y + h), new Color(175, 240, 255, 165)));
        g.fill(drop);
        g.setColor(new Color(255, 255, 255, 170));
        g.setStroke(new BasicStroke(1.1f));
        g.draw(drop);
        g.setColor(new Color(255, 255, 255, 210));
        g.fill(new Ellipse2D.Double(x + w * 0.22, y + h * 0.16, w * 0.26, h * 0.20));
        g.setColor(new Color(230, 255, 255, 210));
        g.fill(new Ellipse2D.Double(x + w * 0.24, y + h * 0.68, w * 0.52, h * 0.18));
    }

    /** Soft translucent bokeh orb decal. */
    public static void bokeh(Graphics2D g, double cx, double cy, double r, Color c, int alpha) {
        g.setPaint(new RadialGradientPaint((float) cx, (float) cy, (float) r,
                new float[]{0f, 0.78f, 1f},
                new Color[]{alpha(c, alpha / 3), alpha(c, alpha), alpha(Color.WHITE, Math.min(255, alpha + 35))}));
        g.fill(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
    }

    /** Glossy curved Frutiger Aero leaf decal anchored at (x, y). */
    public static void leaf(Graphics2D g, double x, double y, double len, double width, double angle, Color base, Color tip) {
        Graphics2D lg = (Graphics2D) g.create();
        lg.translate(x, y);
        lg.rotate(angle);
        Path2D shape = new Path2D.Double();
        shape.moveTo(0, 0);
        shape.quadTo(len * 0.45, -width, len, 0);
        shape.quadTo(len * 0.45, width, 0, 0);
        shape.closePath();
        lg.setPaint(new GradientPaint(0, 0, alpha(base, 210), (float) len, 0, alpha(tip, 225)));
        lg.fill(shape);
        Path2D shine = new Path2D.Double();
        shine.moveTo(len * 0.08, 0);
        shine.quadTo(len * 0.45, -width * 0.78, len * 0.90, -width * 0.04);
        shine.quadTo(len * 0.45, -width * 0.15, len * 0.08, 0);
        shine.closePath();
        lg.setColor(new Color(255, 255, 255, 115));
        lg.fill(shine);
        lg.setColor(new Color(255, 255, 255, 155));
        lg.setStroke(new BasicStroke(1.2f));
        lg.draw(shape);
        lg.draw(new java.awt.geom.QuadCurve2D.Double(0, 0, len * 0.48, -width * 0.08, len * 0.92, 0));
        lg.dispose();
    }

    /** Glossy 5-petal Frutiger Aero daisy/flower decal. */
    public static void aeroFlower(Graphics2D g, double cx, double cy, double r, Color petal, Color core) {
        Graphics2D fg = (Graphics2D) g.create();
        fg.translate(cx, cy);
        fg.setColor(new Color(10, 92, 158, 30));
        for (int i = 0; i < 5; i++) {
            double a = i * 2 * Math.PI / 5 - Math.PI / 2;
            double px = Math.cos(a) * r * 0.62, py = Math.sin(a) * r * 0.62;
            fg.fill(new Ellipse2D.Double(px - r * 0.38 + 2, py - r * 0.38 + 3, r * 0.76, r * 0.76));
        }
        for (int i = 0; i < 5; i++) {
            double a = i * 2 * Math.PI / 5 - Math.PI / 2;
            double px = Math.cos(a) * r * 0.62, py = Math.sin(a) * r * 0.62;
            double d = r * 0.78;
            fg.setPaint(new RadialGradientPaint((float) (px - d * 0.12), (float) (py - d * 0.12), (float) (d * 0.65),
                    new float[]{0f, 1f}, new Color[]{Color.WHITE, mix(petal, AQUA, 0.25)}));
            fg.fill(new Ellipse2D.Double(px - d / 2, py - d / 2, d, d));
            fg.setColor(new Color(255, 255, 255, 190));
            fg.setStroke(new BasicStroke(1f));
            fg.draw(new Ellipse2D.Double(px - d / 2, py - d / 2, d, d));
        }
        double cd = r * 0.64;
        fg.setPaint(new RadialGradientPaint((float) (-cd * 0.12), (float) (-cd * 0.12), (float) (cd * 0.65),
                new float[]{0f, 0.6f, 1f}, new Color[]{Color.WHITE, core, mix(core, DEEP, 0.25)}));
        fg.fill(new Ellipse2D.Double(-cd / 2, -cd / 2, cd, cd));
        fg.setColor(new Color(255, 255, 255, 210));
        fg.fill(new Ellipse2D.Double(-cd * 0.26, -cd * 0.32, cd * 0.35, cd * 0.22));
        fg.dispose();
    }

    /** Glossy 3D Frutiger Aero glass orb/marble decal. */
    public static void aeroOrb(Graphics2D g, double cx, double cy, double r, Color c) {
        g.setPaint(new RadialGradientPaint((float) cx, (float) (cy + r * 0.95), (float) (r * 1.1),
                new float[]{0f, 1f}, new Color[]{new Color(10, 92, 158, 55), new Color(10, 92, 158, 0)}));
        g.fill(new Ellipse2D.Double(cx - r * 0.9, cy + r * 0.55, r * 1.8, r * 0.65));

        Ellipse2D body = new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r);
        g.setPaint(new RadialGradientPaint((float) (cx - r * 0.28), (float) (cy - r * 0.32), (float) (r * 1.45),
                new float[]{0f, 0.35f, 0.82f, 1f},
                new Color[]{Color.WHITE, mix(c, Color.WHITE, 0.35), c, mix(c, DEEP, 0.45)}));
        g.fill(body);
        g.setColor(new Color(255, 255, 255, 185));
        g.setStroke(new BasicStroke(1.2f));
        g.draw(body);
        g.setPaint(new GradientPaint(0, (float) (cy - r * 0.88), new Color(255, 255, 255, 225),
                0, (float) (cy - r * 0.10), new Color(255, 255, 255, 20)));
        g.fill(new Ellipse2D.Double(cx - r * 0.58, cy - r * 0.86, r * 1.16, r * 0.68));
        g.setColor(new Color(225, 252, 255, 165));
        g.fill(new Ellipse2D.Double(cx - r * 0.38, cy + r * 0.48, r * 0.76, r * 0.28));
    }

    /** Sleek concentric translucent Aero tech rings with orbital nodes. */
    public static void techRing(Graphics2D g, double cx, double cy, double r, Color c, int alpha) {
        g.setColor(alpha(c, alpha));
        g.setStroke(new BasicStroke(1.4f));
        g.draw(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
        g.setColor(alpha(Color.WHITE, Math.min(255, alpha + 35)));
        g.setStroke(new BasicStroke(1f));
        g.draw(new Ellipse2D.Double(cx - r * 0.72, cy - r * 0.72, r * 1.44, r * 1.44));
        g.setColor(alpha(c, Math.min(255, alpha + 75)));
        double nx = cx + r * Math.cos(-0.6), ny = cy + r * Math.sin(-0.6);
        g.fill(new Ellipse2D.Double(nx - 3.5, ny - 3.5, 7, 7));
        double nx2 = cx + r * 0.72 * Math.cos(2.3), ny2 = cy + r * 0.72 * Math.sin(2.3);
        g.fill(new Ellipse2D.Double(nx2 - 2.5, ny2 - 2.5, 5, 5));
    }

    /** Wallpaper: blue sky fading to white, sunburst bokeh, light swooshes, bubbles, droplets, flora, and glass orbs. */
    public static void wallpaper(Graphics2D g, int w, int h) {
        g.setPaint(new LinearGradientPaint(0, 0, 0, Math.max(1, h), new float[]{0f, 0.55f, 1f},
                new Color[]{new Color(0x9FD8FA), new Color(0xEAF8FF), new Color(0xC9F0D8)}));
        g.fillRect(0, 0, w, h);

        // Sun-flare bloom & diagonal lens bokeh in the sky
        g.setPaint(new RadialGradientPaint(w * 0.86f, h * 0.10f, Math.max(120f, w * 0.35f),
                new float[]{0f, 0.45f, 1f},
                new Color[]{new Color(255, 255, 255, 190), new Color(210, 246, 255, 85), new Color(210, 246, 255, 0)}));
        g.fillRect(0, 0, w, h);
        bokeh(g, w * 0.78, h * 0.17, 26, AQUA, 48);
        bokeh(g, w * 0.70, h * 0.23, 16, Color.WHITE, 55);
        bokeh(g, w * 0.92, h * 0.26, 20, TEAL, 38);
        bokeh(g, w * 0.08, h * 0.20, 22, AQUA, 42);
        bokeh(g, w * 0.43, h * 0.10, 18, Color.WHITE, 52);
        bokeh(g, w * 0.18, h * 0.67, 24, AQUA, 55);
        bokeh(g, w * 0.34, h * 0.64, 18, TEAL, 45);
        bokeh(g, w * 0.48, h * 0.70, 28, AQUA, 50);

        for (int i = 0; i < 4; i++) {
            Path2D r = new Path2D.Double();
            double y = h * (0.44 + 0.10 * i);
            r.moveTo(0, y);
            r.curveTo(w * 0.3, y - h * 0.22, w * 0.6, y + h * 0.18, w, y - h * 0.2);
            r.lineTo(w, y - h * 0.14);
            r.curveTo(w * 0.6, y + h * 0.23, w * 0.3, y - h * 0.15, 0, y + h * 0.05);
            r.closePath();
            g.setColor(new Color(255, 255, 255, 100 - i * 18));
            g.fill(r);
        }

        // Translucent aqua-teal wave swoosh & tech rings across the lower open space
        Path2D wave = new Path2D.Double();
        wave.moveTo(0, h * 0.74);
        wave.curveTo(w * 0.16, h * 0.63, w * 0.36, h * 0.80, w * 0.62, h * 0.71);
        wave.lineTo(w * 0.62, h * 0.75);
        wave.curveTo(w * 0.36, h * 0.84, w * 0.16, h * 0.67, 0, h * 0.78);
        wave.closePath();
        g.setPaint(new GradientPaint(0, (float) (h * 0.65), alpha(AQUA, 75), (float) (w * 0.6), (float) (h * 0.8), alpha(TEAL, 30)));
        g.fill(wave);

        techRing(g, w * 0.19, h * 0.68, 44, SKY, 70);
        techRing(g, w * 0.50, h * 0.69, 52, TEAL, 65);

        // Distant aqua-mint hill
        Path2D farHill = new Path2D.Double();
        farHill.moveTo(0, h - 70);
        farHill.curveTo(w * 0.30, h - 135, w * 0.62, h - 130, w, h - 105);
        farHill.lineTo(w, h);
        farHill.lineTo(0, h);
        farHill.closePath();
        g.setPaint(new GradientPaint(0, h - 140, new Color(0x9AE9C5), 0, h, new Color(0x63C88E)));
        g.fill(farHill);

        // Foreground bright green Aero hill + glossy top rim
        Path2D hill = new Path2D.Double();
        hill.moveTo(0, h - 90);
        hill.curveTo(w * 0.22, h - 190, w * 0.45, h - 20, w * 0.7, h - 55);
        hill.curveTo(w * 0.85, h - 80, w * 0.95, h - 70, w, h - 85);
        hill.lineTo(w, h);
        hill.lineTo(0, h);
        hill.closePath();
        g.setPaint(new GradientPaint(0, h - 140, new Color(0xB8EC6C), 0, h, new Color(0x4DAA32)));
        g.fill(hill);

        Path2D rim = new Path2D.Double();
        rim.moveTo(0, h - 90);
        rim.curveTo(w * 0.22, h - 190, w * 0.45, h - 20, w * 0.7, h - 55);
        rim.curveTo(w * 0.85, h - 80, w * 0.95, h - 70, w, h - 85);
        g.setColor(new Color(255, 255, 255, 155));
        g.setStroke(new BasicStroke(2.2f));
        g.draw(rim);

        // Glossy leaves & daisies along the lower-left and lower-center hills
        leaf(g, w * 0.01, h - 24, 62, 16, -0.65, LIME_D, LIME);
        leaf(g, w * 0.02, h - 14, 52, 14, -0.32, new Color(0x3DB87A), new Color(0x9AF2B2));
        leaf(g, w * 0.26, h - 16, 56, 15, -2.35, LIME_D, new Color(0xC6F67A));
        leaf(g, w * 0.27, h - 12, 46, 13, -1.90, TEAL_D, new Color(0x88EBD5));
        leaf(g, w * 0.56, h - 14, 54, 14, -0.78, LIME_D, LIME);
        leaf(g, w * 0.57, h - 10, 44, 12, -2.25, new Color(0x2E9B78), new Color(0x98F0C4));

        aeroFlower(g, w * 0.08, h - 68, 22, Color.WHITE, GOLD);
        aeroFlower(g, w * 0.14, h - 38, 16, new Color(0xE8FAFF), AQUA);
        aeroFlower(g, w * 0.44, h - 34, 18, Color.WHITE, GOLD);
        aeroFlower(g, w * 0.51, h - 50, 14, new Color(0xFFF5F8), TEAL);

        // Glossy 3D glass orbs in squad colours
        aeroOrb(g, w * 0.19, h - 108, 17, TEAL);
        aeroOrb(g, w * 0.29, h - 54, 14, GOLD);
        aeroOrb(g, w * 0.36, h - 120, 11, AQUA);
        aeroOrb(g, w * 0.54, h - 118, 15, LIME);
        aeroOrb(g, w * 0.46, h - 156, 9, RED);

        // Soap bubbles, glossy dew droplets, music glints, and 4-point star sparkles
        double[][] bubbles = {{.03, .80, 70}, {.12, .70, 30}, {.16, .82, 22}, {.22, .86, 44}, {.27, .72, 24},
                {.31, .74, 18}, {.37, .90, 60}, {.43, .76, 36}, {.49, .82, 20}, {.55, .93, 28}, {.58, .75, 42},
                {.36, .12, 26}, {.97, .45, 34}, {.50, .06, 16}, {.84, .82, 42}, {.64, .18, 22}};
        for (double[] q : bubbles) bubble(g, q[0] * w, q[1] * h - q[2] / 2, q[2]);

        droplet(g, w * 0.04, h - 32, 18, 13);
        droplet(g, w * 0.06, h - 54, 22, 16);
        droplet(g, w * 0.16, h - 94, 16, 12);
        droplet(g, w * 0.22, h - 42, 20, 14);
        droplet(g, w * 0.33, h - 38, 16, 12);
        droplet(g, w * 0.41, h - 66, 14, 10);
        droplet(g, w * 0.48, h - 26, 22, 15);
        droplet(g, w * 0.59, h - 46, 17, 12);
        droplet(g, w * 0.74, h - 42, 20, 14);
        droplet(g, w * 0.90, h - 62, 14, 11);

        // Subtle floating musical notes in the lower-left/center sky
        g.setFont(sans(Font.BOLD, 20));
        g.setColor(alpha(Color.WHITE, 185));
        g.drawString("\u266A", (int) (w * 0.11), (int) (h * 0.67));
        g.drawString("\u266B", (int) (w * 0.34), (int) (h * 0.73));
        g.setColor(alpha(SKY, 110));
        g.drawString("\u266A", (int) (w * 0.45), (int) (h * 0.66));

        sparkle(g, w * 0.04, h * 0.14, 14, 195);
        sparkle(g, w * 0.39, h * 0.07, 11, 180);
        sparkle(g, w * 0.62, h * 0.11, 13, 190);
        sparkle(g, w * 0.95, h * 0.16, 16, 210);
        sparkle(g, w * 0.07, h * 0.71, 13, 215);
        sparkle(g, w * 0.24, h * 0.64, 11, 200);
        sparkle(g, w * 0.28, h - 102, 12, 195);
        sparkle(g, w * 0.41, h * 0.68, 14, 215);
        sparkle(g, w * 0.53, h * 0.79, 12, 205);
        sparkle(g, w * 0.58, h * 0.65, 10, 190);
        sparkle(g, w * 0.93, h - 96, 12, 185);
    }

    /** Root panel: paints the wallpaper once per size and caches it. */
    public static final class Sky extends JPanel {
        private static final long serialVersionUID = 1L;
        private transient BufferedImage cache;

        public Sky() { super(new BorderLayout()); }

        @Override
        protected void paintComponent(Graphics g) {
            int w = Math.max(1, getWidth()), h = Math.max(1, getHeight());
            if (cache == null || cache.getWidth() != w || cache.getHeight() != h) {
                cache = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
                Graphics2D c = smooth(cache.getGraphics());
                wallpaper(c, w, h);
                c.dispose();
            }
            g.drawImage(cache, 0, 0, null);
        }
    }

    public static final class Button extends JButton {
        private static final long serialVersionUID = 1L;

        public Button(String t) {
            super(t);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = smooth(g0);
            Color c = getBackground();
            if (getModel().isPressed()) c = mix(c, DEEP, 0.3);
            else if (getModel().isRollover()) c = mix(c, Color.WHITE, 0.25);
            gel(g, 0, 0, getWidth(), getHeight(), getHeight() - 4, c);
            g.dispose();
            super.paintComponent(g0);
        }
    }

    /** Coloured label drawn as a gel tile (table headers and computed cells). */
    public static final class Tile extends JLabel {
        private static final long serialVersionUID = 1L;

        public Tile(String t) { super(t, SwingConstants.CENTER); }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = smooth(g0);
            int w = getWidth(), h = getHeight();
            if (Color.WHITE.equals(getForeground())) {
                g.setPaint(new GradientPaint(0, 0, mix(getBackground(), DEEP, 0.15), 0, h, mix(getBackground(), DEEP, 0.40)));
                g.fillRoundRect(0, 0, w, h, 8, 8);
                g.setColor(new Color(255, 255, 255, 70));
                g.fillRoundRect(2, 1, w - 4, Math.max(2, h / 4), 5, 5);
            } else {
                gel(g, 0, 0, w, h, 8, getBackground());
            }
            g.dispose();
            super.paintComponent(g0);
        }
    }

    /** Rounded rim with uniform insets. */
    public static final class Rim extends AbstractBorder {
        private static final long serialVersionUID = 1L;
        final Color c;
        final int t, arc;

        public Rim(Color c, int t, int arc) { this.c = c; this.t = t; this.arc = arc; }

        @Override public Insets getBorderInsets(Component x) { return new Insets(t, t, t, t); }
        @Override public Insets getBorderInsets(Component x, Insets i) { i.set(t, t, t, t); return i; }

        @Override
        public void paintBorder(Component comp, Graphics g0, int x, int y, int w, int h) {
            Graphics2D g = smooth(g0);
            g.setColor(c);
            g.setStroke(new BasicStroke(1.6f));
            g.drawRoundRect(x + 1, y + 1, w - 3, h - 3, arc, arc);
            g.dispose();
        }
    }

    /** Glass orb (radio button) or glass square (check box), 13 x 13. */
    public static Icon toggle(boolean round) {
        return new Icon() {
            public int getIconWidth() { return 13; }
            public int getIconHeight() { return 13; }

            public void paintIcon(Component c, Graphics g0, int x, int y) {
                Graphics2D g = smooth(g0);
                boolean on = ((AbstractButton) c).isSelected();
                gel(g, x, y, 13, 13, round ? 13 : 5, on ? SKY : new Color(0xDDF1FD));
                g.setColor(Color.WHITE);
                if (on && round) {
                    g.fillOval(x + 4, y + 4, 5, 5);
                } else if (on) {
                    g.setStroke(new BasicStroke(2f));
                    g.drawPolyline(new int[]{x + 3, x + 5, x + 10}, new int[]{y + 6, y + 9, y + 3}, 3);
                }
                g.dispose();
            }
        };
    }

    public static JScrollPane glassBar(JScrollPane sp) {
        for (JScrollBar bar : new JScrollBar[]{sp.getVerticalScrollBar(), sp.getHorizontalScrollBar()}) {
            bar.setUI(new javax.swing.plaf.metal.MetalScrollBarUI() {
                @Override
                protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
                    g.setColor(new Color(0xDCEFFA));
                    g.fillRect(r.x, r.y, r.width, r.height);
                }

                @Override
                protected void paintThumb(Graphics g0, JComponent c, Rectangle r) {
                    Graphics2D g = smooth(g0);
                    gel(g, r.x + 2, r.y + 1, r.width - 4, r.height - 2, 10, AQUA);
                    g.dispose();
                }
            });
        }
        return sp;
    }

    /** Configures colours for standard Swing pop-ups and controls (call before creating widgets). */
    public static void install() {
        javax.swing.plaf.ColorUIResource pale = new javax.swing.plaf.ColorUIResource(0xE6F5FF);
        javax.swing.plaf.ColorUIResource white = new javax.swing.plaf.ColorUIResource(Color.WHITE);
        javax.swing.plaf.ColorUIResource aqua = new javax.swing.plaf.ColorUIResource(0xA8E0FA);
        UIManager.put("Button.gradient", new ArrayList<>(Arrays.asList(0.4f, 0.1f, white, aqua, new javax.swing.plaf.ColorUIResource(0xD4F2FF))));
        UIManager.put("OptionPane.background", pale);
        UIManager.put("Panel.background", pale);
        UIManager.put("Button.background", aqua);
        UIManager.put("Button.focus", new Color(0, 0, 0, 0));
        UIManager.put("ComboBox.background", pale);
    }
}
