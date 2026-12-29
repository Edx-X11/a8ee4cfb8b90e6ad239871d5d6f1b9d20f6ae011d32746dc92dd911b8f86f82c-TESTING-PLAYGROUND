package xyz.etworks.marshintine;

import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;

/** v0.1.194 Named Wares: resource packs give items their own pictures by name or enchantment. */
public class V01194NamedWaresTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }

    public static void main(String[] args) throws Exception {
        var r = MarshintineNamedWares.parse("{ item: \"iron_broadsword\", name: \"Old Morag\", texture: \"old_morag.png\" }", "p");
        check("a rule parses", r != null && r.itemPattern().equals("iron_broadsword") && r.namePattern().equals("Old Morag") && r.texture().equals("old_morag.png"));
        check("comments, blanks and half rules are skipped", MarshintineNamedWares.parse("// hi", "p") == null && MarshintineNamedWares.parse("", "p") == null
                && MarshintineNamedWares.parse("{ item: \"x\", texture: \"a.png\" }", "p") == null && MarshintineNamedWares.parse("{ name: \"x\", texture: \"a.png\" }", "p") == null);
        check("pictures can't reach outside the pack", MarshintineNamedWares.parse("{ item: \"x\", name: \"y\", texture: \"../../evil.png\" }", "p") == null && MarshintineNamedWares.parse("{ item: \"x\", name: \"y\", texture: \"/etc/a.png\" }", "p") == null);
        var e = MarshintineNamedWares.parse("{ item: \"highland_shears\", enchanted: true, texture: \"s.png\" }", "p");
        check("enchanted rules", e != null && Boolean.TRUE.equals(e.enchanted()));
        check("wildcards", MarshintineNamedWares.glob("*_pickaxe", "iron_pickaxe") && !MarshintineNamedWares.glob("*_pickaxe", "iron_axe") && MarshintineNamedWares.glob("*Butcher*", "the butcher of glencoe"));
        check("colour codes don't count", "Gold Digger".equals(MarshintineNamedWares.plain("&6Gold  &lDigger")));
        List<MarshintineNamedWares.Rule> rules = new ArrayList<>();
        rules.add(r); rules.add(e);
        rules.add(MarshintineNamedWares.parse("{ item: \"*_pickaxe\", name: \"Gold Digger\", texture: \"g.png\" }", "p"));
        check("a named sword gets its picture", MarshintineNamedWares.match(rules, 268, "iron_broadsword", "&cold morag", false) == r);
        check("other names don't", MarshintineNamedWares.match(rules, 268, "iron_broadsword", "Wee Morag", false) == null && MarshintineNamedWares.match(rules, 268, "iron_broadsword", null, false) == null);
        check("enchanted shears only when enchanted", MarshintineNamedWares.match(rules, 79, "highland_shears", null, true) == e && MarshintineNamedWares.match(rules, 79, "highland_shears", null, false) == null);
        check("any pickaxe called Gold Digger", MarshintineNamedWares.match(rules, 108, "iron_pickaxe", "&6Gold Digger", true) != null);
        check("item numbers work too", MarshintineNamedWares.match(List.of(MarshintineNamedWares.parse("{ item: \"268\", name: \"A\", texture: \"a.png\" }", "p")), 268, "iron_broadsword", "a", false) != null);
        check("first rule wins", MarshintineNamedWares.match(List.of(r, MarshintineNamedWares.parse("{ item: \"iron_broadsword\", name: \"*\", texture: \"b.png\" }", "p")), 268, "iron_broadsword", "Old Morag", false) == r);
        check("pictures: square, 16 to 128", MarshintineNamedWares.pixels(new BufferedImage(16, 16, 2)) != null && MarshintineNamedWares.pixels(new BufferedImage(64, 64, 2))[0] == 64
                && MarshintineNamedWares.pixels(new BufferedImage(16, 32, 2)) == null && MarshintineNamedWares.pixels(new BufferedImage(8, 8, 2)) == null && MarshintineNamedWares.pixels(new BufferedImage(256, 256, 2)) == null);

        Path root = Files.createTempDirectory("wares"), pack = root.resolve("resourcepacks/a_pack/marshintine");
        Files.createDirectories(pack.resolve("wares"));
        Files.writeString(pack.resolve("wares.rbis"), "// my pack\n{ item: \"iron_broadsword\", name: \"Old Morag\", texture: \"old_morag.png\" }\n{ item: \"iron_axe\", name: \"Nope\", texture: \"missing.png\" }\n");
        javax.imageio.ImageIO.write(new BufferedImage(32, 32, 2), "png", pack.resolve("wares/old_morag.png").toFile());
        MarshintineNamedWares.load(root);
        check("a pack folder loads, rules without pictures are dropped", MarshintineNamedWares.rules().size() == 1 && MarshintineNamedWares.source.equals("a_pack"));
        MarshintineNamedWares.load(Files.createTempDirectory("none"));
        check("no packs, no rules", MarshintineNamedWares.rules().isEmpty());
        String menu = Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/BetaMenuSystem.java")), app = Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java"));
        check("drawn in slots and the hotbar, loaded at start", menu.contains("MarshintineNamedWares.slotIcon(this,") && app.contains("MarshintineNamedWares.slotIcon(menu,") && app.contains("MarshintineNamedWares.load(gameRoot);"));
        System.out.println("V01194NamedWaresTest: " + pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
        System.out.println("ALL V01194 NAMED WARES CHECKS PASSED");
        System.exit(0);
    }
}
