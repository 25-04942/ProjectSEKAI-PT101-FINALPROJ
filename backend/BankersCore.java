package backend;

import java.util.ArrayList;
import java.util.List;

/** Pure Banker's Algorithm computations (process indices are 0-based internally, displayed as P1..Pn). */
public final class BankersCore {

    public static final String SAMPLE_TOTAL = "10 5 7";
    public static final String SAMPLE_ALLOC = "0 1 0\n2 0 0\n3 0 2\n2 1 1\n0 0 2";
    public static final String SAMPLE_MAX   = "7 5 3\n3 2 2\n9 0 2\n2 2 2\n4 3 3";

    private BankersCore() {}

    // ---------- parsing ----------

    public static int[] parseVec(String s) {
        s = s.replace(',', ' ').trim();
        if (s.isEmpty()) return new int[0];
        String[] parts = s.split("\\s+");
        int[] v = new int[parts.length];
        for (int i = 0; i < parts.length; i++) v[i] = Integer.parseInt(parts[i]);
        return v;
    }

    public static int[][] parseMatrix(String text) {
        List<int[]> rows = new ArrayList<>();
        for (String line : text.split("\\R")) {
            if (!line.trim().isEmpty()) rows.add(parseVec(line));
        }
        return rows.toArray(new int[0][]);
    }

    // ---------- validation ----------

    /** Returns a list of validation error messages (empty means valid). */
    public static List<String> validate(int[] total, int[][] alloc, int[][] max) {
        List<String> errs = new ArrayList<>();
        int m = total.length;
        if (m == 0) {
            errs.add("Total vector is empty.");
            return errs;
        }
        for (int t : total) {
            if (t < 0) {
                errs.add("Total vector contains negative values.");
                break;
            }
        }
        if (alloc.length != max.length || alloc.length == 0) {
            errs.add("Allocation and Max must have the same (non-zero) number of rows.");
            return errs;
        }
        String[] names = {"Allocation", "Max"};
        int[][][] mats = {alloc, max};
        for (int k = 0; k < 2; k++) {
            for (int i = 0; i < mats[k].length; i++) {
                if (mats[k][i].length != m) {
                    errs.add(names[k] + " row P" + (i + 1) + " has " + mats[k][i].length + " values; expected " + m + ".");
                }
                for (int v : mats[k][i]) {
                    if (v < 0) {
                        errs.add(names[k] + " row P" + (i + 1) + " contains negative values.");
                        break;
                    }
                }
            }
        }
        if (!errs.isEmpty()) return errs;
        for (int i = 0; i < alloc.length; i++) {
            for (int j = 0; j < m; j++) {
                if (alloc[i][j] > max[i][j]) {
                    errs.add("Allocation[P" + (i + 1) + "][" + (char) ('A' + j) + "]=" + alloc[i][j] + " exceeds Max=" + max[i][j] + ".");
                }
            }
        }
        for (int j = 0; j < m; j++) {
            int sum = 0;
            for (int[] row : alloc) sum += row[j];
            if (sum > total[j]) {
                errs.add("Resource " + (char) ('A' + j) + ": allocated " + sum + " exceeds Total " + total[j] + ".");
            }
        }
        return errs;
    }

    /** Returns an error message if a resource request (when provided) is malformed, or null if valid. */
    public static String validateRequest(int[] total, int[][] alloc, Integer pid, int[] req) {
        if (req == null) return null;
        if (pid == null || pid < 0 || pid >= alloc.length || req.length != total.length) {
            return "Invalid requesting process or request vector.";
        }
        for (int v : req) {
            if (v < 0) return "Invalid requesting process or request vector.";
        }
        return null;
    }

    // ---------- matrix computations ----------

    /** Need = Max - Allocation */
    public static int[][] computeNeed(int[][] alloc, int[][] max) { return diff(max, alloc); }

    /** Allocation = Max - Need (used when Need is given instead of Allocation) */
    public static int[][] computeAlloc(int[][] max, int[][] need) { return diff(max, need); }

    /** Max = Allocation + Need (used when Need is given instead of Max) */
    public static int[][] computeMax(int[][] alloc, int[][] need) {
        int[][] res = new int[alloc.length][];
        for (int i = 0; i < alloc.length; i++) {
            res[i] = new int[alloc[i].length];
            for (int j = 0; j < res[i].length; j++) res[i][j] = alloc[i][j] + need[i][j];
        }
        return res;
    }

    private static int[][] diff(int[][] a, int[][] b) {
        int[][] res = new int[a.length][];
        for (int i = 0; i < a.length; i++) {
            res[i] = new int[a[i].length];
            for (int j = 0; j < res[i].length; j++) res[i][j] = a[i][j] - b[i][j];
        }
        return res;
    }

    /** Available = Total - column sums of Allocation */
    public static int[] available(int[] total, int[][] alloc) {
        int[] av = new int[total.length];
        for (int j = 0; j < total.length; j++) {
            int sum = 0;
            for (int[] row : alloc) sum += row[j];
            av[j] = total[j] - sum;
        }
        return av;
    }

    public static boolean leq(int[] a, int[] b) {
        for (int i = 0; i < a.length; i++) {
            if (a[i] > b[i]) return false;
        }
        return true;
    }

