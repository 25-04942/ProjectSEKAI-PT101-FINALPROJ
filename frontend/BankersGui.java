package frontend;

import backend.AssetLocator;
import backend.BankersCore;
import backend.ExplanationEngine;
import backend.SimulationReport;
import backend.SoundEngine;

import javax.sound.sampled.Clip;
import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.io.File;
import java.util.Arrays;

/** Swing GUI frontend for the Banker's Algorithm Simulator. */
public final class BankersGui {

    private static final Color[] HDR = {AeroTheme.TEAL_D, AeroTheme.RED, AeroTheme.GOLD, AeroTheme.LIME_D};
    private static final Color[] HDR_FG = {Color.WHITE, Color.WHITE, AeroTheme.INK, Color.WHITE};
    private static final Color[] TINT = {AeroTheme.TEAL_T, AeroTheme.RED_T, AeroTheme.GOLD_T, AeroTheme.LIME_T};
    private static final Color[] LINE = {AeroTheme.TEAL, AeroTheme.RED, AeroTheme.GOLD_D, AeroTheme.LIME};

    private static final String[] SHORT_TITLES = {"Max", "Alloc", "Need"};
    private static final String[] FULL_TITLES = {"Max Matrix", "Allocation Matrix", "Need Matrix"};
    private static final String[][] MODES = {
            {"MA", "Max & Allocation", "2", "Need = Max - Allocation"},
            {"MN", "Max & Need", "1", "Allocation = Max - Need"},
            {"AN", "Allocation & Need", "0", "Max = Allocation + Need"}};

