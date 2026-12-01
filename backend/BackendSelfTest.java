package backend;

import java.util.ArrayList;
import java.util.Arrays;

/** Standalone backend test suite (run: java backend.BackendSelfTest or java Main --test). */
public final class BackendSelfTest {

    private int pass = 0, total = 0;

    private void check(String name, Object expected, Object actual) {
        total++;
        boolean ok = expected.toString().equals(actual.toString());
        if (ok) pass++;
        System.out.println(name + "\n  Expected: " + expected + "\n  Actual  : " + actual + "\n  " + (ok ? "PASS" : "FAIL") + "\n");
    }

    private static String seq(BankersCore.SafetyResult r) {
        return (r.safe ? "SAFE " : "UNSAFE ") + BankersCore.procList(r.sequence, ",");
    }

    private static String m(int[][] a) {
        return Arrays.deepToString(a);
    }

    private static double voiceSeconds(String kind) {
        double[] v = SoundEngine.loadSample(SoundEngine.findFile(kind));
        return v == null ? 0 : v.length / (double) SoundEngine.RATE;
    }

    public static void run() {
        BackendSelfTest suite = new BackendSelfTest();
        int[] t = BankersCore.parseVec(BankersCore.SAMPLE_TOTAL);
        int[][] a = BankersCore.parseMatrix(BankersCore.SAMPLE_ALLOC);
        int[][] mx = BankersCore.parseMatrix(BankersCore.SAMPLE_MAX);
        int[][] need = BankersCore.computeNeed(a, mx);
        int[] av = BankersCore.available(t, a);

        suite.check("TC1 Safe state - Available", "[3, 3, 2]", Arrays.toString(av));
        suite.check("TC1 Safe state - safe sequence", "SAFE P2,P4,P1,P3,P5", seq(BankersCore.safety(a, need, av, new ArrayList<>())));

        int[] t2 = {10};
        int[][] a2 = {{5}, {2}, {2}}, m2 = {{10}, {4}, {9}};
        suite.check("TC2 Unsafe state (Total 10, Available 1)", "UNSAFE ", seq(BankersCore.safety(a2, BankersCore.computeNeed(a2, m2), BankersCore.available(t2, a2), new ArrayList<>())));

        suite.check("TC3 P2 requests (1,0,2)", "GRANT", BankersCore.requestCheck(t, a, mx, 1, new int[]{1, 0, 2}, new ArrayList<>())[0]);
        int[][] after = new int[a.length][];
        for (int i = 0; i < a.length; i++) after[i] = a[i].clone();
        after[1] = new int[]{3, 0, 2};
        suite.check("TC4 P1 requests (0,2,0) after TC3", "WAIT", BankersCore.requestCheck(t, after, mx, 0, new int[]{0, 2, 0}, new ArrayList<>())[0]);
        suite.check("TC5 P2 requests (4,0,0) > Need", "ERROR", BankersCore.requestCheck(t, a, mx, 1, new int[]{4, 0, 0}, new ArrayList<>())[0]);
        suite.check("TC6 P5 requests (3,3,0) > Available", "WAIT", BankersCore.requestCheck(t, a, mx, 4, new int[]{3, 3, 0}, new ArrayList<>())[0]);
        suite.check("TC7 Allocation > Max rejected", true, !BankersCore.validate(new int[]{5}, new int[][]{{3}}, new int[][]{{2}}).isEmpty());

        suite.check("TC8 Max & Need given -> Allocation = Max - Need", m(a), m(BankersCore.computeAlloc(mx, need)));
        suite.check("TC9 Allocation & Need given -> Max = Allocation + Need", m(mx), m(BankersCore.computeMax(a, need)));

        suite.check("TC10 safe voice is longer than 1 s", true, voiceSeconds("safe") > 1.0);
        suite.check("TC10 unsafe voice is longer than 1 s", true, voiceSeconds("unsafe") > 1.0);
        suite.check("TC11 safe report -> safe", "safe", SimulationReport.outcome(SimulationReport.build(t, a, mx, null, null, null))[0]);
        suite.check("TC12 unsafe report -> unsafe", "unsafe", SimulationReport.outcome(SimulationReport.build(t2, a2, m2, null, null, null))[0]);
        suite.check("TC12 WAIT request -> unsafe", "unsafe", SimulationReport.outcome(SimulationReport.build(t, after, mx, 0, new int[]{0, 2, 0}, null))[0]);

        ExplanationEngine.Timeline plain = ExplanationEngine.build(t, a, mx, null, null, "Max & Allocation", "Need = Max - Allocation");
        ExplanationEngine.Timeline withReq = ExplanationEngine.build(t, a, mx, 1, new int[]{1, 0, 2}, "Max & Allocation", "Need = Max - Allocation");
        suite.check("TC13 voice track length == explanation length (samples)", Math.round(plain.total * SoundEngine.RATE), SoundEngine.neruTrack(plain).length / 2);
        suite.check("TC13 same for the longer explanation with a request", Math.round(withReq.total * SoundEngine.RATE), SoundEngine.neruTrack(withReq).length / 2);
        suite.check("TC14 longer explanation -> longer voice", true, withReq.total > plain.total);
        suite.check("TC15 explanation verdict is 'safe' for the sample", "safe", plain.kind);
        suite.check("TC15 explanation verdict is 'unsafe' for the unsafe case", "unsafe", ExplanationEngine.build(t2, a2, m2, null, null, "Max & Allocation", "").kind);

        System.out.println(suite.pass + "/" + suite.total + " test cases passed");
        if (suite.pass != suite.total) System.exit(1);
    }

    public static void main(String[] args) {
        run();
    }
}
