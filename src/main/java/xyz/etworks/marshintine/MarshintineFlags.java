package xyz.etworks.marshintine;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * v0.1.153 ready-made banner designs for the loom's flag pages: country flags, pride flags, Scottish and Celtic flags,
 * and the flags of Marshintine's own realms and clans. They are built from the banner patterns, so a flag with a
 * detailed emblem is shown simplified (its colours and shapes, the emblem as a simple charge). Players make their own
 * designs at the loom as well; a pack can add more flags in data/banner_flags.txt, one per line:
 * {@code category|key|NAME|base|pattern:colour|...}.
 */
public final class MarshintineFlags {
    private MarshintineFlags() {}

    public static final String[] CATEGORIES = {"COUNTRIES", "PRIDE", "SCOTTISH AND CELTIC", "REALMS OF MARSHINTINE"};
    public record Flag(int category, String key, String name, String line) {
        public MarshintineBanners.Design design() { return MarshintineBanners.Design.parse(line); }
    }
    public static final List<Flag> ALL = new ArrayList<>();

    static void f(int cat, String key, String name, String base, String... layers) {
        StringBuilder b = new StringBuilder(base);
        for (String l : layers) b.append('|').append(l);
        ALL.add(new Flag(cat, key, name, b.toString()));
    }
    // shorthand for the common shapes
    static String[] h3(String a, String b, String c) { return new String[]{"thirds_h_top:" + a, "thirds_h_bottom:" + c}; }
    static String[] v3(String a, String b, String c) { return new String[]{"thirds_v_left:" + a, "thirds_v_right:" + c}; }
    static void hTri(String key, String name, String a, String b, String c, String... extra) { f(0, key, name, b, cat(h3(a, b, c), extra)); }
    static void vTri(String key, String name, String a, String b, String c, String... extra) { f(0, key, name, b, cat(v3(a, b, c), extra)); }
    static void bands(int cat, String key, String name, String... cols) {
        String[] l = new String[cols.length - 1];
        for (int i = 1; i < cols.length; i++) l[i - 1] = "bands_" + cols.length + "_" + i + ":" + cols[i];
        f(cat, key, name, cols[0], l);
    }
    static String[] cat(String[] a, String[] b) { String[] r = new String[a.length + b.length]; System.arraycopy(a, 0, r, 0, a.length); System.arraycopy(b, 0, r, a.length, b.length); return r; }

