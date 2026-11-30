package frontend;

import backend.AssetLocator;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Software z-buffered OBJ/MTL/PNG rasterizer for Akita Neru and her flip phone.
 * Used by StagePanel when models/akitaneru.obj is present; otherwise StagePanel falls back to sound bars.
 */
public final class NeruModel {

    private static final int SS = 2;       // supersampling factor
    private static final double GRIP = 3.5;

    private final float[] vx, vy, vz;
    private final int[] vmesh;
    private final int[] ti;
    private final float[] tu, tv;
    private final int[] tmat;
    private final int[][] tex = new int[8][];
    private final int[] texW = new int[8], texH = new int[8];
    private final float[] wU, wF, wH;

    // flip phone geometry in local frame
    private float[] pl;
    private int[] pt, pc;
    private boolean[] plid;
    private int pn = 0, ptn = 0;

    private int[] col;
    private float[] zb;
    private int bw, bh;

    public static String problem = null;

    private static File findObj(List<String> searched) {
        List<File> roots = new ArrayList<>();
        String env = System.getProperty("neru.models", System.getenv("NERU_MODELS"));
        if (env != null) roots.add(new File(env));
        roots.addAll(AssetLocator.searchRoots());
        for (File r : roots) {
            File d = r;
            for (int up = 0; up < 5 && d != null; up++, d = d.getParentFile()) {
                List<File> cands = new ArrayList<>();
                cands.add(new File(d, "models"));
                cands.add(d);
                File[] kids = d.listFiles(File::isDirectory);
                if (kids != null && up < 2) {
                    for (File kd : kids) cands.add(new File(kd, "models"));
                }
                for (File dir : cands) {
                    searched.add(dir.getAbsolutePath());
                    File[] objs = dir.listFiles((x, n) -> n.toLowerCase().endsWith(".obj") && n.toLowerCase().contains("neru"));
                    if (objs != null && objs.length > 0) return objs[0];
                }
            }
        }
        return null;
    }

    public static NeruModel tryLoad() {
        try {
            List<String> searched = new ArrayList<>();
            File obj = findObj(searched);
            if (obj == null) {
                problem = "Neru model not found - put the 'models' folder next to Main.java";
                System.err.println(problem + ". Looked in:\n  " + String.join("\n  ", searched));
                return null;
            }
            return new NeruModel(obj);
        } catch (Exception e) {
            problem = "Neru model failed to load: " + e;
            System.err.println(problem);
            return null;
        }
    }

