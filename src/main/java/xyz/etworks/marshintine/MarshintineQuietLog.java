package xyz.etworks.marshintine;

import java.io.*;
import java.util.concurrent.LinkedBlockingQueue;

/**
 * Alpha v0.1.193 Fast Lane: the log file is written from a quiet background thread, so a burst of log lines (a world
 * loading, a mod chattering) never makes a frame wait on the disk. Lines keep their order; the console copy stays
 * immediate. Everything still queued is written out on a crash or when the game closes (flushNow, and a shutdown hook).
 */
public final class MarshintineQuietLog extends OutputStream {
    private final OutputStream target;
    private final LinkedBlockingQueue<byte[]> queue = new LinkedBlockingQueue<>();
    private final Thread writer;
    private volatile boolean closed;
    private static volatile MarshintineQuietLog current;

    public MarshintineQuietLog(OutputStream target) {
        this.target = target;
        writer = new Thread(this::drainLoop, "marshintine-quiet-log");
        writer.setDaemon(true);
        writer.setPriority(Thread.MIN_PRIORITY);
        writer.start();
        current = this;
        try { Runtime.getRuntime().addShutdownHook(new Thread(this::flushNow, "marshintine-quiet-log-close")); } catch (IllegalStateException ignored) { }
    }

    @Override public void write(int b) { queue.offer(new byte[]{(byte) b}); }
    @Override public void write(byte[] b, int off, int len) { if (len > 0) { byte[] c = new byte[len]; System.arraycopy(b, off, c, 0, len); queue.offer(c); } }
    @Override public void flush() { /* the writer flushes on its own; flushNow forces it */ }
    @Override public void close() { closed = true; flushNow(); }

    private volatile boolean busy;
    private void drainLoop() {
        while (!closed) {
            try {
                byte[] first = queue.poll(200, java.util.concurrent.TimeUnit.MILLISECONDS);   // the only reader of the queue, so lines stay in order
                if (first == null) continue;
                busy = true;
                try { synchronized (target) { target.write(first); byte[] more; while ((more = queue.poll()) != null) target.write(more); target.flush(); } }
                finally { busy = false; }
            } catch (InterruptedException e) { return; } catch (IOException e) { /* a full disk must never stop the game */ }
        }
    }

    /** Waits (up to two seconds) until everything queued has been written, then flushes. */
    public void flushNow() {
        long until = System.currentTimeMillis() + 2000;
        if (!writer.isAlive()) { try { synchronized (target) { byte[] b; while ((b = queue.poll()) != null) target.write(b); target.flush(); } } catch (IOException ignored) { } return; }
        while ((!queue.isEmpty() || busy) && System.currentTimeMillis() < until) { try { Thread.sleep(2); } catch (InterruptedException e) { break; } }
        try { synchronized (target) { target.flush(); } } catch (IOException ignored) { }
    }
    /** How many writes are waiting (for tests). */
    public int pending() { return queue.size(); }
    /** Flushes the live log, if any (before a crash report). */
    public static void flushCurrent() { MarshintineQuietLog q = current; if (q != null) q.flushNow(); }
}
