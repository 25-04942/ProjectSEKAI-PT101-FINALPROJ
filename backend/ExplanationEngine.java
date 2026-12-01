package backend;

import java.util.ArrayList;
import java.util.List;

/** Narration timeline builder (text + exact character timing for voice synchronization). */
public final class ExplanationEngine {

    public static final double CPS = 42.0;          // characters spoken per second
    public static final double PAUSE_SAY = 0.30;    // silence after each spoken bubble
    public static final double CARD_HOLD = 0.25;    // short beat after a table/verdict card appears

    private ExplanationEngine() {}

    /** Semantic accent for a segment so the backend stays independent of UI colors. */
    public enum Tone { SPEECH, INFO, SAFE, UNSAFE, ERROR }

    /** One piece of the explanation: a spoken bubble (say) or a silent card (table / verdict). */
    public static final class Seg {
        public final boolean say;
        public final String title, text;
        public final Tone tone;
        public double start, end;                   // seconds from the start of the explanation
        public double[] t = new double[0];          // say only: time offset at which each character appears

        Seg(boolean say, String title, String text, Tone tone) {
            this.say = say;
            this.title = title;
            this.text = text;
            this.tone = tone;
        }
    }

    public static final class Timeline {
        public final List<Seg> segs = new ArrayList<>();
        public double total;                        // exact length of the explanation in seconds
        public String kind, message;                // "safe"/"unsafe" verdict for end sound and status bar

        public void say(String text) { segs.add(new Seg(true, null, text, Tone.SPEECH)); }
        public void card(String title, String text, Tone tone) { segs.add(new Seg(false, title, text, tone)); }
    }

    private static double charDur(char ch) {
        double d = 1.0 / CPS;
        switch (ch) {
            case ',': case ';': case ':': return d + 0.10;
            case '.': case '!': case '?': return d + 0.22;
            default: return d;
        }
    }

    /** Assigns every segment its start/end time. Text length decides how long the narration talks. */
    public static void layout(Timeline tl) {
        double t = 0;
        for (Seg s : tl.segs) {
            s.start = t;
            if (s.say) {
                s.t = new double[s.text.length()];
                double c = 0;
                for (int k = 0; k < s.text.length(); k++) {
                    s.t[k] = c;
                    c += charDur(s.text.charAt(k));
                }
                s.end = t + c;
                t = s.end + PAUSE_SAY;
            } else {
                s.end = t;
                t += CARD_HOLD;
            }
        }
        tl.total = t;
    }

    private static String v(int[] a) {
        StringBuilder sb = new StringBuilder("(");
        for (int i = 0; i < a.length; i++) sb.append(i > 0 ? ", " : "").append(a[i]);
        return sb.append(")").toString();
    }

    private static String pName(int i) { return "P" + (i + 1); }

