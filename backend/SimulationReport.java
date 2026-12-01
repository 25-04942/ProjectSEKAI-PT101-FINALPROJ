package backend;

import java.util.ArrayList;
import java.util.List;

/** Builds the step-by-step plain-text trace and parses the overall outcome. */
public final class SimulationReport {

    private SimulationReport() {}

    private static void table(List<String> out, String title, int[][] rows, int m) {
        out.add(title);
        StringBuilder h = new StringBuilder("     ");
        for (int j = 0; j < m; j++) h.append(" ").append(String.format("%3s", String.valueOf((char) ('A' + j)))).append(" ");
        out.add(h.toString().replaceAll("\\s+$", ""));
        for (int i = 0; i < rows.length; i++) {
            StringBuilder sb = new StringBuilder(String.format("  P%-2d ", i + 1));
            for (int j = 0; j < m; j++) sb.append(j > 0 ? "  " : "").append(String.format("%3d", rows[i][j]));
            out.add(sb.toString());
        }
    }

    /** Full report. pid/req may be null (no request); note may be null. */
    public static String build(int[] total, int[][] alloc, int[][] max, Integer pid, int[] req, String note) {
        List<String> errs = BankersCore.validate(total, alloc, max);
        if (!errs.isEmpty()) {
            StringBuilder sb = new StringBuilder("INPUT ERROR(S):");
            for (String e : errs) sb.append("\n - ").append(e);
            return sb.toString();
        }
        String reqErr = BankersCore.validateRequest(total, alloc, pid, req);
        if (reqErr != null) return "INPUT ERROR(S):\n - " + reqErr;

        int m = total.length;
        int[][] need = BankersCore.computeNeed(alloc, max);
        int[] avail = BankersCore.available(total, alloc);
        List<String> lines = new ArrayList<>();
        lines.add("=".repeat(60));
        lines.add("BANKER'S ALGORITHM - DEADLOCK AVOIDANCE");
        lines.add("=".repeat(60));
        StringBuilder res = new StringBuilder();
        for (int j = 0; j < m; j++) res.append(j > 0 ? ", " : "").append((char) ('A' + j));
        lines.add("Given instances (Total) = " + BankersCore.vec(total) + "   (resources " + res + ")");
        if (note != null) lines.add(note);
        table(lines, "Allocation:", alloc, m);
        table(lines, "Max:", max, m);
        table(lines, "Need = Max - Allocation:", need, m);
        lines.add("Available = Total - column sums of Allocation = " + BankersCore.vec(avail));
        lines.add("");
        lines.add("SAFETY ALGORITHM (Work = Available, Finish = False)");
        lines.add("-".repeat(60));
        BankersCore.SafetyResult sr = BankersCore.safety(alloc, need, avail, lines);
        lines.add("");
        lines.add(sr.safe
                ? "RESULT: SAFE STATE. Safe sequence: < " + BankersCore.procList(sr.sequence, ", ") + " >"
                : "RESULT: UNSAFE STATE (no safe sequence exists; deadlock possible).");
        if (req != null) {
            lines.add("");
            lines.add("RESOURCE-REQUEST ALGORITHM");
            lines.add("-".repeat(60));
            String[] decision = BankersCore.requestCheck(total, alloc, max, pid, req, lines);
            lines.add("");
            lines.add("DECISION: " + decision[0] + "  (" + decision[1] + ")");
        }
        return String.join("\n", lines);
    }

    /** Reads a report and returns {kind, message} ("safe"/"unsafe"), or null. A request decision wins over the state result. */
    public static String[] outcome(String text) {
        String[] res = null, dec = null;
        for (String line : text.split("\\R")) {
            if (line.startsWith("RESULT: UNSAFE")) res = new String[]{"unsafe", "\u266A Uh-oh... UNSAFE state! Deadlock danger, be careful!"};
            else if (line.startsWith("RESULT: SAFE")) res = new String[]{"safe", "\u266A Yay~! SAFE state! A safe sequence was found, no deadlock!"};
            else if (line.startsWith("DECISION: GRANT")) dec = new String[]{"safe", "\u266A Request GRANTED~! The system stays safe!"};
            else if (line.startsWith("DECISION: WAIT")) dec = new String[]{"unsafe", "\u266A Request must WAIT... granting it would be unsafe!"};
            else if (line.startsWith("DECISION: ERROR")) dec = new String[]{"unsafe", "\u266A Error! That request is more than the process's Need!"};
        }
        return dec != null ? dec : res;
    }
}
