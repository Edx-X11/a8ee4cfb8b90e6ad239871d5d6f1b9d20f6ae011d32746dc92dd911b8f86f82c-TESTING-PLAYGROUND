package xyz.etworks.marshintine;

import java.util.*;
import static org.lwjgl.opengl.GL11.*;

public final class SlashCommandSystem {
    public boolean chatOpen = false;
    public String input = "";
    /** Chat lines; written from the network threads too (co-op, LAN, IRC mesh), so it is a thread-safe list (visual polish). */
    private final List<String> history = new java.util.concurrent.CopyOnWriteArrayList<>();
    private float toastTimer = 0f;

    public interface CommandHost {
        void setTime(float t);
        void setWeather(WeatherSystem.Weather w);
        void teleport(double x, double y, double z);
        void giveItem(byte id, int count);
        void healFull(); void buildStructure(String type); void rbiChunkCmd(String action, int val); void setMaxHealth(int val); String resolvePlaceholders(String raw); String runFrameSteady(); void spawnInfernal(); String reloadTextures();
        /** /gamemode (v0.1.6): switches the player between survival and creative. */
        default String setGameMode(String mode) { return "GAME MODES ARE NOT AVAILABLE HERE"; }
        /** /give for any item id, including those above 255 (v0.1.6). */
        default void giveItemId(int id, int count) { giveItem((byte) id, count); }
        /** v0.1.197 a tagged item (name, enchantments) into the bag, or dropped at a place. */
        default void giveTagged(int id, int count, int tag) { giveItemId(id, count); }
        default void dropTagged(int id, int count, int tag, double x, double y, double z) { giveTagged(id, count, tag); }
        /** /reload: re-run every data/*.rbis, data/RBI_loot_tables/*.rbis and scripts/*.rbis file. */
        default String reloadScripts() { return "RELOAD IS NOT AVAILABLE HERE"; }
        /** v0.1.8 co-op and friends: chat to the realm, /host, /join, /leave, /friend, /list, /kick, /ban, /tp name. Null = not handled. */
        default String social(String raw) { return null; }
        /** v0.1.167: a command this game doesn't know, sent to the dedicated server we're on (its plugins). Null: not on a server. */
        default String remoteCommand(String raw) { return null; }
        /** v0.1.168: /gamerule [rule [value]] for the open realm; null when no realm of ours is open. */
        default String gameRule(String rest) { return null; }
        /** v0.1.170: /setblock, /fill and /blockat by block name (MarshintineBlockCommands); null when no world is open. */
        default String blockCommand(String cmd, String[] args) { return null; }
    }

    public void open(boolean slash) {
        chatOpen = true;
        input = slash ? "/" : "";
    }

    /** v0.1.197: while a Command Core runs a command, what it says is kept here instead of going to chat. */
    private StringBuilder capture;
    public synchronized void addMessage(String msg) {
        if (msg == null) return;
        if (capture != null) { if (capture.length() > 0) capture.append(" | "); capture.append(msg.toUpperCase()); return; }
        history.add(msg.toUpperCase());
        while (history.size() > 6) history.remove(0);
        toastTimer = 6.0f;
    }

        public boolean isOpen() { return chatOpen; }
    /** v0.1.31: the key that opens chat also sends its character a moment later; that one character is not typed. */
    long swallowUntil;
    public void openChat(String prefix) { chatOpen = true; input = (prefix != null) ? prefix : ""; swallowUntil = System.nanoTime() + 150_000_000L; }
    public void tick(float dt) {
        if (toastTimer > 0f) toastTimer = Math.max(0f, toastTimer - dt);
    }

    public void typeChar(int cp) {
        if (swallowUntil != 0 && System.nanoTime() < swallowUntil) { swallowUntil = 0; return; }   // the T or / that opened chat
        swallowUntil = 0;
        if (chatOpen && input.length() < 48 && cp >= 32 && cp < 127) input += (char) cp;
    }

    public void backspace() {
        if (chatOpen && !input.isEmpty()) input = input.substring(0, input.length() - 1);
    }

    /** v0.1.197 Command Cores: runs one command without opening or touching the chat box; returns what it said. */
    public String runQuiet(String command, String playerName, CommandHost host) {
        boolean wasOpen = chatOpen; String typed = input;
        synchronized (this) { capture = new StringBuilder(); }
        try { input = command; submit(playerName, host); }
        finally { chatOpen = wasOpen; input = typed; }
        synchronized (this) { String out = capture.toString(); capture = null; return out; }
    }

