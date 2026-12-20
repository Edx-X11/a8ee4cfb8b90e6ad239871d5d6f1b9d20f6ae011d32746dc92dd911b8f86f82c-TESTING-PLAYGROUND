package xyz.etworks.marshlauncher;

import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;

public final class DiscordIpcBridge implements AutoCloseable {
    private RandomAccessFile pipe;

    public boolean connect(String clientId) {
        if (pipe != null) return true;
        if (clientId == null || clientId.isBlank()) return false;
        String os = System.getProperty("os.name", "").toLowerCase();
        for (int i = 0; i < 10; i++) {
            try {
                String path = os.contains("win")
                    ? "\\\\.\\pipe\\discord-ipc-" + i
                    : System.getenv().getOrDefault("XDG_RUNTIME_DIR", "/tmp") + "/discord-ipc-" + i;
                pipe = new RandomAccessFile(path, "rw");
                sendFrame(0, "{\"v\":1,\"client_id\":\"" + clientId + "\"}");
                readFrame();
                return true;
            } catch (Exception ignored) {
                close();
            }
        }
        return false;
    }

    public void setActivity(String details, String state) {
        if (pipe == null) return;
        try {
            long start = Instant.now().getEpochSecond();
            String payload = "{\"cmd\":\"SET_ACTIVITY\",\"args\":{\"pid\":" + ProcessHandle.current().pid() +
                ",\"activity\":{\"details\":\"" + escape(details) + "\",\"state\":\"" + escape(state) +
                "\",\"timestamps\":{\"start\":" + start + "}," +
                "\"assets\":{\"large_image\":\"marshintine_icon\",\"large_text\":\"Marshintine Alpha\"}}}," +
                "\"nonce\":\"" + UUID.randomUUID() + "\"}";
            sendFrame(1, payload);
            readFrame();
        } catch (Exception ignored) {
            close();
        }
    }

    private void sendFrame(int opcode, String json) throws Exception {
        byte[] data = json.getBytes(StandardCharsets.UTF_8);
        ByteBuffer header = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN);
        header.putInt(opcode);
        header.putInt(data.length);
        pipe.write(header.array());
        pipe.write(data);
    }

    private void readFrame() throws Exception {
        byte[] headerBytes = new byte[8];
        pipe.readFully(headerBytes);
        ByteBuffer header = ByteBuffer.wrap(headerBytes).order(ByteOrder.LITTLE_ENDIAN);
        header.getInt();
        int len = header.getInt();
        if (len > 0 && len < 65536) {
            byte[] body = new byte[len];
            pipe.readFully(body);
        }
    }

    private static String escape(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    @Override
    public void close() {
        if (pipe != null) {
            try { pipe.close(); } catch (Exception ignored) {}
            pipe = null;
        }
    }
}