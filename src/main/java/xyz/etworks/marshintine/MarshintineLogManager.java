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
            fileStream = new PrintStream(new FileOutputStream(sessionLog.toFile(), true), true, StandardCharsets.UTF_8);

            PrintStream origOut = System.out;
            PrintStream origErr = System.err;

            System.setOut(new PrintStream(new TeeOutputStream(origOut, fileStream), true, StandardCharsets.UTF_8));
            System.setErr(new PrintStream(new TeeOutputStream(origErr, fileStream), true, StandardCharsets.UTF_8));

            Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
                writeCrashReport(thread.getName(), throwable);
            });

            System.out.println("[LOG] Marshintine log active -> " + sessionLog.toAbsolutePath());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void writeCrashReport(String threadName, Throwable t) {
        try {
            if (logDir == null) {
                logDir = pickLogDir();
                Files.createDirectories(logDir);
            }
            String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"));
            Path crashFile = logDir.resolve("crash_" + stamp + ".txt");

            StringWriter sw = new StringWriter();
            PrintWriter pw = new PrintWriter(sw);
            pw.println("====================================================");
            pw.println("MARSHINTINE CRASH REPORT");
            pw.println("Time:   " + LocalDateTime.now());
            pw.println("Thread: " + threadName);
            pw.println("====================================================");
            t.printStackTrace(pw);
            pw.flush();

            Files.writeString(crashFile, sw.toString(), StandardCharsets.UTF_8);
            System.err.println("[CRASH] Saved full crash report -> " + crashFile.toAbsolutePath());
        } catch (Exception ignored) {}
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