    public static String vec(int[] v) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < v.length; i++) sb.append(i > 0 ? " " : "").append(String.format("%2d", v[i]));
        return sb.append("]").toString();
    }

    public static String procList(List<Integer> seq, String sep) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < seq.size(); i++) sb.append(i > 0 ? sep : "").append("P").append(seq.get(i) + 1);
        return sb.toString();
    }

    // ---------- Banker's Safety Algorithm ----------

    public static final class SafetyResult {
        public boolean safe;
        public final List<Integer> sequence = new ArrayList<>();
        public boolean[] finish;
    }

    /** Work = Available; Finish = false; find unfinished Pi with Need[i] <= Work; Work += Allocation[i]; repeat. */
    public static SafetyResult safety(int[][] alloc, int[][] need, int[] avail, List<String> log) {
        int n = alloc.length, step = 0;
        int[] work = avail.clone();
        boolean[] finish = new boolean[n];
        SafetyResult res = new SafetyResult();
        while (true) {
            boolean found = false;
            for (int i = 0; i < n; i++) {
                if (finish[i]) continue;
                boolean ok = leq(need[i], work);
                log.add("  Check P" + (i + 1) + ": Need " + vec(need[i]) + " <= Work " + vec(work) + " ? " + (ok ? "YES" : "NO"));
                if (ok) {
                    step++;
                    int[] old = work.clone();
                    for (int j = 0; j < work.length; j++) work[j] += alloc[i][j];
                    finish[i] = true;
                    res.sequence.add(i);
                    log.add("  -> Step " + step + ": P" + (i + 1) + " can finish. Work = " + vec(old) + " + Alloc "
                            + vec(alloc[i]) + " = " + vec(work) + "; Finish[P" + (i + 1) + "] = True");
                    found = true;
                    break; // restart scan from first process
                }
            }
            if (!found) break;
        }
        StringBuilder fl = new StringBuilder("  Finish flags: ");
        boolean all = true;
        for (int i = 0; i < n; i++) {
            fl.append(i > 0 ? ", " : "").append("P").append(i + 1).append("=").append(finish[i] ? "T" : "F");
            all &= finish[i];
        }
        log.add(fl.toString());
        res.safe = all;
        res.finish = finish;
        return res;
    }

    // ---------- Resource-Request Algorithm ----------

    public static final class RequestResult {
        public final String status;
        public final String reason;
        public final int[] tentativeAvail;
        public final int[] tentativeAlloc;
        public final int[] tentativeNeed;
        public final SafetyResult safety;

        RequestResult(String status, String reason, int[] tentativeAvail, int[] tentativeAlloc, int[] tentativeNeed, SafetyResult safety) {
            this.status = status;
            this.reason = reason;
            this.tentativeAvail = tentativeAvail;
            this.tentativeAlloc = tentativeAlloc;
            this.tentativeNeed = tentativeNeed;
            this.safety = safety;
        }
    }

    /** Evaluates a resource request and returns the full decision and tentative-state details. */
    public static RequestResult evaluateRequest(int[] total, int[][] alloc, int[][] max, int pid, int[] req, List<String> log) {
        int[][] need = computeNeed(alloc, max);
        int[] avail = available(total, alloc);
        log.add("Request by P" + (pid + 1) + ": " + vec(req));
        boolean withinNeed = leq(req, need[pid]);
        log.add("  Request <= Need[P" + (pid + 1) + "]?  " + vec(req) + " <= " + vec(need[pid]) + " : " + (withinNeed ? "YES" : "NO"));
        if (!withinNeed) {
            return new RequestResult("ERROR", "Process exceeded its maximum claim.", null, null, null, null);
        }
        boolean withinAvail = leq(req, avail);
        log.add("  Request <= Available?    " + vec(req) + " <= " + vec(avail) + " : " + (withinAvail ? "YES" : "NO"));
        if (!withinAvail) {
            return new RequestResult("WAIT", "Resources not currently available.", null, null, null, null);
        }

        int[] tAv = avail.clone();
        int[][] tAl = new int[alloc.length][], tNd = new int[need.length][];
        for (int i = 0; i < alloc.length; i++) {
            tAl[i] = alloc[i].clone();
            tNd[i] = need[i].clone();
        }
        for (int j = 0; j < req.length; j++) {
            tAv[j] -= req[j];
            tAl[pid][j] += req[j];
            tNd[pid][j] -= req[j];
        }
        log.add("  Tentative state (pretend to grant):");
        log.add("    Available = " + vec(tAv));
        log.add("    Allocation[P" + (pid + 1) + "] = " + vec(tAl[pid]) + "   Need[P" + (pid + 1) + "] = " + vec(tNd[pid]));
        log.add("  Safety check on tentative state:");
        SafetyResult r = safety(tAl, tNd, tAv, log);
        if (r.safe) {
            log.add("  Tentative state is SAFE, sequence: " + procList(r.sequence, " -> "));
            return new RequestResult("GRANT", "Resulting state is safe.", tAv, tAl[pid], tNd[pid], r);
        }
        log.add("  Tentative state is UNSAFE; request rolled back.");
        return new RequestResult("WAIT", "Granting would lead to an unsafe state.", tAv, tAl[pid], tNd[pid], r);
    }

    public static String[] requestCheck(int[] total, int[][] alloc, int[][] max, int pid, int[] req, List<String> log) {
        RequestResult r = evaluateRequest(total, alloc, max, pid, req, log);
        return new String[]{r.status, r.reason};
    }
}
