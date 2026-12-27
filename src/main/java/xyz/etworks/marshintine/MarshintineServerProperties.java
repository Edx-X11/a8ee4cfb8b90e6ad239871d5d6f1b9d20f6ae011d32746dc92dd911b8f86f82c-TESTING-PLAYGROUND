package xyz.etworks.marshintine;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * Alpha v0.1.33: the dedicated server's settings file, {@code marshintine_server_properties.prop}, written in
 * RBIScript like the rest of the game's data:
 *
 * <pre>
 * game.server_properties({
 *     realm: "Server Realm",
 *     seed: "",
 *     port: 48320,
 *     max_players: 8,
 *     motd: "Welcome to the glen!",
 *     ...
 * })
 * </pre>
 *
 * Every key is optional: a value left out (or one that is out of range) keeps its default, so a broken file never
 * stops a server. Command-line flags given to {@code --server} override the file. {@link #writeDefault} writes a
 * commented file with every setting the first time a server starts.
 */
public final class MarshintineServerProperties {
    public static final String FILE_NAME = "marshintine_server_properties.prop";

    public String realm = "Server Realm", seed = "", motd = "Welcome to the Highlands!";
    public int port = MarshintineCoop.PORT, maxPlayers = MarshintineCoop.MAX_GUESTS, panelPort = MarshintineDedicatedServer.DEFAULT_PANEL_PORT;
    public int keepRadius = 12, autosaveMinutes = 5;
    /** v0.1.34: the world type of a new realm (a {@link MarshintinePresets} index) and the difficulty (0 peaceful..3 hard). */
    public int worldType = MarshintinePresets.DEFAULT, difficulty = 2;
    /** v0.1.34: a zip of the realm every this many minutes (0: off), keeping the newest {@code backupsKept}. */
    public int backupMinutes = 60, backupsKept = 5;
    public boolean open = false, panel = true, panelPublic = false, whitelist = false;
    public final List<String> whitelisted = new ArrayList<>();
    /** v0.1.167: operators (names or UUIDs): they may run /gamerule, /plugin, /config and op-only plugin commands in game. */
    public final List<String> ops = new ArrayList<>();
    /** v0.1.167: the server's name in lists and the panel; plugins on or off; updates; spawn protection; idle kick. */
    public String serverName = "A Marshintine Server", autoUpdate = "prompt", updateChannel = "release";
    public boolean plugins = true, logChat = true, rbijs = true, upnp = true, floodGuard = true;
    public int connectsPerMinute = 12, playersPerIp = 4, floodBanMinutes = 15;
    public int spawnProtection = 0, idleKickMinutes = 0, chatCooldownMs = 0, maxChatLength = 256;
    /** Problems found while reading (unknown keys, bad values); shown in the console at start. */
    public final List<String> warnings = new ArrayList<>();

    public static MarshintineServerProperties defaults() { return new MarshintineServerProperties(); }

    /** Reads a file (missing: defaults). */
    public static MarshintineServerProperties load(Path file) {
        MarshintineServerProperties p = defaults();
        if (file == null || !Files.isRegularFile(file)) return p;
        try { p.apply(Files.readString(file, StandardCharsets.UTF_8)); }
        catch (IOException | RuntimeException e) { p.warnings.add("could not read " + file.getFileName() + ": " + e.getMessage()); }
        return p;
    }

    /** Applies the RBIScript text of a properties file. */
    public void apply(String src) {
        Map<String, Object> m = parse(src, warnings);
        for (Map.Entry<String, Object> e : m.entrySet()) {
            String k = e.getKey(); Object v = e.getValue();
            switch (k) {
                case "realm" -> { String s = str(v) == null ? null : MarshintineCoop.clean(str(v)); if (s != null && !s.isBlank() && s.length() <= 48) realm = s.trim(); else warn(k, v); }
                case "seed" -> { String s = str(v); if (s != null && s.length() <= 64) seed = s.trim(); else warn(k, v); }
                case "motd" -> { String s = str(v); if (s != null && s.length() <= 120) motd = MarshintineCoop.clean(s); else warn(k, v); }   // v0.1.35: no line breaks or escapes into chat
                case "port" -> port = num(k, v, port, 1024, 65535);
                case "max_players" -> maxPlayers = num(k, v, maxPlayers, 1, 64);
                case "panel_port" -> panelPort = num(k, v, panelPort, 1024, 65535);
                case "view_distance", "keep_radius" -> keepRadius = num(k, v, keepRadius, 4, 32);
                case "autosave_minutes" -> autosaveMinutes = num(k, v, autosaveMinutes, 1, 120);
                case "backup_minutes" -> backupMinutes = num(k, v, backupMinutes, 0, 1440);
                case "backups_kept" -> backupsKept = num(k, v, backupsKept, 1, 100);
                case "world_type" -> { int t = worldTypeOf(str(v)); if (t >= 0) worldType = t; else warn(k, v); }
                case "difficulty" -> { int d = difficultyOf(v); if (d >= 0) difficulty = d; else warn(k, v); }
                case "open" -> open = bool(k, v, open);
                case "panel" -> panel = bool(k, v, panel);
                case "panel_public" -> panelPublic = bool(k, v, panelPublic);
                case "whitelist" -> whitelist = bool(k, v, whitelist);
                case "whitelisted" -> {
                    if (v instanceof List<?> l) { whitelisted.clear(); for (Object o : l) { String s = str(o); if (s != null && s.matches(NAME_OR_UUID)) whitelisted.add(s.toLowerCase(Locale.ROOT)); else warn(k, o); } }
                    else warn(k, v);
                }
                case "ops" -> {   // v0.1.167
                    if (v instanceof List<?> l) { ops.clear(); for (Object o : l) { String s = str(o); if (s != null && s.matches(NAME_OR_UUID)) ops.add(s.toLowerCase(Locale.ROOT)); else warn(k, o); } }
                    else warn(k, v);
                }
                case "server_name" -> { String s = str(v); if (s != null && !s.isBlank() && s.length() <= 48) serverName = MarshintineCoop.clean(s).trim(); else warn(k, v); }
                case "plugins" -> plugins = bool(k, v, plugins);
                case "upnp" -> upnp = bool(k, v, upnp);
                case "flood_protection" -> floodGuard = bool(k, v, floodGuard);
                case "connections_per_minute" -> connectsPerMinute = num(k, v, connectsPerMinute, 2, 600);
                case "players_per_ip" -> playersPerIp = num(k, v, playersPerIp, 1, 64);
                case "flood_ban_minutes" -> floodBanMinutes = num(k, v, floodBanMinutes, 1, 10080);
                case "rbijs" -> rbijs = bool(k, v, rbijs);
                case "log_chat" -> logChat = bool(k, v, logChat);
                case "auto_update" -> { String s = str(v) == null ? "" : str(v).trim().toLowerCase(Locale.ROOT); if (List.of("prompt", "download", "off").contains(s)) autoUpdate = s; else warn(k, v); }
                case "update_channel" -> { String s = str(v) == null ? "" : str(v).trim().toLowerCase(Locale.ROOT); if (List.of("release", "nightly").contains(s)) updateChannel = s; else warn(k, v); }
                case "spawn_protection" -> spawnProtection = num(k, v, spawnProtection, 0, 256);
                case "idle_kick_minutes" -> idleKickMinutes = num(k, v, idleKickMinutes, 0, 1440);
                case "chat_cooldown_ms" -> chatCooldownMs = num(k, v, chatCooldownMs, 0, 60000);
                case "max_chat_length" -> maxChatLength = num(k, v, maxChatLength, 16, 256);
                default -> warnings.add("unknown setting '" + k + "' (ignored)");
            }
        }
        if (panelPort == port) { warnings.add("panel_port equals port; the panel moves to " + (port + 1)); panelPort = port == 65535 ? port - 1 : port + 1; }
    }

    /** Command-line flags override the file: --realm, --seed, --port, --panel, --panel-public, --no-panel, --open, --max-players, --world-type, --difficulty. */
    public void override(String[] args) {
        for (int i = 0; i < args.length; i++) {
            String a = args[i], v = i + 1 < args.length ? args[i + 1] : null;
            switch (a) {
                case "--realm" -> { if (v != null) { realm = v.trim().isEmpty() ? realm : v.trim(); i++; } }
                case "--seed" -> { if (v != null) { seed = v; i++; } }
                case "--port" -> { if (v != null) { port = clampInt(v, port, 1, 65535); i++; } }
                case "--panel" -> { if (v != null && !v.startsWith("--")) { panelPort = clampInt(v, panelPort, 1, 65535); i++; } panel = true; }
                case "--panel-public" -> panelPublic = true;
                case "--no-panel" -> panel = false;
                case "--open" -> open = true;
                case "--max-players" -> { if (v != null) { maxPlayers = clampInt(v, maxPlayers, 1, 64); i++; } }
                case "--world-type" -> { if (v != null) { int t = worldTypeOf(v); if (t >= 0) worldType = t; i++; } }
                case "--difficulty" -> { if (v != null) { int d = difficultyOf(v); if (d >= 0) difficulty = d; i++; } }
                // v0.1.167 (used by the setup tools with --write-config)
                case "--server-name" -> { if (v != null) { String s = MarshintineCoop.clean(v).trim(); if (!s.isEmpty() && s.length() <= 48) serverName = s; i++; } }
                case "--motd" -> { if (v != null) { String s = MarshintineCoop.clean(v); if (s.length() <= 120) motd = s; i++; } }
                case "--whitelist" -> whitelist = true;
                case "--no-upnp" -> upnp = false;
                case "--upnp" -> upnp = true;
                case "--auto-update" -> { if (v != null) { String s = v.trim().toLowerCase(Locale.ROOT); if (List.of("prompt", "download", "off").contains(s)) autoUpdate = s; i++; } }
                case "--op" -> { if (v != null) { String s = v.trim().toLowerCase(Locale.ROOT); if (s.matches(NAME_OR_UUID) && !ops.contains(s)) ops.add(s); i++; } }
                default -> { }
            }
        }
    }

    /** The server's start options from these settings. */
    public MarshintineDedicatedServer.Options options() {
        return new MarshintineDedicatedServer.Options(realm, seed, port, panelPort, open, panelPublic, panel);
    }

    /** Where the file lives: {@code --config PATH}, else in the data folder (beside the realms). */
    public static Path location(String[] args, Path gameRoot) {
        for (int i = 0; i + 1 < args.length; i++) if ("--config".equals(args[i])) return Path.of(args[i + 1]);
        return gameRoot.resolve(FILE_NAME);
    }

    /** Writes a commented file holding these settings (used for the first start, and by `save` in the console). */
    public void write(Path file) throws IOException {
        List<String> l = new ArrayList<>();
        l.add("// " + FILE_NAME + " - settings for a Marshintine dedicated server (RBIScript)");
        l.add("//");
        l.add("// Any setting left out keeps its default. Flags given to --server override this file.");
        l.add("// Lines starting with // are comments. Strings use \"double quotes\".");
        l.add("");
        l.add("game.server_properties({");
        line(l, "realm: " + q(realm), "the realm (world) to host; made on first start");
        line(l, "seed: " + q(seed), "text or a number; empty for random (used only when the realm is new)");
        line(l, "port: " + port, "co-op port players connect to (TCP)");
        line(l, "max_players: " + maxPlayers, "1..64");
        line(l, "motd: " + q(motd), "sent to each player as they arrive");
        line(l, "open: " + open, "true: anyone may join as a visitor; false: the server profile's friends only");
        line(l, "whitelist: " + whitelist, "true: only the names below (and friends) may join");
        line(l, "whitelisted: [" + String.join(", ", whitelisted.stream().map(MarshintineServerProperties::q).toList()) + "]", "player names or UUIDs, e.g. [\"ailsa\", \"0f8c...-uuid\"]; UUIDs are safest (a name can change hands)");
        line(l, "ops: [" + String.join(", ", ops.stream().map(MarshintineServerProperties::q).toList()) + "]", "operators, names or UUIDs: may use /gamerule, /plugin, /config and op-only plugin commands in game");
        line(l, "view_distance: " + keepRadius, "chunks kept loaded round each player, 4..32");
        line(l, "world_type: " + q(MarshintinePresets.IDS[worldType]), "new realms only: default, superflat, skyblock, deep_cavern, amplified_crags");
        line(l, "difficulty: " + q(DIFFICULTIES[difficulty]), "peaceful, easy, normal or hard (players use it while they're here)");
        line(l, "autosave_minutes: " + autosaveMinutes, "1..120");
        line(l, "backup_minutes: " + backupMinutes, "a zip of the realm in backups/ this often; 0 = off");
        line(l, "backups_kept: " + backupsKept, "the newest this many are kept, 1..100");
        l.add("");
        l.add("    // ---- v0.1.167: server ----");
        line(l, "server_name: " + q(serverName), "shown in the panel and to joining players");
        line(l, "spawn_protection: " + spawnProtection, "blocks round the spawn only operators may change; 0 = off, up to 256");
        line(l, "idle_kick_minutes: " + idleKickMinutes, "players who don't move for this long are kicked; 0 = never");
        line(l, "chat_cooldown_ms: " + chatCooldownMs, "the shortest gap between one player's chat lines, 0..60000 (0: off; 8 lines in 4 s is always the limit)");
        line(l, "max_chat_length: " + maxChatLength, "the longest chat line, 16..256");
        line(l, "log_chat: " + logChat, "write chat to the console and log");
        line(l, "upnp: " + upnp, "ask the router to forward the port automatically (UPnP), and show the public address");
        l.add("");
        l.add("    // ---- flood protection (see the server guide: it can't stop a flood that fills your internet line) ----");
        line(l, "flood_protection: " + floodGuard, "limit connection and message floods; repeat offenders are banned for a while");
        line(l, "connections_per_minute: " + connectsPerMinute, "new connections one address may make in a minute, 2..600");
        line(l, "players_per_ip: " + playersPerIp, "players from one address at once (a family shares one), 1..64");
        line(l, "flood_ban_minutes: " + floodBanMinutes, "how long a flooding address is banned, 1..10080");
        l.add("");
        l.add("    // ---- plugins (plugins/, see plugins/README.txt) ----");
        line(l, "plugins: " + plugins, "load jar, RBIScript and RbiJS plugins");
        line(l, "rbijs: " + rbijs, "run RbiJS (JavaScript) plugins when the optional RbiJS module is installed (rbijs/)");
        l.add("");
        l.add("    // ---- updates ----");
        line(l, "auto_update: " + q(autoUpdate), "\"prompt\": tell the console and operators about a new version; \"download\": fetch it too (restart to apply); \"off\"");
        line(l, "update_channel: " + q(updateChannel), "\"release\", or \"nightly\" for nightly builds");
        l.add("");
        l.add("    // ---- web panel ----");
        line(l, "panel: " + panel, "the web control panel");
        line(l, "panel_port: " + panelPort, "its port (HTTPS, self-signed)");
        line(l, "panel_public: " + panelPublic, "false: only this machine can open the panel");
        l.add("})");
        MarshintineRegionStorage.writeAtomic(file, l);
    }

    static final String NAME_OR_UUID = "[A-Za-z0-9_]{1,16}|[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}";

    public static final String[] DIFFICULTIES = {"peaceful", "easy", "normal", "hard"};

    /** A world type by id or name ("skyblock", "Deep Cavern"), or -1. */
    public static int worldTypeOf(String s) {
        if (s == null) return -1;
        String t = s.trim().toLowerCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        if (t.equals("highlands") || t.equals("normal")) return MarshintinePresets.DEFAULT;
        if (t.equals("amplified")) return MarshintinePresets.AMPLIFIED;
        for (int i = 0; i < MarshintinePresets.IDS.length; i++) if (MarshintinePresets.IDS[i].equals(t) || MarshintinePresets.NAMES[i].replace(' ', '_').equalsIgnoreCase(t)) return i;
        return -1;
    }

    /** A difficulty by name or number 0..3, or -1. */
    public static int difficultyOf(Object v) {
        if (v instanceof Double d && d == Math.rint(d) && d >= 0 && d <= 3) return d.intValue();
        String s = v instanceof String x ? x.trim().toLowerCase(Locale.ROOT) : null;
        if (s == null) return -1;
        if (s.startsWith(":")) s = s.substring(1);
        for (int i = 0; i < DIFFICULTIES.length; i++) if (DIFFICULTIES[i].equals(s)) return i;
        if (s.matches("[0-3]")) return s.charAt(0) - '0';
        return -1;
    }

    /** One setting with its comment lined up in a column. */
    private static void line(List<String> l, String setting, String comment) {
        StringBuilder b = new StringBuilder("    ").append(setting).append(',');
        do b.append(' '); while (b.length() < 44);
        l.add(b.append("// ").append(comment).toString());
    }

    /** Writes the defaults if the file does not exist yet; returns true when it wrote one. */
    public static boolean writeDefault(Path file) {
        if (Files.exists(file)) return false;
        try { defaults().write(file); return true; } catch (IOException e) { return false; }
    }

    // ---- a small reader for the RBIScript subset these files use --------------------------------------------------
    /** Reads the map inside game.server_properties({ ... }) (or a bare { ... }). Values: strings, numbers, true/false, :symbols, [lists]. */
    static Map<String, Object> parse(String src, List<String> warnings) {
        String s = stripComments(src);
        int open = s.indexOf('{'), close = s.lastIndexOf('}');
        Map<String, Object> out = new LinkedHashMap<>();
        if (open < 0 || close <= open) { warnings.add("no { ... } block found"); return out; }
        Reader r = new Reader(s.substring(open + 1, close));
        while (true) {
            r.ws();
            if (r.end()) break;
            String key = r.ident();
            if (key == null) { warnings.add("could not read near: " + r.near()); r.skipTo(','); r.pos++; continue; }
            r.ws();
            if (!r.eat(':')) { warnings.add("expected ':' after " + key); r.skipTo(','); r.pos++; continue; }
            Object v = r.value();
            if (v == Reader.BAD) { warnings.add("bad value for " + key); r.skipTo(','); }
            else out.put(key, v);
            r.ws(); r.eat(',');
        }
        return out;
    }

    /** Removes // comments outside strings. */
    static String stripComments(String s) {
        StringBuilder b = new StringBuilder(); boolean str = false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '"' && (i == 0 || s.charAt(i - 1) != '\\')) str = !str;
            if (!str && c == '/' && i + 1 < s.length() && s.charAt(i + 1) == '/') { while (i < s.length() && s.charAt(i) != '\n') i++; b.append('\n'); continue; }
            b.append(c);
        }
        return b.toString();
    }

    static final class Reader {
        static final Object BAD = new Object();
        final String s; int pos;
        Reader(String s) { this.s = s; }
        boolean end() { return pos >= s.length(); }
        void ws() { while (pos < s.length() && Character.isWhitespace(s.charAt(pos))) pos++; }
        boolean eat(char c) { ws(); if (pos < s.length() && s.charAt(pos) == c) { pos++; return true; } return false; }
        void skipTo(char c) { while (pos < s.length() && s.charAt(pos) != c) pos++; }
        String near() { return s.substring(pos, Math.min(s.length(), pos + 20)).replace('\n', ' '); }
        String ident() { int a = pos; while (pos < s.length() && (Character.isLetterOrDigit(s.charAt(pos)) || s.charAt(pos) == '_')) pos++; return pos > a ? s.substring(a, pos) : null; }
        Object value() {
            ws();
            if (end()) return BAD;
            char c = s.charAt(pos);
            if (c == '"') {
                StringBuilder b = new StringBuilder(); pos++;
                while (pos < s.length() && s.charAt(pos) != '"') {
                    char d = s.charAt(pos++);
                    if (d == '\\' && pos < s.length()) { char e = s.charAt(pos++); b.append(e == 'n' ? '\n' : e); } else b.append(d);
                }
                if (pos >= s.length()) return BAD;
                pos++;
                return b.toString();
            }
            if (c == '[') {
                pos++; List<Object> l = new ArrayList<>();
                while (true) { ws(); if (eat(']')) return l; Object v = value(); if (v == BAD) return BAD; l.add(v); ws(); if (!eat(',')) { ws(); return eat(']') ? l : BAD; } }
            }
            if (c == ':') { pos++; String id = ident(); return id == null ? BAD : ":" + id; }
            int a = pos;
            while (pos < s.length() && "-+.0123456789eE".indexOf(s.charAt(pos)) >= 0) pos++;
            if (pos > a) { try { return Double.parseDouble(s.substring(a, pos)); } catch (NumberFormatException e) { return BAD; } }
            String id = ident();
            if ("true".equals(id)) return Boolean.TRUE;
            if ("false".equals(id)) return Boolean.FALSE;
            return BAD;
        }
    }

    // ---- helpers ----------------------------------------------------------------------------------------------------
    static String q(String s) { return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\""; }
    static String str(Object v) { return v instanceof String s && !s.startsWith(":") ? s : v instanceof Double d ? (d == Math.rint(d) ? String.valueOf(d.longValue()) : d.toString()) : null; }
    void warn(String k, Object v) { warnings.add("bad value for " + k + ": " + v + " (kept the default)"); }
    int num(String k, Object v, int def, int lo, int hi) {
        if (v instanceof Double d && d == Math.rint(d)) {
            if (d >= lo && d <= hi) return d.intValue();
            int c = (int) Math.max(lo, Math.min(hi, d));   // a whole number out of range is pulled into range, and said so
            warnings.add(k + ": " + d.longValue() + " is outside " + lo + ".." + hi + "; using " + c);
            return c;
        }
        warn(k, v); return def;
    }
    boolean bool(String k, Object v, boolean def) {
        if (v instanceof Boolean b) return b;
        if (v instanceof String s && (s.equals(":on") || s.equals(":yes"))) return true;
        if (v instanceof String s && (s.equals(":off") || s.equals(":no"))) return false;
        warn(k, v); return def;
    }
    static int clampInt(String s, int def, int lo, int hi) { try { int v = Integer.parseInt(s.trim()); return v < lo || v > hi ? def : v; } catch (NumberFormatException e) { return def; } }
}
