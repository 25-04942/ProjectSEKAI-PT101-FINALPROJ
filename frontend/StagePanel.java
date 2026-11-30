package frontend;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/** Animated stage panel: renders Akita Neru when her OBJ model is present, or animated sound bars otherwise. */
public final class StagePanel extends JPanel {
    private static final long serialVersionUID = 1L;

    public double phase = 0;
    public double talkAmt = 0;
    public boolean talking = false;
    public String mood = "neutral"; // neutral | happy | sad

    private final NeruModel model = NeruModel.tryLoad();
    private final double[] phoneXY = new double[2];

    public StagePanel() {
        setPreferredSize(new Dimension(270, 390));
        setMinimumSize(new Dimension(270, 390));
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = AeroTheme.smooth(g0);
        int W = getWidth(), H = getHeight();
        Color[] sq = {AeroTheme.TEAL, AeroTheme.RED, AeroTheme.GOLD, AeroTheme.LIME};

        g.setPaint(new GradientPaint(0, 0, new Color(0x3FA9EC), 0, H, new Color(0xE4F8FF)));
        g.fillRoundRect(0, 0, W - 1, H - 1, 26, 26);

        Graphics2D a = (Graphics2D) g.create();
        a.clip(new RoundRectangle2D.Double(0, 0, W - 1, H - 1, 26, 26));
        a.setPaint(new RadialGradientPaint(W * 0.5f, H * 0.35f, W * 0.7f, new float[]{0f, 1f},
                new Color[]{new Color(255, 255, 255, 190), new Color(255, 255, 255, 0)}));
        a.fillRect(0, 0, W, H);

        // Curved Aero light swoosh ribbon behind the stage content
        java.awt.geom.Path2D swoop = new java.awt.geom.Path2D.Double();
        swoop.moveTo(-10, H * 0.38);
        swoop.curveTo(W * 0.35, H * 0.16, W * 0.65, H * 0.50, W + 10, H * 0.25);
        swoop.lineTo(W + 10, H * 0.32);
        swoop.curveTo(W * 0.65, H * 0.57, W * 0.35, H * 0.23, -10, H * 0.45);
        swoop.closePath();
        a.setColor(new Color(255, 255, 255, 90));
        a.fill(swoop);

        a.setPaint(new GradientPaint(0, H - 120, new Color(0xB5E86A), 0, H, new Color(0x3E9E2E)));
        a.fillOval(-W / 3, H - 96, W, 190);
        a.fillOval(W / 3, H - 78, W, 180);

        AeroTheme.droplet(a, 22, H - 62, 15, 11);
        AeroTheme.droplet(a, W - 44, H - 56, 13, 10);

        for (int i = 0; i < 7; i++) {
            double d = 14 + (i * 11) % 28, y = H - ((phase * (9 + i * 2) + i * 71) % (H + 40));
            AeroTheme.bubble(a, (i * 97) % Math.max(1, W - 30) + Math.sin(phase + i) * 6, y, d);
        }

        // Twinkling 4-point sparkles in the upper sky corners
        for (int i = 0; i < 4; i++) {
            double pulse = 0.55 + 0.45 * Math.sin(phase * 2.4 + i * 1.7);
            double sx = (i % 2 == 0 ? 28 : W - 30) + (i < 2 ? 0 : (i % 2 == 0 ? 26 : -26));
            double sy = 24 + i * 19;
            AeroTheme.sparkle(a, sx, sy, 6 + 4 * pulse, (int) (130 + 90 * pulse));
        }

        // Top Aero glass reflection arc
        a.setPaint(new GradientPaint(0, 0, new Color(255, 255, 255, 115), 0, 54, new Color(255, 255, 255, 0)));
        a.fillRoundRect(4, 3, W - 8, 52, 22, 22);

        if (model != null) {
            talkAmt += ((talking ? 1.0 : 0.0) - talkAmt) * 0.16;
            a.drawImage(model.render(W, H, phase, talkAmt, mood, phoneXY), 0, 0, null);
            if (talkAmt > 0.3) {
                a.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                for (int i = 0; i < 3; i++) {
                    double t = (phase * 1.4 + i / 3.0) % 1.0;
                    int r = (int) (10 + t * 34), al = (int) (230 * (1 - t) * Math.min(1.0, (talkAmt - 0.3) * 2));
                    a.setColor(new Color(31, 35, 48, Math.max(0, al)));
                    a.drawArc((int) phoneXY[0] - r, (int) phoneXY[1] - r - 14, 2 * r, 2 * r, 100, 80);
                    a.drawArc((int) phoneXY[0] - r, (int) phoneXY[1] - r - 14, 2 * r, 2 * r, 20, 40);
                }
            }
        } else {
            if (NeruModel.problem != null) {
                a.setFont(AeroTheme.sans(Font.BOLD, 11));
                a.setColor(AeroTheme.RED_D);
                a.drawString("Neru model not found", 14, 106);
                a.setFont(AeroTheme.sans(Font.PLAIN, 10));
                a.drawString("put the 'models' folder next to", 14, 120);
                a.drawString("Main.java", 14, 132);
            }
            double base = talking ? (mood.equals("happy") ? 0.55 : 0.45) : (mood.equals("sad") ? 0.08 : 0.16);
            double amp = talking ? 0.45 : (mood.equals("happy") ? 0.22 : 0.07);
            int bars = 16, gap = 4, bx0 = 16, bw = (W - 32 - gap * (bars - 1)) / bars, floor = H - 54, maxH = H - 150;
            for (int i = 0; i < bars; i++) {
                double v = base + amp * Math.abs(Math.sin(phase * (talking ? 8.5 : 2.0) + i * 0.75));
                int bh = Math.max(6, (int) (Math.min(1.0, v) * maxH)), x = bx0 + i * (bw + gap);
                a.setColor(sq[i / 4]);
                a.fillRoundRect(x, floor - bh, bw, bh, 8, 8);
                a.setColor(AeroTheme.INK);
                a.setStroke(new BasicStroke(1.5f));
                a.drawRoundRect(x, floor - bh, bw, bh, 8, 8);
            }
            a.setFont(AeroTheme.sans(Font.BOLD, 22));
            if (talking) {
                for (int i = 0; i < 3; i++) {
                    double t = (phase * 0.6 + i / 3.0) % 1.0;
                    a.setColor(new Color(31, 35, 48, (int) (200 * (1 - t))));
                    a.drawString(i % 2 == 0 ? "\u266A" : "\u266B",
                            (int) (W / 2 - 60 + i * 50 + Math.sin(phase * 3 + i) * 8),
                            (int) (floor - 20 - t * (maxH + 10)));
                }
            }
        }
        a.dispose();

        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(3f));
        g.drawRoundRect(1, 1, W - 3, H - 3, 26, 26);
        g.setColor(AeroTheme.DEEP);
        g.setStroke(new BasicStroke(1f));
        g.drawRoundRect(0, 0, W - 1, H - 1, 26, 26);

        AeroTheme.gel(g, 14, H - 38, W - 28, 28, 28, new Color(0x1479C4));
        g.setFont(AeroTheme.sans(Font.BOLD, 14));
        g.setColor(Color.WHITE);
        String tag = model != null
                ? "Akita Neru" + (talking ? "  \u266A talking" : "")
                : talking ? "\u266A  explaining..." : "\u2605 Quadruple Baka Squad";
        g.drawString(tag, (W - g.getFontMetrics().stringWidth(tag)) / 2, H - 19);
        g.dispose();
    }
}