    static {
        // ---- countries (bands run top to bottom on the hanging cloth, as banner flags do) ----
        hTri("germany", "GERMANY", "000000", "DD0000", "FFCE00");
        hTri("netherlands", "NETHERLANDS", "AE1C28", "FFFFFF", "21468B");
        hTri("russia", "RUSSIA", "FFFFFF", "0039A6", "D52B1E");
        hTri("austria", "AUSTRIA", "ED2939", "FFFFFF", "ED2939");
        hTri("hungary", "HUNGARY", "CE2939", "FFFFFF", "477050");
        hTri("bulgaria", "BULGARIA", "FFFFFF", "00966E", "D62612");
        hTri("lithuania", "LITHUANIA", "FDB913", "006A44", "C1272D");
        hTri("estonia", "ESTONIA", "0072CE", "000000", "FFFFFF");
        hTri("luxembourg", "LUXEMBOURG", "ED2939", "FFFFFF", "00A1DE");
        hTri("armenia", "ARMENIA", "D90012", "0033A0", "F2A800");
        hTri("sierra_leone", "SIERRA LEONE", "1EB53A", "FFFFFF", "0072C6");
        hTri("gabon", "GABON", "009E60", "FCD116", "3A75C4");
        hTri("yemen", "YEMEN", "CE1126", "FFFFFF", "000000");
        hTri("bolivia", "BOLIVIA", "D52B1E", "F9E300", "007934");
        hTri("venezuela", "VENEZUELA", "FFCC00", "00247D", "CF142B", "stars_ring:FFFFFF");
        hTri("india", "INDIA", "FF9933", "FFFFFF", "138808", "ring_5_1:000080");
        hTri("ghana", "GHANA", "CE1126", "FCD116", "006B3F", "star_11_3:000000");
        hTri("ethiopia", "ETHIOPIA", "078930", "FCDD09", "DA121A", "disc_11_5:0F47AF", "star_11_3:FCDD09");
        hTri("egypt", "EGYPT", "CE1126", "FFFFFF", "000000", "disc_11_3:C09300");
        hTri("niger", "NIGER", "E05206", "FFFFFF", "0DB02B", "disc_11_3:E05206");
        hTri("myanmar", "MYANMAR", "FECB00", "34B233", "EA2839", "star_11_5:FFFFFF");
        hTri("argentina", "ARGENTINA", "74ACDF", "FFFFFF", "74ACDF", "disc_11_3:F6B40E");
        hTri("honduras", "HONDURAS", "0073CF", "FFFFFF", "0073CF", "star_11_3:0073CF");
        hTri("bahamas", "BAHAMAS", "00778B", "FFC72C", "00778B", "hoist_triangle_14:000000");
        hTri("palestine", "PALESTINE", "000000", "FFFFFF", "007A3D", "hoist_triangle_10:CE1126");
        hTri("slovakia", "SLOVAKIA (SIMPLIFIED)", "FFFFFF", "0B4EA2", "EE1C25", "disc_01_5:EE1C25");
        hTri("croatia", "CROATIA (SIMPLIFIED)", "FF0000", "FFFFFF", "171796", "disc_11_5:FFFFFF", "disc_11_3:FF0000");
        hTri("serbia", "SERBIA (SIMPLIFIED)", "C6363C", "0C4076", "FFFFFF", "disc_01_5:C6363C");
        hTri("slovenia", "SLOVENIA (SIMPLIFIED)", "FFFFFF", "005DA4", "ED1C24", "canton_0_6x10:005DA4");
        vTri("france", "FRANCE", "0055A4", "FFFFFF", "EF4135");
        vTri("italy", "ITALY", "009246", "FFFFFF", "CE2B37");
        vTri("ireland", "IRELAND", "169B62", "FFFFFF", "FF883E");
        vTri("belgium", "BELGIUM", "000000", "FDDA24", "EF3340");
        vTri("romania", "ROMANIA", "002B7F", "FCD116", "CE1126");
        vTri("mexico", "MEXICO (SIMPLIFIED)", "006847", "FFFFFF", "CE1126", "disc_11_3:8C5A2C");
        vTri("nigeria", "NIGERIA", "008751", "FFFFFF", "008751");
        vTri("peru", "PERU", "D91023", "FFFFFF", "D91023");
        vTri("chad", "CHAD", "002664", "FECB00", "C60C30");
        vTri("mali", "MALI", "14B53A", "FCD116", "CE1126");
        vTri("guinea", "GUINEA", "CE1126", "FCD116", "009460");
        vTri("ivory_coast", "COTE D'IVOIRE", "F77F00", "FFFFFF", "009E60");
        vTri("senegal", "SENEGAL", "00853F", "FDEF42", "E31B23", "star_11_3:00853F");
        vTri("cameroon", "CAMEROON", "007A5E", "CE1126", "FCD116", "star_11_3:FCD116");
        f(0, "ukraine", "UKRAINE", "FFD700", "half_top:0057B7");
        f(0, "poland", "POLAND", "DC143C", "half_top:FFFFFF");
        f(0, "indonesia", "INDONESIA", "FFFFFF", "half_top:CE1126");
        f(0, "monaco", "MONACO", "FFFFFF", "half_top:CE1126");
        f(0, "malta", "MALTA", "CF142B", "half_left:FFFFFF");
        f(0, "singapore", "SINGAPORE", "FFFFFF", "half_top:EF3340", "crescent_01_4:FFFFFF");
        f(0, "burkina_faso", "BURKINA FASO", "009E49", "half_top:EF2B2D", "star_11_3:FCD116");
        f(0, "colombia", "COLOMBIA", "FCD116", "half_bottom:003893", "bands_4_3:CE1126");
        f(0, "spain", "SPAIN (SIMPLIFIED)", "F1BF00", "bands_4_0:AA151B", "bands_4_3:AA151B");
        f(0, "latvia", "LATVIA", "9E3039", "bands_5_2:FFFFFF");
        f(0, "thailand", "THAILAND", "2D2A4A", "bands_6_0:A51931", "bands_6_1:F4F5F8", "bands_6_4:F4F5F8", "bands_6_5:A51931");
        f(0, "costa_rica", "COSTA RICA", "CE1126", "bands_6_0:002B7F", "bands_6_1:FFFFFF", "bands_6_4:FFFFFF", "bands_6_5:002B7F");
        f(0, "laos", "LAOS", "CE1126", "fess_centre_14:002868", "disc_11_5:FFFFFF");
        f(0, "mauritius", "MAURITIUS", "00A551", "bands_4_0:EA2839", "bands_4_1:1A206D", "bands_4_2:FFD500");
        f(0, "denmark", "DENMARK", "C8102E", "cross_hoist_4:FFFFFF");
        f(0, "sweden", "SWEDEN", "006AA7", "cross_hoist_4:FECC00");
        f(0, "norway", "NORWAY", "BA0C2F", "cross_hoist_6:FFFFFF", "cross_hoist_2:00205B");
        f(0, "finland", "FINLAND", "FFFFFF", "cross_hoist_4:002F6C");
        f(0, "iceland", "ICELAND", "02529C", "cross_hoist_6:FFFFFF", "cross_hoist_2:DC1E35");
        f(0, "switzerland", "SWITZERLAND", "DA291C", "cross_4:FFFFFF", "border_4:DA291C");
        f(0, "georgia", "GEORGIA (SIMPLIFIED)", "FFFFFF", "cross_4:FF0000");
        f(0, "japan", "JAPAN", "FFFFFF", "disc_11_5:BC002D");
        f(0, "bangladesh", "BANGLADESH", "006A4E", "disc_11_5:F42A41");
        f(0, "palau", "PALAU", "4AADD6", "disc_11_5:FFDE00");
        f(0, "united_states", "UNITED STATES", "FFFFFF", "barry_13:B22234", "canton_0_10x20:3C3B6E", "stars_canton:FFFFFF");
        f(0, "united_kingdom", "UNITED KINGDOM", "012169", "saltire_4:FFFFFF", "saltire_2:C8102E", "cross_6:FFFFFF", "cross_4:C8102E");
        f(0, "england", "ENGLAND", "FFFFFF", "cross_4:CE1124");
        f(0, "canada", "CANADA", "FFFFFF", "pales_4_0:D80621", "pales_4_3:D80621", "leaf:D80621");
        f(0, "brazil", "BRAZIL (SIMPLIFIED)", "009739", "lozenge_8:FEDD00", "disc_11_5:012169");
        f(0, "chile", "CHILE", "FFFFFF", "half_bottom:D52B1E", "canton_0_10x20:0039A6", "star_00_3:FFFFFF");
        f(0, "turkey", "TURKEY", "E30A17", "crescent_10_7:FFFFFF", "star_21_3:FFFFFF");
        f(0, "pakistan", "PAKISTAN", "01411C", "pales_4_0:FFFFFF", "crescent_11_7:FFFFFF", "star_21_3:FFFFFF");
        f(0, "china", "CHINA (SIMPLIFIED)", "DE2910", "star_00_5:FFDE00", "star_10_3:FFDE00");
        f(0, "vietnam", "VIETNAM", "DA251D", "star_11_5:FFFF00");
        f(0, "israel", "ISRAEL", "FFFFFF", "bands_7_1:0038B8", "bands_7_5:0038B8", "hexagram:0038B8");
        f(0, "morocco", "MOROCCO", "C1272D", "star_11_5:006233");
        f(0, "tunisia", "TUNISIA", "E70013", "disc_11_5:FFFFFF", "crescent_10_4:E70013");
        f(0, "algeria", "ALGERIA", "FFFFFF", "half_left:006233", "crescent_11_7:D21034");
        f(0, "uae", "UNITED ARAB EMIRATES", "FFFFFF", "thirds_h_top:00732F", "thirds_h_bottom:000000", "pales_4_0:FF0000");
        f(0, "jamaica", "JAMAICA", "009B3A", "hoist_triangle_10:000000", "fly_triangle_10:000000", "saltire_4:FED100");
        f(0, "czechia", "CZECHIA", "FFFFFF", "half_bottom:D7141A", "hoist_triangle_10:11457E");
        f(0, "philippines", "PHILIPPINES", "0038A8", "half_bottom:CE1126", "hoist_triangle_14:FFFFFF", "disc_01_3:FCD116");
        f(0, "portugal", "PORTUGAL (SIMPLIFIED)", "DA291C", "pales_5_0:006600", "pales_5_1:006600", "disc_11_3:FFE900");
        f(0, "somalia", "SOMALIA", "4189DD", "star_11_5:FFFFFF");
        f(0, "benin", "BENIN", "FCD116", "half_bottom:E8112D", "pales_3_0:008751");
        f(0, "madagascar", "MADAGASCAR", "007E3A", "half_top:FC3D32", "pales_3_0:FFFFFF");
        f(0, "tanzania", "TANZANIA", "1EB53A", "per_bend_inv:00A3DD", "bend_8:FCD116", "bend_6:000000");
        f(0, "greece", "GREECE", "FFFFFF", "barry_9:0D5EAF", "canton_0_10x20:0D5EAF");
        f(0, "european_union", "EUROPEAN UNION", "003399", "stars_ring:FFCC00");
        // ---- pride ----
        bands(1, "rainbow", "RAINBOW PRIDE", "E40303", "FF8C00", "FFED00", "008026", "004DFF", "750787");
        f(1, "progress", "PROGRESS PRIDE", "E40303", "bands_6_1:FF8C00", "bands_6_2:FFED00", "bands_6_3:008026", "bands_6_4:004DFF", "bands_6_5:750787",
                "hoist_triangle_20:000000", "hoist_triangle_16:784F17", "hoist_triangle_12:5BCEFA", "hoist_triangle_8:F5A9B8", "hoist_triangle_4:FFFFFF");
        bands(1, "trans", "TRANSGENDER", "5BCEFA", "F5A9B8", "FFFFFF", "F5A9B8", "5BCEFA");
        f(1, "bisexual", "BISEXUAL", "9B4F96", "bands_5_0:D60270", "bands_5_1:D60270", "bands_5_3:0038A8", "bands_5_4:0038A8");
        bands(1, "pansexual", "PANSEXUAL", "FF218C", "FFD800", "21B1FF");
        bands(1, "lesbian", "LESBIAN", "D52D00", "FF9A56", "FFFFFF", "D362A4", "A30262");
        bands(1, "asexual", "ASEXUAL", "000000", "A3A3A3", "FFFFFF", "800080");
        bands(1, "aromantic", "AROMANTIC", "3DA542", "A7D379", "FFFFFF", "A9A9A9", "000000");
        bands(1, "nonbinary", "NON-BINARY", "FCF434", "FFFFFF", "9C59D1", "2C2C2C");
        bands(1, "genderqueer", "GENDERQUEER", "B57EDC", "FFFFFF", "4A8123");
        bands(1, "genderfluid", "GENDERFLUID", "FF76A4", "FFFFFF", "C011D7", "000000", "2F3CBE");
        bands(1, "agender", "AGENDER", "000000", "BCC4C7", "FFFFFF", "B7F684", "FFFFFF", "BCC4C7", "000000");
        bands(1, "gay_men", "GAY MEN", "078D70", "26CEAA", "98E8C1", "FFFFFF", "7BADE2", "5049CC", "3D1A78");
        f(1, "intersex", "INTERSEX", "FFD800", "ring_5_2:7902AA");
        f(1, "demisexual", "DEMISEXUAL", "D2D2D2", "half_top:FFFFFF", "bands_9_4:6E0070", "hoist_triangle_10:000000");
        bands(1, "polysexual", "POLYSEXUAL", "F61CB9", "07D569", "1C92F6");
        bands(1, "aroace", "AROACE", "E28C00", "ECCD00", "FFFFFF", "62AEDC", "203856");
        // ---- Scottish and Celtic ----
        f(2, "saltire", "SALTIRE (ST ANDREW'S CROSS)", "005EB8", "saltire_4:FFFFFF");
        f(2, "lion_rampant", "LION RAMPANT", "F9D616", "frame_2_1:C8102E", "lion_large:C8102E");
        f(2, "orkney", "ORKNEY", "DC0F18", "cross_hoist_6:FECB00", "cross_hoist_4:003F87");
        f(2, "shetland", "SHETLAND", "0062B5", "cross_hoist_4:FFFFFF");
        f(2, "st_patrick", "ST PATRICK'S SALTIRE", "FFFFFF", "saltire_4:C8102E");
        f(2, "cornwall", "CORNWALL (ST PIRAN'S CROSS)", "000000", "cross_4:FFFFFF");
        f(2, "galicia", "GALICIA", "FFFFFF", "bend_4:0099CC");
        f(2, "brittany", "BRITTANY (SIMPLIFIED)", "FFFFFF", "barry_9:000000", "canton_0_10x20:FFFFFF", "stars_canton:000000");
        f(2, "thistle_banner", "THISTLE BANNER", "1E3A2A", "border_1:C8B060", "thistle_large:8E4FB8");
        f(2, "highland_tartan", "HIGHLAND TARTAN", "1E3A2A", "tartan_1:0E1A3A", "tartan_0:000000");
        f(2, "royal_tartan", "ROYAL TARTAN", "B3262A", "tartan_6:0E1A3A", "tartan_2:F2CC3A");
        f(2, "celtic_knot", "CELTIC KNOT", "0E3A2E", "knot_large:E8D8A0");
        f(2, "triskele", "TRISKELE", "F4F1E8", "triskele_large:2E5E2A");
        f(2, "ring_cross", "CELTIC RING CROSS", "3A3A44", "ring_cross_large:E8E2D0");
        f(2, "birlinn", "BIRLINN OF THE ISLES", "2A4A8A", "waves_base:F4F1E8", "birlinn:000000");
        f(2, "stag", "STAG OF THE GLENS", "2E5E2A", "stag_large:F4F1E8");
        // ---- Marshintine's realms and clans ----
        f(3, "highlands", "THE HIGHLANDS", "8E4FB8", "border_2:2E5E2A", "thistle_large:F4F1E8");
        f(3, "hollow", "THE HOLLOW", "14121A", "keeper_eye_large:8E2A3A");
        f(3, "misty_veil", "THE MISTY VEIL", "C8CCD4", "gradient_1_0:8890A0", "ring_cross:F4F1E8");
        f(3, "undercity", "THE UNDERCITY", "22202A", "embattled:4E4A5A", "tower:C8A040");
        f(3, "nexus", "THE NEXUS", "2A1A4A", "gradient_4_0:6E5AA8", "star_compass_large:D6B8FF");
        f(3, "sky_citadels", "THE SKY CITADELS", "A8C0EC", "sun:FFF4C0", "waves_base:F4F1E8");
        f(3, "sea_temples", "THE SEA TEMPLES", "1E6A78", "anchor_waves:9ADCE0", "anchor:F4F1E8");
        f(3, "keepers", "THE KEEPERS", "0E0C10", "frame_2_1:C8A040", "keeper_eye:C8A040", "rune_ward_low:C8A040");
        f(3, "burtinain", "BURTINAIN DELTA", "C8A060", "wave_20:3A7ACC", "wave_30:3A7ACC", "salmon_high:2E5E2A");
        f(3, "lopan_isles", "THE LOPAN ISLES", "F2E6C0", "waves_base:2A8C98", "oak_high:2E5E2A");
        f(3, "clan_marsh", "CLAN MARSH", "8A2420", "bordure_indented:F2CC3A", "stag:F2CC3A");
        f(3, "clan_valley", "CLAN OF THE OLD VALLEY", "2E5E2A", "mountain:E8E2D0", "chief_wavy:3A7ACC");
        f(3, "clan_ravensgate", "CLAN OF THE BEN", "34489E", "base_mount:2E5E2A", "crown_high:F2CC3A");
        f(3, "clan_salmon", "CLAN OF THE RIVER", "1E6A78", "salmon_large:E8A0A0", "border_1:F4F1E8");
        f(3, "clan_wolf", "CLAN OF THE WOLF", "3A3A44", "wolf_large:C8CCD4", "chevron_up_10:22202A");
    }

    /** Loads a pack's extra flags from data/banner_flags.txt in the game folder, if it is there. */
    public static void loadExtra(Path gameRoot) {
        if (gameRoot == null) return;
        Path f = gameRoot.resolve("data").resolve("banner_flags.txt");
        if (!Files.isRegularFile(f)) return;
        try {
            for (String l : Files.readAllLines(f, StandardCharsets.UTF_8)) {
                if (l.isBlank() || l.startsWith("#")) continue;
                String[] p = l.split("\\|", 4);
                if (p.length < 4) continue;
                int cat = 3; for (int i = 0; i < CATEGORIES.length; i++) if (CATEGORIES[i].equalsIgnoreCase(p[0].trim())) cat = i;
                ALL.removeIf(x -> x.key().equals(p[1].trim()));
                ALL.add(new Flag(cat, p[1].trim(), p[2].trim().toUpperCase(java.util.Locale.ROOT), p[3].trim()));
            }
        } catch (java.io.IOException ignored) { }
    }

    public static List<Flag> in(int category) { List<Flag> out = new ArrayList<>(); for (Flag f : ALL) if (f.category() == category) out.add(f); return out; }
}
