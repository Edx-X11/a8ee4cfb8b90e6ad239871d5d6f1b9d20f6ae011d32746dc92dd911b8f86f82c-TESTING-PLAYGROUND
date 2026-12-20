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
    public final java.util.concurrent.ConcurrentLinkedQueue<int[]> pendingBlocks = new java.util.concurrent.ConcurrentLinkedQueue<>();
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

    public void sendBlock(int x, int y, int z, int id) {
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
                    PeerState p = peers.computeIfAbsent(name, PeerState::new);
                    p.x = in.readDouble(); p.y = in.readDouble(); p.z = in.readDouble();
                    p.yaw = in.readFloat(); p.pitch = in.readFloat();
                } else if (type == 2) {
                    pendingBlocks.add(new int[]{in.readInt(), in.readInt(), in.readInt(), in.readByte()});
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
                String s = new String(pkt.getData(), 0, pkt.getLength(), "UTF-8");
                if (s.startsWith("MARSHINTINE_LAN|")) {
                    String[] parts = s.split("\\|");
                    int port = Integer.parseInt(parts[1]);
                    String motd = parts.length > 2 ? parts[2] : "HIGHLAND LAN";
                    String ip = pkt.getAddress().getHostAddress();
                    discoveredServers.removeIf(e -> e.hostIp.equals(ip) && e.port == port);
                    discoveredServers.add(new LanServerEntry(motd, ip, port));
                }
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