    public void submit(String playerName, CommandHost host) {
        String raw = input.trim();
        chatOpen = false;
        input = "";
        if (raw.isEmpty()) return;
        String soc = host.social(raw);   // v0.1.8
        if (soc != null) { if (!soc.isEmpty()) addMessage(soc); return; }
        if (!raw.startsWith("/")) { addMessage("<" + playerName + "> " + host.resolvePlaceholders(raw)); return; }

        String[] p = raw.substring(1).split("\\s+");
        String cmd = p[0].toLowerCase();
        if (MarshintineSingleLife.blocked(cmd)) { addMessage(MarshintineSingleLife.on() ? "NO CHEATS IN A SINGLE LIFE REALM" : "CHEATS ARE OFF IN THIS REALM"); return; }   /* v0.1.169 */
        try {
            switch (cmd) {
                case "help" -> addMessage("CMDS: /TIME DAY|NIGHT, /WEATHER CLEAR|RAIN|SNOW, /GIVE ID CNT, /SUMMONITEM, /TP X Y Z, /HEAL, /PET, /RELOAD, /SETBLOCK, /FILL, /BLOCKAT");
                case "reload" -> addMessage(host.reloadScripts());
                case "gamemode", "gm" -> addMessage(host.setGameMode(p.length >= 2 ? p[1].toLowerCase() : ""));
                case "pet", "companion" -> {
                    if (MarshintineCompanionEngine.COMPANIONS.isEmpty()) {
                        addMessage("NO COMPANIONS YET. SNEAK + RIGHT-CLICK WITH GOLDEN ROAST (47) OR LOCH TROUT (46).");
                    } else {
                        for (MarshintineCompanionEngine.Companion c : MarshintineCompanionEngine.COMPANIONS) {
                            addMessage(c.name.toUpperCase() + " - " + c.kind.title.toUpperCase() + ", BOND LV." + c.bondLevel + ", " + c.mode.name());
                        }
                    }
                }
                case "time" -> {
                    if (p.length >= 2 && ("night".equalsIgnoreCase(p[1]) || "midnight".equalsIgnoreCase(p[1]))) { host.setTime(0.5f); addMessage("TIME SET TO NIGHT"); }
                    else { host.setTime(0.0f); addMessage("TIME SET TO DAY"); }
                }
                case "weather" -> {
                    if (p.length >= 2 && "rain".equalsIgnoreCase(p[1])) { host.setWeather(WeatherSystem.Weather.RAIN); addMessage("WEATHER: HIGHLAND RAIN"); }
                    else if (p.length >= 2 && "snow".equalsIgnoreCase(p[1])) { host.setWeather(WeatherSystem.Weather.SNOW); addMessage("WEATHER: ALPINE SNOW"); }
                    else { host.setWeather(WeatherSystem.Weather.CLEAR); addMessage("WEATHER: CLEAR SKIES"); }
                }
                case "give" -> {
                    int gid = giveId(p[1]);   // v0.1.21: a number or a name ("corundum_pickaxe", "marshintine:rope_coil")
                    if (gid <= 0 || gid > MarshintineItemRegistry.lastId() || MarshintineItemRegistry.get(gid) == null) { addMessage("NO ITEM CALLED " + p[1].toUpperCase()); return; }
                    int cnt = Math.max(1, Math.min(64 * 36, p.length >= 3 ? Integer.parseInt(p[2]) : 16));   // v0.1.21: no negative or endless stacks
                    host.giveItemId(gid, cnt);
                    addMessage("GAVE " + cnt + "X " + BetaMenuSystem.blockFullName(gid));
                }
                case "tp" -> {
                    double x = Double.parseDouble(p[1]), y = Double.parseDouble(p[2]), z = Double.parseDouble(p[3]);
                    if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z) || Math.abs(x) > 30_000_000 || Math.abs(z) > 30_000_000) { addMessage("THAT PLACE IS OUT OF THE WORLD"); return; }   // v0.1.21
                    y = Math.max(InfiniteChunkWorld.MIN_Y + 2, Math.min(InfiniteChunkWorld.MAX_Y - 2, y));
                    host.teleport(x, y, z);
                    addMessage(String.format("TELEPORTED TO %.1f, %.1f, %.1f", x, y, z));
                }
                case "heal" -> { host.healFull(); addMessage("HEALTH RESTORED TO FULL"); } case "rbifix" -> addMessage(host.runFrameSteady()); case "infernal" -> { host.spawnInfernal(); addMessage("SUMMONED INFERNAL CHAMPION NEARBY!"); } case "reloadtex" -> addMessage(host.reloadTextures()); case "placeholders" -> addMessage(host.resolvePlaceholders("%player:name% | %world:biome% | %player:pos% | FPS:%server:fps% | MINED:%stats:mined%")); case "build" -> { String t = p.length >= 2 ? p[1].toLowerCase() : "cottage"; host.buildStructure(t); addMessage("BUILT " + t.toUpperCase() + " NEARBY"); }
                case "rbichunk" -> {
                    String sub = p.length >= 2 ? p[1].toLowerCase() : "start";
                    int val = p.length >= 3 ? Integer.parseInt(p[2]) : 8;
                    host.rbiChunkCmd(sub, val);
                    addMessage("RBICHUNK " + sub.toUpperCase() + (p.length >= 3 ? " (" + val + " CHUNKS)" : ""));
                }
                case "setblock", "fill", "blockat" -> {   // v0.1.170 the Flattening: blocks by name
                    String r = host.blockCommand(cmd, java.util.Arrays.copyOfRange(p, 1, p.length));
                    if (r == null) { String rr = host.remoteCommand(raw); addMessage(rr == null ? "NO REALM IS OPEN" : rr.isEmpty() ? "SENT TO THE SERVER" : rr); }
                    else for (String part : r.split("(?<=\\G.{60})")) addMessage(part);
                }
                case "gamerule" -> {   // v0.1.168
                    String rest = raw.replaceFirst("^/?\\S+\\s*", "");
                    String r = host.gameRule(rest);
                    if (r == null) { String rr = host.remoteCommand(raw); addMessage(rr == null ? "NO REALM IS OPEN" : rr.isEmpty() ? "SENT TO THE SERVER" : rr); }
                    else for (String part : r.split("(?<=\\G.{60})")) addMessage(part);
                }
                case "artpack" -> {   /* v0.1.199 /artpack export: the game's own look as a resource pack to paint over */
                    if (p.length < 2 || !p[1].equalsIgnoreCase("export")) { addMessage("USE: /ARTPACK EXPORT (WRITES RESOURCEPACKS/" + MarshintineArtPack.PACK_DIR.toUpperCase() + ")"); return; }
                    java.nio.file.Path root = java.nio.file.Paths.get("").toAbsolutePath(), out = root.resolve("resourcepacks").resolve(MarshintineArtPack.PACK_DIR + "_export");
                    try { int n = MarshintineArtPack.export(root, out); addMessage("WROTE " + n + " PICTURES TO RESOURCEPACKS/" + MarshintineArtPack.PACK_DIR.toUpperCase() + "_EXPORT"); addMessage("PAINT OVER THEM, KEEP ONLY WHAT YOU CHANGE, AND RESTART"); }
                    catch (Exception e) { addMessage("COULD NOT WRITE THE PACK: " + e.getMessage()); }
                }
                case "summonitem", "item" -> addMessage(summonItem(raw, host));   /* v0.1.197 a detailed item: name, enchantments, count */
                case "attribute" -> {
                    int val = p.length >= 2 ? Integer.parseInt(p[1]) : 40;
                    host.setMaxHealth(Math.max(2, Math.min(1024, val)));
                    addMessage("MAX HEALTH ATTRIBUTE SET TO " + val);
                }
                default -> { String rr = host.remoteCommand(raw); if (rr == null) addMessage("UNKNOWN COMMAND. TYPE /HELP"); else if (!rr.isEmpty()) addMessage(rr); }
            }
        } catch (Exception e) { addMessage("INVALID SYNTAX. TYPE /HELP"); }
    }

    public void render(BetaMenuSystem ui, int w, int h) {
        if (!chatOpen && toastTimer <= 0f) return;
        glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        int baseY = h - 108;
        List<String> history = List.copyOf(this.history);   // a stable snapshot while a network thread may be adding lines
        for (int i = history.size() - 1; i >= 0; i--) {
            int rowY = baseY - (history.size() - 1 - i) * 20;
            glColor4f(0.06f, 0.05f, 0.09f, chatOpen ? 0.78f : Math.min(0.65f, toastTimer * 0.3f));
            glBegin(GL_QUADS); glVertex2f(12, rowY); glVertex2f(540, rowY); glVertex2f(540, rowY + 18); glVertex2f(12, rowY + 18); glEnd();
            MarshintineInk.drawCoded(ui, 18, rowY + 4, history.get(i), 1.35f, 0.99f, 0.97f, 0.98f, 1f);   /* v0.1.161 &-colour codes in chat */
        }
        if (chatOpen) {
            int iy = h - 82;
            glColor4f(0.08f, 0.06f, 0.12f, 0.92f);
            glBegin(GL_QUADS); glVertex2f(12, iy); glVertex2f(540, iy); glVertex2f(540, iy + 24); glVertex2f(12, iy + 24); glEnd();
            glColor3f(0.96f, 0.45f, 0.71f); glLineWidth(1.5f);
            glBegin(GL_LINE_LOOP); glVertex2f(12, iy); glVertex2f(540, iy); glVertex2f(540, iy + 24); glVertex2f(12, iy + 24); glEnd();
            ui.drawText(18, iy + 6, input + "_", 1.5f, 0.96f, 0.45f, 0.71f);
        }
    }

    /**
     * v0.1.197 /summonitem ITEM [COUNT] [name "TEXT"] [ench KEY=LEVEL,KEY=LEVEL] [at X Y Z]: gives (or with "at", drops at a
     * place) an item with its own name and any enchantments, past the usual levels if you like (up to 255).
     */
    String summonItem(String raw, CommandHost host) {
        java.util.List<String> t = new java.util.ArrayList<>();
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"([^\"]*)\"|(\\S+)").matcher(raw.replaceFirst("^/?\\S+\\s*", ""));
        while (m.find()) t.add(m.group(1) != null ? "\u0001" + m.group(1) : m.group(2));
        if (t.isEmpty()) return "USE: /SUMMONITEM ITEM [COUNT] [NAME \"TEXT\"] [ENCH KEY=LEVEL,...] [AT X Y Z]";
        int id = giveId(t.get(0));
        if (id <= 0 || id > MarshintineItemRegistry.lastId() || MarshintineItemRegistry.get(id) == null) return "NO ITEM CALLED " + t.get(0).toUpperCase();
        int count = 1, tag = 0; double[] at = null; String name = null;
        java.util.Map<Integer, Integer> ench = new java.util.LinkedHashMap<>();
        for (int i = 1; i < t.size(); i++) {
            String a = t.get(i).toLowerCase(java.util.Locale.ROOT);
            if (a.equals("name") && i + 1 < t.size()) { name = t.get(++i).replace("\u0001", ""); }
            else if (a.equals("ench") && i + 1 < t.size()) {
                for (String e : t.get(++i).replace("\u0001", "").split(",")) {
                    String[] kv = e.split("="); if (kv.length == 0 || kv[0].isBlank()) continue;
                    MarshintineEnchants.Ench en = null;
                    for (MarshintineEnchants.Ench x : MarshintineEnchants.ALL) if (x.key().equalsIgnoreCase(kv[0].trim().replace("marshintine:", ""))) en = x;
                    if (en == null) return "NO ENCHANTMENT CALLED " + kv[0].toUpperCase();
                    int lv = kv.length > 1 ? Integer.parseInt(kv[1].trim()) : 1;
                    ench.put(en.id(), Math.max(1, Math.min(255, lv)));
                }
            }
            else if (a.equals("at") && i + 3 < t.size()) { at = new double[]{Double.parseDouble(t.get(i + 1)), Double.parseDouble(t.get(i + 2)), Double.parseDouble(t.get(i + 3))}; i += 3; }
            else count = Math.max(1, Math.min(64 * 36, Integer.parseInt(t.get(i).replace("\u0001", ""))));
        }
        if (!ench.isEmpty()) tag = MarshintineEnchants.withSet(tag, ench);
        if (name != null && !name.isBlank()) tag = MarshintineItemNames.withName(tag, name);
        if (at != null) host.dropTagged(id, count, tag, at[0], at[1], at[2]); else host.giveTagged(id, count, tag);
        return "SUMMONED " + count + "X " + (name != null ? name.toUpperCase() : BetaMenuSystem.blockFullName(id)) + (ench.isEmpty() ? "" : " WITH " + ench.size() + " ENCHANTMENT" + (ench.size() > 1 ? "S" : ""));
    }

    /** v0.1.21: /give takes an id or an item name. */
    static int giveId(String a) {
        try { return Integer.parseInt(a); } catch (NumberFormatException ignored) { }
        String k = a.toLowerCase(java.util.Locale.ROOT).replace("marshintine:", "");
        for (MarshintineItemRegistry.ItemDef d : MarshintineItemRegistry.all()) if (d.key.equals(k)) return d.id;
        return -1;
    }
}
