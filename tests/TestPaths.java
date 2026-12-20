package xyz.etworks.marshintine;

/**
 * Where the test suites find the game (Alpha v0.1.12). They were written in the build workspace; on your own computer
 * run them with {@code -Dmarsh.game=<the Marshintine folder>} and the paths below are mapped onto it
 * (the game folder, its libs/ and MarshLauncher/).
 */
final class TestPaths {
    private TestPaths() {}
    static String p(String s) {
        String g = System.getProperty("marsh.game");
        if (g == null || g.isBlank()) return s;
        g = g.replace('\\', '/');
        return s.replace("/home/claude/work/proj", g).replace("/home/claude/work/libs", g + "/libs").replace("/home/claude/work/launcher", g + "/MarshLauncher").replace("/home/claude/work/atlas", g + "/textures");
    }
}