    private NeruModel(File obj) throws Exception {
        File dir = obj.getParentFile();
        List<String> mats = new ArrayList<>(), mapFiles = new ArrayList<>();
        File mtl = new File(dir, obj.getName().replaceAll("(?i)\\.obj$", ".mtl"));
        if (!mtl.isFile()) {
            File[] ms = dir.listFiles((x, n) -> n.toLowerCase().endsWith(".mtl"));
            if (ms != null && ms.length > 0) mtl = ms[0];
        }
        if (mtl.isFile()) {
            for (String l : Files.readAllLines(mtl.toPath())) {
                String[] t = l.trim().split("\\s+");
                if (t[0].equals("newmtl")) {
                    mats.add(t[1]);
                    mapFiles.add(null);
                } else if (t[0].equalsIgnoreCase("map_Kd") && !mats.isEmpty()) {
                    mapFiles.set(mats.size() - 1, t[t.length - 1]);
                }
            }
        }
        for (int i = 0; i < mats.size() && i < 8; i++) {
            if (mapFiles.get(i) != null) {
                File f = new File(dir, mapFiles.get(i));
                BufferedImage im = ImageIO.read(f);
                if (im == null) throw new IOException("cannot read " + f);
                texW[i] = im.getWidth();
                texH[i] = im.getHeight();
                tex[i] = im.getRGB(0, 0, texW[i], texH[i], null, 0, texW[i]);
            }
        }
        List<float[]> V = new ArrayList<>(), T = new ArrayList<>();
        List<int[]> F = new ArrayList<>();
        int cur = 0;
        for (String l : Files.readAllLines(obj.toPath())) {
            String[] t = l.trim().split("\\s+");
            if (t.length == 0) continue;
            switch (t[0]) {
                case "v": V.add(new float[]{Float.parseFloat(t[1]), Float.parseFloat(t[2]), Float.parseFloat(t[3])}); break;
                case "vt": T.add(new float[]{Float.parseFloat(t[1]), Float.parseFloat(t[2])}); break;
                case "usemtl": cur = Math.max(0, mats.indexOf(t[1])); break;
                case "f": {
                    int k = t.length - 1;
                    int[] vi = new int[k], ui = new int[k];
                    for (int i = 0; i < k; i++) {
                        String[] p = t[i + 1].split("/");
                        vi[i] = Integer.parseInt(p[0]) - 1;
                        ui[i] = p.length > 1 && !p[1].isEmpty() ? Integer.parseInt(p[1]) - 1 : 0;
                    }
                    for (int i = 1; i + 1 < k; i++) F.add(new int[]{vi[0], ui[0], vi[i], ui[i], vi[i + 1], ui[i + 1], cur});
                    break;
                }
                default: break;
            }
        }
        int nv = V.size(), nt = F.size();
        vx = new float[nv]; vy = new float[nv]; vz = new float[nv]; vmesh = new int[nv];
        for (int i = 0; i < nv; i++) { vx[i] = V.get(i)[0]; vy[i] = V.get(i)[1]; vz[i] = V.get(i)[2]; }
        ti = new int[nt * 3]; tu = new float[nt * 3]; tv = new float[nt * 3]; tmat = new int[nt];
        for (int i = 0; i < nt; i++) {
            int[] f = F.get(i);
            tmat[i] = f[6];
            for (int c = 0; c < 3; c++) {
                ti[i * 3 + c] = f[c * 2];
                vmesh[f[c * 2]] = f[6];
                float[] uv = T.isEmpty() ? new float[]{0, 0} : T.get(f[c * 2 + 1]);
                tu[i * 3 + c] = uv[0];
                tv[i * 3 + c] = uv[1];
            }
        }
        wU = new float[nv]; wF = new float[nv]; wH = new float[nv];
        for (int i = 0; i < nv; i++) {
            double ax = Math.abs(vx[i]);
            if (vmesh[i] == 2) { wU[i] = (float) smooth(20, 30, ax); wF[i] = (float) smooth(49, 55, ax); }
            wH[i] = vmesh[i] == 0 ? 1f : vmesh[i] == 1 ? (float) smooth(158, 182, vy[i]) : 0f;
        }
        buildPhone();
    }

    private static double smooth(double a, double b, double x) {
        double t = Math.max(0, Math.min(1, (x - a) / (b - a)));
        return t * t * (3 - 2 * t);
    }

    private void box(double x0, double x1, double y0, double y1, double z0, double z1, int color, boolean lid) {
        double[][] c = {{x0, y0, z0}, {x1, y0, z0}, {x1, y1, z0}, {x0, y1, z0}, {x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}, {x0, y1, z1}};
        int[][] q = {{0, 1, 2, 3}, {5, 4, 7, 6}, {4, 0, 3, 7}, {1, 5, 6, 2}, {3, 2, 6, 7}, {4, 5, 1, 0}};
        if (pl == null) {
            pl = new float[3 * 400];
            plid = new boolean[400];
            pt = new int[3 * 400];
            pc = new int[400];
        }
        int base = pn;
        for (double[] p : c) {
            pl[pn * 3] = (float) p[0];
            pl[pn * 3 + 1] = (float) p[1];
            pl[pn * 3 + 2] = (float) p[2];
            plid[pn] = lid;
            pn++;
        }
        for (int[] f : q) {
            pt[ptn * 3] = base + f[0]; pt[ptn * 3 + 1] = base + f[1]; pt[ptn * 3 + 2] = base + f[2]; pc[ptn++] = color;
            pt[ptn * 3] = base + f[0]; pt[ptn * 3 + 1] = base + f[2]; pt[ptn * 3 + 2] = base + f[3]; pc[ptn++] = color;
        }
    }

