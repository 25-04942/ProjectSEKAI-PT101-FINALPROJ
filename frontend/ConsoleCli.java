package frontend;

import backend.BankersCore;
import backend.SimulationReport;
import backend.SoundEngine;

import java.util.Scanner;

/** Interactive console frontend for the Banker's Algorithm Simulator. */
public final class ConsoleCli {

    private ConsoleCli() {}

    private static void show(String text) {
        System.out.println(text);
        String[] o = SimulationReport.outcome(text);
        if (o != null) {
            System.out.println("\n" + o[1].replace("\u266A", "*"));
            SoundEngine.play(o[0]);
        }
    }

    public static void run() {
        Scanner in = new Scanner(System.in);
        int[] total = null;
        int[][] alloc = null, max = null;
        while (true) {
            System.out.println("\n====================================\nBANKER'S ALGORITHM SIMULATOR\n====================================");
            System.out.println("1. Enter data manually\n2. Load sample data\n3. Run Safety Algorithm\n4. Check a Resource Request\n5. Exit");
            System.out.print("Select: ");
            if (!in.hasNextLine()) return;
            String c = in.nextLine().trim();
            try {
                switch (c) {
                    case "1": {
                        System.out.print("Number of processes: ");
                        int n = Integer.parseInt(in.nextLine().trim());
                        System.out.print("Number of resource types: ");
                        int m = Integer.parseInt(in.nextLine().trim());
                        System.out.print("Given instances of each resource (" + m + " values): ");
                        total = BankersCore.parseVec(in.nextLine());
                        System.out.println("Which matrices do you have?\n 1. Max & Allocation (Need computed)\n 2. Max & Need (Allocation computed)\n 3. Allocation & Need (Max computed)");
                        System.out.print("Select 1-3: ");
                        String md = in.nextLine().trim();
                        String[] names = md.equals("1") ? new String[]{"Max", "Allocation"}
                                : md.equals("2") ? new String[]{"Max", "Need"} : new String[]{"Allocation", "Need"};
                        int[][][] g = new int[2][n][];
                        for (int k = 0; k < 2; k++) {
                            for (int i = 0; i < n; i++) {
                                System.out.print(names[k] + " P" + (i + 1) + ": ");
                                g[k][i] = BankersCore.parseVec(in.nextLine());
                            }
                        }
                        if (md.equals("1")) { max = g[0]; alloc = g[1]; }
                        else if (md.equals("2")) { max = g[0]; alloc = BankersCore.computeAlloc(max, g[1]); }
                        else { alloc = g[0]; max = BankersCore.computeMax(alloc, g[1]); }
                        break;
                    }
                    case "2":
                        total = BankersCore.parseVec(BankersCore.SAMPLE_TOTAL);
                        alloc = BankersCore.parseMatrix(BankersCore.SAMPLE_ALLOC);
                        max = BankersCore.parseMatrix(BankersCore.SAMPLE_MAX);
                        System.out.println("Sample loaded.");
                        break;
                    case "3":
                    case "4":
                        if (total == null) { System.out.println("Load or enter data first."); break; }
                        if (c.equals("3")) {
                            show(SimulationReport.build(total, alloc, max, null, null, null));
                        } else {
                            System.out.print("Requesting process number (1 = P1): ");
                            int pid = Integer.parseInt(in.nextLine().trim()) - 1;
                            System.out.print("Request vector: ");
                            int[] req = BankersCore.parseVec(in.nextLine());
                            show(SimulationReport.build(total, alloc, max, pid, req, null));
                        }
                        break;
                    case "5":
                        return;
                    default:
                        break;
                }
            } catch (NumberFormatException e) {
                System.out.println("Invalid input: please enter integers only.");
            }
        }
    }

    public static void main(String[] args) {
        run();
    }
}
