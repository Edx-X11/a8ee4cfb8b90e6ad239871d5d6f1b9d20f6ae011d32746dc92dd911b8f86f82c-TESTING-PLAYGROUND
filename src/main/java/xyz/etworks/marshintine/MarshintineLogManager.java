package xyz.etworks.marshintine;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class MarshintineLogManager {

    private static boolean initialized = false;
    private static Path logDir;
    private static PrintStream fileStream;

    /** Desktop/marshilogs when there is a Desktop folder (as before), else the data root's logs folder (v0.1.10). */
    static Path pickLogDir() {
        Path desk = Paths.get(System.getProperty("user.home", "."), "Desktop");
        return Files.isDirectory(desk) ? desk.resolve("marshilogs") : MarshintinePlatformPaths.logs(MarshintinePlatformPaths.active());
    }

    public static synchronized void init() {
        if (initialized) return;
        initialized = true;
        try {
            logDir = pickLogDir();
            Files.createDirectories(logDir);

            String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"));
            Path sessionLog = logDir.resolve("marshintine_" + stamp + ".log");
            fileStream = new PrintStream(new MarshintineQuietLog(new BufferedOutputStream(new FileOutputStream(sessionLog.toFile(), true), 1 << 16)), true, StandardCharsets.UTF_8);   /* v0.1.193 Fast Lane: written off the game thread */

            PrintStream origOut = System.out;
            PrintStream origErr = System.err;

            System.setOut(new PrintStream(new TeeOutputStream(origOut, fileStream), true, StandardCharsets.UTF_8));
            System.setErr(new PrintStream(new TeeOutputStream(origErr, fileStream), true, StandardCharsets.UTF_8));

            Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
                MarshintineQuietLog.flushCurrent();   /* v0.1.193 everything logged so far reaches the file first */
                writeCrashReport(thread.getName(), throwable);
            });

            System.out.println("[LOG] Marshintine log active -> " + sessionLog.toAbsolutePath());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /** v0.1.25: the quips at the top of a crash report, in the spirit of the old ones (all our own). */
    static final String[] QUIPS = {
            "Overloaded with Baa. Try again.", "How did you get here?", "The Coo ate the stack trace.",
            "Someone left the Void Gate open.", "It worked on my croft.", "A Mould Crawler got into the wiring.",
            "That wasn't meant to happen. Probably.", "The Warden says hello.", "Too much tablet, not enough memory.",
            "Ach, away and try that again.", "The loch is deeper than we thought.", "Hush. The veins are listening.",
            "Blame the sheep.", "Have you tried turning the Highlands off and on again?", "The haggis was not ready.",
            "Somebody divided by a sheep.", "The mist got in.", "We'll need a bigger kiln.", "Not again, Dougal.",
            "The bagpipes hit a note the computer couldn't."};

    /** Picks a quip from a seed (the crash time), so the report and a re-run agree. */
    static String quip(long seed) { return QUIPS[(int) Math.floorMod(seed * 0x9E3779B97F4A7C15L >>> 33, QUIPS.length)]; }

    /** The text of a crash report, laid out like the classic ones: a quip, the time, the description, the trace, then the details. */
    static String crashText(String threadName, Throwable t, LocalDateTime when, long seed) {
        StringWriter trace = new StringWriter();
        t.printStackTrace(new PrintWriter(trace));
        Runtime rt = Runtime.getRuntime();
        String realm = MarshintineGameApp.current != null && MarshintineGameApp.current.activeRealmName != null ? MarshintineGameApp.current.activeRealmName : "(none)";
        StringBuilder b = new StringBuilder();
        b.append("---- Marshintine Crash Report ----\n");
        b.append("// ").append(quip(seed)).append("\n\n");
        b.append("Time: ").append(when.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))).append("\n");
        b.append("Description: ").append(describe(t)).append("\n\n");
        b.append(trace).append("\n");
        b.append("A detailed walkthrough of the error, its code path and all known details is as follows:\n");
        b.append("---------------------------------------------------------------------------------------\n\n");
        b.append("-- Head --\n");
        b.append("Thread: ").append(threadName).append("\n\n");
        b.append("-- System Details --\n");
        b.append("Details:\n");
        b.append("\tMarshintine Version: ").append(MarshintineVersion.NAME).append("\n");
        b.append("\tRealm: ").append(realm).append("\n");
        b.append("\tOperating System: ").append(System.getProperty("os.name")).append(" (").append(System.getProperty("os.arch")).append(") version ").append(System.getProperty("os.version")).append("\n");
        b.append("\tJava Version: ").append(System.getProperty("java.version")).append(", ").append(System.getProperty("java.vendor")).append("\n");
        b.append("\tMemory: ").append(rt.freeMemory() / 1048576).append(" MB free of ").append(rt.totalMemory() / 1048576).append(" MB (up to ").append(rt.maxMemory() / 1048576).append(" MB)\n");
        b.append("\tCPUs: ").append(rt.availableProcessors()).append("\n");
        b.append("\tIs Modded: ").append(!MarshintineModCrates.mounted().isEmpty() ? "Probably, " + MarshintineModCrates.mounted().size() + " mod crate(s) loaded" : "No").append("\n");
        return b.toString();
    }

    static String describe(Throwable t) {
        String m = t.getMessage();
        String kind = t instanceof OutOfMemoryError ? "Ran out of memory" : t instanceof StackOverflowError ? "Went round in circles (stack overflow)"
                : t instanceof NullPointerException ? "Something wasn't there" : "Unexpected error";
        return kind + (m == null || m.isBlank() ? "" : ": " + m);
    }

    public static void writeCrashReport(String threadName, Throwable t) {
        try {
            if (logDir == null) logDir = pickLogDir();
            LocalDateTime now = LocalDateTime.now();
            String text = crashText(threadName, t, now, System.nanoTime());
            Path reports = logDir.resolve("crash-reports");
            Files.createDirectories(reports);
            Path crashFile = reports.resolve("crash-" + now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH.mm.ss")) + "-client.txt");
            Files.writeString(crashFile, text, StandardCharsets.UTF_8);
            System.err.println(text);
            System.err.println("#@!@# Game crashed! Crash report saved to: #@!@# " + crashFile.toAbsolutePath());
        } catch (Throwable ignored) {}
    }

    private static class TeeOutputStream extends OutputStream {
        private final OutputStream a;
        private final OutputStream b;

        TeeOutputStream(OutputStream a, OutputStream b) {
            this.a = a;
            this.b = b;
        }

        @Override
        public void write(int data) throws IOException {
            a.write(data);
            b.write(data);
        }

        @Override
        public void write(byte[] buf, int off, int len) throws IOException {
            a.write(buf, off, len);
            b.write(buf, off, len);
            b.flush();
        }

        @Override
        public void flush() throws IOException {
            a.flush();
            b.flush();
        }
    }
}