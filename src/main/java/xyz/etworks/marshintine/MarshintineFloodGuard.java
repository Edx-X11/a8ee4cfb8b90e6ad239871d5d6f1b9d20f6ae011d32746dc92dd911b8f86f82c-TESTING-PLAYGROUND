package xyz.etworks.marshintine;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

/**
 * Alpha v0.1.167: basic flood protection for a host (the dedicated server and co-op hosts). It stops what a single
 * machine can stop on its own:
 * <ul>
 * <li>connection floods: at most {@code connectsPerMinute} new connections a minute from one address;</li>
 * <li>too many players from one address at once ({@code playersPerIp});</li>
 * <li>message floods: each connection has a budget of messages and bytes that refills every second; going over
 *     drops the connection;</li>
 * <li>repeat offenders: {@code strikesToBan} strikes in ten minutes ban the address for {@code banMinutes}.</li>
 * </ul>
 * (Links that never finish joining are already capped and timed out by the co-op host.) A flood big enough to fill
 * the network line itself can only be stopped before it arrives, by the provider or a protection service: the
 * server guide explains the options.
 *
 * <p>Addresses on this machine (127.x, ::1) are never limited. Manual bans ({@code ipban}) last until lifted.
 */
public final class MarshintineFloodGuard {
    public volatile boolean enabled = true;
    public volatile int connectsPerMinute = 12, playersPerIp = 4, strikesToBan = 3, banMinutes = 15;
    /** Messages and bytes a connection may send: a burst, refilled at this many each second. */
    public volatile int msgBurst = 3000, msgPerSecond = 600;
    public volatile long bytesBurst = 16L << 20, bytesPerSecond = 4L << 20;

    final LongSupplier clock;
    final Consumer<String> log;
    private final Map<String, Deque<Long>> connects = new LinkedHashMap<>();
    private final Map<String, Deque<Long>> strikes = new LinkedHashMap<>();
    private final Map<String, Long> bannedUntil = new LinkedHashMap<>();
    private final Map<String, Integer> open = new LinkedHashMap<>();
    long refused, dropped;

    public MarshintineFloodGuard() { this(System::currentTimeMillis, m -> { }); }
    public MarshintineFloodGuard(LongSupplier clock, Consumer<String> log) { this.clock = clock; this.log = log; }

    static boolean local(String ip) { return ip == null || ip.startsWith("127.") || ip.equals("::1") || ip.equals("0:0:0:0:0:0:0:1"); }

    /** A new connection from this address: may it go on? */
    public synchronized boolean allowConnect(String ip) {
        if (local(ip)) return true;
        long now = clock.getAsLong();
        Long until = bannedUntil.get(ip);
        if (until != null) { if (until == Long.MAX_VALUE || until > now) { refused++; return false; } bannedUntil.remove(ip); }
        if (!enabled) return true;
        Deque<Long> q = connects.computeIfAbsent(ip, k -> new ArrayDeque<>());
        while (!q.isEmpty() && now - q.peekFirst() > 60_000) q.pollFirst();
        q.addLast(now);
        if (q.size() > connectsPerMinute) { refused++; strike(ip, "too many connections (" + q.size() + " in a minute)"); return false; }
        trim(now);
        return true;
    }

    /** A player from this address finished joining: may they stay? */
    public synchronized boolean allowPlayer(String ip) {
        if (local(ip) || !enabled) { open.merge(String.valueOf(ip), 1, Integer::sum); return true; }
        int n = open.getOrDefault(ip, 0);
        if (n >= playersPerIp) { refused++; return false; }
        open.put(ip, n + 1);
        return true;
    }

    public synchronized void playerLeft(String ip) {
        String k = String.valueOf(ip);
        int n = open.getOrDefault(k, 0) - 1;
        if (n <= 0) open.remove(k); else open.put(k, n);
    }

    /** One connection's message budget. */
    public final class Budget {
        final String ip;
        double msgs = msgBurst, bytes = bytesBurst;
        long last = clock.getAsLong();
        Budget(String ip) { this.ip = ip; }
        /** A message of this many bytes arrived: false means drop the connection. */
        public boolean take(int size) {
            if (!enabled || local(ip)) return true;
            long now = clock.getAsLong();
            double dt = Math.max(0, now - last) / 1000.0; last = now;
            msgs = Math.min(msgBurst, msgs + dt * msgPerSecond);
            bytes = Math.min(bytesBurst, bytes + dt * bytesPerSecond);
            msgs -= 1; bytes -= size;
            if (msgs >= 0 && bytes >= 0) return true;
            synchronized (MarshintineFloodGuard.this) { dropped++; strike(ip, msgs < 0 ? "sending messages too fast" : "sending too much data"); }
            return false;
        }
    }

    public Budget budget(String ip) { return new Budget(ip); }

    /** Records a strike; enough of them ban the address for a while. */
    synchronized void strike(String ip, String why) {
        long now = clock.getAsLong();
        Deque<Long> q = strikes.computeIfAbsent(ip, k -> new ArrayDeque<>());
        while (!q.isEmpty() && now - q.peekFirst() > 600_000) q.pollFirst();
        q.addLast(now);
        if (q.size() >= strikesToBan && !bannedUntil.containsKey(ip)) {
            bannedUntil.put(ip, now + banMinutes * 60_000L);
            log.accept("Flood guard: " + ip + " is banned for " + banMinutes + " minutes (" + why + ")");
            q.clear();
        } else if (q.size() == 1) log.accept("Flood guard: refused " + ip + " (" + why + ")");
    }

    /** ipban: until lifted (minutes 0) or for a while. */
    public synchronized void ban(String ip, int minutes) { bannedUntil.put(ip, minutes <= 0 ? Long.MAX_VALUE : clock.getAsLong() + minutes * 60_000L); }
    public synchronized boolean unban(String ip) { strikes.remove(ip); connects.remove(ip); return bannedUntil.remove(ip) != null; }
    public synchronized boolean banned(String ip) { Long u = bannedUntil.get(ip); return u != null && (u == Long.MAX_VALUE || u > clock.getAsLong()); }
    public synchronized Map<String, Long> bans() { trim(clock.getAsLong()); return new LinkedHashMap<>(bannedUntil); }

    /** A line for the console's {@code guard} command. */
    public synchronized String status() {
        long now = clock.getAsLong(); trim(now);
        StringBuilder b = new StringBuilder("Flood guard " + (enabled ? "on" : "off") + ": " + connectsPerMinute + " connections a minute and " + playersPerIp + " players per address; "
                + refused + " connections refused, " + dropped + " floods dropped. Banned: ");
        if (bannedUntil.isEmpty()) b.append("none");
        else { boolean first = true; for (Map.Entry<String, Long> e : bannedUntil.entrySet()) { b.append(first ? "" : ", ").append(e.getKey()).append(e.getValue() == Long.MAX_VALUE ? " (until lifted)" : " (" + Math.max(1, (e.getValue() - now) / 60_000) + " min)"); first = false; } }
        return b.toString();
    }

    private void trim(long now) {
        bannedUntil.values().removeIf(u -> u != Long.MAX_VALUE && u <= now);
        if (connects.size() > 4096) connects.entrySet().removeIf(e -> e.getValue().isEmpty() || now - e.getValue().peekLast() > 60_000);
        if (strikes.size() > 4096) strikes.entrySet().removeIf(e -> e.getValue().isEmpty() || now - e.getValue().peekLast() > 600_000);
    }
}
