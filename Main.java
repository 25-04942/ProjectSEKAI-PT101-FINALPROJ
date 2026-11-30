import backend.BackendSelfTest;
import frontend.BankersGui;
import frontend.ConsoleCli;

import java.awt.GraphicsEnvironment;

/**
 * Main entry point for the Banker's Algorithm Simulator (Quadruple Baka Squad Edition).
 *
 * Run (Java 11+):
 *   javac Main.java
 *   java Main            -> Swing GUI (frontend.BankersGui)
 *   java Main --cli      -> Console menu (frontend.ConsoleCli)
 *   java Main --test     -> Backend test suite (backend.BackendSelfTest)
 */
public final class Main {

    private Main() {}

    public static void main(String[] args) {
        String mode = args.length > 0 ? args[0] : "";
        if (mode.equals("--test")) {
            BackendSelfTest.run();
        } else if (mode.equals("--cli") || GraphicsEnvironment.isHeadless()) {
            ConsoleCli.run();
        } else {
            BankersGui.launch();
        }
    }
}
