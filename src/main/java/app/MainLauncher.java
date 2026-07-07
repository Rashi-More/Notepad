package app;

/**
 * Standard non-Application wrapper to launch the JavaFX application.
 * Prevents module-path issues during execution.
 */
public class MainLauncher {
    public static void main(String[] args) {
        Main.main(args);
    }
}
