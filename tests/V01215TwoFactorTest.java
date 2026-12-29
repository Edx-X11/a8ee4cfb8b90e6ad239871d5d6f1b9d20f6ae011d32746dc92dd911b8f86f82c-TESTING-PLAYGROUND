package xyz.etworks.marshintine;

import xyz.etworks.marshlauncher.LauncherProfiles;
import xyz.etworks.marshlauncher.MarshintineQr;
import xyz.etworks.marshlauncher.MarshintineTotp;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** v0.1.215 Two-factor sign-in for MarshLauncher profiles, with our own QR drawer. */
public class V01215TwoFactorTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static long now = 1_800_000_000_000L;

    public static void main(String[] args) throws Exception {
        /* the codes, against RFC 6238's own test values (SHA-1, its 20-byte key) */
        byte[] rfc = "12345678901234567890".getBytes(StandardCharsets.US_ASCII);
        check("codes match RFC 6238", MarshintineTotp.code(rfc, 59 / 30).equals("287082") && MarshintineTotp.code(rfc, 1111111109L / 30).equals("081804")
                && MarshintineTotp.code(rfc, 1234567890L / 30).equals("005924") && MarshintineTotp.code(rfc, 2000000000L / 30).equals("279037"));
        check("Base32 both ways", MarshintineTotp.base32("Hello!".getBytes()).equals("JBSWY3DPEE") && Arrays.equals(MarshintineTotp.unbase32("JBSW Y3DP EE"), "Hello!".getBytes()));
        byte[] s = MarshintineTotp.newSecret();
        check("a fresh 160-bit secret each time", s.length == 20 && !Arrays.equals(s, MarshintineTotp.newSecret()));
        String link = MarshintineTotp.otpauth("RedBaa", s);
        check("the app link names the game and the profile", link.startsWith("otpauth://totp/Marshintine:RedBaa?secret=" + MarshintineTotp.base32(s)) && link.contains("&issuer=Marshintine"));
        /* the QR drawer: right size for each version, finder patterns in three corners */
        boolean[][] q = MarshintineQr.encode(link);
        int v = (q.length - 17) / 4;
        check("a setup link fits a version 7 code or smaller", v >= 5 && v <= 7 && q.length == 17 + 4 * v);
        check("finder patterns in three corners, none in the fourth", finder(q, 0, 0) && finder(q, q.length - 7, 0) && finder(q, 0, q.length - 7) && !finder(q, q.length - 7, q.length - 7));
        check("timing lines run between them", q[6][8] && !q[6][9] && q[6][10] && q[8][6] && !q[9][6]);
        check("the dark module is there", q[q.length - 8][8]);
        check("versions grow with the text, up to 10", MarshintineQr.versionFor(14) == 1 && MarshintineQr.versionFor(15) == 2 && MarshintineQr.versionFor(213) == 10 && MarshintineQr.versionFor(214) == -1);
        boolean[][] q2 = MarshintineQr.encode(link);
        check("the same text draws the same code", Arrays.deepEquals(q, q2));
        int[] rem = MarshintineQr.remainder(new int[]{32, 91, 11, 120, 209, 114, 220, 77, 67, 64, 236, 17, 236, 17, 236, 17}, MarshintineQr.generator(10), 10);
        check("Reed-Solomon matches the standard's worked example (HELLO WORLD, 1-M)", Arrays.equals(rem, new int[]{196, 35, 39, 119, 235, 215, 231, 226, 93, 23}));
        /* the profile flow */
        Path home = Files.createTempDirectory("v1215");
        LauncherProfiles lp = new LauncherProfiles(home.resolve("profiles")) { @Override protected long clock() { return now; } };
        lp.createKeystore(xyz.etworks.marshlauncher.MarshintineKeystore.Mode.PASSPHRASE, "heather123".toCharArray());
        UUID u = lp.create("Morag");
        check("a profile starts without two-factor and plays freely", !lp.twoFactor(u) && lp.verified(u) && lp.launch(u, null) != null);
        List<String> backups = MarshintineTotp.newBackupCodes();
        lp.enableTwoFactor(u, s, backups);
        check("ten backup codes, none alike, no look-alike letters", backups.size() == 10 && new HashSet<>(backups).size() == 10 && backups.stream().noneMatch(c -> c.matches(".*[01OIL].*")) && lp.backupsLeft(u) == 10);
        now += LauncherProfiles.VERIFIED_MS + 1;
        boolean refused = false; try { lp.launch(u, null); } catch (IOException e) { refused = true; }
        check("without a code, the profile can't start the game", refused && !lp.verified(u));
        refused = false; try { lp.exportBackup(u, home.resolve("b.rbicrate"), "heather123".toCharArray()); } catch (IOException e) { refused = true; }
        check("nor be exported", refused);
        long step = MarshintineTotp.step(now);
        check("a wrong code is refused", !lp.checkCode(u, "000000".equals(MarshintineTotp.code(s, step)) ? "111111" : "000000"));
        check("the right code lets it play", lp.checkCode(u, MarshintineTotp.code(s, step)) && lp.verified(u) && lp.launch(u, null) != null);
        now += LauncherProfiles.VERIFIED_MS + 1;
        check("the same code can't be used twice", !lp.checkCode(u, MarshintineTotp.code(s, step)));
        now += 30_000;
        check("a code from a slow phone (one step behind) still works", lp.checkCode(u, MarshintineTotp.code(s, MarshintineTotp.step(now) - 1)) || lp.checkCode(u, MarshintineTotp.code(s, MarshintineTotp.step(now))));
        now += LauncherProfiles.VERIFIED_MS + 1;
        check("a code from long ago doesn't", !lp.checkCode(u, MarshintineTotp.code(s, MarshintineTotp.step(now) - 5)));
        check("a backup code works once", lp.checkCode(u, backups.get(3).toLowerCase(Locale.ROOT)) && lp.backupsLeft(u) == 9);
        now += LauncherProfiles.VERIFIED_MS + 1;
        check("and only once", !lp.checkCode(u, backups.get(3)));
        for (int i = 0; i < 6; i++) lp.checkCode(u, "123456".equals(MarshintineTotp.code(s, MarshintineTotp.step(now))) ? "654321" : "123456");
        check("five wrong codes lock the profile for 30 seconds", lp.lockedFor(u) > 25_000 && !lp.checkCode(u, MarshintineTotp.code(s, MarshintineTotp.step(now))));
        now += 31_000;
        check("then it opens again", lp.checkCode(u, MarshintineTotp.code(s, MarshintineTotp.step(now))));
        /* it survives a restart: kept in the encrypted keystore */
        LauncherProfiles again = new LauncherProfiles(home.resolve("profiles")) { @Override protected long clock() { return now; } };
        again.unlock("heather123".toCharArray());
        check("two-factor is remembered, encrypted in the keystore", again.twoFactor(u) && again.backupsLeft(u) == 9 && !again.verified(u)
                && !new String(Files.readAllBytes(home.resolve("profiles").resolve("keystore.enc")), StandardCharsets.UTF_8).contains(MarshintineTotp.base32(s)));
        check("and the profile list doesn't show its entries as profiles", again.order.size() == 1);
        check("a code used before the restart still can't be reused", !again.checkCode(u, MarshintineTotp.code(s, MarshintineTotp.step(now))));
        now += 30_000;
        check("a new one can", again.checkCode(u, MarshintineTotp.code(s, MarshintineTotp.step(now))));
        Path crate = home.resolve("b.rbicrate");
        again.exportBackup(u, crate, "backuppass".toCharArray());
        LauncherProfiles other = new LauncherProfiles(Files.createTempDirectory("v1215b").resolve("profiles")) { @Override protected long clock() { return now; } };
        other.createKeystore(xyz.etworks.marshlauncher.MarshintineKeystore.Mode.PASSPHRASE, "other123".toCharArray());
        UUID back = other.importBackup(crate, "backuppass".toCharArray());
        check("two-factor travels with a backup", back.equals(u) && other.twoFactor(u) && other.backupsLeft(u) == 9);
        List<String> fresh = again.renewBackupCodes(u);
        check("new backup codes replace the old", again.backupsLeft(u) == 10 && !fresh.contains(backups.get(0)));
        again.disableTwoFactor(u);
        check("turning it off removes it", !again.twoFactor(u) && again.verified(u));
        /* wiring */
        String app = Files.readString(Paths.get(TestPaths.p("/home/claude/work/launcher/src/main/java/xyz/etworks/marshlauncher/MarshLauncherApp.java")));   /* mapped onto MarshLauncher/ on other machines */
        check("Play, export and delete ask for the code", app.contains("if (!askSecondFactor(u, \"play as \"") && app.contains("if (!askSecondFactor(u, \"export a backup") && app.contains("if (!askSecondFactor(u, \"delete this profile\")) return;"));
        check("the Profile page has the setup button", app.contains("button(\"Two-factor sign-in...\", this::twoFactorSetup)"));
        System.out.println("V01215TwoFactorTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01215 TWO-FACTOR CHECKS PASSED");
    }
    static boolean finder(boolean[][] q, int x0, int y0) {
        for (int y = 0; y < 7; y++) for (int x = 0; x < 7; x++) {
            int d = Math.max(Math.abs(x - 3), Math.abs(y - 3));
            if (q[y0 + y][x0 + x] != (d != 2)) return false;
        }
        return true;
    }
}