    private JFrame frame;
    private final JPanel root = new AeroTheme.Sky();
    private final JSpinner nSpin = new JSpinner(new SpinnerNumberModel(5, 1, 10, 1));
    private final JSpinner mSpin = new JSpinner(new SpinnerNumberModel(3, 1, 6, 1));
    private final JPanel card = new JPanel(new GridBagLayout()) {
        private static final long serialVersionUID = 1L;
        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = AeroTheme.smooth(g0);
            int w = getWidth(), h = getHeight();
            g.setPaint(new GradientPaint(0, 0, new Color(255, 255, 255, 238), 0, h, new Color(230, 247, 255, 225)));
            g.fillRoundRect(1, 1, w - 2, h - 2, 16, 16);
            g.setColor(new Color(255, 255, 255, 160));
            g.fillRoundRect(4, 3, w - 8, 16, 12, 12);
            AeroTheme.bubble(g, w - 34, 8, 18);
            AeroTheme.sparkle(g, w - 42, 14, 7, 175);
            g.dispose();
        }
    };
    private final JPanel reqPanel = new Row(new FlowLayout(FlowLayout.LEFT, 4, 2));
    private final JCheckBox reqOn = new JCheckBox("Check request from");
    private final JComboBox<String> reqPid = new JComboBox<>();
    private final JCheckBox voiceOn = new JCheckBox("\u266A Voice", true);
    private final JLabel availL = new JLabel(" ");
    private final JLabel status = new JLabel("\u266A Neru: Enter your data and press Run Simulation~!");
    private final JRadioButton[] modeBtn = new JRadioButton[3];
    private final StagePanel stage = new StagePanel();
    private final ChatPanel chat = new ChatPanel();
    private final JScrollPane chatScroll = new JScrollPane(chat);

    private String lastMode = "MA";
    private JTextField[] totalF = new JTextField[0];
    private JTextField[] reqF = new JTextField[0];
    private JTextField[][][] F = new JTextField[3][][];
    private JLabel[][] L = new JLabel[0][];
    private Integer[][] cv = new Integer[0][];

    private ExplanationEngine.Timeline tl;
    private ChatPanel.Bubble[] bubbles = new ChatPanel.Bubble[0];
    private int[] shown = new int[0];
    private boolean playing = false;
    private long t0;
    private Clip talkClip;
    private String lastRaw = "";

    private BankersGui() {}

    private int ck() {
        for (String[] m : MODES) if (m[0].equals(lastMode)) return Integer.parseInt(m[2]);
        return 2;
    }

    private static Color colorFor(ExplanationEngine.Tone tone) {
        switch (tone) {
            case INFO: return AeroTheme.TEAL;
            case SAFE: return AeroTheme.LIME_D;
            case UNSAFE:
            case ERROR: return AeroTheme.RED;
            default: return AeroTheme.GOLD;
        }
    }

    private static Integer parse(JTextField f) {
        try { return Integer.parseInt(f.getText().trim()); } catch (NumberFormatException e) { return null; }
    }

    private void put(Component c, int x, int y, int w, int h, Insets in) {
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = x; g.gridy = y; g.gridwidth = w; g.gridheight = h; g.fill = GridBagConstraints.BOTH; g.insets = in;
        card.add(c, g);
    }

    private JTextField field(String text, Color line) {
        JTextField f = new JTextField(text);
        f.setHorizontalAlignment(SwingConstants.CENTER);
        f.setFont(AeroTheme.mono(14));
        f.setBorder(new AeroTheme.Rim(line, 2, 10));
        f.setPreferredSize(new Dimension(40, 30));
        f.setMinimumSize(new Dimension(40, 30));
        f.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { refresh(); }
            public void removeUpdate(DocumentEvent e) { refresh(); }
            public void changedUpdate(DocumentEvent e) { refresh(); }
        });
        return f;
    }

    private void refresh() {
        int c = ck();
        int[] gk = new int[2];
        for (int k = 0, p = 0; k < 3; k++) if (k != c) gk[p++] = k;
        for (int i = 0; i < L.length; i++) {
            for (int j = 0; j < L[i].length; j++) {
                Integer a = F[gk[0]] == null ? null : parse(F[gk[0]][i][j]);
                Integer b = F[gk[1]] == null ? null : parse(F[gk[1]][i][j]);
                if (a == null || b == null) {
                    cv[i][j] = null;
                    L[i][j].setText("-");
                    L[i][j].setForeground(AeroTheme.INK);
                    continue;
                }
                int val = c == 0 ? a + b : a - b;
                cv[i][j] = val;
                L[i][j].setText(String.valueOf(val));
                L[i][j].setForeground(val < 0 ? new Color(0xC62828) : AeroTheme.INK);
            }
        }
        StringBuilder sb = new StringBuilder("Available  =  ( ");
        for (int j = 0; j < totalF.length; j++) {
            Integer t = parse(totalF[j]);
            int sum = 0;
            boolean ok = t != null;
            for (int i = 0; i < L.length && ok; i++) {
                Integer x = c == 1 ? cv[i][j] : parse(F[1][i][j]);
                if (x == null) ok = false;
                else sum += x;
            }
            sb.append(j > 0 ? ", " : "").append(ok ? String.valueOf(t - sum) : "-");
        }
        availL.setText(sb.append(" )").toString());
    }

    private String[][][] snapshot() {
        String[][][] d = new String[4][][];
        d[3] = new String[1][totalF.length];
        for (int j = 0; j < totalF.length; j++) d[3][0][j] = totalF[j].getText();
        int c = ck();
        for (int k = 0; k < 3; k++) {
            d[k] = new String[L.length][];
            for (int i = 0; i < L.length; i++) {
                d[k][i] = new String[L[i].length];
                for (int j = 0; j < L[i].length; j++) {
                    d[k][i][j] = k == c ? (cv[i][j] == null ? "" : String.valueOf(cv[i][j])) : F[k][i][j].getText();
                }
            }
        }
        return d;
    }

    private static String cell(String[][][] d, int k, int i, int j) {
        try { return d[k][i][j] == null ? "" : d[k][i][j]; } catch (RuntimeException e) { return ""; }
    }

    private void build(String[][][] d) {
        int n = (Integer) nSpin.getValue(), m = (Integer) mSpin.getValue(), c = ck();
        card.removeAll();
        F = new JTextField[3][][];
        L = new JLabel[n][m];
        cv = new Integer[n][m];
        totalF = new JTextField[m];
        int[] c0 = {1, m + 2, 2 * m + 3};
        int R = 4;
        Insets in = new Insets(2, 2, 2, 2);

        put(AeroTheme.label("Given Instances", HDR[3], HDR_FG[3], Font.BOLD, 12), 1, 0, m, 1, in);
        put(AeroTheme.label("Total", null, AeroTheme.INK, Font.BOLD, 12), 0, 2, 1, 1, in);
        for (int j = 0; j < m; j++) {
            put(AeroTheme.label(String.valueOf((char) ('A' + j)), TINT[3], AeroTheme.INK, Font.BOLD, 12), 1 + j, 1, 1, 1, in);
            totalF[j] = field(d == null ? "" : cell(d, 3, 0, j), LINE[3]);
            put(totalF[j], 1 + j, 2, 1, 1, in);
        }
        availL.setFont(AeroTheme.mono(13));
        availL.setForeground(AeroTheme.INK);
        put(availL, c0[1], 1, 2 * m + 2, 2, new Insets(2, 14, 2, 2));
        put(new JSeparator(), 0, 3, 3 * m + 3, 1, new Insets(6, 0, 6, 0));

        put(AeroTheme.label("Process", AeroTheme.INK, Color.WHITE, Font.BOLD, 12), 0, R, 1, 2, in);
        for (int k = 0; k < 3; k++) {
            put(AeroTheme.label(k == c ? SHORT_TITLES[k] + " (auto)" : FULL_TITLES[k], HDR[k], HDR_FG[k], Font.BOLD, 12), c0[k], R, m, 1, in);
            for (int j = 0; j < m; j++) {
                put(AeroTheme.label(String.valueOf((char) ('A' + j)), TINT[k], AeroTheme.INK, Font.BOLD, 12), c0[k] + j, R + 1, 1, 1, in);
            }
            if (k != c) F[k] = new JTextField[n][m];
        }
        for (int i = 0; i < n; i++) {
            put(AeroTheme.label("P" + (i + 1), null, AeroTheme.INK, Font.BOLD, 13), 0, R + 2 + i, 1, 1, in);
            for (int k = 0; k < 3; k++) {
                for (int j = 0; j < m; j++) {
                    Insets ci = new Insets(2, j == 0 && k > 0 ? 12 : 2, 2, 2);
                    if (k == c) {
                        JLabel l = AeroTheme.label("-", TINT[k], AeroTheme.INK, Font.BOLD, 14);
                        l.setFont(AeroTheme.mono(14));
                        l.setBorder(new AeroTheme.Rim(LINE[k], 1, 8));
                        l.setPreferredSize(new Dimension(40, 30));
                        l.setMinimumSize(new Dimension(40, 30));
                        L[i][j] = l;
                        put(l, c0[k] + j, R + 2 + i, 1, 1, ci);
                    } else {
                        F[k][i][j] = field(d == null ? "" : cell(d, k, i, j), LINE[k]);
                        put(F[k][i][j], c0[k] + j, R + 2 + i, 1, 1, ci);
                    }
                }
            }
        }

        int keep = Math.max(0, reqPid.getSelectedIndex());
        String[] oldReq = new String[reqF.length];
        for (int j = 0; j < reqF.length; j++) oldReq[j] = reqF[j].getText();
        reqPanel.removeAll();
        reqPid.removeAllItems();
        for (int i = 0; i < n; i++) reqPid.addItem("P" + (i + 1));
        reqPid.setSelectedIndex(Math.min(keep, n - 1));
        reqPanel.add(reqOn);
        reqPanel.add(reqPid);
        reqF = new JTextField[m];
        for (int j = 0; j < m; j++) {
            reqPanel.add(new JLabel(String.valueOf((char) ('A' + j))));
            reqF[j] = new JTextField(j < oldReq.length ? oldReq[j] : "", 3);
            reqF[j].setHorizontalAlignment(SwingConstants.CENTER);
            reqF[j].setFont(AeroTheme.mono(14));
            reqF[j].setBorder(new AeroTheme.Rim(LINE[1], 2, 10));
            reqPanel.add(reqF[j]);
        }
        refresh();
        card.revalidate(); card.repaint();
        reqPanel.revalidate(); reqPanel.repaint();
    }

    private void loadSample() {
        nSpin.setValue(5);
        mSpin.setValue(3);
        lastMode = "MA";
        modeBtn[0].setSelected(true);
        int[][] a = BankersCore.parseMatrix(BankersCore.SAMPLE_ALLOC);
        int[][] mx = BankersCore.parseMatrix(BankersCore.SAMPLE_MAX);
        String[][][] d = new String[4][][];
        d[0] = toStr(mx);
        d[1] = toStr(a);
        d[2] = new String[5][3];
        d[3] = new String[][]{toStr(new int[][]{BankersCore.parseVec(BankersCore.SAMPLE_TOTAL)})[0]};
        build(d);
    }

    private static String[][] toStr(int[][] a) {
        String[][] s = new String[a.length][];
        for (int i = 0; i < a.length; i++) {
            s[i] = new String[a[i].length];
            for (int j = 0; j < a[i].length; j++) s[i][j] = String.valueOf(a[i][j]);
        }
        return s;
    }

    private void clearAll() {
        stopTalk();
        playing = false;
        tl = null;
        build(null);
        greet();
        stage.mood = "neutral";
        stage.talking = false;
        status.setText("\u266A Neru: Enter your data and press Run Simulation~!");
    }

    private void greet() {
        chat.removeAll();
        chat.add(new ChatPanel.Bubble(true, null, AeroTheme.GOLD,
                "Hmph, finally. Type your numbers on the left (or press Load Sample), then press Run Simulation "
                        + "and I'll explain the Banker's algorithm step by step."));
        chat.revalidate();
        chat.repaint();
    }

    private void runSimulation() {
        int c = ck(), n = L.length, m = totalF.length;
        int[] total = new int[m];
        int[][][] mats = new int[3][n][m];
        Integer pid = null;
        int[] req = null;
        try {
            for (int j = 0; j < m; j++) total[j] = Integer.parseInt(totalF[j].getText().trim());
            for (int k = 0; k < 3; k++) {
                for (int i = 0; i < n; i++) {
                    for (int j = 0; j < m; j++) {
                        if (k == c) {
                            if (cv[i][j] == null) throw new NumberFormatException();
                            mats[k][i][j] = cv[i][j];
                        } else {
                            mats[k][i][j] = Integer.parseInt(F[k][i][j].getText().trim());
                        }
                    }
                }
            }
            if (reqOn.isSelected()) {
                pid = reqPid.getSelectedIndex();
                req = new int[m];
                for (int j = 0; j < m; j++) req[j] = Integer.parseInt(reqF[j].getText().trim());
            }
        } catch (NumberFormatException e) {
            showDialog("Every cell must contain a whole number.", "Input error", JOptionPane.ERROR_MESSAGE, null);
            return;
        }
        String[] mode = MODES[0];
        for (String[] md : MODES) if (md[0].equals(lastMode)) mode = md;
        lastRaw = SimulationReport.build(total, mats[1], mats[0], pid, req, "Given: " + mode[1] + "  ->  " + mode[3]);
        startExplanation(ExplanationEngine.build(total, mats[1], mats[0], pid, req, mode[1], mode[3]));
    }

    private void startExplanation(ExplanationEngine.Timeline t) {
        stopTalk();
        chat.removeAll();
        tl = t;
        bubbles = new ChatPanel.Bubble[t.segs.size()];
        shown = new int[t.segs.size()];
        Arrays.fill(shown, -1);
        playing = true;
        t0 = System.nanoTime();
        stage.mood = "neutral";
        status.setText("\u266A Neru is explaining... (press Skip to jump to the end)");
        if (voiceOn.isSelected() && !GraphicsEnvironment.isHeadless()) {
            talkClip = SoundEngine.startPcm(SoundEngine.neruTrack(t));
        }
        reveal(0);
    }

    private void reveal(double e) {
        if (tl == null) return;
        boolean changed = false, talking = false;
        for (int i = 0; i < tl.segs.size(); i++) {
            ExplanationEngine.Seg s = tl.segs.get(i);
            if (e < s.start) break;
            if (bubbles[i] == null) {
                bubbles[i] = new ChatPanel.Bubble(s.say, s.title, colorFor(s.tone), s.say ? "" : s.text);
                chat.add(bubbles[i]);
                chat.add(Box.createVerticalStrut(8));
                changed = true;
            }
            if (s.say) {
                int k = 0;
                while (k < s.text.length() && s.t[k] <= e - s.start) k++;
                if (k != shown[i]) {
                    bubbles[i].area.setText(s.text.substring(0, k));
                    shown[i] = k;
                    changed = true;
                }
                if (e <= s.end) talking = true;
            }
        }
        stage.talking = talking;
        if (changed) relayout();
    }

    private void advance(double e) {
        reveal(e);
        if (e >= tl.total) finish();
    }

    private void finish() {
        if (!playing || tl == null) return;
        playing = false;
        reveal(tl.total + 1);
        stopTalk();
        stage.talking = false;
        stage.mood = tl.kind == null ? "neutral" : tl.kind.equals("safe") ? "happy" : "sad";
        if (tl.message != null) status.setText(tl.message);
        if (voiceOn.isSelected() && tl.kind != null) SoundEngine.play(tl.kind);
        relayout();
        if (frame != null && tl.kind != null) {
            String kind = tl.kind, message = tl.message, raw = lastRaw;
            SwingUtilities.invokeLater(() -> showResult(kind, message, raw));
        }
    }

    private static ImageIcon icon(String name, int width) {
        File f = AssetLocator.findIn("images", name);
        if (f == null) return null;
        ImageIcon full = new ImageIcon(f.getAbsolutePath());
        if (full.getIconWidth() <= 0) return null;
        int hints = name.endsWith(".gif") ? Image.SCALE_DEFAULT : Image.SCALE_SMOOTH;
        return new ImageIcon(full.getImage().getScaledInstance(width, -1, hints));
    }

    private void showResult(String kind, String message, String report) {
        boolean safe = kind.equals("safe");
        StringBuilder text = new StringBuilder(message == null ? "" : message.replace("\u266A", "").trim());
        String detail = "";
        for (String line : report.split("\\R")) {
            if (line.startsWith("DECISION:")) detail = line;
            else if (line.startsWith("RESULT:") && detail.isEmpty()) detail = line;
        }
        if (!detail.isEmpty()) text.append("\n\n").append(detail);
        JTextArea area = new JTextArea(text.toString(), 0, 26);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setEditable(false);
        area.setOpaque(false);
        area.setFont(AeroTheme.sans(Font.BOLD, 14));
        area.setForeground(AeroTheme.INK);
        area.setSize(area.getPreferredSize().width, Short.MAX_VALUE);
        showDialog(area, safe ? "Success - SAFE" : "Failed - UNSAFE",
                JOptionPane.PLAIN_MESSAGE, icon(safe ? "miku_safe.png" : "miku_unsafe.png", 200));
    }

    private void stopTalk() {
        SoundEngine.stopClip(talkClip);
        talkClip = null;
    }

    private void relayout() {
        chat.revalidate();
        chat.repaint();
        SwingUtilities.invokeLater(() -> {
            chat.revalidate();
            JScrollBar sb = chatScroll.getVerticalScrollBar();
            sb.setValue(sb.getMaximum());
        });
    }

    private void showRaw() {
        JTextArea ta = new JTextArea(lastRaw.isEmpty() ? "Run a simulation first." : lastRaw);
        ta.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        ta.setEditable(false);
        JScrollPane sp = new JScrollPane(ta);
        sp.setPreferredSize(new Dimension(720, 520));
        showDialog(sp, "Raw trace", JOptionPane.PLAIN_MESSAGE, null);
    }

    private void showDialog(Object message, String title, int messageType, Icon icon) {
        JButton ok = AeroTheme.button("  OK  ", AeroTheme.AQUA, AeroTheme.INK);
        JOptionPane pane = new JOptionPane(message, messageType, JOptionPane.DEFAULT_OPTION, icon, new Object[]{ok}, ok);
        ok.addActionListener(e -> pane.setValue(JOptionPane.OK_OPTION));
        JDialog dlg = pane.createDialog(root, title);
        dlg.getRootPane().setDefaultButton(ok);
        dlg.setVisible(true);
        dlg.dispose();
    }

    private void buildFrame() {
        ImageIcon teto = icon("teto_error.gif", 160);
        if (teto != null) UIManager.put("OptionPane.errorIcon", teto);

        JPanel statusBar = new JPanel(new BorderLayout()) {
            private static final long serialVersionUID = 1L;
            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = AeroTheme.smooth(g0);
                int w = getWidth(), h = getHeight();
                AeroTheme.gel(g, -4, 0, w + 8, h, 0, new Color(0x9FDBFA));
                AeroTheme.bubble(g, w - 34, 4, 18);
                AeroTheme.bubble(g, w - 58, 10, 12);
                AeroTheme.sparkle(g, w - 74, h / 2.0, 8, 210);
                g.dispose();
            }
        };
        status.setForeground(AeroTheme.INK);
        status.setFont(AeroTheme.sans(Font.BOLD, 14));
        status.setBorder(new EmptyBorder(7, 14, 7, 14));
        JPanel top = new JPanel(new BorderLayout());
        top.add(new BannerPanel(), BorderLayout.CENTER);
        statusBar.add(status);
        top.add(statusBar, BorderLayout.SOUTH);

        JPanel left = new JPanel();
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.setBackground(AeroTheme.CREAM);
        left.setBorder(new EmptyBorder(10, 10, 10, 6));

        JPanel size = new Row(new FlowLayout(FlowLayout.LEFT, 6, 2));
        size.setBackground(AeroTheme.CREAM);
        size.add(styled(new JLabel("Processes")));
        size.add(nSpin);
        size.add(styled(new JLabel("   Resource types")));
        size.add(mSpin);
        left.add(size);

        JPanel modes = new Row(new FlowLayout(FlowLayout.LEFT, 6, 2));
        modes.setBackground(AeroTheme.CREAM);
        modes.add(styled(new JLabel("Given matrices:")));
        ButtonGroup grp = new ButtonGroup();
        for (int i = 0; i < 3; i++) {
            final String key = MODES[i][0];
            modeBtn[i] = new JRadioButton(MODES[i][1], i == 0);
            modeBtn[i].setBackground(AeroTheme.CREAM);
            modeBtn[i].setForeground(AeroTheme.INK);
            modeBtn[i].setFont(AeroTheme.sans(Font.PLAIN, 12));
            modeBtn[i].addActionListener(e -> { String[][][] snap = snapshot(); lastMode = key; build(snap); });
            grp.add(modeBtn[i]);
            modes.add(modeBtn[i]);
        }
        left.add(modes);

        card.setOpaque(false);
        card.setBorder(new CompoundBorder(new AeroTheme.Rim(AeroTheme.SKY, 2, 16), new EmptyBorder(8, 8, 8, 8)));
        JPanel cardWrap = new Row(new FlowLayout(FlowLayout.LEFT, 0, 0));
        cardWrap.setBackground(AeroTheme.CREAM);
        cardWrap.add(card);
        left.add(cardWrap);

        reqPanel.setBackground(AeroTheme.CREAM);
        reqOn.setBackground(AeroTheme.CREAM);
        reqOn.setForeground(AeroTheme.INK);
        reqOn.setFont(AeroTheme.sans(Font.BOLD, 12));
        left.add(reqPanel);

        JPanel btns = new Row(new FlowLayout(FlowLayout.LEFT, 6, 4));
        btns.setBackground(AeroTheme.CREAM);
        JButton run = AeroTheme.button("Run Simulation", AeroTheme.RED, Color.WHITE); run.addActionListener(e -> runSimulation());
        JButton apply = AeroTheme.button("Apply Size", AeroTheme.TEAL, AeroTheme.INK); apply.addActionListener(e -> build(snapshot()));
        JButton sample = AeroTheme.button("Load Sample", AeroTheme.LIME, AeroTheme.INK); sample.addActionListener(e -> loadSample());
        JButton clear = AeroTheme.button("Clear", AeroTheme.GOLD, AeroTheme.INK); clear.addActionListener(e -> clearAll());
        JButton exit = AeroTheme.button("Exit", new Color(0xC4D8E6), AeroTheme.INK);
        exit.addActionListener(e -> { if (frame != null) frame.dispose(); else System.exit(0); });
        btns.add(run); btns.add(apply); btns.add(sample); btns.add(clear); btns.add(exit);
        left.add(btns);
        left.add(Box.createVerticalGlue());

        JPanel stageCol = new JPanel();
        stageCol.setLayout(new BoxLayout(stageCol, BoxLayout.Y_AXIS));
        stageCol.setBackground(AeroTheme.CREAM);
        stage.setAlignmentX(Component.CENTER_ALIGNMENT);
        stageCol.add(stage);

        JPanel ctl = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 6));
        ctl.setBackground(AeroTheme.CREAM);
        JButton skip = AeroTheme.button("Skip \u25B6\u25B6", AeroTheme.DEEP, Color.WHITE); skip.addActionListener(e -> finish());
        JButton raw = AeroTheme.button("Raw Trace", AeroTheme.GOLD, AeroTheme.INK); raw.addActionListener(e -> showRaw());
        voiceOn.setBackground(AeroTheme.CREAM);
        voiceOn.setForeground(AeroTheme.INK);
        voiceOn.setFont(AeroTheme.sans(Font.BOLD, 12));
        ctl.add(skip); ctl.add(raw); ctl.add(voiceOn);
        stageCol.add(ctl);
        stageCol.add(Box.createVerticalGlue());

        JLabel chatTitle = styled(new JLabel("N.E.T.A."));
        chatTitle.setFont(AeroTheme.sans(Font.BOLD, 14));
        chatScroll.setBorder(new AeroTheme.Rim(AeroTheme.SKY, 2, 8));
        AeroTheme.glassBar(chatScroll);
        chatScroll.getViewport().setBackground(new Color(0xF1FAFF));
        chatScroll.getVerticalScrollBar().setUnitIncrement(18);
        JPanel chatWrap = new JPanel(new BorderLayout(0, 4));
        chatWrap.setBackground(AeroTheme.CREAM);
        chatWrap.add(chatTitle, BorderLayout.NORTH);
        chatWrap.add(chatScroll, BorderLayout.CENTER);

        JPanel right = new JPanel(new BorderLayout(10, 0));
        right.setBackground(AeroTheme.CREAM);
        right.setBorder(new EmptyBorder(10, 6, 10, 10));
        right.add(stageCol, BorderLayout.WEST);
        right.add(chatWrap, BorderLayout.CENTER);

        JScrollPane leftScroll = new JScrollPane(left);
        leftScroll.setBorder(null);
        leftScroll.setOpaque(false);
        leftScroll.getViewport().setOpaque(false);
        leftScroll.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
        AeroTheme.glassBar(leftScroll);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftScroll, right);
        split.setUI(new javax.swing.plaf.basic.BasicSplitPaneUI() {
            @Override
            public javax.swing.plaf.basic.BasicSplitPaneDivider createDefaultDivider() {
                return new javax.swing.plaf.basic.BasicSplitPaneDivider(this) {
                    private static final long serialVersionUID = 1L;
                    @Override
                    public void paint(Graphics g) {
                        g.setColor(new Color(255, 255, 255, 150));
                        g.fillRect(getWidth() / 2 - 1, 0, 3, getHeight());
                    }
                };
            }
        });
        split.setDividerLocation(540);
        split.setBorder(null);
        split.setResizeWeight(0);
        split.setOpaque(false);

        for (JComponent c : new JComponent[]{left, size, modes, cardWrap, reqPanel, btns, stageCol, ctl, chatWrap, right, stage}) {
            c.setOpaque(false);
        }
        for (JRadioButton r : modeBtn) { r.setOpaque(false); r.setIcon(AeroTheme.toggle(true)); r.setFocusPainted(false); }
        for (JCheckBox c : new JCheckBox[]{reqOn, voiceOn}) { c.setOpaque(false); c.setIcon(AeroTheme.toggle(false)); c.setFocusPainted(false); }

        root.add(top, BorderLayout.NORTH);
        root.add(split, BorderLayout.CENTER);
        build(null);
        greet();

        if (!GraphicsEnvironment.isHeadless()) {
            frame = new JFrame("Project S.E.K.A.I. - Safe Execution and Kernel Allocation Interface");
            frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
            frame.setContentPane(root);
            frame.setSize(1380, 880);
            frame.setLocationRelativeTo(null);
            new Timer(33, e -> {
                stage.phase += 0.033;
                if (playing && tl != null) advance((System.nanoTime() - t0) / 1e9);
                stage.repaint();
            }).start();
        }
    }

    private static final class Row extends JPanel {
        private static final long serialVersionUID = 1L;
        Row(LayoutManager lm) { super(lm); setAlignmentX(Component.LEFT_ALIGNMENT); }
        @Override public Dimension getMaximumSize() { return new Dimension(Short.MAX_VALUE, getPreferredSize().height); }
    }

    private static JLabel styled(JLabel l) {
        l.setForeground(AeroTheme.INK);
        l.setFont(AeroTheme.sans(Font.PLAIN, 12));
        return l;
    }

    public static void launch() {
        SwingUtilities.invokeLater(() -> {
            AeroTheme.install();
            BankersGui gui = new BankersGui();
            gui.buildFrame();
            if (gui.frame != null) gui.frame.setVisible(true);
        });
    }

    public static void main(String[] args) {
        launch();
    }
}