    private void buildPhone() {
        final int Y = 0xF4C21A, YD = 0xC99700, K = 0x2B2B35, S = 0x203040, L = 0xA8D8E8;
        box(-5, 7, -1.4, 0, -3.3, 3.3, Y, false);
        box(6.6, 7.6, -1.4, 0.5, -3.4, 3.4, YD, false);
        for (int r = 0; r < 4; r++) {
            for (int c = 0; c < 3; c++) {
                box(-4 + r * 2.1, -2.7 + r * 2.1, 0, 0.35, -2.5 + c * 1.8, -1.5 + c * 1.8, K, false);
            }
        }
        box(-5, 7, 0, 1.4, -3.3, 3.3, Y, true);
        box(-4, 5.2, -0.3, 0, -2.5, 2.5, S, true);
        box(-3.6, 4.8, -0.32, -0.28, -2.3, -1.6, L, true);
        box(-5.1, -4.4, 0.4, 1.0, -0.9, 0.9, K, true);
        box(-2.2, 1.0, 1.4, 1.6, -1.7, 1.7, S, true);
        box(-1.6, -0.4, 1.6, 1.7, -1.2, -0.2, L, true);
        box(2.6, 3.4, 1.4, 1.6, -0.5, 0.5, K, true);
    }

    // ----- 3x3 matrix helpers -----
    private static double[] rotFromTo(double[] a, double[] b) {
        double vx = a[1] * b[2] - a[2] * b[1], vy = a[2] * b[0] - a[0] * b[2], vz = a[0] * b[1] - a[1] * b[0];
        double c = a[0] * b[0] + a[1] * b[1] + a[2] * b[2], k = 1.0 / (1.0 + Math.max(c, -0.999));
        return new double[]{
                1 - k * (vy * vy + vz * vz), -vz + k * vx * vy, vy + k * vx * vz,
                vz + k * vx * vy, 1 - k * (vx * vx + vz * vz), -vx + k * vy * vz,
                -vy + k * vx * vz, vx + k * vy * vz, 1 - k * (vx * vx + vy * vy)};
    }

