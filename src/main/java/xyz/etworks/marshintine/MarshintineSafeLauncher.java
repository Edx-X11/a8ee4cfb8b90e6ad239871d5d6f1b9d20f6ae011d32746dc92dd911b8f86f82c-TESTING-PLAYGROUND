package xyz.etworks.marshintine;

public class MarshintineSafeLauncher {
    public static void main(String[] args) {
        if (MarshintineDedicatedServer.wanted(args)) { MarshintineDedicatedServer.main(args); return; }   // headless realm server, no window
        MarshintineDataRoot.apply(args);   // v0.1.10: per-OS data folder (or --portable)
        MarshintineLogManager.init();
        try {
            System.out.println("[LAUNCHER] Starting Marshintine...");
            MarshintineGameApp.main(args);
            System.out.println("[LAUNCHER] MarshintineGameApp exited normally.");
        } catch (Throwable t) {
            System.err.println("[LAUNCHER ERROR] Unhandled exception:");
            t.printStackTrace();
            MarshintineLogManager.writeCrashReport(Thread.currentThread().getName(), t);
        }
    }
}