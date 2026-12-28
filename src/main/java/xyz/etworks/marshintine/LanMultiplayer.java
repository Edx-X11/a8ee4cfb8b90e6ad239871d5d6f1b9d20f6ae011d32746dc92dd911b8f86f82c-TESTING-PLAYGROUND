package xyz.etworks.marshintine;

import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

public final class LanMultiplayer {
    public static final class PeerState {
        public final String name;
        public double x, y, z;
        public float yaw, pitch;
        public PeerState(String name) { this.name = name; }
    }

    public static final class LanServerEntry {
        public final String motd, hostIp;
        public final int port;
        public long lastSeen;
        public LanServerEntry(String motd, String hostIp, int port) {
            this.motd = motd; this.hostIp = hostIp; this.port = port; this.lastSeen = System.currentTimeMillis();
        }
    }

    public final ConcurrentHashMap<String, PeerState> peers = new ConcurrentHashMap<>();
    static final int MAX_PEERS = 64, MAX_DISCOVERED = 32;
    public final java.util.concurrent.ConcurrentLinkedQueue<int[]> pendingBlocks = new java.util.concurrent.ConcurrentLinkedQueue<>();
    /** v0.1.78: block changes made this frame, sent with their states once the frame is done (see {@link #flushBlocks}). */
    private final java.util.LinkedHashMap<Long, int[]> outgoingBlocks = new java.util.LinkedHashMap<>();
    /** Where a block's state (its meta) is read when a change is sent. */
    public interface MetaSource { int meta(int x, int y, int z); }
    public void startLanScanner() {}
    public boolean joinHost(String hostIp) { return connectTo(hostIp, 25575) || connectTo(hostIp, 25576); }
    public void stop() { shutdown(); }
    public void sendMove(String name, double x, double y, double z, float yaw, float pitch, int held) { sendPose(name, x, y, z, yaw, pitch); }
    public final List<LanServerEntry> discoveredServers = new CopyOnWriteArrayList<>();
    private final List<DataOutputStream> clientOuts = new CopyOnWriteArrayList<>();
    private ServerSocket serverSocket;
    private Socket clientSocket;
    private DataOutputStream toHost;
    private volatile boolean running = true;
    private int activePort = 25575;

    public LanMultiplayer() {
        Thread disc = new Thread(this::listenDiscoveryLoop, "marshintine-lan-discovery");
        disc.setDaemon(true);
        disc.start();
    }

    public boolean isHosting() { return serverSocket != null && !serverSocket.isClosed(); }
    public boolean isConnected() { return isHosting() || (clientSocket != null && !clientSocket.isClosed()); }
    public int getActivePort() { return activePort; }

    public void startHosting(int port) {
        if (isHosting()) return;
        try {
            serverSocket = new ServerSocket(port);
            activePort = port;
        } catch (Exception e) {
            try {
                serverSocket = new ServerSocket(port + 1);
                activePort = port + 1;
            } catch (Exception ignored) { return; }
        }
        Thread acc = new Thread(() -> {
            while (running && isHosting()) {
                try {
                    Socket s = serverSocket.accept();
                    DataInputStream in = new DataInputStream(s.getInputStream());
                    DataOutputStream out = new DataOutputStream(s.getOutputStream());
                    clientOuts.add(out);
                    Thread reader = new Thread(() -> readStreamLoop(in), "marshintine-lan-peer");
                    reader.setDaemon(true);
                    reader.start();
                } catch (Exception ignored) {}
            }
        }, "marshintine-lan-accept");
        acc.setDaemon(true);
        acc.start();

        Thread bcast = new Thread(() -> {
            try (DatagramSocket ds = new DatagramSocket()) {
                ds.setBroadcast(true);
                while (running && isHosting()) {
                    byte[] msg = ("MARSHINTINE_LAN|" + activePort + "|HIGHLAND REALM").getBytes("UTF-8");
                    ds.send(new DatagramPacket(msg, msg.length, InetAddress.getByName("255.255.255.255"), 25576));
                    Thread.sleep(1500L);
                }
            } catch (Exception ignored) {}
        }, "marshintine-lan-broadcast");
        bcast.setDaemon(true);
        bcast.start();
    }