    private static double[] mul(double[] A, double[] B) {
        double[] r = new double[9];
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                r[i * 3 + j] = A[i * 3] * B[j] + A[i * 3 + 1] * B[3 + j] + A[i * 3 + 2] * B[6 + j];
            }
        }
        return r;
    }

    private static double[] mv(double[] R, double x, double y, double z) {
        return new double[]{R[0] * x + R[1] * y + R[2] * z, R[3] * x + R[4] * y + R[5] * z, R[6] * x + R[7] * y + R[8] * z};
    }

    private static double[] rx(double a) { double c = Math.cos(a), s = Math.sin(a); return new double[]{1, 0, 0, 0, c, -s, 0, s, c}; }
    private static double[] ry(double a) { double c = Math.cos(a), s = Math.sin(a); return new double[]{c, 0, s, 0, 1, 0, -s, 0, c}; }
    private static double[] rz(double a) { double c = Math.cos(a), s = Math.sin(a); return new double[]{c, -s, 0, s, c, 0, 0, 0, 1}; }

    private static double[] headPt(double[] HR, double[] N, double x, double y, double z) {
        double[] p = mv(HR, x - N[0], y - N[1], z - N[2]);
        return new double[]{N[0] + p[0], N[1] + p[1], N[2] + p[2]};
    }

    private static double[] norm(double x, double y, double z) {
        double l = Math.sqrt(x * x + y * y + z * z);
        return new double[]{x / l, y / l, z / l};
    }

    private static final class Arm {
        static final double[] S0 = {22, 153, 0}, E0 = {52, 149, 0}, C0 = {68, 133, 2.2};
        final double[] S, E, Ru, Rf, E2, tdir;
        double[] Rft;

        static double[] fingerAxis(int side) { double s = side == 0 ? -1 : 1; return norm(s * 0.92, -0.39, 0); }
        static double[] palmNormal(int side) { double s = side == 0 ? -1 : 1; return norm(-s * 0.39, -0.92, 0); }

        static double[] axisAngle(double[] k, double a) {
            double c = Math.cos(a), sn = Math.sin(a), t = 1 - c, x = k[0], y = k[1], z = k[2];
            return new double[]{
                    c + x * x * t, x * y * t - z * sn, x * z * t + y * sn,
                    y * x * t + z * sn, c + y * y * t, y * z * t - x * sn,
                    z * x * t - y * sn, z * y * t + x * sn, c + z * z * t};
        }

        double[] dirPosed(double[] v) {
            double[] a = mv(Ru, v[0], v[1], v[2]);
            return mv(Rft, a[0], a[1], a[2]);
        }

        void roll(double a) { Rft = mul(axisAngle(tdir, a), Rf); }

        Arm(int side, double[] u, double[] t) {
            double s = side == 0 ? -1 : 1;
            S = new double[]{s * S0[0], S0[1], S0[2]};
            E = new double[]{s * E0[0], E0[1], E0[2]};
            double[] d0u = norm(E[0] - S[0], E[1] - S[1], E[2] - S[2]);
            double[] d0f = norm(s * C0[0] - E[0], C0[1] - E[1], C0[2] - E[2]);
            Ru = rotFromTo(d0u, u);
            double[] e = mv(Ru, E[0] - S[0], E[1] - S[1], E[2] - S[2]);
            E2 = new double[]{S[0] + e[0], S[1] + e[1], S[2] + e[2]};
            double[] f0 = mv(Ru, d0f[0], d0f[1], d0f[2]);
            Rf = rotFromTo(f0, t);
            Rft = Rf;
            tdir = t;
        }

        static Arm ik(int side, double[] T, double[] pole) {
            double s = side == 0 ? -1 : 1;
            double[] S = {s * S0[0], S0[1], S0[2]}, E = {s * E0[0], E0[1], E0[2]}, C = {s * C0[0], C0[1], C0[2]};
            double l1 = Math.sqrt(sq(E[0] - S[0]) + sq(E[1] - S[1]) + sq(E[2] - S[2]));
            double l2 = Math.sqrt(sq(C[0] - E[0]) + sq(C[1] - E[1]) + sq(C[2] - E[2]));
            double[] d = {T[0] - S[0], T[1] - S[1], T[2] - S[2]};
            double dl = Math.sqrt(sq(d[0]) + sq(d[1]) + sq(d[2]));
            double dc = Math.max(Math.abs(l1 - l2) + 0.5, Math.min(l1 + l2 - 0.5, dl));
            double[] dir = {d[0] / dl, d[1] / dl, d[2] / dl};
            double aa = (l1 * l1 - l2 * l2 + dc * dc) / (2 * dc), hh = Math.sqrt(Math.max(0, l1 * l1 - aa * aa));
            double pd = pole[0] * dir[0] + pole[1] * dir[1] + pole[2] * dir[2];
            double[] pp = norm(pole[0] - pd * dir[0], pole[1] - pd * dir[1], pole[2] - pd * dir[2]);
            double[] e2 = {S[0] + dir[0] * aa + pp[0] * hh, S[1] + dir[1] * aa + pp[1] * hh, S[2] + dir[2] * aa + pp[2] * hh};
            double[] t2 = {S[0] + dir[0] * dc, S[1] + dir[1] * dc, S[2] + dir[2] * dc};
            return new Arm(side, norm(e2[0] - S[0], e2[1] - S[1], e2[2] - S[2]), norm(t2[0] - e2[0], t2[1] - e2[1], t2[2] - e2[2]));
        }

        static double sq(double v) { return v * v; }

        double[] upper(double x, double y, double z) {
            double[] p = mv(Ru, x - S[0], y - S[1], z - S[2]);
            return new double[]{S[0] + p[0], S[1] + p[1], S[2] + p[2]};
        }

        double[] fore(double x, double y, double z) {
            double[] u = upper(x, y, z), p = mv(Rft, u[0] - E2[0], u[1] - E2[1], u[2] - E2[2]);
            return new double[]{E2[0] + p[0], E2[1] + p[1], E2[2] + p[2]};
        }
    }

    private double gC = 1, gS = 0, gBC = 1, gBS = 0, gCX = 0, gBase = 0, gSC = 1, bounce = 0;

    private void proj(double x, double y, double z, double[] o) {
        double dy = y - 116, x1 = x * gBC - dy * gBS, y1 = 116 + x * gBS + dy * gBC;
        double rx2 = x1 * gC + z * gS, rz2 = -x1 * gS + z * gC;
        o[0] = gCX + rx2 * gSC;
        o[1] = gBase - (y1 + bounce) * gSC;
        o[2] = rz2;
    }

    /** Renders Neru into a w x h ARGB image (transparent background) and populates phoneXY. */
    public BufferedImage render(int w, int h, double phase, double talk, String mood, double[] phoneXY) {
        int W = w * SS, H = h * SS;
        if (col == null || bw != W || bh != H) { col = new int[W * H]; zb = new float[W * H]; bw = W; bh = H; }
        Arrays.fill(col, 0);
        Arrays.fill(zb, -1e9f);
        double k = smooth(0, 1, talk), beat = Math.sin(phase * 9.5);
        boolean sad = mood.equals("sad"), happy = mood.equals("happy");

        double pitch = 0.08 + 0.015 * Math.sin(phase * 1.5) + k * 0.04 * beat + (sad ? 0.14 : 0);
        double hyaw = 0.13 * (1 - 0.5 * k) + 0.10 * smooth(0, 1, k) + 0.05 * Math.sin(phase * 0.9) + k * 0.06 * Math.sin(phase * 3.1);
        double roll = 0.39 + 0.025 * Math.sin(phase * 1.7) + k * 0.03 * Math.sin(phase * 4.7) + (happy ? 0.05 : 0);
        double[] HR = mul(ry(hyaw), mul(rx(pitch), rz(roll)));
        double[] N = {0, 172, 3};

        double kk = smooth(0, 1, k), breathe = Math.sin(phase * 1.5);
        final double PS = 0.95, ROLL = Math.toRadians(-5);
        double[] a0 = Arm.fingerAxis(0), n0 = Arm.palmNormal(0), P0 = {-Arm.C0[0], Arm.C0[1], Arm.C0[2]};
        double[] pole = {-0.10, -0.90, 0.30};
        double[] ear = headPt(HR, N, -11.0, 176.0, 20.0);
        double[] Tt = {ear[0] - 4, ear[1] - 10, ear[2] + 2};
        Arm Lt = null;
        for (int it = 0; it < 5; it++) {
            Lt = Arm.ik(0, Tt, pole);
            Lt.roll(ROLL);
            double[] fa2 = Lt.dirPosed(a0), fn2 = Lt.dirPosed(n0), palm = Lt.fore(P0[0], P0[1], P0[2]);
            double lidU = 12.0 * PS + GRIP, lidV = 2.4 + 1.4 * PS + 0.3;
            for (int c = 0; c < 3; c++) Tt[c] += ear[c] - (palm[c] + fa2[c] * lidU + fn2[c] * lidV);
        }
        double[] Tidle = {-9 + 0.4 * Math.sin(phase * 1.2), 151 + 0.3 * breathe, 20};
        double[] palmTalk = Lt.fore(P0[0], P0[1], P0[2]);
        double[] T = {
                Tidle[0] + (palmTalk[0] - Tidle[0]) * kk,
                Tidle[1] + (palmTalk[1] - Tidle[1]) * kk + 0.3 * kk * beat,
                Tidle[2] + (palmTalk[2] - Tidle[2]) * kk};
        Arm L = Arm.ik(0, T, pole);
        L.roll(ROLL);
        double sw = Math.sin(phase * 1.3) * 0.03 + (happy ? Math.sin(phase * 6) * 0.03 : 0);
        Arm R = new Arm(1, norm(0.10 + sw, -0.97, 0.06), norm(0.08 + sw, -0.98, 0.14));
        double tail = Math.sin(phase * 1.6) * 3.0 + k * Math.sin(phase * 5.5) * 1.5;
        bounce = k * 0.55 * Math.abs(beat) + 0.4 * Math.sin(phase * 1.5);

        double bodyRoll = -0.16 + 0.01 * Math.sin(phase * 1.1);
        gBC = Math.cos(bodyRoll);
        gBS = Math.sin(bodyRoll);
        double yaw = -0.22 - 0.10 * kk + Math.sin(phase * 0.8) * 0.04 * (1 - 0.5 * k) + 0.12 * k;
        gC = Math.cos(yaw);
        gS = Math.sin(yaw);
        gSC = (h - 56) / 88.0 * SS;
        gCX = w * SS * 0.5 - 7 * gSC;
        gBase = (h - 50) * SS + 122 * gSC;
        double[] o = new double[3];

        int nv = vx.length;
        double[] X = new double[nv], Y = new double[nv], Z = new double[nv];
        for (int v = 0; v < nv; v++) {
            double x = vx[v], y = vy[v], z = vz[v];
            if (vmesh[v] == 2 && wU[v] > 0) {
                Arm a2 = x < 0 ? L : R;
                double[] pu = a2.upper(x, y, z), pf = a2.fore(x, y, z);
                double wu = wU[v], wf = wF[v];
                double fx = pu[0] + (pf[0] - pu[0]) * wf, fy = pu[1] + (pf[1] - pu[1]) * wf, fz = pu[2] + (pf[2] - pu[2]) * wf;
                x += (fx - x) * wu; y += (fy - y) * wu; z += (fz - z) * wu;
            } else if (vmesh[v] == 0 || vmesh[v] == 1) {
                double w1 = wH[v];
                if (vmesh[v] == 1 && w1 < 1) {
                    double tb = Math.max(0, Math.min(1, (184 - y) / 130.0)), ang = (0.60 + 0.05 * tail) * smooth(0, 1, tb);
                    double dx = x - 14, dy = y - 184, c2 = Math.cos(ang), s2 = Math.sin(ang);
                    double nx2 = 14 + dx * c2 - dy * s2, ny2 = 184 + dx * s2 + dy * c2;
                    x = x + (nx2 - x) * (1 - w1); y = y + (ny2 - y) * (1 - w1);
                }
                double[] p = mv(HR, x - N[0], y - N[1], z - N[2]);
                x = x + (N[0] + p[0] - x) * w1; y = y + (N[1] + p[1] - y) * w1; z = z + (N[2] + p[2] - z) * w1;
            }
            proj(x, y, z, o);
            X[v] = o[0]; Y[v] = o[1]; Z[v] = o[2];
        }

        double[] lightDir = norm(-0.35, 0.55, 0.75);
        int nt = tmat.length;
        for (int t = 0; t < nt; t++) {
            int a2 = ti[t * 3], b2 = ti[t * 3 + 1], c2 = ti[t * 3 + 2], m = tmat[t];
            drawTri(X[a2], Y[a2], Z[a2], X[b2], Y[b2], Z[b2], X[c2], Y[c2], Z[c2],
                    tu[t * 3], tv[t * 3], tu[t * 3 + 1], tv[t * 3 + 1], tu[t * 3 + 2], tv[t * 3 + 2],
                    m < tex.length ? tex[m] : null, m < tex.length ? texW[m] : 0, m < tex.length ? texH[m] : 0,
                    0xFFFFFF, 0.84, 0.16, lightDir, W, H);
        }

        double open = Math.toRadians(k * (165 + 6 * beat)), co = Math.cos(open), so = Math.sin(open);
        double[] PX = new double[pn], PY = new double[pn], PZ = new double[pn];
        double cxm = 0, cym = 0;
        for (int i = 0; i < pn; i++) {
            double lx = pl[i * 3], ly = pl[i * 3 + 1], lz = pl[i * 3 + 2];
            if (plid[i]) { double dx = lx - 7, nx = dx * co + ly * so, ny = -dx * so + ly * co; lx = 7 + nx; ly = ny; }
            double u = (lx - 1) * PS + GRIP, v = ly * PS + 2.4 + 1.4 * PS, wd = lz * PS;
            double rx0 = P0[0] + a0[0] * u + n0[0] * v, ry0 = P0[1] + a0[1] * u + n0[1] * v, rz0 = P0[2] + wd;
            double[] w3 = L.fore(rx0, ry0, rz0);
            proj(w3[0], w3[1], w3[2], o);
            PX[i] = o[0]; PY[i] = o[1]; PZ[i] = o[2] + 1.5;
            if (i < 8) { cxm += PX[i] / 8; cym += PY[i] / 8; }
        }
        for (int t = 0; t < ptn; t++) {
            int a2 = pt[t * 3], b2 = pt[t * 3 + 1], c2 = pt[t * 3 + 2];
            drawTri(PX[a2], PY[a2], PZ[a2], PX[b2], PY[b2], PZ[b2], PX[c2], PY[c2], PZ[c2],
                    0, 0, 0, 0, 0, 0, null, 0, 0, pc[t], 0.50, 0.50, lightDir, W, H);
        }
        if (phoneXY != null) { phoneXY[0] = cxm / SS; phoneXY[1] = cym / SS; }

        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        int[] px = new int[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int sa = 0, sr = 0, sg = 0, sb = 0;
                for (int dy = 0; dy < SS; dy++) {
                    for (int dx = 0; dx < SS; dx++) {
                        int p = col[(y * SS + dy) * W + x * SS + dx], al = p >>> 24;
                        sa += al; sr += ((p >> 16) & 255) * al; sg += ((p >> 8) & 255) * al; sb += (p & 255) * al;
                    }
                }
                if (sa == 0) continue;
                px[y * w + x] = ((sa / (SS * SS)) << 24) | ((sr / sa) << 16) | ((sg / sa) << 8) | (sb / sa);
            }
        }
        out.setRGB(0, 0, w, h, px, 0, w);
        return out;
    }

    private void drawTri(double ax, double ay, double az, double bx, double by, double bz, double cx, double cy, double cz,
                         float u0, float v0, float u1, float v1, float u2, float v2, int[] tx, int tw, int th,
                         int flat, double amb, double dif, double[] L, int W, int H) {
        double area = (bx - ax) * (cy - ay) - (by - ay) * (cx - ax);
        if (Math.abs(area) < 1e-9) return;
        double e1x = bx - ax, e1y = -(by - ay), e1z = bz - az, e2x = cx - ax, e2y = -(cy - ay), e2z = cz - az;
        double nx = e1y * e2z - e1z * e2y, ny = e1z * e2x - e1x * e2z, nz = e1x * e2y - e1y * e2x;
        double nl = Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (nl < 1e-12) return;
        double d = Math.abs((nx * L[0] + ny * L[1] + nz * L[2]) / nl);
        double shade = Math.min(1.0, amb + dif * d);
        int minX = Math.max(0, (int) Math.floor(Math.min(ax, Math.min(bx, cx)))), maxX = Math.min(W - 1, (int) Math.ceil(Math.max(ax, Math.max(bx, cx))));
        int minY = Math.max(0, (int) Math.floor(Math.min(ay, Math.min(by, cy)))), maxY = Math.min(H - 1, (int) Math.ceil(Math.max(ay, Math.max(by, cy))));
        double inv = 1.0 / area;
        for (int y = minY; y <= maxY; y++) {
            double py = y + 0.5;
            for (int x = minX; x <= maxX; x++) {
                double px = x + 0.5;
                double w0 = ((bx - px) * (cy - py) - (by - py) * (cx - px)) * inv;
                double w1 = ((cx - px) * (ay - py) - (cy - py) * (ax - px)) * inv;
                double w2 = 1 - w0 - w1;
                if (w0 < 0 || w1 < 0 || w2 < 0) continue;
                float z = (float) (w0 * az + w1 * bz + w2 * cz);
                int idx = y * W + x;
                if (z <= zb[idx]) continue;
                int rgb;
                if (tx != null) {
                    double u = w0 * u0 + w1 * u1 + w2 * u2, v = w0 * v0 + w1 * v1 + w2 * v2;
                    u -= Math.floor(u);
                    v -= Math.floor(v);
                    int sx = Math.min(tw - 1, (int) (u * tw)), sy = Math.min(th - 1, (int) ((1 - v) * th));
                    int p = tx[sy * tw + sx];
                    if ((p >>> 24) < 128) continue;
                    rgb = p & 0xFFFFFF;
                } else {
                    rgb = flat;
                }
                int r = Math.min(255, (int) (((rgb >> 16) & 255) * shade));
                int g = Math.min(255, (int) (((rgb >> 8) & 255) * shade));
                int bl = Math.min(255, (int) ((rgb & 255) * shade));
                zb[idx] = z;
                col[idx] = 0xFF000000 | (r << 16) | (g << 8) | bl;
            }
        }
    }
}
