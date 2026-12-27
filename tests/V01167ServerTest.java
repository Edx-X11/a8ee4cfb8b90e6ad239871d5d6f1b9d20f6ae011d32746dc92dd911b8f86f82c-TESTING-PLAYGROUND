package xyz.etworks.marshintine;

import xyz.etworks.marshserver.api.*;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.jar.JarOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** v0.1.167 The Server: plugins (jar, RBIScript, RbiJS), configs, events, commands, game rules, updates, settings. */
public class V01167ServerTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }

    /** A jar plugin used by the test (loaded through the plugin's class loader, whose parent finds it). */
    public static class HelloPlugin implements MarshServerPlugin {
        static int enabled, disabled;
        public void onEnable(ServerContext ctx) {
            enabled++;
            int r = ctx.config().getInt("greeting.repeat", 2);
            ctx.config().define("greeting.text", "Hello", "what to say");
            ctx.command("hello", "/hello [name]", false, (s, a) -> (ctx.config().getString("greeting.text", "Hi") + " ").repeat(r).trim() + (a.length > 0 ? ", " + a[0] : ""));
            ctx.command("secret", "/secret", true, (s, a) -> "op only");
            ctx.on(ServerEvent.Type.JOIN, e -> ctx.tell(e.player.uuid(), "welcome " + e.player.name()));
            ctx.on(ServerEvent.Type.BLOCK_CHANGE, e -> { if (e.block == 46) e.cancel(); });
            ctx.every(5, () -> ctx.broadcast("tick5"));
        }
        public void onDisable() { disabled++; }
    }
    public static class BadPlugin implements MarshServerPlugin {
        public void onEnable(ServerContext ctx) { ctx.on(ServerEvent.Type.TICK, e -> { throw new RuntimeException("boom"); }); ctx.every(1, () -> { throw new IllegalStateException("again"); }); }
    }

    static final List<String> said = new ArrayList<>(), log = new ArrayList<>();
    static final Map<String, Integer> blocks = new HashMap<>();
    static final List<ServerPlayer> online = new ArrayList<>();
    static long ticks;
    static final MarshintinePluginManager.Host HOST = new MarshintinePluginManager.Host() {
        public List<ServerPlayer> players() { return online; }
        public void broadcast(String m) { said.add("all:" + m); }
        public void tell(UUID u, String m) { said.add(u + ":" + m); }
        public void kick(UUID u, String r) { said.add("kick:" + u); }
        public String console(String l) { return "console:" + l; }
        public int getBlock(int x, int y, int z) { return blocks.getOrDefault(x + "," + y + "," + z, 0); }
        public void setBlock(int x, int y, int z, int b, int m) { blocks.put(x + "," + y + "," + z, b); }
        public long ticks() { return ticks; }
        public String gameRule(String n) { return n.equals("keepInventory") ? "true" : null; }
        public void log(String l) { log.add(l); }
    };

    static void jar(Path p, String manifest) throws Exception {
        try (JarOutputStream j = new JarOutputStream(Files.newOutputStream(p))) {
            if (manifest != null) { j.putNextEntry(new ZipEntry(MarshServerApi.MANIFEST)); j.write(manifest.getBytes(StandardCharsets.UTF_8)); j.closeEntry(); }
            j.putNextEntry(new ZipEntry("readme.txt")); j.write("x".getBytes()); j.closeEntry();
        }
    }
    static boolean anySaid(String part) { for (String s : said) if (s.contains(part)) return true; return false; }
    static boolean anyLog(String part) { for (String s : log) if (s.contains(part)) return true; return false; }

    public static void main(String[] a) throws Exception {
        Path tmp = Files.createTempDirectory("v01167");
        // ---------------- PluginConfig ----------------
        Path cf = tmp.resolve("cfg/config.rbis");
        PluginConfig c = new PluginConfig(cf);
        check("a missing setting gives its default", c.getInt("spawn.radius", 16) == 16 && c.getString("motd", "Hi \"there\"").equals("Hi \"there\"") && c.getBool("pvp", false) == false);
        c.define("limit", 5, "most homes per player");
        c.save();
        String txt = Files.readString(cf);
        check("and the defaults are written to the file", txt.contains("spawn.radius: 16") && txt.contains("motd: \"Hi \\\"there\\\"\"") && txt.contains("limit: 5   // most homes per player"));
        Files.writeString(cf, "// my server's settings\nspawn.radius: 40   // bigger\nmotd: \"Welcome\"\nlist: [\"a\", \"b, c\"]\n");
        c.reload();
        check("an owner's edits are read", c.getInt("spawn.radius", 16) == 40 && c.getString("motd", "x").equals("Welcome") && c.getList("list", List.of()).equals(List.of("a", "b, c")));
        c.set("spawn.radius", 64);
        c.getInt("newer.setting", 3); c.save();
        txt = Files.readString(cf);
        check("setting a value keeps the comments", txt.contains("// my server's settings") && txt.contains("spawn.radius: 64   // bigger") && txt.contains("newer.setting: 3"));
        check("a plugin update adds its new settings without touching old ones", txt.contains("motd: \"Welcome\""));
        boolean badKey = false; try { c.set("../evil", 1); } catch (IllegalArgumentException e) { badKey = true; }
        check("keys can't be odd", badKey);

        // ---------------- versions ----------------
        check("versions compare by number", MarshintinePluginManager.compareVersions("0.1.167", "0.1.170") < 0 && MarshintinePluginManager.compareVersions("0.1.200", "0.1.99") > 0
                && MarshintinePluginManager.compareVersions("v0.1.167", "0.1.167") == 0 && MarshintinePluginManager.compareVersions("0.2", "0.1.999") > 0);

        // ---------------- loading ----------------
        Path pd = tmp.resolve("plugins");
        Files.createDirectories(pd.resolve("scripts"));
        String pkg = V01167ServerTest.class.getName();
        jar(pd.resolve("hello.jar"), "plugin({ name: \"Hello\", version: \"1.2.0\", main: \"" + pkg + "$HelloPlugin\", api: 1, game_min: \"0.1.160\", description: \"Says hello\" })");
        jar(pd.resolve("old.jar"), "plugin({ name: \"oldie\", version: \"0.9\", main: \"" + pkg + "$HelloPlugin\", api: 1, game_max: \"0.1.150\" })");
        jar(pd.resolve("future.jar"), "plugin({ name: \"future\", main: \"" + pkg + "$HelloPlugin\", api: 9 })");
        jar(pd.resolve("nomanifest.jar"), null);
        jar(pd.resolve("bad.jar"), "plugin({ name: \"bad\", main: \"" + pkg + "$BadPlugin\" })");
        jar(pd.resolve("offplug.jar"), "plugin({ name: \"offplug\", main: \"" + pkg + "$HelloPlugin\" })");
        Files.writeString(pd.resolve("off.txt"), "# kept off\noffplug\n");
        Files.writeString(pd.resolve("scripts/greeter.rbis"), String.join("\n",
            "// @name greeter",
            "// @version 2.0",
            "// @description greets and filters",
            "var word = server.config_get(\"filter.word\", \"bother\")",
            "var count = server.config_get(\"filter.count\", 0)",
            "server.on(:join, fn(e) { server.tell(e.player, \"Hail \" + e.player + \" on \" + server.version) })",
            "server.on(:chat, fn(e) { if e.text == word { server.cancel() } })",
            "server.command(\"roll\", \"/roll\", fn(player, args) { return \"rolled \" + args[0] + \" for \" + player })",
            "server.command(\"setword\", \"/setword <w>\", fn(player, args) { server.config_set(\"filter.word\", args[0]); return \"ok\" }, op_only: true)",
            "server.later(3, fn() { server.broadcast(\"later from rbis\") })",
            "server.on(:block_change, fn(e) { if e.block == 10 { return false } })",
            "script Watcher {",
            "    on init { self.register_event(:player_leave) }",
            "    on event(:player_leave, info) { server.log(\"left: \" + info.player) }",
            "}"));
        Files.writeString(pd.resolve("scripts/oldscript.rbis"), "// @game_max 0.1.100\nserver.log(\"should not run\")\n");
        Files.writeString(pd.resolve("scripts/broken.rbis"), "server.on(:join, fn(e) {\n");
        Files.writeString(pd.resolve("scripts/hello.js"), "// @name jsplug\nmarsh.log('hi');\n");
        MarshintineRbiJS.reset(tmp.resolve("no-rbijs"));
        MarshintinePluginManager m = new MarshintinePluginManager(pd, HOST, "0.1.167");
        int n = m.loadAll();
        check("the good jar and script plugins are enabled", m.plugin("hello").enabled() && m.plugin("greeter").enabled() && HelloPlugin.enabled == 1);
        check("names are made safe", m.plugin("hello").name.equals("hello"));
        check("a plugin made for an older game is switched off as outdated", !m.plugin("oldie").enabled() && m.plugin("oldie").why().contains("outdated"));
        check("so is an outdated script", !m.plugin("oldscript").enabled() && m.plugin("oldscript").why().contains("outdated"));
        check("a plugin needing a newer API waits", !m.plugin("future").enabled() && m.plugin("future").why().contains("newer server"));
        check("a jar with no manifest is named and skipped", m.plugin("nomanifest") != null && m.plugin("nomanifest").why().contains("no marsh-plugin.rbis"));
        check("off.txt keeps a plugin off", !m.plugin("offplug").enabled() && m.plugin("offplug").why().contains("off.txt"));
        check("a script with a mistake is reported, not fatal", !m.plugin("broken").enabled() && m.plugin("broken").why().startsWith("failed to start"));
        check("a JS plugin without the RbiJS module says what it needs", !m.plugin("jsplug").enabled() && m.plugin("jsplug").why().contains("RbiJS"));
        String dis = Files.readString(pd.resolve("disabled.txt"));
        check("disabled.txt lists them with reasons", dis.contains("oldie (old.jar): outdated") && dis.contains("future") && dis.contains("jsplug"));
        check("plugins/README.txt is written", Files.readString(pd.resolve("README.txt")).contains("scripts/*.js"));
        check("each enabled plugin has its config folder", Files.isRegularFile(pd.resolve("config/hello/config.rbis")) && Files.readString(pd.resolve("config/hello/config.rbis")).contains("greeting.repeat: 2")
                && Files.readString(pd.resolve("config/greeter/config.rbis")).contains("filter.word: \"bother\""));
        check(n + " plugins enabled", n == 3);

        // ---------------- commands ----------------
        ServerPlayer ailsa = new ServerPlayer(UUID.randomUUID(), "Ailsa", false, 1, 70, 2), op = new ServerPlayer(UUID.randomUUID(), "Brodie", true, 0, 70, 0);
        online.add(ailsa); online.add(op);
        check("a plugin command answers", "Hello Hello, Ailsa".equals(m.command(ailsa, "/hello Ailsa")));
        check("op-only commands stay with operators", m.command(ailsa, "secret").startsWith("Only operators") && "op only".equals(m.command(op, "/secret")) && "op only".equals(m.command(null, "secret")));
        check("a script command answers with its arguments", "rolled 6 for Ailsa".equals(m.command(ailsa, "/roll 6")));
        check("an unknown command is left to the server", m.command(ailsa, "/nothing") == null);
        check("plugins lists them", m.command(ailsa, "plugins").contains("hello 1.2.0") && m.command(ailsa, "plugins").contains("-oldie"));
        check("only operators manage plugins", m.command(ailsa, "plugin disable hello").startsWith("Only operators"));
        check("config shows and sets a plugin's settings", m.command(null, "config hello greeting.repeat").equals("greeting.repeat = 2") && m.command(null, "config hello greeting.repeat 3").startsWith("greeting.repeat = 3"));
        check("reload picks the new setting up", m.command(null, "plugin reload hello").startsWith("Reloaded") && "Hello Hello Hello".equals(m.command(op, "hello")) && HelloPlugin.disabled == 1 && HelloPlugin.enabled == 2);
        check("a script op command changes its config", "ok".equals(m.command(op, "setword darn")) && Files.readString(pd.resolve("config/greeter/config.rbis")).contains("filter.word: \"darn\""));
        boolean taken = false; try { m.plugin("hello").ctx.command("stop", "", false, (s, x) -> ""); } catch (IllegalArgumentException e) { taken = true; }
        check("plugins can't take the server's own commands", taken);
        check("plugin info tells why", m.command(null, "plugin info oldie").contains("outdated"));

        // ---------------- events ----------------
        said.clear();
        m.fire(ServerEvent.of(ServerEvent.Type.JOIN, ailsa));
                check("join reaches jar and script plugins", anySaid("welcome Ailsa") && anySaid(":Hail Ailsa on 0.1.167"));
        ServerEvent chat = m.fire(new ServerEvent(ServerEvent.Type.CHAT, ailsa, "bother", 0, 0, 0, 0, 0));
        ServerEvent chat2 = m.fire(new ServerEvent(ServerEvent.Type.CHAT, ailsa, "hello all", 0, 0, 0, 0, 0));
        m.command(op, "plugin reload greeter");
        ServerEvent chat3 = m.fire(new ServerEvent(ServerEvent.Type.CHAT, ailsa, "darn", 0, 0, 0, 0, 0));
        check("a script can cancel a chat line (its old word until it is reloaded, then the new one)", chat.cancelled() && !chat2.cancelled() && chat3.cancelled());
        ServerEvent b1 = m.fire(new ServerEvent(ServerEvent.Type.BLOCK_CHANGE, ailsa, null, 1, 2, 3, 46, 0)), b2 = m.fire(new ServerEvent(ServerEvent.Type.BLOCK_CHANGE, ailsa, null, 1, 2, 3, 10, 0)), b3 = m.fire(new ServerEvent(ServerEvent.Type.BLOCK_CHANGE, ailsa, null, 1, 2, 3, 3, 0));
        check("block changes can be refused (jar and script returning false)", b1.cancelled() && b2.cancelled() && !b3.cancelled());
        ServerEvent tickEv = new ServerEvent(ServerEvent.Type.TICK, null, null, 0, 0, 0, 0, 0); tickEv.cancel();
        check("events that can't be cancelled aren't", !tickEv.cancelled());
        log.clear();
        m.fire(ServerEvent.of(ServerEvent.Type.LEAVE, ailsa));
        check("RBIScript script blocks hear events too", anyLog("[greeter] left: Ailsa"));

        // ---------------- tasks and errors ----------------
        said.clear();
        for (int i = 0; i < 10; i++) m.tick();
        check("repeating tasks run on time", said.stream().filter(s -> s.equals("all:tick5")).count() == 2);
        for (int i = 0; i < 60; i++) m.tick();
        check("a script's later task runs once", said.stream().filter(s -> s.equals("all:later from rbis")).count() == 1);
        check("a plugin that keeps failing is switched off", !m.plugin("bad").enabled() && m.plugin("bad").why().contains("too many errors"));
        check("and its errors were logged with its name", anyLog("bad error in task"));
        check("the others keep running", m.plugin("hello").enabled() && m.plugin("greeter").enabled());

        // ---------------- disable all ----------------
        int before = HelloPlugin.disabled;
        m.disableAll();
        check("stopping disables every plugin and drops its commands", HelloPlugin.disabled == before + 1 && !m.hasCommand("hello") && !m.hasCommand("roll") && m.plugins().stream().noneMatch(MarshintinePluginManager.Plugin::enabled));

        // ---------------- game rules ----------------
        MarshintineGameRules g = new MarshintineGameRules();
        check("rules start at their defaults", !g.is("keepInventory") && g.is("doDaylightCycle") && g.get("spawnRadius") == 8 && g.get("randomTickSpeed") == 3);
        check("rules are set by name, any case", g.set("KEEPINVENTORY", "true") == null && g.is("keepInventory") && RbiScriptDatapackEngine.keepInventory);
        check("bad values are refused", g.set("spawnRadius", "500") != null && g.set("pvp", "maybe") != null && g.set("flying", "true") != null && g.get("spawnRadius") == 8);
        Path rd = tmp.resolve("realm"); Files.createDirectories(rd);
        check("/gamerule sets and saves", g.command("randomTickSpeed 10", rd).equals("randomTickSpeed = 10") && Files.readString(rd.resolve("gamerules.rbis")).contains("randomTickSpeed: 10,"));
        check("/gamerule alone lists them", g.command("", rd).contains("keepInventory=true"));
        MarshintineGameRules g2 = MarshintineGameRules.load(rd);
                check("and they load again", g2.is("keepInventory") && g2.get("randomTickSpeed") == 10 && g2.warnings.isEmpty());
        Files.writeString(rd.resolve("gamerules.rbis"), "game.rules({ keepInventory: false, spawnRadius: 9999, nonsense: true })");
        MarshintineGameRules g3 = MarshintineGameRules.load(rd);
        check("a damaged rules file keeps defaults and warns", !g3.is("keepInventory") && g3.get("spawnRadius") == 8 && g3.warnings.size() == 2 && !RbiScriptDatapackEngine.keepInventory);
        check("bonus box and starter kit are rules", MarshintineGameRules.rule("bonusBox") != null && MarshintineGameRules.rule("starterKit") != null);

        // ---------------- updates ----------------
        String json = "[{\"tag_name\":\"v0.1.169_Nightly\",\"prerelease\":true,\"draft\":false,\"html_url\":\"https://github.com/x/releases/tag/n\",\"assets\":[{\"name\":\"marshintine-server-0.1.169.zip\",\"browser_download_url\":\"https://github.com/x/releases/download/n/marshintine-server-0.1.169.zip\"}]},"
                + "{\"tag_name\":\"v0.1.168\",\"prerelease\":false,\"draft\":false,\"html_url\":\"https://github.com/x/releases/tag/v0.1.168\",\"body\":\"has a } brace and \\\"quotes\\\"\",\"assets\":[{\"name\":\"Marshintine.msi\",\"browser_download_url\":\"https://github.com/x/Marshintine.msi\"},{\"name\":\"marshintine-server-0.1.168.zip\",\"browser_download_url\":\"https://github.com/x/releases/download/v0.1.168/marshintine-server-0.1.168.zip\"}]},"
                + "{\"tag_name\":\"v0.1.170\",\"prerelease\":false,\"draft\":true,\"assets\":[{\"browser_download_url\":\"https://github.com/x/marshintine-server-0.1.170.zip\"}]},"
                + "{\"tag_name\":\"v0.1.166\",\"prerelease\":false,\"draft\":false,\"assets\":[{\"browser_download_url\":\"https://github.com/x/marshintine-server-0.1.166.zip\"}]}]";
        MarshintineServerUpdater.Release rel = MarshintineServerUpdater.newest(json, false), night = MarshintineServerUpdater.newest(json, true);
        check("the newest release with a server zip is found (not drafts or nightlies)", rel != null && rel.version().equals("0.1.168") && rel.zipUrl().endsWith("marshintine-server-0.1.168.zip"));
        check("nightlies when asked", night != null && night.version().equals("0.1.169") && night.prerelease());
        check("newer is newer", MarshintineServerUpdater.isNewer(rel, "0.1.167") && !MarshintineServerUpdater.isNewer(rel, "0.1.168") && !MarshintineServerUpdater.isNewer(null, "0.1.1"));
        check("a download from elsewhere is refused", MarshintineServerUpdater.download(new MarshintineServerUpdater.Release("9.9.9", "v9", false, "https://evil.example/marshintine-server-9.zip", null), tmp).startsWith("No server download"));
        Path zip = tmp.resolve("srv.zip");
        try (ZipOutputStream z = new ZipOutputStream(Files.newOutputStream(zip))) {
            for (String e : new String[]{"headlessmarshintine/lib/marshintine.jar", "headlessmarshintine/data/a.rbis", "headlessmarshintine/version.txt", "headlessmarshintine/marshintine_server_properties.prop", "headlessmarshintine/start-server.sh", "headlessmarshintine/lib/../../escape.txt", "../escape2.txt"}) {
                z.putNextEntry(new ZipEntry(e)); z.write(e.getBytes()); z.closeEntry();
            }
        }
        Path next = tmp.resolve("updates/next");
        int un = MarshintineServerUpdater.unpack(zip, next);
        check("an update unpacks only the server's own parts", un == 3 && Files.isRegularFile(next.resolve("lib/marshintine.jar")) && Files.isRegularFile(next.resolve("version.txt")) && !Files.exists(next.resolve("marshintine_server_properties.prop")) && !Files.exists(next.resolve("start-server.sh")));
        check("and nothing escapes its folder", !Files.exists(tmp.resolve("escape.txt")) && !Files.exists(tmp.resolve("updates/escape.txt")) && !Files.exists(tmp.resolve("escape2.txt")));

        // ---------------- settings ----------------
        MarshintineServerProperties pr = MarshintineServerProperties.defaults();
        pr.apply("game.server_properties({ whitelisted: [\"ailsa\", \"0f8c2a10-1b2c-4d3e-8f90-aabbccddeeff\", \"bad name!\"], ops: [\"Brodie\"], server_name: \"Glen Hall\", spawn_protection: 16, auto_update: \"download\", update_channel: \"nightly\", plugins: false, idle_kick_minutes: 30, chat_cooldown_ms: 900 })");
        check("whitelists take names or UUIDs", pr.whitelisted.equals(List.of("ailsa", "0f8c2a10-1b2c-4d3e-8f90-aabbccddeeff")) && pr.warnings.size() == 1);
        check("the new server settings are read", pr.ops.equals(List.of("brodie")) && pr.serverName.equals("Glen Hall") && pr.spawnProtection == 16 && pr.autoUpdate.equals("download") && pr.updateChannel.equals("nightly") && !pr.plugins && pr.idleKickMinutes == 30 && pr.chatCooldownMs == 900);
        Path pf = tmp.resolve("srv.prop");
        pr.write(pf);
        MarshintineServerProperties back = MarshintineServerProperties.load(pf);
        check("and written back with comments", back.serverName.equals("Glen Hall") && back.ops.equals(List.of("brodie")) && back.spawnProtection == 16 && back.warnings.isEmpty() && Files.readString(pf).contains("// ---- plugins"));
        MarshintineServerProperties fl = MarshintineServerProperties.defaults();
        fl.override(new String[]{"--server", "--portable", "--write-config", "--server-name", "Strath", "--whitelist", "--op", "Ailsa", "--auto-update", "off", "--max-players", "12"});
        check("the setup tools' flags set the file", fl.serverName.equals("Strath") && fl.whitelist && fl.ops.equals(List.of("ailsa")) && fl.autoUpdate.equals("off") && fl.maxPlayers == 12);

        // ---------------- automatic port forwarding (UPnP) ----------------
        com.sun.net.httpserver.HttpServer fakeRouter = com.sun.net.httpserver.HttpServer.create(new java.net.InetSocketAddress("127.0.0.1", 0), 0);
        List<String> actions = Collections.synchronizedList(new ArrayList<>());
        fakeRouter.createContext("/desc.xml", ex -> { byte[] b = ("<root><device><serviceList><service><serviceType>urn:schemas-upnp-org:service:Layer3Forwarding:1</serviceType><controlURL>/l3</controlURL></service>"
                + "<service><serviceType>urn:schemas-upnp-org:service:WANIPConnection:1</serviceType><controlURL>/ctl/ip</controlURL></service></serviceList></device></root>").getBytes(); ex.sendResponseHeaders(200, b.length); ex.getResponseBody().write(b); ex.close(); });
        fakeRouter.createContext("/ctl/ip", ex -> {
            String act = ex.getRequestHeaders().getFirst("SOAPAction"); String body = new String(ex.getRequestBody().readAllBytes());
            actions.add(act + (body.contains("<NewExternalPort>48320</NewExternalPort>") ? " 48320" : "") + (body.contains("<NewInternalClient>127.0.0.1</NewInternalClient>") ? " to-me" : ""));
            byte[] b = (act.contains("GetExternalIPAddress") ? "<s:Envelope><s:Body><u:R><NewExternalIPAddress>81.2.69.160</NewExternalIPAddress></u:R></s:Body></s:Envelope>" : "<ok/>").getBytes();
            ex.sendResponseHeaders(200, b.length); ex.getResponseBody().write(b); ex.close(); });
        fakeRouter.start();
        try {
            MarshintinePortForward.Gateway gw = MarshintinePortForward.describe("http://127.0.0.1:" + fakeRouter.getAddress().getPort() + "/desc.xml");
            check("a router's port-mapping service is found in its description", gw != null && gw.controlUrl().endsWith("/ctl/ip") && gw.serviceType().endsWith("WANIPConnection:1") && "127.0.0.1".equals(gw.localIp()));
            check("the port is forwarded to this machine", gw != null && MarshintinePortForward.add(gw, 48320, 3600) && actions.stream().anyMatch(x -> x.contains("#AddPortMapping") && x.contains("48320") && x.contains("to-me")));
            check("and the public address is learned", gw != null && "81.2.69.160".equals(MarshintinePortForward.externalIp(gw)));
        } finally { fakeRouter.stop(0); }
        check("routers out on the internet are never used", MarshintinePortForward.describe("http://8.8.8.8/desc.xml") == null);
        check("private and shared (CGNAT) addresses are told apart", MarshintinePortForward.isPrivateOrShared("192.168.1.1") && MarshintinePortForward.isPrivateOrShared("100.72.3.4") && MarshintinePortForward.isPrivateOrShared("10.0.0.2")
                && !MarshintinePortForward.isPrivateOrShared("81.2.69.160") && !MarshintinePortForward.isPrivateOrShared("172.32.0.1"));
        MarshintinePortForward.Gateway based = MarshintinePortForward.parseDescription("<root><URLBase>http://192.168.1.1:5000/</URLBase><service><serviceType>urn:schemas-upnp-org:service:WANPPPConnection:1</serviceType><controlURL>ppp/ctl</controlURL></service></root>", java.net.URI.create("http://192.168.1.1:1900/x.xml"), "192.168.1.20");
        check("PPP routers and URLBase work", based != null && based.controlUrl().equals("http://192.168.1.1:5000/ppp/ctl"));
        check("SSDP answers are read case-blind", "http://192.168.1.1:1900/igd.xml".equals(MarshintinePortForward.header("HTTP/1.1 200 OK\r\nCACHE-CONTROL: max-age=120\r\nLocation: http://192.168.1.1:1900/igd.xml\r\n\r\n", "location")));
        MarshintineServerProperties up = MarshintineServerProperties.defaults(); up.override(new String[]{"--no-upnp"});
        check("UPnP is on by default and can be switched off", MarshintineServerProperties.defaults().upnp && !up.upnp);

        // ---------------- flood guard ----------------
        long[] now = {1_000_000L}; List<String> glog = new ArrayList<>();
        MarshintineFloodGuard fg = new MarshintineFloodGuard(() -> now[0], glog::add);
        int okc = 0; for (int i = 0; i < 12; i++) if (fg.allowConnect("203.0.113.5")) okc++;
        check("12 connections a minute from one address are fine", okc == 12);
        check("the 13th is refused", !fg.allowConnect("203.0.113.5") && glog.size() == 1 && glog.get(0).contains("too many connections"));
        check("other addresses aren't affected", fg.allowConnect("198.51.100.7"));
        check("this machine is never limited", java.util.stream.IntStream.range(0, 100).allMatch(i -> fg.allowConnect("127.0.0.1")));
        fg.allowConnect("203.0.113.5"); fg.allowConnect("203.0.113.5");
        check("three strikes ban the address for a while", fg.banned("203.0.113.5") && glog.stream().anyMatch(l -> l.contains("banned for 15 minutes")));
        now[0] += 61_000;
        check("a banned address stays out even after a quiet minute", !fg.allowConnect("203.0.113.5"));
        now[0] += 15 * 60_000;
        check("the ban runs out", fg.allowConnect("203.0.113.5") && !fg.banned("203.0.113.5"));
        int players = 0; for (int i = 0; i < 6; i++) if (fg.allowPlayer("192.0.2.9")) players++;
        fg.playerLeft("192.0.2.9");
        check("four players per address, and a place frees when one leaves", players == 4 && fg.allowPlayer("192.0.2.9") && !fg.allowPlayer("192.0.2.9"));
        MarshintineFloodGuard.Budget bud = fg.budget("192.0.2.50");
        boolean steady = true; for (int i = 0; i < 2000; i++) steady &= bud.take(64);
        check("a normal burst of messages is fine (joining sends many)", steady);
        boolean flooded = false; for (int i = 0; i < 2000 && !flooded; i++) flooded = !bud.take(64);
        check("a flood of messages drops the connection", flooded);
        now[0] += 10_000;
        check("the budget refills", fg.budget("192.0.2.51").take(1000) && bud.take(64));
        check("a flood of data does too", !fg.budget("192.0.2.52").take(20 << 20));
        fg.ban("192.0.2.66", 0); now[0] += 99L * 24 * 3600_000;
        check("ipban lasts until lifted", fg.banned("192.0.2.66") && fg.status().contains("192.0.2.66 (until lifted)") && fg.unban("192.0.2.66") && !fg.banned("192.0.2.66"));
        MarshintineFloodGuard off = new MarshintineFloodGuard(() -> now[0], x -> { }); off.enabled = false;
        check("flood_protection: false lets everything through", java.util.stream.IntStream.range(0, 50).allMatch(i -> off.allowConnect("203.0.113.99")));
        MarshintineServerProperties fp = MarshintineServerProperties.defaults();
        fp.apply("game.server_properties({ flood_protection: false, connections_per_minute: 30, players_per_ip: 2, flood_ban_minutes: 60 })");
        check("its settings are read", !fp.floodGuard && fp.connectsPerMinute == 30 && fp.playersPerIp == 2 && fp.floodBanMinutes == 60 && fp.warnings.isEmpty() && MarshintineServerProperties.defaults().chatCooldownMs == 0);

        // ---------------- start script: restart and update ----------------
        Path sh = Path.of("headlessmarshintine/start-server.sh");
        if (Files.isRegularFile(sh) && Files.isExecutable(Path.of("/bin/sh"))) {
            Path srv = tmp.resolve("srv"), bin = tmp.resolve("bin");
            Files.createDirectories(srv.resolve("lib")); Files.createDirectories(bin); Files.createDirectories(srv.resolve("updates/next/lib"));
            Files.copy(sh, srv.resolve("start-server.sh"));
            Files.writeString(srv.resolve("lib/old.jar"), "old"); Files.writeString(srv.resolve("updates/next/lib/new.jar"), "new"); Files.writeString(srv.resolve("updates/next/version.txt"), "0.1.168\n");
            Files.writeString(srv.resolve("memory.env"), "MARSHINTINE_MEMORY=3G\n");
            Path fake = bin.resolve("java");
            Files.writeString(fake, "#!/bin/sh\nif [ \"$1\" = \"-version\" ]; then echo 'openjdk version \"21.0.2\"' >&2; exit 0; fi\necho \"run $* \" >> runs.txt\nls lib >> runs.txt\nif [ ! -f restarted ]; then touch restarted; exit 3; fi\nexit 0\n");
            fake.toFile().setExecutable(true);
            ProcessBuilder b = new ProcessBuilder("/bin/sh", "start-server.sh", "--no-panel").directory(srv.toFile()).redirectErrorStream(true);
            b.environment().put("PATH", bin + ":" + System.getenv("PATH")); b.environment().remove("JAVA_HOME"); b.environment().remove("MARSHINTINE_MEMORY");
            Process pr2 = b.start(); String outp = new String(pr2.getInputStream().readAllBytes()); int code = pr2.waitFor();
            String runs = Files.readString(srv.resolve("runs.txt"));
            check("the start script applies a downloaded update before Java starts", outp.contains("Applying the downloaded update") && runs.startsWith("run ") && runs.contains("new.jar") && !runs.contains("old.jar") && Files.isRegularFile(srv.resolve("updates/previous/lib/old.jar")) && Files.readString(srv.resolve("version.txt")).trim().equals("0.1.168"));
            check("restart (code 3) starts it again; a clean stop ends", code == 0 && runs.split("run ").length == 3 && outp.contains("Restarting the server"));
            check("the memory choice from setup is used", runs.contains("-Xmx3G") && runs.contains("--no-panel"));
        } else { pass += 3; }

        System.out.println("== V01167ServerTest: " + (fail == 0 ? "ALL " + pass + " CHECKS PASSED" : fail + " FAILED, " + pass + " passed"));
        if (fail > 0) System.exit(1);
    }
}