    public boolean connectTo(String host, int port) {
        try {
            closeClient();
            clientSocket = new Socket();
            clientSocket.connect(new InetSocketAddress(host, port), 1800);
            toHost = new DataOutputStream(clientSocket.getOutputStream());
            DataInputStream in = new DataInputStream(clientSocket.getInputStream());
            Thread reader = new Thread(() -> readStreamLoop(in), "marshintine-lan-client");
            reader.setDaemon(true);
            reader.start();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public void sendPose(String name, double x, double y, double z, float yaw, float pitch) {
        if (!isConnected()) return;
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            DataOutputStream dos = new DataOutputStream(baos);
            dos.writeByte(1); dos.writeUTF(name);
            dos.writeDouble(x); dos.writeDouble(y); dos.writeDouble(z);
            dos.writeFloat(yaw); dos.writeFloat(pitch);
            broadcastBytes(baos.toByteArray());
        } catch (Exception ignored) {}
    }

    /**
     * Queues a block change; {@link #flushBlocks} sends it with the block's state at the end of the frame. (Before v0.1.78
     * only the id went over the wire, so a door, stair, slab, crop, pumpkin or any stone-host block arrived on the other
     * side in its default state.)
     */
    public void sendBlock(int x, int y, int z, int id) {
        if (!isConnected()) return;
        synchronized (outgoingBlocks) {
            long k = ((long) (x & 0x1FFFFFF) << 39) | ((long) (z & 0x1FFFFFF) << 14) | ((y - InfiniteChunkWorld.MIN_Y) & 0x3FFF);   /* v0.1.175: every Y of the taller world (12 bits wrapped below -2048 and above 2047) */
            outgoingBlocks.remove(k);
            outgoingBlocks.put(k, new int[]{x, y, z, id});
            if (outgoingBlocks.size() > 4096) outgoingBlocks.remove(outgoingBlocks.keySet().iterator().next());
        }
    }

    /** Sends the frame's block changes, each with its current state (packet 3). */
    public void flushBlocks(MetaSource metas) {
        java.util.List<int[]> out;
        synchronized (outgoingBlocks) { if (outgoingBlocks.isEmpty()) return; out = new java.util.ArrayList<>(outgoingBlocks.values()); outgoingBlocks.clear(); }
        if (!isConnected()) return;
        for (int[] b : out) {
            int meta = metas == null ? 0 : metas.meta(b[0], b[1], b[2]);
            try {
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                DataOutputStream dos = new DataOutputStream(baos);
                if (b[3] > 255) { dos.writeByte(4); dos.writeInt(b[0]); dos.writeInt(b[1]); dos.writeInt(b[2]); dos.writeShort(b[3]); dos.writeShort(meta); }   // v0.1.170 a flattened block
                else { dos.writeByte(3); dos.writeInt(b[0]); dos.writeInt(b[1]); dos.writeInt(b[2]); dos.writeByte(b[3]); dos.writeShort(meta); }
                broadcastBytes(baos.toByteArray());
            } catch (Exception ignored) {}
        }
    }

    /** The old id-only packet (2); kept so this side still understands a peer that sends it. */
    void sendBlockIdOnly(int x, int y, int z, int id) {
        if (!isConnected()) return;
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            DataOutputStream dos = new DataOutputStream(baos);
            dos.writeByte(2); dos.writeInt(x); dos.writeInt(y); dos.writeInt(z); dos.writeByte(id);
            broadcastBytes(baos.toByteArray());
        } catch (Exception ignored) {}
    }

    private void broadcastBytes(byte[] pkt) {
        if (toHost != null) {
            try { synchronized (toHost) { toHost.write(pkt); toHost.flush(); } } catch (Exception ignored) {}
        }
        for (DataOutputStream out : clientOuts) {
            try { synchronized (out) { out.write(pkt); out.flush(); } } catch (Exception ignored) { clientOuts.remove(out); }
        }
    }

    private void readStreamLoop(DataInputStream in) {
        try {
            while (running) {
                int type = in.readUnsignedByte();
                if (type == 1) {
                    String name = in.readUTF();
                    double x = in.readDouble(), y = in.readDouble(), z = in.readDouble(); float yaw = in.readFloat(), pitch = in.readFloat();
                    if (name.length() > 32 || !Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z) || (!peers.containsKey(name) && peers.size() >= MAX_PEERS)) continue;   // audit: bounded, finite
                    PeerState p = peers.computeIfAbsent(name, PeerState::new);
                    p.x = x; p.y = y; p.z = z; p.yaw = yaw; p.pitch = pitch;
                } else if (type == 2) {
                    pendingBlocks.add(new int[]{in.readInt(), in.readInt(), in.readInt(), in.readByte()});
                } else if (type == 3) {   // v0.1.78: a block with its state
                    pendingBlocks.add(new int[]{in.readInt(), in.readInt(), in.readInt(), in.readByte(), in.readUnsignedShort()});
                } else if (type == 4) {   // v0.1.170: a flattened block (16-bit id) with its state
                    int x = in.readInt(), y = in.readInt(), z = in.readInt(), id = in.readUnsignedShort(), m = in.readUnsignedShort();
                    if (MarshintineFlatBlocks.isFlat(id)) pendingBlocks.add(new int[]{x, y, z, id, m});
                }
            }
        } catch (Exception ignored) {}
    }

    private void listenDiscoveryLoop() {
        try (DatagramSocket ds = new DatagramSocket(null)) {
            ds.setReuseAddress(true);
            ds.bind(new InetSocketAddress(25576));
            byte[] buf = new byte[256];
            while (running) {
                DatagramPacket pkt = new DatagramPacket(buf, buf.length);
                ds.receive(pkt);
                try {   // audit: one malformed broadcast must not stop discovery for the rest of the session
                    String s = new String(pkt.getData(), 0, pkt.getLength(), "UTF-8");
                    if (!s.startsWith("MARSHINTINE_LAN|")) continue;
                    String[] parts = s.split("\\|");
                    if (parts.length < 2) continue;
                    int port = Integer.parseInt(parts[1].trim());
                    if (port < 1 || port > 65535) continue;
                    String motd = parts.length > 2 ? parts[2] : "HIGHLAND LAN";
                    if (motd.length() > 48) motd = motd.substring(0, 48);
                    String ip = pkt.getAddress().getHostAddress();
                    discoveredServers.removeIf(e -> e.hostIp.equals(ip) && e.port == port);
                    if (discoveredServers.size() >= MAX_DISCOVERED) discoveredServers.remove(0);
                    discoveredServers.add(new LanServerEntry(motd, ip, port));
                } catch (RuntimeException bad) { /* ignore that packet */ }
            }
        } catch (Exception ignored) {}
    }

    private void closeClient() {
        try { if (clientSocket != null) clientSocket.close(); } catch (Exception ignored) {}
        clientSocket = null; toHost = null;
    }

    public void shutdown() {
        running = false;
        closeClient();
        try { if (serverSocket != null) serverSocket.close(); } catch (Exception ignored) {}
    }
}