    private static String row(int[] a) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < a.length; i++) sb.append(i > 0 ? " " : "").append(String.format("%2d", a[i]));
        return sb.toString();
    }

    private static String letters(int m) {
        StringBuilder sb = new StringBuilder();
        for (int j = 0; j < m; j++) sb.append(j > 0 ? " " : "").append(String.format("%2s", String.valueOf((char) ('A' + j))));
        return sb.toString();
    }

    /** Builds narration for the given problem. modeDesc/modeFormula describe which matrices the user typed. */
    public static Timeline build(int[] total, int[][] alloc, int[][] max, Integer pid, int[] req, String modeDesc, String modeFormula) {
        Timeline tl = new Timeline();
        List<String> errs = BankersCore.validate(total, alloc, max);
        String reqErr = BankersCore.validateRequest(total, alloc, pid, req);
        if (reqErr != null) errs.add(reqErr);
        if (!errs.isEmpty()) {
            tl.say("Ehh? Something is wrong with your input, so I can't explain anything yet. Fix these and try again.");
            StringBuilder sb = new StringBuilder();
            for (String e : errs) sb.append("- ").append(e).append("\n");
            tl.card("Input error(s)", sb.toString().trim(), Tone.ERROR);
            layout(tl);
            return tl;
        }

        int n = alloc.length, m = total.length;
        int[][] need = BankersCore.computeNeed(alloc, max);
        int[] avail = BankersCore.available(total, alloc);
        StringBuilder rn = new StringBuilder();
        for (int j = 0; j < m; j++) rn.append(j > 0 ? ", " : "").append((char) ('A' + j));

        tl.say("Hmph, fine, I'll explain it. The Banker's algorithm checks whether the system is in a safe state: can every process "
                + "finish if resources are handed out in the right order? You have " + n + " processes and " + m + " resource types (" + rn + ").");
        if (modeDesc != null && !modeDesc.equals("Max & Allocation")) {
            tl.say("You gave me " + modeDesc + ", so I worked out the missing matrix myself: " + modeFormula + ".");
        }

        int cw = 3 * m + 4;
        StringBuilder t = new StringBuilder();
        t.append(String.format("%-6s%-" + cw + "s%-" + cw + "s%-" + cw + "s%n", "", "Max", "Allocation", "Need"));
        t.append(String.format("%-6s%-" + cw + "s%-" + cw + "s%-" + cw + "s%n", "", letters(m), letters(m), letters(m)));
        for (int i = 0; i < n; i++) {
            t.append(String.format("%-6s%-" + cw + "s%-" + cw + "s%-" + cw + "s%n", pName(i), row(max[i]), row(alloc[i]), row(need[i])));
        }
        t.append("\nTotal = ").append(v(total)).append("   Available = ").append(v(avail));
        tl.card("Matrices (Need = Max \u2212 Allocation)", t.toString(), Tone.INFO);

        tl.say("Need is what each process may still ask for: Max minus Allocation. Available is Total minus everything already allocated, "
                + "which is " + v(avail) + ". That is our starting Work.");

        int[] work = avail.clone();
        boolean[] fin = new boolean[n];
        List<Integer> seq = new ArrayList<>();
        int step = 0;
        while (true) {
            int found = -1;
            List<String> skipped = new ArrayList<>();
            for (int i = 0; i < n && found < 0; i++) {
                if (fin[i]) continue;
                if (BankersCore.leq(need[i], work)) found = i;
                else skipped.add(pName(i) + " needs " + v(need[i]));
            }
            if (found < 0) break;
            step++;
            StringBuilder s = new StringBuilder("Step " + step + ". Work is " + v(work) + ". ");
            if (!skipped.isEmpty()) {
                s.append(skipped.get(0));
                if (skipped.size() > 1) s.append(", and ").append(skipped.get(1));
                if (skipped.size() > 2) s.append(", and others");
                s.append(", which is too much right now. ");
            }
            int[] nw = work.clone();
            for (int j = 0; j < m; j++) nw[j] += alloc[found][j];
            s.append(pName(found)).append(" needs ").append(v(need[found])).append(", and that fits! ").append(pName(found))
             .append(" finishes and gives back ").append(v(alloc[found])).append(". Work becomes ").append(v(nw)).append(".");
            tl.say(s.toString());
            work = nw;
            fin[found] = true;
            seq.add(found);
        }

        if (seq.size() < n) {
            List<String> left = new ArrayList<>();
            for (int i = 0; i < n; i++) if (!fin[i]) left.add(pName(i));
            tl.say("Work is " + v(work) + ", but " + String.join(", ", left) + " still need more than that. Nobody else can finish, "
                    + "so the leftover resources can never be freed.");
        }
        if (seq.size() == n) {
            String order = BankersCore.procList(seq, " \u2192 ");
            tl.say("All " + n + " processes can finish, so the state is SAFE! One safe order is " + order + ". Happy now?");
            tl.card("RESULT", "SAFE STATE\nSafe sequence: < " + BankersCore.procList(seq, ", ") + " >", Tone.SAFE);
            tl.kind = "safe";
            tl.message = "\u266A Yay~! SAFE state! A safe sequence was found, no deadlock!";
        } else {
            tl.say("No safe order exists, so the state is UNSAFE. If we keep handing out resources, deadlock could happen.");
            tl.card("RESULT", "UNSAFE STATE\nNo safe sequence exists.", Tone.UNSAFE);
            tl.kind = "unsafe";
            tl.message = "\u266A Uh-oh... UNSAFE state! Deadlock danger, be careful!";
        }

        if (req != null) {
            int p = pid;
            tl.say("Next, the request. " + pName(p) + " asks for " + v(req) + ".");
            BankersCore.RequestResult rr = BankersCore.evaluateRequest(total, alloc, max, p, req, new ArrayList<>());
            switch (rr.status) {
                case "ERROR":
                    tl.say("First check: the request must be within its Need " + v(need[p]) + ". It is not, so the process asked for more than it ever "
                            + "declared. That is an error!");
                    tl.card("DECISION", "ERROR\nRequest exceeds Need.", Tone.ERROR);
                    tl.kind = "unsafe";
                    tl.message = "\u266A Error! That request is more than the process's Need!";
                    break;
                case "GRANT":
                    tl.say("Both checks pass. I pretend to grant it: Available becomes " + v(rr.tentativeAvail) + ", " + pName(p) + " now holds "
                            + v(rr.tentativeAlloc) + " and its Need becomes " + v(rr.tentativeNeed) + ". Then I run the safety check again.");
                    tl.say("The tentative state is safe, with order " + BankersCore.procList(rr.safety.sequence, " \u2192 ") + ". So the answer is GRANT!");
                    tl.card("DECISION", "GRANT\nResulting state is safe.", Tone.SAFE);
                    tl.kind = "safe";
                    tl.message = "\u266A Request GRANTED~! The system stays safe!";
                    break;
                default: // WAIT
                    if (rr.safety == null) {
                        tl.say("The request fits its Need, but Available is only " + v(avail) + ", which is less than the request. The process must wait.");
                        tl.card("DECISION", "WAIT\nNot enough resources available.", Tone.UNSAFE);
                        tl.kind = "unsafe";
                        tl.message = "\u266A Request must WAIT... not enough resources right now!";
                    } else {
                        tl.say("Both checks pass. I pretend to grant it: Available becomes " + v(rr.tentativeAvail) + ", " + pName(p) + " now holds "
                                + v(rr.tentativeAlloc) + " and its Need becomes " + v(rr.tentativeNeed) + ". Then I run the safety check again.");
                        tl.say("The tentative state is unsafe. Granting it could lead to deadlock, so the request must wait and I roll it back.");
                        tl.card("DECISION", "WAIT\nGranting would lead to an unsafe state.", Tone.UNSAFE);
                        tl.kind = "unsafe";
                        tl.message = "\u266A Request must WAIT... granting it would be unsafe!";
                    }
                    break;
            }
        }
        layout(tl);
        return tl;
    }
}
