package xyz.etworks.marshlauncher;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.*;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.List;

/**
 * MarshLauncher: profiles (signed Ed25519 identities), Discord, friends, patch notes, mods and presets, the headless
 * server, updates, and starting the game with plain {@code java} (no Gradle). Data lives in the platform folder (see
 * MarshintinePlatformPaths) or next to the launcher with {@code --portable}.
 *
 * <p>The window: a sidebar (profile card, switcher, pages) and one page at a time. FlatLaf is used when it is on the
 * classpath (dark, rounded, HiDPI-scaled 15 pt text); otherwise the same colours and sizes are applied to Swing's own
 * look.
 */
public final class MarshLauncherApp {
    static final String VERSION = "0.1.64";
    static final Color BG = new Color(0x18, 0x13, 0x1D), SURFACE = new Color(0x22, 0x1A, 0x29), CARD = new Color(0x2A, 0x20, 0x33), LINE = new Color(0x3A, 0x2C, 0x47),
            ROSE = new Color(0xF4, 0x72, 0xB6), PLUM = new Color(0x8B, 0x5C, 0xF6), TEXT = new Color(0xFD, 0xF7, 0xFA), MUTED = new Color(0xB8, 0xA6, 0xC4),
            GOOD = new Color(0x5E, 0xD3, 0x9A), WARN = new Color(0xF5, 0xB9, 0x4A), BAD = new Color(0xF8, 0x71, 0x71), DISCORD = new Color(0x58, 0x65, 0xF2);
    static final float BODY_PT = 15f, HEAD_PT = 22f;
    /** True when FlatLaf drew the look; without it the launcher restyles the plain Swing parts itself. */
    static boolean FLAT;

    private final DiscordIpcBridge discord = new DiscordIpcBridge();
    final String[] args;
    final Path dataRoot, gameDir;
    LauncherProfiles profiles;
    JFrame frame;
    JComboBox<String> profileBox;
    final List<UUID> boxIds = new ArrayList<>();
    JTextArea console;
    final CardLayout pages = new CardLayout();
    JPanel pageHost;
    final Map<String, JToggleButton> nav = new LinkedHashMap<>();
    // profile card (sidebar) and profile page
    JLabel sideAvatar = new JLabel(), sideName = new JLabel(), sideBadge = new JLabel();
    JLabel bigAvatar = new JLabel(), nameLabel = new JLabel(), uuidLabel = new JLabel(), codeLabel = new JLabel(), discordLabel = new JLabel();
    JButton linkButton;
    final DefaultListModel<String> friendModel = new DefaultListModel<>();
    final List<UUID> friendIds = new ArrayList<>();
    // play settings shared by the Play and Mods & Presets pages
    final JTextField seedField = new JTextField(14);
    final DefaultComboBoxModel<LauncherContent.Preset> presetModel = new DefaultComboBoxModel<>();
    final JCheckBox discordCheck = new JCheckBox("Discord Rich Presence", true);
    JButton playButton; JLabel playStatus = new JLabel(" ");
    volatile Process game, server;

    MarshLauncherApp(String[] args) {
        this.args = args;
        dataRoot = MarshintinePlatformPaths.root(args);
        gameDir = findGameDir(appDir(), MarshintinePlatformPaths.programDir());
    }

    /** The folder holding the launcher's own jar (jpackage's app folder in a packaged build), else null. */
    static Path appDir() {
        try {
            Path p = Paths.get(MarshLauncherApp.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            return Files.isRegularFile(p) ? p.getParent() : null;
        } catch (Exception e) { return null; }
    }

    /**
     * Where the game lives (v0.1.11): {@code <app>/game} in a packaged build (see packaging/), a folder that already has
     * {@code lib/marshintine.jar}, or the source checkout one level up from MarshLauncher/.
     */
    static Path findGameDir(Path app, Path here) {
        for (Path c : new Path[]{app == null ? null : app.resolve("game"), app, here.resolve("game"), here}) {
            if (c != null && Files.exists(c.resolve("lib").resolve("marshintine.jar"))) return c;
        }
        if (app != null) for (Path c = app; c != null; c = c.getParent()) if (Files.exists(c.resolve("build.gradle")) && Files.isDirectory(c.resolve("src/main/java/xyz/etworks/marshintine"))) return c;
        if (here.getParent() != null && Files.exists(here.getParent().resolve("build.gradle"))) return here.getParent();
        return here;
    }

    public static void main(String[] args) {
        setupLook();
        SwingUtilities.invokeLater(() -> new MarshLauncherApp(args).start());
    }

    /** FlatLaf dark with the launcher's colours and 15 pt text when it is available, else the same on Swing's look. */
    static void setupLook() {
        System.setProperty("flatlaf.useWindowDecorations", "true");
        System.setProperty("flatlaf.menuBarEmbedded", "true");
        boolean flat = false;
        try {
            Class<?> fl = Class.forName("com.formdev.flatlaf.FlatLaf");
            Map<String, String> extra = new HashMap<>();
            extra.put("@accentColor", "#F472B6"); extra.put("@background", "#18131D"); extra.put("@foreground", "#FDF7FA");
            extra.put("Component.arc", "12"); extra.put("Button.arc", "12"); extra.put("TextComponent.arc", "10"); extra.put("ScrollBar.thumbArc", "999");
            extra.put("Component.focusWidth", "1"); extra.put("ScrollBar.width", "10"); extra.put("TitlePane.background", "#18131D");
            try { fl.getMethod("setGlobalExtraDefaults", Map.class).invoke(null, extra); } catch (NoSuchMethodException ignored) { }
            Class.forName("com.formdev.flatlaf.FlatDarkLaf").getMethod("setup").invoke(null);
            flat = true;
        } catch (Throwable ignored) { }
        FLAT = flat;
        Font base = UIManager.getFont("defaultFont");
        if (flat && base != null) UIManager.put("defaultFont", base.deriveFont(BODY_PT));
        if (!flat) {
            for (Object k : Collections.list(UIManager.getDefaults().keys())) {
                if (k.toString().endsWith(".font") && UIManager.get(k) instanceof Font f) UIManager.put(k, f.deriveFont(Font.PLAIN, BODY_PT * Toolkit.getDefaultToolkit().getScreenResolution() / 96f));
            }
            Object[][] dark = {{"Panel.background", BG}, {"OptionPane.background", BG}, {"Label.foreground", TEXT}, {"OptionPane.messageForeground", TEXT},
                    {"TextField.background", new Color(0x11, 0x0D, 0x15)}, {"TextField.foreground", TEXT}, {"TextField.caretForeground", TEXT}, {"TextField.border", BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE), new EmptyBorder(5, 8, 5, 8))},
                    {"PasswordField.background", new Color(0x11, 0x0D, 0x15)}, {"PasswordField.foreground", TEXT}, {"PasswordField.caretForeground", TEXT},
                    {"ComboBox.background", CARD}, {"ComboBox.foreground", TEXT}, {"ComboBox.selectionBackground", PLUM}, {"ComboBox.selectionForeground", Color.WHITE}, {"ComboBox.buttonBackground", CARD},
                    {"List.background", SURFACE}, {"List.foreground", TEXT}, {"List.selectionBackground", PLUM}, {"List.selectionForeground", Color.WHITE},
                    {"Table.background", SURFACE}, {"Table.foreground", TEXT}, {"Table.selectionBackground", PLUM}, {"Table.selectionForeground", Color.WHITE}, {"Table.gridColor", LINE},
                    {"TableHeader.background", CARD}, {"TableHeader.foreground", MUTED},
                    {"TabbedPane.background", SURFACE}, {"TabbedPane.foreground", TEXT}, {"TabbedPane.selected", CARD}, {"TabbedPane.contentAreaColor", BG}, {"TabbedPane.light", LINE}, {"TabbedPane.highlight", LINE}, {"TabbedPane.shadow", BG}, {"TabbedPane.darkShadow", BG}, {"TabbedPane.focus", BG},
                    {"CheckBox.background", BG}, {"CheckBox.foreground", TEXT}, {"RadioButton.background", BG}, {"RadioButton.foreground", TEXT},
                    {"ScrollBar.background", SURFACE}, {"ScrollBar.thumb", LINE}, {"ScrollBar.track", SURFACE}, {"ScrollPane.background", SURFACE}, {"Viewport.background", SURFACE},
                    {"SplitPane.background", BG}, {"SplitPaneDivider.draggingColor", LINE}, {"ToolTip.background", CARD}, {"ToolTip.foreground", TEXT}};
            for (Object[] kv : dark) UIManager.put(kv[0], kv[1]);
        }
    }

    void start() {
        profiles = new LauncherProfiles(MarshintinePlatformPaths.profiles(dataRoot));
        try {
            if (profiles.firstLaunch()) { if (!onboarding()) { System.exit(0); return; } }
            else unlock();
        } catch (IOException e) { error("Could not open your profiles: " + e.getMessage()); System.exit(1); return; }
        showWindow();
    }

    /** Opens the keystore (asks for the passphrase in passphrase mode, up to three tries). */
    void unlock() throws IOException {
        IOException last = null;
        for (int i = 0; i < 3; i++) {
            try { profiles.unlock(null); return; }
            catch (IOException e) {
                if (!e.getMessage().contains("passphrase")) throw e;
                char[] p = askPassphrase("Unlock your Marshintine profiles", "Keystore passphrase:");
                if (p == null) System.exit(0);
                try { profiles.unlock(p); return; } catch (IOException e2) { last = e2; }
            }
        }
        throw last != null ? last : new IOException("could not unlock");
    }

    // ------------------------------------------------------------------------------------------
    // First launch: one welcome dialog
    // ------------------------------------------------------------------------------------------

    boolean onboarding() throws IOException {
        MarshintineKeystore.Mode best = MarshintineKeystore.bestMode();
        boolean osOk = MarshintineKeystore.vault(best) != null && MarshintineKeystore.vault(best).available();
        String osName = switch (best) { case DPAPI -> "Windows (DPAPI)"; case KEYCHAIN -> "the macOS Keychain"; case SECRET_SERVICE -> "the system keyring"; default -> "the system"; };

        JPanel p = new JPanel(); p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS)); p.setBorder(new EmptyBorder(8, 8, 8, 8));
        JLabel title = new JLabel("Welcome to Marshintine"); title.setFont(title.getFont().deriveFont(Font.BOLD, HEAD_PT));
        JLabel intro = new JLabel("<html><div style='width:420px'>Your profile is a key pair made on this computer: no account and no password sent anywhere. "
                + "Friends recognise you by it, co-op hosts check it, and your chat is signed with it.</div></html>");
        intro.setForeground(MUTED);
        JTextField name = new JTextField(16);
        JLabel nameHint = new JLabel("3-16 letters, digits or _"); nameHint.setForeground(MUTED);
        JRadioButton useOs = new JRadioButton("Protect my key with " + osName + " (recommended)", osOk), usePass = new JRadioButton("Protect it with a passphrase", !osOk);
        useOs.setEnabled(osOk); ButtonGroup g = new ButtonGroup(); g.add(useOs); g.add(usePass);
        JPasswordField pass1 = new JPasswordField(16), pass2 = new JPasswordField(16);
        Runnable passToggle = () -> { pass1.setEnabled(usePass.isSelected()); pass2.setEnabled(usePass.isSelected()); };
        useOs.addActionListener(e -> passToggle.run()); usePass.addActionListener(e -> passToggle.run()); passToggle.run();
        JCheckBox link = new JCheckBox("Link my Discord account next (optional: only your Discord name and id are read)");
        name.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            void u() { boolean ok = MarshintineIdentity.validName(name.getText().trim()); nameHint.setText(name.getText().isEmpty() ? "3-16 letters, digits or _" : ok ? "Looks good: you'll be " + name.getText().trim() + "#xxxx" : "Only 3-16 letters, digits or _"); nameHint.setForeground(name.getText().isEmpty() ? MUTED : ok ? GOOD : WARN); }
            public void insertUpdate(javax.swing.event.DocumentEvent e) { u(); } public void removeUpdate(javax.swing.event.DocumentEvent e) { u(); } public void changedUpdate(javax.swing.event.DocumentEvent e) { u(); }
        });
        for (JComponent c : new JComponent[]{title, gap(6), intro, gap(16), new JLabel("Username"), name, nameHint, gap(14), useOs, usePass,
                labeled("Passphrase (6+ characters)", pass1), labeled("Type it again", pass2), gap(10), link}) { c.setAlignmentX(0f); p.add(c); }
        while (true) {
            int r = JOptionPane.showConfirmDialog(null, p, "MarshLauncher - your profile", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (r != JOptionPane.OK_OPTION) return false;
            String n = name.getText().trim();
            if (!MarshintineIdentity.validName(n)) { error("That name won't work: use 3-16 letters, digits or _."); continue; }
            char[] pass = null;
            if (usePass.isSelected()) {
                char[] a = pass1.getPassword(), b = pass2.getPassword();
                if (a.length < 6) { error("Use at least 6 characters for the passphrase."); continue; }
                if (!Arrays.equals(a, b)) { error("The two passphrases didn't match."); continue; }
                pass = a;
            }
            profiles.createKeystore(usePass.isSelected() ? MarshintineKeystore.Mode.PASSPHRASE : best, pass);
            UUID u = profiles.create(n);
            if (link.isSelected()) linkDiscordBlocking(u);
            MarshintineIdentity.Profile prof = profiles.profile(u);
            JOptionPane.showMessageDialog(null, "<html><h2 style='margin:0'>All set, " + prof.display() + "</h2><br>Your friend code is <b>" + MarshintineFriends.friendCode(prof.publicKey)
                    + "</b>.<br><br>Make a backup from the Profile page: if this computer is lost, so is the key.</html>", "MarshLauncher", JOptionPane.PLAIN_MESSAGE);
            return true;
        }
    }

    static JComponent gap(int h) { return (JComponent) Box.createVerticalStrut(h); }
    static JPanel labeled(String l, JComponent c) { JPanel r = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2)); r.setOpaque(false); JLabel x = new JLabel(l); x.setPreferredSize(new Dimension(220, x.getPreferredSize().height)); r.add(x); r.add(c); return r; }

    char[] newPassphrase() {
        while (true) {
            char[] a = askPassphrase("Choose a passphrase", "Passphrase (6+ characters):");
            if (a == null) return null;
            char[] b = askPassphrase("Choose a passphrase", "Type it again:");
            if (b == null) return null;
            if (a.length >= 6 && Arrays.equals(a, b)) return a;
            error(a.length < 6 ? "Use at least 6 characters." : "The two didn't match.");
        }
    }

    static char[] askPassphrase(String title, String prompt) {
        JPasswordField f = new JPasswordField(20);
        JPanel p = new JPanel(new BorderLayout(6, 6)); p.add(new JLabel(prompt), BorderLayout.NORTH); p.add(f, BorderLayout.CENTER);
        int r = JOptionPane.showConfirmDialog(null, p, title, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        return r == JOptionPane.OK_OPTION ? f.getPassword() : null;
    }

    void error(String m) { JOptionPane.showMessageDialog(frame, m, "MarshLauncher", JOptionPane.ERROR_MESSAGE); }

    // ------------------------------------------------------------------------------------------
    // Main window
    // ------------------------------------------------------------------------------------------

    void showWindow() {
        frame = new JFrame("MarshLauncher - Marshintine " + liveVersion());
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        frame.setSize(1220, 780); frame.setMinimumSize(new Dimension(980, 660)); frame.setLocationRelativeTo(null);
        frame.getContentPane().setBackground(BG); frame.setLayout(new BorderLayout());
        Runtime.getRuntime().addShutdownHook(new Thread(() -> { discord.close(); Process s = server; if (s != null) s.destroy(); }));
        try { frame.setIconImage(ImageIO.read(gameDir.resolve("packaging/icons/marshintine.png").toFile())); } catch (Exception ignored) { }

        console = new JTextArea("[BOOT] MarshLauncher " + VERSION + " ready. Game: " + gameDir + "   Data: " + dataRoot + "\n");
        console.setEditable(false); console.setBackground(new Color(0x11, 0x0D, 0x15)); console.setForeground(MUTED); console.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        for (LauncherContent.Preset pr : LauncherContent.presets(liveVersion())) presetModel.addElement(pr);

        pageHost = new JPanel(pages); pageHost.setBackground(BG);
        pageHost.add(playPage(), "Play");
        pageHost.add(profilePage(), "Profile");
        pageHost.add(friendsPage(), "Friends");
        pageHost.add(chatPage(), "IRC Chat");
        pageHost.add(modsPage(), "Mods & Presets");
        pageHost.add(serverPage(), "Server");
        pageHost.add(updatesPage(), "Updates");
        pageHost.add(page("Game output", "What the game and the launcher printed.", scroll(console)), "Log");
        frame.add(sidebar(), BorderLayout.WEST);
        frame.add(pageHost, BorderLayout.CENTER);
        refreshIdentity(); refreshFriends(); restartMesh();
        new javax.swing.Timer(15_000, e -> { MarshintineIrcMesh m = mesh; if (m != null && m.mode != MarshintineIrcMesh.Mode.OFFLINE) m.ping(); }).start();
        show("Play");
        if (discord.connect(DiscordOAuth.CLIENT_ID)) discord.setActivity("In MarshLauncher", "Marshintine " + liveVersion());
        if (!FLAT) modernize(frame.getContentPane());
        frame.setVisible(true);
        startUpdateChecks();
    }

    // ---- Automatic update check (GitHub releases) ------------------------------------------------

    JPanel updateBanner;
    String bannerShownFor = "";

    /** The same switch as the Updates page's "Check when the launcher starts" box. */
    boolean updateChecksOn() { return MarshintineUpdater.Config.load(dataRoot).autoCheck; }

    String skippedVersion() {
        try { return Files.readString(dataRoot.resolve("update_skip.txt"), StandardCharsets.UTF_8).trim(); } catch (IOException e) { return ""; }
    }

    /** Checks the GitHub releases when the launcher opens and every 6 hours while it stays open. */
    void startUpdateChecks() {
        Runnable check = () -> { if (updateChecksOn()) new Thread(this::checkForUpdate, "update-check").start(); };
        check.run();
        javax.swing.Timer t = new javax.swing.Timer(6 * 60 * 60 * 1000, e -> check.run()); t.setRepeats(true); t.start();
    }

    /** Off the UI thread: finds a newer full release and, unless it was skipped, shows the banner. */
    void checkForUpdate() {
        String installed = MarshintineUpdater.currentVersion(gameDir);
        LauncherContent.Release r = LauncherContent.newerRelease(LauncherContent.fetchReleases(), installed);
        if (r == null) { SwingUtilities.invokeLater(() -> ulog("GitHub: Marshintine " + installed + " is the newest release (or GitHub could not be reached).")); return; }
        if (r.tag().equals(skippedVersion())) return;
        SwingUtilities.invokeLater(() -> showUpdateBanner(r, installed));
    }

    void showUpdateBanner(LauncherContent.Release r, String installed) {
        if (r.tag().equals(bannerShownFor)) return;
        bannerShownFor = r.tag();
        if (updateBanner != null) frame.remove(updateBanner);
        console.append("[UPDATE] " + r.name() + " is out (installed: " + installed + "): " + r.url() + "\n");
        RoundPanel b = new RoundPanel(new Color(0x33, 0x22, 0x3D), ROSE); b.setLayout(new BorderLayout(12, 0)); b.setBorder(new EmptyBorder(10, 16, 10, 16));
        JLabel msg = new JLabel("<html><b>" + r.name() + "</b> is out" + (r.date().isEmpty() ? "" : " (" + r.date() + ")") + ". You have " + installed
                + ". Download the installer for your system from the release page; your worlds and settings are kept.</html>");
        msg.setForeground(TEXT);
        JPanel btns = row();
        JButton dl = button("Download update", () -> { try { Desktop.getDesktop().browse(URI.create(r.url())); } catch (Exception e) { error("Open " + r.url() + " in a browser."); } });
        dl.setBackground(ROSE); dl.setForeground(Color.WHITE); dl.putClientProperty("marsh.gradient", Boolean.TRUE); btns.add(dl);
        btns.add(button("Skip this version", () -> {
            try { Files.createDirectories(dataRoot); Files.writeString(dataRoot.resolve("update_skip.txt"), r.tag() + "\n", StandardCharsets.UTF_8); } catch (IOException ignored) { }
            setUpdateBadge(false); hideUpdateBanner(); }));
        btns.add(button("Later", this::hideUpdateBanner));
        b.add(msg, BorderLayout.CENTER); b.add(btns, BorderLayout.EAST);
        JPanel wrap = new JPanel(new BorderLayout()); wrap.setBackground(BG); wrap.setBorder(new EmptyBorder(10, 12, 0, 12)); wrap.add(b);
        updateBanner = wrap; frame.add(wrap, BorderLayout.NORTH); setUpdateBadge(true); frame.revalidate(); frame.repaint();
    }

    void setUpdateBadge(boolean on) { JToggleButton u = nav.get("Updates"); if (u != null) { u.putClientProperty("marsh.badge", on); u.repaint(); } }

    void hideUpdateBanner() { if (updateBanner != null) { frame.remove(updateBanner); updateBanner = null; frame.revalidate(); frame.repaint(); } }

    String liveVersion() { return "Alpha v" + MarshintineUpdater.currentVersion(gameDir); }

    JComponent sidebar() {
        JPanel s = new JPanel(); s.setLayout(new BoxLayout(s, BoxLayout.Y_AXIS));
        s.setBackground(SURFACE); s.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, LINE), new EmptyBorder(20, 16, 16, 16)));
        s.setPreferredSize(new Dimension(270, 10));
        JLabel brand = new JLabel("MARSHINTINE"); brand.setFont(brand.getFont().deriveFont(Font.BOLD, HEAD_PT)); brand.setForeground(ROSE);
        JLabel sub = new JLabel("Old Valley " + liveVersion()); sub.setForeground(MUTED);
        add(s, brand); add(s, sub); s.add(Box.createVerticalStrut(18));

        RoundPanel card = new RoundPanel(CARD); card.setLayout(new BorderLayout(10, 4)); card.setBorder(new EmptyBorder(12, 12, 12, 12));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 92)); card.setAlignmentX(0f);
        JPanel txt = new JPanel(new GridLayout(2, 1)); txt.setOpaque(false);
        sideName.setFont(sideName.getFont().deriveFont(Font.BOLD)); sideName.setForeground(TEXT); txt.add(sideName); txt.add(sideBadge);
        card.add(sideAvatar, BorderLayout.WEST); card.add(txt, BorderLayout.CENTER);
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        card.addMouseListener(new MouseAdapter() { public void mouseClicked(MouseEvent e) { show("Profile"); } });
        s.add(card); s.add(Box.createVerticalStrut(8));

        profileBox = new JComboBox<>(); refreshProfiles();
        profileBox.addActionListener(e -> { refreshIdentity(); refreshFriends(); restartMesh(); });
        profileBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, profileBox.getPreferredSize().height)); profileBox.setAlignmentX(0f);
        profileBox.setToolTipText("Switch profile");
        s.add(profileBox); s.add(Box.createVerticalStrut(6));
        JButton add = flat("+ New profile", this::newProfile); add.setAlignmentX(0f); s.add(add);
        s.add(Box.createVerticalStrut(18));

        ButtonGroup g = new ButtonGroup();
        for (String[] n : new String[][]{{"Play", "\u25B6"}, {"Profile", "\u263A"}, {"Friends", "\u2665"}, {"IRC Chat", "#"}, {"Mods & Presets", "\u2726"}, {"Server", "\u2302"}, {"Updates", "\u21BB"}, {"Log", "\u2261"}}) {
            JToggleButton b = new NavButton(n[1] + "   " + n[0]);
            b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42)); b.setAlignmentX(0f);
            b.putClientProperty("JButton.buttonType", "toolBarButton");
            b.addActionListener(e -> show(n[0]));
            g.add(b); nav.put(n[0], b); s.add(b); s.add(Box.createVerticalStrut(2));
        }
        s.add(Box.createVerticalGlue());
        JLabel foot = new JLabel("<html>MarshLauncher " + VERSION + "<br>Java " + System.getProperty("java.version") + "</html>"); foot.setForeground(MUTED); foot.setFont(foot.getFont().deriveFont(12f));
        add(s, foot);
        return s;
    }

    static void add(JPanel p, JComponent c) { c.setAlignmentX(0f); p.add(c); }

    void show(String name) { pages.show(pageHost, name); JToggleButton b = nav.get(name); if (b != null) b.setSelected(true); if ("Play".equals(name)) refreshPlayReady(); if ("IRC Chat".equals(name)) { refreshChatLists(); renderChat(); } }

    /** A page: big title, a muted line, then the content. */
    static JPanel page(String title, String about, JComponent body) {
        JPanel p = new JPanel(new BorderLayout(0, 14)); p.setBackground(BG); p.setBorder(new EmptyBorder(22, 26, 22, 26));
        JPanel head = new JPanel(new GridLayout(2, 1)); head.setOpaque(false);
        JLabel t = new JLabel(title); t.setFont(t.getFont().deriveFont(Font.BOLD, HEAD_PT)); t.setForeground(TEXT);
        JLabel a = new JLabel(about); a.setForeground(MUTED);
        head.add(t); head.add(a);
        p.add(head, BorderLayout.NORTH); p.add(body, BorderLayout.CENTER);
        return p;
    }

    static JScrollPane scroll(JComponent c) { JScrollPane s = new JScrollPane(c); s.setBorder(BorderFactory.createLineBorder(LINE)); s.getViewport().setBackground(SURFACE); return s; }

    // ---- Play ------------------------------------------------------------------------------------

    /** The automated GitHub releases: newest first, each opens in the browser; the full list is one click away. */
    JComponent releasesPanel() {
        DefaultListModel<LauncherContent.Release> model = new DefaultListModel<>();
        JList<LauncherContent.Release> list = new JList<>(model); list.setBackground(SURFACE); list.setForeground(TEXT); list.setFixedCellHeight(30);
        list.setCellRenderer((l, r, i, sel, foc) -> { JLabel lab = new JLabel("  " + r.name() + (r.prerelease() ? "  (pre-release)" : "") + "   " + r.date()); lab.setOpaque(true); lab.setBackground(sel ? LINE : SURFACE); lab.setForeground(TEXT); return lab; });
        JLabel status = new JLabel("Loading the release list from GitHub..."); status.setForeground(MUTED);
        Runnable open = () -> { LauncherContent.Release r = list.getSelectedValue(); String u = r != null ? r.url() : LauncherContent.RELEASES_URL; try { Desktop.getDesktop().browse(URI.create(u)); } catch (Exception e) { error("Open " + u + " in a browser."); } };
        list.addMouseListener(new java.awt.event.MouseAdapter() { @Override public void mouseClicked(java.awt.event.MouseEvent e) { if (e.getClickCount() == 2) open.run(); } });
        JPanel bar = row();
        bar.add(button("Open selected release", open));
        bar.add(button("All releases on GitHub", () -> { try { Desktop.getDesktop().browse(URI.create(LauncherContent.RELEASES_URL)); } catch (Exception e) { error("Open " + LauncherContent.RELEASES_URL + " in a browser."); } }));
        bar.add(button("Soundtrack: Volume Alpha", () -> { try { Desktop.getDesktop().browse(URI.create(LauncherContent.SOUNDTRACK_URL)); } catch (Exception e) { error("Open " + LauncherContent.SOUNDTRACK_URL + " in a browser."); } }));   /* v0.1.130 */
        bar.add(status);
        JPanel p = new JPanel(new BorderLayout(0, 8)); p.setOpaque(false); p.add(scroll(list), BorderLayout.CENTER); p.add(bar, BorderLayout.SOUTH);
        new Thread(() -> {
            List<LauncherContent.Release> rs = LauncherContent.fetchReleases();
            SwingUtilities.invokeLater(() -> { for (LauncherContent.Release r : rs) model.addElement(r); status.setText(rs.isEmpty() ? "No releases reachable right now (offline?). " + LauncherContent.RELEASES_URL : rs.size() + " releases. Double-click one to open it."); });
        }, "releases").start();
        return p;
    }

    JPanel playPage() {
        List<LauncherContent.Notes> notes = LauncherContent.patchNotes(gameDir);
        JEditorPane view = htmlView();
        DefaultListModel<String> titles = new DefaultListModel<>();
        for (LauncherContent.Notes n : notes) titles.addElement(n.title().replace("Alpha ", ""));
        JList<String> list = new JList<>(titles); list.setBackground(SURFACE); list.setForeground(TEXT); list.setFixedCellHeight(34); list.setBorder(new EmptyBorder(4, 6, 4, 6));
        list.addListSelectionListener(e -> { int i = list.getSelectedIndex(); if (i >= 0) { view.setText(notesHtml(notes.get(i).title(), notes.get(i).body())); view.setCaretPosition(0); } });
        JScrollPane ls = scroll(list); ls.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, ls, scroll(view)); split.setDividerLocation(250); split.setBorder(null);
        thinDivider(split);
        Segmented tabs = new Segmented();
        tabs.addTab("Patch notes", split);
        JEditorPane dev = htmlView();
        Path devlog = LauncherContent.devlog(gameDir);
        try { dev.setText(devlog == null ? notesHtml("Devlog", "No devlog in the game folder yet: `DEVLOG_v0_1_20.md` arrives with the final Alpha, v0.1.20.") : notesHtml(devlog.getFileName().toString(), Files.readString(devlog, StandardCharsets.UTF_8))); }
        catch (IOException e) { dev.setText(notesHtml("Devlog", "Could not read " + devlog + ": " + e.getMessage())); }
        tabs.addTab("Devlog", scroll(dev));
        tabs.addTab("Releases", releasesPanel());   // automated GitHub builds for every OS
        if (!titles.isEmpty()) list.setSelectedIndex(0); else view.setText(notesHtml("Patch notes", "CHANGELOG.md was not found in " + gameDir + "."));

        RoundPanel bar = new RoundPanel(CARD); bar.setLayout(new BorderLayout(16, 0)); bar.setBorder(new EmptyBorder(14, 18, 14, 18));
        JPanel left = new JPanel(new GridLayout(3, 1, 0, 2)); left.setOpaque(false);
        JPanel r1 = row();
        JComboBox<LauncherContent.Preset> preset = presetCombo();
        discordCheck.setOpaque(false); r1.add(new JLabel("Seed")); r1.add(seedField);
        JPanel r2 = row(); r2.add(new JLabel("Preset")); r2.add(preset); r2.add(discordCheck);
        playStatus.setForeground(MUTED);
        left.add(r1); left.add(r2); left.add(playStatus);
        playButton = new PillButton("PLAY"); playButton.setFont(playButton.getFont().deriveFont(Font.BOLD, 20f)); playButton.setPreferredSize(new Dimension(190, 54));
        playButton.setBackground(ROSE); playButton.setForeground(Color.WHITE); playButton.putClientProperty("JButton.buttonType", "roundRect");
        playButton.putClientProperty("marsh.gradient", Boolean.TRUE);
        playButton.addActionListener(e -> play());
        bar.add(left, BorderLayout.CENTER); bar.add(playButton, BorderLayout.EAST);
        refreshPlayReady();

        JPanel body = new JPanel(new BorderLayout(0, 14)); body.setOpaque(false);
        body.add(tabs, BorderLayout.CENTER); body.add(bar, BorderLayout.SOUTH);
        // a hero card of in-game shots with the installed version and the newest patch title over it
        HeroPanel hero = new HeroPanel("Marshintine " + liveVersion(), notes.isEmpty() ? "Old Valley" : "Latest: " + notes.get(0).title().replace("Alpha ", ""));
        JPanel p = new JPanel(new BorderLayout(0, 16)); p.setBackground(BG); p.setBorder(new EmptyBorder(22, 26, 22, 26));
        p.add(hero, BorderLayout.NORTH); p.add(body, BorderLayout.CENTER);
        return p;
    }

    /**
     * Enables PLAY when this computer's own LWJGL jars and natives are there (natives-windows on Windows,
     * natives-linux on Linux, natives-macos on macOS, -arm64 on ARM). Other systems' natives are never asked for here:
     * only packaging/ needs those.
     */
    void refreshPlayReady() {
        if (playButton == null) return;
        boolean running = game != null && game.isAlive();
        List<String> missing = GameStarter.problems(gameDir, MarshintinePlatformPaths.os());
        playButton.setEnabled(missing.isEmpty() && !running);
        if (running) return;
        playStatus.setForeground(missing.isEmpty() ? MUTED : WARN);
        playStatus.setText(missing.isEmpty() ? (GameStarter.packaged(gameDir) ? "Ready: packaged game in " + gameDir : "Ready: starts the game from " + gameDir + " with Java " + System.getProperty("java.version") + " (no Gradle)")
                : "Before playing (" + GameStarter.natives(MarshintinePlatformPaths.os(), System.getProperty("os.arch", "")) + "): " + String.join("; ", missing));
        playStatus.setToolTipText(missing.isEmpty() ? null : "<html>" + String.join("<br>", missing) + "<br><br>Run uwu.starter.ps1 once (or gradlew classes) so Gradle downloads them, then come back to Play.</html>");
    }

    JComboBox<LauncherContent.Preset> presetCombo() {
        JComboBox<LauncherContent.Preset> c = new JComboBox<>(presetModel);
        c.setRenderer(new DefaultListCellRenderer() {
            public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean sel, boolean f) {
                Component x = super.getListCellRendererComponent(l, v, i, sel, f);
                if (v instanceof LauncherContent.Preset p && !p.available()) x.setForeground(MUTED);
                return x;
            }
        });
        c.addActionListener(e -> { if (c.getSelectedItem() instanceof LauncherContent.Preset p && !p.available()) { c.setSelectedIndex(0); playStatus.setText(p.name() + " arrives with Alpha v0.1.20."); } });
        return c;
    }

    static JEditorPane htmlView() {
        JEditorPane v = new JEditorPane("text/html", ""); v.setEditable(false); v.setBackground(SURFACE); v.setBorder(new EmptyBorder(14, 18, 14, 18));
        v.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);
        return v;
    }

    static String notesHtml(String title, String md) {
        return "<html><body style='color:#FDF7FA;font-family:sans-serif'><h1 style='color:#F472B6'>" + LauncherContent.esc(title) + "</h1>" + LauncherContent.markdownToHtml(md) + "</body></html>";
    }

    // ---- Profile ---------------------------------------------------------------------------------

    JPanel profilePage() {
        RoundPanel card = new RoundPanel(CARD); card.setLayout(new BorderLayout(22, 0)); card.setBorder(new EmptyBorder(22, 22, 22, 22));
        card.add(bigAvatar, BorderLayout.WEST);
        JPanel info = new JPanel(); info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS)); info.setOpaque(false);
        nameLabel.setFont(nameLabel.getFont().deriveFont(Font.BOLD, HEAD_PT + 4)); nameLabel.setForeground(TEXT);
        uuidLabel.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13)); uuidLabel.setForeground(MUTED);
        codeLabel.setFont(new Font(Font.MONOSPACED, Font.BOLD, 16)); codeLabel.setForeground(TEXT);
        add(info, nameLabel); add(info, uuidLabel); info.add(Box.createVerticalStrut(10)); add(info, codeLabel); info.add(Box.createVerticalStrut(8)); add(info, discordLabel);
        card.add(info, BorderLayout.CENTER);

        JPanel actions = new JPanel(new GridLayout(0, 3, 10, 10)); actions.setOpaque(false);
        actions.add(button("Edit display name", this::renameProfile));
        actions.add(button("Copy Friend Code", () -> copy(codeLabel.getText().replace("Friend code  ", ""), "Friend code copied.")));
        actions.add(button("Copy friend card", () -> { try { copy(Files.readString(profiles.profileDir(current()).resolve("card.txt")).trim(), "Friend card copied: paste it to a friend."); } catch (Exception e) { error(e.getMessage()); } }));
        linkButton = button("Link Discord (1-click)", () -> linkDiscord(current())); linkButton.setBackground(DISCORD); linkButton.setForeground(Color.WHITE);
        actions.add(linkButton);
        actions.add(button("Export .rbicrate backup...", this::exportBackup));
        actions.add(button("Import .rbicrate backup...", this::importBackup));
        actions.add(button("Auto-sync folder...", this::chooseSync));
        actions.add(button("Two-factor sign-in...", this::twoFactorSetup));   /* v0.1.215 */
        actions.add(button("Delete profile...", this::deleteProfile));

        JPanel body = new JPanel(new BorderLayout(0, 18)); body.setOpaque(false);
        JPanel actionsTop = new JPanel(new BorderLayout()); actionsTop.setOpaque(false); actionsTop.add(actions, BorderLayout.NORTH);
        body.add(card, BorderLayout.NORTH); body.add(actionsTop, BorderLayout.CENTER);
        JLabel note = new JLabel("<html>Your identity is an Ed25519 key: the UUID and #tag come from it, so renaming keeps both. The private key never leaves this computer except inside a backup sealed with your passphrase.</html>");
        note.setForeground(MUTED); body.add(note, BorderLayout.SOUTH);
        return page("Profile", "Who you are in Marshintine.", body);
    }

    void copy(String s, String msg) { Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(s), null); log("[PROFILE] " + msg); toast(msg); }

    void toast(String msg) {
        JWindow w = new JWindow(frame); JLabel l = new JLabel("  " + msg + "  "); l.setOpaque(true); l.setBackground(PLUM); l.setForeground(Color.WHITE); l.setBorder(new EmptyBorder(10, 14, 10, 14));
        w.add(l); w.pack();
        Point p = frame.getLocationOnScreen(); w.setLocation(p.x + frame.getWidth() - w.getWidth() - 24, p.y + frame.getHeight() - w.getHeight() - 24);
        w.setVisible(true);
        new javax.swing.Timer(2200, e -> w.dispose()) {{ setRepeats(false); start(); }};
    }

    void renameProfile() {
        UUID u = current(); if (u == null) return;
        try {
            MarshintineIdentity.Profile p = profiles.profile(u);
            String n = (String) JOptionPane.showInputDialog(frame, "New display name (3-16 letters, digits or _). Your #" + p.tag() + ", UUID and friend code stay the same.", "Edit display name", JOptionPane.PLAIN_MESSAGE, null, null, p.username);
            if (n == null || n.trim().equals(p.username)) return;
            profiles.rename(u, n.trim());
            int sel = profileBox.getSelectedIndex(); refreshProfiles(); profileBox.setSelectedIndex(sel); refreshIdentity();
            log("[PROFILE] Renamed to " + profiles.profile(u).display());
        } catch (Exception e) { error(e.getMessage()); }
    }

    // ---- Friends ---------------------------------------------------------------------------------

    JPanel friendsPage() {
        JList<String> list = new JList<>(friendModel); list.setBackground(SURFACE); list.setForeground(TEXT); list.setFixedCellHeight(36); list.setBorder(new EmptyBorder(4, 8, 4, 8));
        JPanel r = row();
        r.add(button("Add from card...", () -> {
            String c = JOptionPane.showInputDialog(frame, "Paste your friend's card (MRSHCARD1:...)");
            if (c == null) return;
            try {
                MarshintineFriends.Friend f = MarshintineFriends.readCard(c.trim());
                MarshintineFriends fr = MarshintineFriends.load(profiles.profileDir(current()));
                fr.add(f); fr.save(profiles.profileDir(current())); refreshFriends(); log("[FRIENDS] Added " + f.display());
            } catch (Exception e) { error("That card didn't check out: " + e.getMessage()); }
        }));
        r.add(button("Permission...", () -> {
            int i = list.getSelectedIndex(); if (i < 0) return;
            Object pick = JOptionPane.showInputDialog(frame, "What may they do in your realms?", "Permission", JOptionPane.QUESTION_MESSAGE, null, new Object[]{"VISITOR", "BUILDER", "ADMIN"}, "VISITOR");
            if (pick == null) return;
            MarshintineFriends fr = MarshintineFriends.load(profiles.profileDir(current()));
            MarshintineFriends.Friend f = fr.friends.get(friendIds.get(i)); if (f == null) return;
            f.permission = MarshintineFriends.Permission.valueOf(pick.toString());
            try { fr.save(profiles.profileDir(current())); } catch (IOException e) { error(e.getMessage()); }
            refreshFriends();
        }));
        r.add(button("Remove", () -> {
            int i = list.getSelectedIndex(); if (i < 0) return;
            MarshintineFriends fr = MarshintineFriends.load(profiles.profileDir(current()));
            fr.remove(friendIds.get(i));
            try { fr.save(profiles.profileDir(current())); } catch (IOException e) { error(e.getMessage()); }
            refreshFriends();
        }));
        JPanel body = new JPanel(new BorderLayout(0, 12)); body.setOpaque(false);
        body.add(scroll(list), BorderLayout.CENTER); body.add(r, BorderLayout.SOUTH);
        return page("Friends", "Friends can join your co-op realms and your server, and read #friends. Swap cards here or in game (F6).", body);
    }

    // ---- IRC chat (the same signed P2P mesh as the game) -----------------------------------------

    volatile MarshintineIrcMesh mesh;
    MarshintineIrcMesh.Mode wantedMode = MarshintineIrcMesh.Mode.OFFLINE, pausedMode;
    String chatChannel = MarshintineIrcMesh.LOBBY;
    final DefaultListModel<String> channelModel = new DefaultListModel<>(), peerModel = new DefaultListModel<>();
    final List<UUID> peerIds = new ArrayList<>();
    JEditorPane chatView; JList<String> channelList; JLabel chatState = new JLabel(" ");
    final JToggleButton[] modeButtons = new JToggleButton[3];
    JCheckBox filterBox;

    JPanel chatPage() {
        JPanel top = row();
        ButtonGroup g = new ButtonGroup();
        String[] names = {"Offline", "Friends-Only P2P", "Public P2P Mesh"};
        for (int i = 0; i < 3; i++) {
            MarshintineIrcMesh.Mode m = MarshintineIrcMesh.Mode.values()[i];
            JToggleButton b = new NavButton(names[i]); b.setSelected(i == 0); b.setHorizontalAlignment(SwingConstants.CENTER); g.add(b); modeButtons[i] = b; top.add(b);
            b.addActionListener(e -> setChatMode(m));
        }
        filterBox = new JCheckBox("Word filter", true); filterBox.setOpaque(false);
        filterBox.addActionListener(e -> { MarshintineIrcMesh m = mesh; if (m != null) m.filterWords = filterBox.isSelected(); });
        top.add(filterBox); chatState.setForeground(MUTED); top.add(chatState);

        channelList = new JList<>(channelModel); channelList.setBackground(SURFACE); channelList.setForeground(TEXT); channelList.setFixedCellHeight(30);
        channelList.addListSelectionListener(e -> { int i = channelList.getSelectedIndex(); if (i >= 0 && !e.getValueIsAdjusting()) { chatChannel = channelModel.get(i).replaceAll("\\s+\\(\\d+\\)$", ""); renderChat(); } });
        JList<String> peers = new JList<>(peerModel); peers.setBackground(SURFACE); peers.setForeground(TEXT); peers.setFixedCellHeight(28);
        JPanel peerBtns = new JPanel(new GridLayout(1, 2, 6, 0)); peerBtns.setOpaque(false);
        peerBtns.add(button("Whisper", () -> { int i = peers.getSelectedIndex(); MarshintineIrcMesh m = mesh; if (i < 0 || m == null) return; MarshintineIrcMesh.Peer p = m.peers.get(peerIds.get(i)); if (p != null) { chatChannel = "@" + p.name; renderChat(); } }));
        peerBtns.add(button("Block", () -> {
            int i = peers.getSelectedIndex(); MarshintineIrcMesh m = mesh; if (i < 0 || m == null) return;
            MarshintineIrcMesh.Peer p = m.peers.get(peerIds.get(i)); if (p == null) return;
            if (JOptionPane.showConfirmDialog(frame, "Block " + p.display() + " (" + p.uuid + ")? You won't see or pass on anything they send.", "Block", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
            m.friends.block(p.uuid, p.name); m.peers.remove(p.uuid);
            try { m.friends.save(profiles.profileDir(current())); } catch (IOException ex) { error(ex.getMessage()); }
            m.system("Blocked " + p.display() + " (saved to blocked.rbis)."); refreshChatLists();
        }));
        JPanel left = new JPanel(new GridLayout(2, 1, 0, 10)); left.setOpaque(false); left.setPreferredSize(new Dimension(250, 10));
        JPanel chBox = new JPanel(new BorderLayout(0, 4)); chBox.setOpaque(false); chBox.add(new JLabel("Channels"), BorderLayout.NORTH); chBox.add(scroll(channelList), BorderLayout.CENTER);
        JPanel pBox = new JPanel(new BorderLayout(0, 4)); pBox.setOpaque(false); pBox.add(new JLabel("Around"), BorderLayout.NORTH); pBox.add(scroll(peers), BorderLayout.CENTER); pBox.add(peerBtns, BorderLayout.SOUTH);
        left.add(chBox); left.add(pBox);

        chatView = htmlView();
        chatView.addHyperlinkListener(e -> { if (e.getEventType() == javax.swing.event.HyperlinkEvent.EventType.ACTIVATED) chipClicked(e.getDescription()); });
        JTextField input = new JTextField(); input.putClientProperty("JTextField.placeholderText", "Say something - /me /msg name text /join #channel /who /block name /seed /card");
        input.addActionListener(e -> { sendChat(input.getText()); input.setText(""); });
        JPanel center = new JPanel(new BorderLayout(0, 8)); center.setOpaque(false); center.add(scroll(chatView), BorderLayout.CENTER); center.add(input, BorderLayout.SOUTH);
        JPanel body = new JPanel(new BorderLayout(14, 10)); body.setOpaque(false);
        body.add(top, BorderLayout.NORTH); body.add(left, BorderLayout.WEST); body.add(center, BorderLayout.CENTER);
        return page("IRC Chat", "Zero-server chat with the people in game, every line signed with your Ed25519 key.", body);
    }

    /** A new mesh for the current profile (its signed session, friends, X25519 key and the bootstrap peers). */
    void restartMesh() {
        MarshintineIrcMesh old = mesh; mesh = null;
        if (old != null) old.setMode(MarshintineIrcMesh.Mode.OFFLINE, null);
        UUID u = current(); if (u == null || chatView == null) return;
        try {
            LauncherProfiles.Launch l = profiles.launch(u, null);
            MarshintineSession s = MarshintineSession.fromArgs(l.args().toArray(new String[0]), l.env(), System.currentTimeMillis() / 1000);
            java.security.KeyPair x = null;
            String xb = l.env().get("MARSHINTINE_X25519_KEY"), xp = l.env().get("MARSHINTINE_X25519_PUB");
            if (xb != null && xp != null) x = new java.security.KeyPair(MarshintineFriends.x25519Public(MarshintineIdentity.unb64(xp)), MarshintineFriends.x25519Private(MarshintineIdentity.unb64(xb)));
            MarshintineIrcMesh m = new MarshintineIrcMesh(s, MarshintineFriends.load(profiles.profileDir(u)), x);
            m.filterWords = filterBox.isSelected();
            try { m.myCard = Files.readString(profiles.profileDir(u).resolve("card.txt")).trim(); } catch (IOException ignored) { }
            try { for (java.net.InetSocketAddress a : MarshintineIrcMesh.bootstrapFrom(Files.readString(gameDir.resolve("data/marshintine_network.rbis"), StandardCharsets.UTF_8))) m.addBootstrap(a); } catch (IOException ignored) { }
            m.listeners.add(new MarshintineIrcMesh.Listener() {
                public void line(MarshintineIrcMesh.Line line) { SwingUtilities.invokeLater(() -> { refreshChatLists(); if (line.channel.equals(chatChannel)) renderChat(); }); }
                public void join(MarshintineIrcMesh.Peer p) { SwingUtilities.invokeLater(MarshLauncherApp.this::refreshChatLists); }
            });
            if (!s.verified) m.system("Chat can't sign as you: " + s.problem);
            mesh = m;
            if (wantedMode != MarshintineIrcMesh.Mode.OFFLINE && (game == null || !game.isAlive())) m.setMode(wantedMode, null);
        } catch (Exception e) { log("[CHAT] " + e.getMessage()); }
        refreshChatLists(); renderChat();
    }

    void setChatMode(MarshintineIrcMesh.Mode m) {
        if (m == MarshintineIrcMesh.Mode.PUBLIC && JOptionPane.showConfirmDialog(frame, "<html>In Public mode anyone on the mesh can see your name in #global and message you.<br>Your messages are signed, and you can block anyone with one click.<br><br>Go public?</html>", "Public P2P Mesh", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) { syncModeButtons(); return; }
        wantedMode = m;
        MarshintineIrcMesh mm = mesh; if (mm != null) mm.setMode(m, null);
        syncModeButtons();
    }

    void syncModeButtons() {
        MarshintineIrcMesh m = mesh; MarshintineIrcMesh.Mode cur = m == null ? MarshintineIrcMesh.Mode.OFFLINE : m.mode;
        modeButtons[cur.ordinal()].setSelected(true);
        chatState.setText(pausedMode != null ? "Paused while the game is open (the game uses the same identity)" : cur == MarshintineIrcMesh.Mode.OFFLINE ? "Nothing is sent or received." : (m.peers.size() + " around"));
    }

    /** While the game runs it has the chat (same profile, same port), so the launcher steps aside and comes back after. */
    void pauseChatForGame(boolean gameRunning) {
        MarshintineIrcMesh m = mesh;
        if (gameRunning && m != null && m.mode != MarshintineIrcMesh.Mode.OFFLINE) { pausedMode = m.mode; m.setMode(MarshintineIrcMesh.Mode.OFFLINE, null); }
        else if (!gameRunning && pausedMode != null) { MarshintineIrcMesh.Mode p = pausedMode; pausedMode = null; if (m != null) m.setMode(p, null); }
        SwingUtilities.invokeLater(this::syncModeButtons);
    }

    void sendChat(String text) {
        MarshintineIrcMesh m = mesh; if (m == null || text == null || text.isBlank()) return;
        long seed = 0; try { seed = Long.parseLong(seedField.getText().trim()); } catch (NumberFormatException ignored) { }
        if (text.startsWith("/seed") && text.trim().equals("/seed") && seedField.getText().isBlank()) { m.system("Type a seed after /seed, or set one on the Play page."); renderChat(); return; }
        if (m.command(chatChannel, text.trim(), seed)) {
            if (text.startsWith("/block") || text.startsWith("/unblock")) try { m.friends.save(profiles.profileDir(current())); } catch (IOException ignored) { }
            if (text.startsWith("/join ")) { String ch = MarshintineIrcMesh.canonical(text.substring(6).trim().startsWith("#") ? text.substring(6).trim() : "#" + text.substring(6).trim()); if (m.joined.contains(ch)) chatChannel = ch; }
        } else if (chatChannel.startsWith("@")) m.whisper(chatChannel.substring(1), text.trim());
        else m.say(chatChannel, text.trim(), false);
        refreshChatLists(); renderChat();
    }

    void chipClicked(String desc) {
        if (desc.startsWith("seed:")) { seedField.setText(desc.substring(5)); copy(desc.substring(5), "Seed " + desc.substring(5) + " copied and set for PLAY."); }
        else if (desc.startsWith("card:")) {
            try {
                MarshintineFriends.Friend f = MarshintineFriends.readCard(desc.substring(5));
                if (JOptionPane.showConfirmDialog(frame, "Add " + f.display() + " as a friend?", "Friend card", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
                MarshintineFriends fr = MarshintineFriends.load(profiles.profileDir(current())); fr.add(f); fr.save(profiles.profileDir(current()));
                MarshintineIrcMesh m = mesh; if (m != null) m.friends.add(f);
                refreshFriends(); toast("Added " + f.display());
            } catch (Exception e) { error("That card didn't check out: " + e.getMessage()); }
        }
    }

    void refreshChatLists() {
        MarshintineIrcMesh m = mesh;
        channelModel.clear(); peerModel.clear(); peerIds.clear();
        if (m == null) return;
        List<String> chans = new ArrayList<>(new TreeSet<>(m.joined));
        for (String k : m.history.keySet()) if (k.startsWith("@") && !chans.contains(k)) chans.add(k);
        if (!chans.contains(chatChannel)) chans.add(chatChannel);
        for (String c : chans) { int u = c.equals(chatChannel) ? 0 : m.unread.getOrDefault(c, 0); channelModel.addElement(c + (u > 0 ? "  (" + u + ")" : "")); }
        for (MarshintineIrcMesh.Peer p : m.peers.values()) {
            peerModel.addElement((m.friends.isFriend(p.uuid) ? "\u2605 " : "") + p.display() + (p.discord.isEmpty() ? "" : "  \u25CF Discord") + (p.joinable ? "  [joinable]" : ""));
            peerIds.add(p.uuid);
        }
        syncModeButtons();
    }

    void renderChat() {
        MarshintineIrcMesh m = mesh;
        if (chatView == null) return;
        StringBuilder h = new StringBuilder("<html><body style='color:#FDF7FA;font-family:sans-serif'><h2 style='color:#F472B6;margin:0 0 8px 0'>" + LauncherContent.esc(chatChannel) + "</h2>");
        if (m != null) {
            m.unread.remove(chatChannel);
            for (MarshintineIrcMesh.Line l : m.history.getOrDefault(chatChannel, List.of())) {
                String time = String.format("%tR", l.time);
                String text = LauncherContent.esc(l.text);
                for (String[] c : MarshintineIrcMesh.chips(l.text)) {
                    String label = c[0].equals("seed") ? "\u25B8 Seed " + c[1] : "\u2665 Add friend";
                    String link = "<a href='" + c[0] + ":" + c[1] + "' style='color:#F472B6'>[" + label + "]</a>";
                    String find = c[0].equals("seed") ? "(?i)\\[seed:\\s*" + java.util.regex.Pattern.quote(c[1]) + "]" : "(\\[Friend Card:\\s*)?" + java.util.regex.Pattern.quote(c[1]) + "]?";
                    text = text.replaceFirst(find, java.util.regex.Matcher.quoteReplacement(link));
                }
                String who = LauncherContent.esc(l.from);
                h.append("<div style='margin:3px 0'><span style='color:#7d6b8a'>").append(time).append("</span> ");
                if (l.system) h.append("<span style='color:#B8A6C4'><i>").append(text).append("</i></span>");
                else if (l.action) h.append("<span style='color:#c9a7ff'>* ").append(who).append(' ').append(text).append("</span>");
                else h.append("<b style='color:").append(l.mine ? "#F472B6" : "#8B93F8").append("'>").append(who).append("</b> ").append(text);
                h.append("</div>");
            }
        }
        chatView.setText(h.append("</body></html>").toString());
        chatView.setCaretPosition(chatView.getDocument().getLength());
    }

    // ---- Mods & presets --------------------------------------------------------------------------

    final List<LauncherContent.Mod> mods = new ArrayList<>();
    AbstractTableModel modTable;

    JPanel modsPage() {
        modTable = new AbstractTableModel() {
            final String[] cols = {"On", "Mod", "Signature", "File"};
            public int getRowCount() { return mods.size(); }
            public int getColumnCount() { return cols.length; }
            public String getColumnName(int c) { return cols[c]; }
            public Class<?> getColumnClass(int c) { return c == 0 ? Boolean.class : String.class; }
            public boolean isCellEditable(int r, int c) { return c == 0; }
            public Object getValueAt(int r, int c) { LauncherContent.Mod m = mods.get(r); return switch (c) { case 0 -> m.enabled(); case 1 -> m.name(); case 2 -> m.status(); default -> m.file().getFileName().toString(); }; }
            public void setValueAt(Object v, int r, int c) {
                LauncherContent.Mod m = mods.get(r);
                boolean on = Boolean.TRUE.equals(v);
                if (on && m.trust() == LauncherContent.Trust.BAD) { error(m.name() + " can't be switched on: " + m.detail()); return; }
                try { LauncherContent.setEnabled(m, on); log("[MODS] " + m.name() + (on ? " on" : " off")); } catch (IOException e) { error("Could not rename " + m.file().getFileName() + ": " + e.getMessage()); }
                refreshMods();
            }
        };
        JTable t = new JTable(modTable); t.setRowHeight(32); t.setFillsViewportHeight(true); t.setBackground(SURFACE);
        t.getColumnModel().getColumn(0).setMaxWidth(60);
        t.getColumnModel().getColumn(2).setCellRenderer(new javax.swing.table.DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable tb, Object v, boolean s, boolean f, int r, int c) {
                Component x = super.getTableCellRendererComponent(tb, v, s, f, r, c);
                if (!s && r < mods.size()) x.setForeground(switch (mods.get(r).trust()) { case TRUSTED -> GOOD; case SIGNED_UNKNOWN -> WARN; case BAD -> BAD; default -> MUTED; });
                return x;
            }
        });
        refreshMods();
        JPanel btns = row();
        btns.add(button("Add mod...", () -> {
            JFileChooser fc = new JFileChooser(); fc.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Marshintine mod (*.rbicrate)", "rbicrate"));
            if (fc.showOpenDialog(frame) != JFileChooser.APPROVE_OPTION) return;
            try { Path d = gameDir.resolve("mods"); Files.createDirectories(d); Files.copy(fc.getSelectedFile().toPath(), d.resolve(fc.getSelectedFile().getName()), StandardCopyOption.REPLACE_EXISTING); refreshMods(); }
            catch (IOException e) { error(e.getMessage()); }
        }));
        btns.add(button("Trust signer", () -> {
            int r = t.getSelectedRow(); if (r < 0) return;
            LauncherContent.Mod m = mods.get(r);
            if (m.trust() != LauncherContent.Trust.SIGNED_UNKNOWN) { error("Pick a signed mod whose key isn't trusted yet."); return; }
            if (JOptionPane.showConfirmDialog(frame, "<html>Trust every mod signed by key <b>" + m.signer() + "</b>?<br>Only do this if you know who made " + m.name() + ".</html>", "Trust signer", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
            try { LauncherContent.trust(gameDir, m.signer(), "trusted via " + m.name()); refreshMods(); } catch (IOException e) { error(e.getMessage()); }
        }));
        btns.add(button("Open mods folder", () -> { try { Path d = gameDir.resolve("mods"); Files.createDirectories(d); Desktop.getDesktop().open(d.toFile()); } catch (Exception e) { error(e.getMessage()); } }));
        btns.add(button("Refresh", this::refreshMods));

        RoundPanel presetCard = new RoundPanel(CARD); presetCard.setLayout(new BorderLayout(0, 8)); presetCard.setBorder(new EmptyBorder(14, 16, 14, 16));
        JLabel ph = new JLabel("New world"); ph.setFont(ph.getFont().deriveFont(Font.BOLD, 17f));
        JLabel about = new JLabel(" "); about.setForeground(MUTED);
        JComboBox<LauncherContent.Preset> preset = presetCombo();
        preset.addActionListener(e -> { if (preset.getSelectedItem() instanceof LauncherContent.Preset p) about.setText(p.about()); });
        about.setText(presetModel.getElementAt(0).about());
        JTextField seed2 = new JTextField(14); seed2.setDocument(seedField.getDocument());
        JPanel pr = new JPanel(new GridLayout(3, 1, 0, 4)); pr.setOpaque(false);
        JPanel pa = row(); pa.add(new JLabel("Preset")); pa.add(preset);
        JPanel pb = row(); pb.add(new JLabel("Seed")); pb.add(seed2); pb.add(button("Random", () -> seedField.setText(Long.toString(new Random().nextLong() >>> 16))));
        JLabel sh = new JLabel("Blank seed: pick or roll one in game. Seed and preset are used when PLAY makes a new world."); sh.setForeground(MUTED);
        pr.add(pa); pr.add(pb); pr.add(sh);
        presetCard.add(ph, BorderLayout.NORTH); presetCard.add(pr, BorderLayout.CENTER); presetCard.add(about, BorderLayout.SOUTH);

        JPanel modsBox = new JPanel(new BorderLayout(0, 8)); modsBox.setOpaque(false);
        JLabel mh = new JLabel("<html><b>Mods</b> &nbsp;<span style='color:#B8A6C4'>.rbicrate packs in mods/. Switched-off mods are renamed .disabled and are not loaded. Hashes are always checked; signatures are Ed25519 over the crate manifest.</span></html>");
        modsBox.add(mh, BorderLayout.NORTH); modsBox.add(scroll(t), BorderLayout.CENTER); modsBox.add(btns, BorderLayout.SOUTH);
        JPanel body = new JPanel(new BorderLayout(0, 16)); body.setOpaque(false);
        body.add(presetCard, BorderLayout.NORTH); body.add(modsBox, BorderLayout.CENTER);
        return page("Mods & Presets", "What gets loaded, and what a new world starts as.", body);
    }

    void refreshMods() { mods.clear(); mods.addAll(LauncherContent.mods(gameDir)); if (modTable != null) modTable.fireTableDataChanged(); }

    // ---- Server ----------------------------------------------------------------------------------

    JTextArea serverLog; JButton serverStart, serverStop, panelOpen; volatile String panelUrl; BufferedWriter serverIn;

    JPanel serverPage() {
        JTextField realm = new JTextField("Server Realm", 16), seed = new JTextField(14), port = new JTextField("48320", 6), panel = new JTextField("25580", 6);
        JCheckBox open = new JCheckBox("Anyone may join (as visitors)"), pub = new JCheckBox("Panel reachable from other computers");
        RoundPanel form = new RoundPanel(CARD); form.setLayout(new GridLayout(4, 1, 0, 6)); form.setBorder(new EmptyBorder(14, 16, 14, 16));
        JPanel a = row(); a.add(new JLabel("Realm")); a.add(realm); a.add(new JLabel("  Seed")); a.add(seed);
        JPanel a2 = row(); a2.add(new JLabel("Co-op port")); a2.add(port); a2.add(new JLabel("  Web panel port")); a2.add(panel);
        open.setOpaque(false); pub.setOpaque(false); JPanel b = row(); b.add(open); b.add(pub);
        JPanel c = row();
        serverStart = button("Launch Server (--server)", () -> startServer(realm.getText(), seed.getText(), parsePort(port.getText(), 48320), parsePort(panel.getText(), 25580), open.isSelected(), pub.isSelected()));
        serverStart.setBackground(ROSE); serverStart.setForeground(BG);
        serverStop = button("Stop server", () -> serverCommand("stop")); serverStop.setEnabled(false);
        panelOpen = button("Open web panel", () -> { try { Desktop.getDesktop().browse(URI.create(panelUrl)); } catch (Exception e) { error("Open " + panelUrl + " in a browser."); } }); panelOpen.setEnabled(false);
        c.add(serverStart); c.add(serverStop); c.add(panelOpen);
        form.add(a); form.add(a2); form.add(b); form.add(c);
        serverLog = new JTextArea(); serverLog.setEditable(false); serverLog.setBackground(new Color(0x11, 0x0D, 0x15)); serverLog.setForeground(MUTED); serverLog.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        JTextField cmd = new JTextField(); cmd.putClientProperty("JTextField.placeholderText", "Server command: say hello, list, kick name, ban name, time day, save, help");
        cmd.addActionListener(e -> { serverCommand(cmd.getText()); cmd.setText(""); });
        JPanel logBox = new JPanel(new BorderLayout(0, 6)); logBox.setOpaque(false); logBox.add(scroll(serverLog), BorderLayout.CENTER); logBox.add(cmd, BorderLayout.SOUTH);
        JPanel body = new JPanel(new BorderLayout(0, 14)); body.setOpaque(false); body.add(form, BorderLayout.NORTH); body.add(logBox, BorderLayout.CENTER);
        return page("Server", "A headless realm for your friends, saved automatically and run from a web panel (https://localhost:25580).", body);
    }

    static int parsePort(String s, int d) { try { int v = Integer.parseInt(s.trim()); return v > 0 && v < 65536 ? v : d; } catch (NumberFormatException e) { return d; } }

    void startServer(String realm, String seed, int port, int panelPort, boolean open, boolean pub) {
        UUID u = current(); if (u == null) { error("Make a profile first: the server runs as that profile."); return; }
        if (server != null && server.isAlive()) { error("The server is already running."); return; }
        LauncherProfiles.Launch l;
        try { l = profiles.launch(u, null); } catch (Exception e) { error("Could not start a session: " + e.getMessage()); return; }
        List<String> a = LauncherContent.serverArgs(l.args(), realm, seed, port, panelPort, open, pub);
        serverStart.setEnabled(false); serverLog.setText("");
        new Thread(() -> {
            String err = GameStarter.ensureCompiled(gameDir, m -> slog("[LAUNCHER] " + m));
            if (err != null) { slog("[ERROR] " + err); SwingUtilities.invokeLater(() -> serverStart.setEnabled(true)); return; }
            try {
                ProcessBuilder pb = new ProcessBuilder(GameStarter.commandLine(gameDir, a, MarshintinePlatformPaths.os(), Paths.get(System.getProperty("java.home"))));
                pb.environment().putAll(l.env()); pb.directory(gameDir.toFile()); pb.redirectErrorStream(true);
                Process p = pb.start(); server = p;
                serverIn = new BufferedWriter(new OutputStreamWriter(p.getOutputStream(), StandardCharsets.UTF_8));
                SwingUtilities.invokeLater(() -> serverStop.setEnabled(true));
                try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                    for (String line; (line = r.readLine()) != null; ) {
                        String url = LauncherContent.panelUrl(line);
                        if (url != null) { panelUrl = url; SwingUtilities.invokeLater(() -> panelOpen.setEnabled(true)); slog(line.replaceAll("token=\\S+", "token=(hidden: use Open web panel)")); }
                        else slog(line);
                    }
                }
                int exit = p.waitFor();
                slog("[LAUNCHER] Server exited (" + exit + ").");
            } catch (Exception ex) { slog("[ERROR] " + ex.getMessage()); }
            server = null; serverIn = null; panelUrl = null;
            SwingUtilities.invokeLater(() -> { serverStart.setEnabled(true); serverStop.setEnabled(false); panelOpen.setEnabled(false); });
        }, "server").start();
    }

    void serverCommand(String line) {
        BufferedWriter w = serverIn;
        if (w == null || line.isBlank()) return;
        try { w.write(line.trim()); w.newLine(); w.flush(); slog("> " + line.trim()); } catch (IOException e) { slog("[ERROR] " + e.getMessage()); }
    }

    void slog(String m) { SwingUtilities.invokeLater(() -> { serverLog.append(m + "\n"); serverLog.setCaretPosition(serverLog.getDocument().getLength()); }); }

    // ---- Updates (v0.1.11) ----------------------------------------------------------------------

    JTextArea updateLog;
    JLabel versionLabel;

    JPanel updatesPage() {
        MarshintineUpdater.Config cfg = MarshintineUpdater.Config.load(dataRoot);
        JPanel form = new JPanel(new GridLayout(5, 1, 6, 6)); form.setOpaque(false);
        versionLabel = new JLabel("Installed: Marshintine " + MarshintineUpdater.currentVersion(gameDir) + "   (game folder: " + gameDir + ")");
        JTextField url = new JTextField(cfg.updateUrl, 36), chan = new JTextField(cfg.channel, 8), key = new JTextField(cfg.trustedKey, 36);
        JCheckBox auto = new JCheckBox("Check when the launcher starts", cfg.autoCheck); auto.setOpaque(false);
        JPanel r1 = row(); r1.add(new JLabel("Update address (https://)")); r1.add(url); r1.add(new JLabel(" channel")); r1.add(chan);
        JPanel r2 = row(); r2.add(new JLabel("Trusted signing key")); r2.add(key);
        JPanel r3 = row();
        r3.add(button("Save", () -> { cfg.updateUrl = url.getText(); cfg.channel = chan.getText().isBlank() ? "stable" : chan.getText(); cfg.trustedKey = key.getText(); cfg.autoCheck = auto.isSelected();
            try { cfg.save(dataRoot); ulog("Saved " + dataRoot.resolve(MarshintineUpdater.CONFIG_FILE)); } catch (IOException e) { error("Could not save: " + e.getMessage()); } }));
        r3.add(button("Check for updates", () -> { bannerShownFor = ""; new Thread(this::checkForUpdate, "update-check").start(); if (!cfg.updateUrl.isBlank()) checkForUpdates(cfg, true); }));
        r3.add(button("Install patch file...", this::installLocalPatch));
        r3.add(button("Roll back last update", this::rollbackUpdate));
        r3.add(auto);
        JLabel n = new JLabel("Patches are .rbicrate files signed with your key; your worlds, options and the custom atlases are never touched."); n.setForeground(MUTED);
        form.add(versionLabel); form.add(r1); form.add(r2); form.add(r3); form.add(n);
        updateLog = new JTextArea(); updateLog.setEditable(false); updateLog.setBackground(SURFACE); updateLog.setForeground(TEXT); updateLog.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        for (String h : MarshintineUpdater.history(dataRoot)) updateLog.append(h + "\n");
        JPanel body = new JPanel(new BorderLayout(0, 12)); body.setOpaque(false); body.add(form, BorderLayout.NORTH); body.add(scroll(updateLog), BorderLayout.CENTER);
        if (cfg.autoCheck && !cfg.updateUrl.isBlank()) checkForUpdates(cfg, false);
        return page("Updates", "Signed patches for the game folder, with a backup and roll back.", body);
    }

    void ulog(String m) { SwingUtilities.invokeLater(() -> { if (updateLog != null) updateLog.append(m + "\n"); log("[UPDATE] " + m); }); }

    void checkForUpdates(MarshintineUpdater.Config cfg, boolean loud) {
        new Thread(() -> {
            try {
                String cur = MarshintineUpdater.currentVersion(gameDir);
                MarshintineUpdater.Release rel = MarshintineUpdater.check(cfg, cur);
                if (rel == null) { ulog("Up to date (" + cur + ")."); return; }
                ulog("Marshintine " + rel.version() + " is available: " + rel.notes());
                SwingUtilities.invokeLater(() -> {
                    int ok = JOptionPane.showConfirmDialog(frame, "<html>Marshintine <b>" + rel.version() + "</b> is available (you have " + cur + ").<br>" + rel.notes()
                            + "<br><br>Download and install it now? Your current files are backed up first.</html>", "Update", JOptionPane.YES_NO_OPTION);
                    if (ok == JOptionPane.YES_OPTION) new Thread(() -> {
                        try {
                            Path crate = MarshintineUpdater.download(cfg, rel, dataRoot);
                            applyPatch(crate, cfg.trustedKey, false);
                        } catch (Exception e) { ulog("Update failed: " + e.getMessage()); }
                    }, "marsh-update").start();
                });
            } catch (Exception e) { if (loud) ulog("Could not check for updates: " + e.getMessage()); }
        }, "marsh-update-check").start();
    }

    void installLocalPatch() {
        JFileChooser fc = new JFileChooser();
        fc.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Marshintine patch (*.rbicrate)", "rbicrate"));
        if (fc.showOpenDialog(frame) != JFileChooser.APPROVE_OPTION) return;
        Path crate = fc.getSelectedFile().toPath();
        String key = MarshintineUpdater.Config.load(dataRoot).trustedKey;
        new Thread(() -> applyPatch(crate, key, true), "marsh-patch").start();
    }

    /** Reads, checks and installs a patch; a local unsigned patch needs an explicit yes. */
    void applyPatch(Path crate, String key, boolean local) {
        try {
            MarshintineUpdater.Patch p;
            try { p = MarshintineUpdater.read(crate, key, false); }
            catch (IOException e) {
                if (!local || !(e.getMessage().contains("not signed") || e.getMessage().contains("no trusted"))) throw e;
                final boolean[] yes = {false};
                SwingUtilities.invokeAndWait(() -> yes[0] = JOptionPane.showConfirmDialog(frame, "<html>This patch can't be verified (" + e.getMessage() + ").<br>Its file hashes are fine, but anyone could have made it."
                        + "<br><br>Install it anyway?</html>", "Unverified patch", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION);
                if (!yes[0]) { ulog("Patch not installed."); return; }
                p = MarshintineUpdater.read(crate, key, true);
            }
            MarshintineUpdater.Result r = MarshintineUpdater.install(p, gameDir, dataRoot);
            ulog("Installed " + r.to() + " over " + r.from() + ": " + r.written() + " files written, " + r.deleted() + " removed. Backup: " + r.backup());
            SwingUtilities.invokeLater(() -> versionLabel.setText("Installed: Marshintine " + r.to() + "   (game folder: " + gameDir + ")"));
        } catch (Exception e) { ulog("Patch failed: " + e.getMessage()); }
    }

    void rollbackUpdate() {
        if (JOptionPane.showConfirmDialog(frame, "Undo the most recent update and put the previous files back?", "Roll back", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try {
            Path b = MarshintineUpdater.rollback(gameDir, dataRoot);
            ulog(b == null ? "There is no update to roll back." : "Rolled back (" + b.getFileName() + ").");
            versionLabel.setText("Installed: Marshintine " + MarshintineUpdater.currentVersion(gameDir) + "   (game folder: " + gameDir + ")");
        } catch (IOException e) { error("Roll back failed: " + e.getMessage()); }
    }

    // ---- small helpers ---------------------------------------------------------------------------

    static JPanel row() { JPanel r = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2)); r.setOpaque(false); return r; }
    static JButton button(String t, Runnable r) { JButton b = new PillButton(t); b.addActionListener(e -> r.run()); return b; }
    static JButton flat(String t, Runnable r) { JButton b = new JButton(t); b.addActionListener(e -> r.run()); b.setContentAreaFilled(false); b.setBorderPainted(false); b.setFocusPainted(false); b.setForeground(ROSE); b.setBorder(new EmptyBorder(4, 2, 4, 2)); b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); return b; }
    void log(String m) { if (console != null) { console.append(m + "\n"); console.setCaretPosition(console.getDocument().getLength()); } }

    UUID current() { int i = profileBox == null ? -1 : profileBox.getSelectedIndex(); return i < 0 || i >= boxIds.size() ? null : boxIds.get(i); }

    void refreshProfiles() {
        boxIds.clear(); profileBox.removeAllItems();
        for (UUID u : profiles.order) { try { profileBox.addItem(profiles.profile(u).display()); boxIds.add(u); } catch (IOException e) { /* a damaged crate is skipped */ } }
        if (profiles.last != null && boxIds.contains(profiles.last)) profileBox.setSelectedIndex(boxIds.indexOf(profiles.last));
    }

    void refreshIdentity() {
        UUID u = current();
        if (u == null) { sideName.setText("No profile"); sideBadge.setText(""); nameLabel.setText("No profile yet"); return; }
        try {
            MarshintineIdentity.Profile p = profiles.profile(u);
            Icon small = skinHead(gameDir.resolve("skins").resolve("default_skin.png"), 44), big = skinHead(gameDir.resolve("skins").resolve("default_skin.png"), 112);
            sideAvatar.setIcon(small); bigAvatar.setIcon(big);
            sideName.setText(p.display());
            nameLabel.setText("<html>" + LauncherContent.esc(p.username) + "<span style='color:#B8A6C4'>#" + p.tag() + "</span></html>");
            uuidLabel.setText("Ed25519 identity  " + u);
            codeLabel.setText("Friend code  " + MarshintineFriends.friendCode(p.publicKey));
            boolean linked = !p.discordId.isEmpty();
            sideBadge.setText(linked ? "\u25CF Discord linked" : "\u25CB Discord not linked"); sideBadge.setForeground(linked ? DISCORD.brighter() : MUTED);
            discordLabel.setText(linked ? "<html><span style='color:#8B93F8'>\u25CF Discord linked</span> &nbsp;" + LauncherContent.esc(p.discordName) + " <span style='color:#B8A6C4'>(" + p.discordId + ")</span></html>" : "<html><span style='color:#B8A6C4'>\u25CB Discord not linked</span></html>");
            if (linkButton != null) linkButton.setText(linked ? "Re-link Discord" : "Link Discord (1-click)");
        } catch (IOException e) { nameLabel.setText("Profile damaged: " + e.getMessage()); }
    }

    void refreshFriends() {
        friendModel.clear(); friendIds.clear();
        UUID u = current(); if (u == null) return;
        MarshintineFriends fr = MarshintineFriends.load(profiles.profileDir(u));
        for (MarshintineFriends.Friend f : fr.friends.values()) { friendModel.addElement(f.display() + "   \u00B7   " + f.permission.name().toLowerCase(Locale.ROOT)); friendIds.add(f.uuid); }
    }

    void newProfile() {
        String name = JOptionPane.showInputDialog(frame, "Username for the new profile (3-16 letters, digits or _):");
        if (name == null) return;
        try { UUID u = profiles.create(name.trim()); refreshProfiles(); profileBox.setSelectedIndex(boxIds.indexOf(u)); log("[PROFILE] Created " + profiles.profile(u).display()); }
        catch (IOException e) { error(e.getMessage()); }
    }

    void linkDiscord(UUID u) {
        if (u == null) return;
        if (linkButton != null) { linkButton.setEnabled(false); linkButton.setText("Waiting for Discord in your browser..."); }
        new Thread(() -> {
            try {
                DiscordOAuth.Account a = DiscordOAuth.link();
                profiles.setDiscord(u, a.id(), a.username());
                SwingUtilities.invokeLater(() -> { refreshIdentity(); log("[DISCORD] Linked " + a.username()); toast("Discord linked: " + a.username()); });
            } catch (Exception e) { SwingUtilities.invokeLater(() -> error("Discord linking failed: " + e.getMessage())); }
            SwingUtilities.invokeLater(() -> { if (linkButton != null) linkButton.setEnabled(true); refreshIdentity(); });
        }, "discord-link").start();
    }

    /** Onboarding: link before the window exists. */
    void linkDiscordBlocking(UUID u) {
        try { DiscordOAuth.Account a = DiscordOAuth.link(); profiles.setDiscord(u, a.id(), a.username()); }
        catch (Exception e) { error("Discord linking didn't finish (" + e.getMessage() + "). You can link later from the Profile page."); }
    }

    void exportBackup() {
        UUID u = current(); if (u == null) return;
        if (!askSecondFactor(u, "export a backup of this profile")) return;   /* v0.1.215 */
        JFileChooser fc = new JFileChooser(); fc.setSelectedFile(new File(profileBox.getSelectedItem().toString().replace('#', '-') + "-backup.rbicrate"));
        if (fc.showSaveDialog(frame) != JFileChooser.APPROVE_OPTION) return;
        char[] pass = newPassphrase(); if (pass == null) return;
        try { profiles.exportBackup(u, fc.getSelectedFile().toPath(), pass); log("[BACKUP] Saved " + fc.getSelectedFile()); toast("Backup saved."); } catch (IOException e) { error(e.getMessage()); }
    }

    void importBackup() {
        JFileChooser fc = new JFileChooser();
        fc.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Profile backup (*.rbicrate)", "rbicrate"));
        if (fc.showOpenDialog(frame) != JFileChooser.APPROVE_OPTION) return;
        char[] pass = askPassphrase("Import backup", "The backup's passphrase:"); if (pass == null) return;
        try { UUID u = profiles.importBackup(fc.getSelectedFile().toPath(), pass); refreshProfiles(); profileBox.setSelectedIndex(boxIds.indexOf(u)); log("[BACKUP] Restored " + profiles.profile(u).display()); }
        catch (IOException e) { error("Could not restore: " + e.getMessage()); }
    }

    void chooseSync() {
        JFileChooser fc = new JFileChooser(); fc.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (fc.showOpenDialog(frame) != JFileChooser.APPROVE_OPTION) return;
        char[] pass = newPassphrase(); if (pass == null) return;
        profiles.syncFolder = fc.getSelectedFile().getAbsolutePath(); profiles.syncPassphrase = pass;
        try { profiles.saveList(); for (UUID u : profiles.order) profiles.sync(u); log("[SYNC] Backups now go to " + profiles.syncFolder); } catch (IOException e) { error(e.getMessage()); }
    }

    // ------------------------------------------------------------------------------------------
    // Two-factor sign-in (v0.1.215)
    // ------------------------------------------------------------------------------------------

    /** Asks for the profile's second factor when it has one: true when a good code was given (or none is needed). */
    boolean askSecondFactor(UUID u, String why) {
        if (!profiles.twoFactor(u) || profiles.verified(u)) return true;
        for (int tries = 0; tries < 3; tries++) {
            long lock = profiles.lockedFor(u);
            if (lock > 0) { error("Too many wrong codes. Try again in " + ((lock + 999) / 1000) + " seconds."); return false; }
            String c = JOptionPane.showInputDialog(frame, "<html>Enter the 6-digit code from your authenticator app<br>(or one of your backup codes) to " + why + ".</html>", "Two-factor sign-in", JOptionPane.QUESTION_MESSAGE);
            if (c == null) return false;
            try {
                if (profiles.checkCode(u, c)) {
                    int left = profiles.backupsLeft(u);
                    if (left <= 2) toast(left == 0 ? "No backup codes left: make new ones under Two-factor sign-in." : left + " backup codes left.");
                    return true;
                }
            } catch (IOException e) { error(e.getMessage()); return false; }
            error("That code didn't work. Codes change every 30 seconds, and each one works once.");
        }
        return false;
    }

    void twoFactorSetup() {
        UUID u = current(); if (u == null) return;
        String who = String.valueOf(profileBox.getSelectedItem());
        if (profiles.twoFactor(u)) {
            String[] opts = {"New backup codes", "Turn off two-factor", "Close"};
            int ch = JOptionPane.showOptionDialog(frame, "<html>Two-factor sign-in is on for <b>" + who + "</b>.<br>" + profiles.backupsLeft(u) + " backup codes left.</html>",
                    "Two-factor sign-in", JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE, null, opts, opts[2]);
            if (ch == 0 && askSecondFactor(u, "make new backup codes")) {
                try { showBackupCodes(profiles.renewBackupCodes(u)); } catch (IOException e) { error(e.getMessage()); }
            } else if (ch == 1 && askSecondFactor(u, "turn off two-factor sign-in")) {
                try { profiles.disableTwoFactor(u); toast("Two-factor sign-in is off."); log("[PROFILE] Two-factor sign-in turned off for " + who + "."); } catch (IOException e) { error(e.getMessage()); }
            }
            return;
        }
        byte[] secret = MarshintineTotp.newSecret();
        String link = MarshintineTotp.otpauth(who.replace('#', '-'), secret);
        JLabel qr = new JLabel(new ImageIcon(MarshintineQr.image(MarshintineQr.encode(link), 5, 0x1E1622, 0xFFFFFF)));
        JTextField key = new JTextField(MarshintineTotp.grouped(secret)); key.setEditable(false); key.setFont(new Font(Font.MONOSPACED, Font.BOLD, 15));
        JTextField code = new JTextField(8); code.setFont(new Font(Font.MONOSPACED, Font.BOLD, 18));
        JPanel p = new JPanel(); p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.add(new JLabel("<html><b>1.</b> Scan this with an authenticator app on your phone.</html>")); p.add(qr);
        p.add(new JLabel("<html><b>2.</b> Or type this key into the app instead:</html>")); p.add(key);
        p.add(Box.createVerticalStrut(8));
        p.add(new JLabel("<html><b>3.</b> Enter the 6-digit code the app shows:</html>")); p.add(code);
        for (Component c : p.getComponents()) if (c instanceof JComponent j) j.setAlignmentX(0f);
        for (int tries = 0; tries < 3; tries++) {
            code.setText("");
            if (JOptionPane.showConfirmDialog(frame, p, "Turn on two-factor sign-in for " + who, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
            if (MarshintineTotp.match(secret, code.getText(), System.currentTimeMillis(), -1) >= 0) {
                List<String> backups = MarshintineTotp.newBackupCodes();
                try { profiles.enableTwoFactor(u, secret, backups); } catch (IOException e) { error(e.getMessage()); return; }
                log("[PROFILE] Two-factor sign-in turned on for " + who + ".");
                showBackupCodes(backups);
                return;
            }
            error("That code didn't match. Check the phone's clock is right and try the newest code.");
        }
    }

    void showBackupCodes(List<String> codes) {
        JTextArea t = new JTextArea(String.join("\n", codes)); t.setEditable(false); t.setFont(new Font(Font.MONOSPACED, Font.BOLD, 16)); t.setRows(codes.size());
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.add(new JLabel("<html><b>Your backup codes.</b> Keep them somewhere safe, away from your phone.<br>If you lose the phone, each code lets you in once. They won't be shown again.</html>"), BorderLayout.NORTH);
        p.add(t, BorderLayout.CENTER);
        String[] opts = {"Copy them", "I've saved them"};
        if (JOptionPane.showOptionDialog(frame, p, "Backup codes", JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE, null, opts, opts[1]) == 0) copy(String.join("\n", codes), "Backup codes copied.");
    }

    void deleteProfile() {
        UUID u = current(); if (u == null) return;
        if (!askSecondFactor(u, "delete this profile")) return;   /* v0.1.215 */
        if (JOptionPane.showConfirmDialog(frame, "Delete " + profileBox.getSelectedItem() + " from this computer? Without a backup the key is gone for good.", "Delete profile", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try { profiles.delete(u); refreshProfiles(); refreshIdentity(); refreshFriends(); } catch (IOException e) { error(e.getMessage()); }
    }

    // ------------------------------------------------------------------------------------------
    // Starting the game
    // ------------------------------------------------------------------------------------------

    void play() {
        UUID u = current();
        if (u == null) { error("Make a profile first."); return; }
        if (game != null && game.isAlive()) { error("Marshintine is already running."); return; }
        if (!askSecondFactor(u, "play as " + profileBox.getSelectedItem())) return;   /* v0.1.215 */
        LauncherProfiles.Launch l;
        try { l = profiles.launch(u, seedField.getText()); } catch (Exception e) { error("Could not start a session: " + e.getMessage()); return; }
        List<String> a = LauncherContent.playArgs(l.args(), seedField.getText(), (LauncherContent.Preset) presetModel.getSelectedItem());
        playButton.setEnabled(false); playButton.setText("Starting...");
        log("[BOOT] Launching Marshintine for " + profileBox.getSelectedItem() + "...");
        if (discordCheck.isSelected() && discord.connect(DiscordOAuth.CLIENT_ID)) discord.setActivity("Exploring the Old Valley", "Marshintine " + liveVersion());
        new Thread(() -> {
            String err = GameStarter.ensureCompiled(gameDir, m -> SwingUtilities.invokeLater(() -> { log("[LAUNCHER] " + m); playStatus.setText(m); }));
            if (err != null) { SwingUtilities.invokeLater(() -> { log("[ERROR] " + err); playStatus.setText("Could not start: see Log"); playStatus.setForeground(BAD); playButton.setEnabled(true); playButton.setText("PLAY"); show("Log"); }); return; }
            try {
                ProcessBuilder pb = GameStarter.command(gameDir, a);
                pb.environment().putAll(l.env());
                pb.directory(gameDir.toFile()); pb.redirectErrorStream(true);
                log("[BOOT] " + String.join(" ", redact(pb.command())));
                Process proc = pb.start(); game = proc; pauseChatForGame(true);
                SwingUtilities.invokeLater(() -> { playButton.setText("Playing"); playStatus.setForeground(GOOD); playStatus.setText("Marshintine is running."); });
                try (BufferedReader r = new BufferedReader(new InputStreamReader(proc.getInputStream(), StandardCharsets.UTF_8))) {
                    for (String line; (line = r.readLine()) != null; ) { final String m = line; SwingUtilities.invokeLater(() -> log(m)); }
                }
                int exit = proc.waitFor();
                SwingUtilities.invokeLater(() -> { log("[BOOT] Marshintine exited (" + exit + ")."); playButton.setText("PLAY"); refreshPlayReady(); playStatus.setForeground(exit == 0 ? MUTED : BAD); playStatus.setText(exit == 0 ? "Ready." : "The game stopped with code " + exit + ": see Log."); });
                if (discordCheck.isSelected()) discord.setActivity("In MarshLauncher", "Marshintine " + liveVersion());
            } catch (Exception ex) { SwingUtilities.invokeLater(() -> { log("[ERROR] " + ex.getMessage()); playButton.setEnabled(true); playButton.setText("PLAY"); }); }
            game = null; pauseChatForGame(false);
        }, "game").start();
    }

    /** The command for the log without the session token. */
    static List<String> redact(List<String> cmd) {
        List<String> out = new ArrayList<>(cmd);
        for (int i = 0; i + 1 < out.size(); i++) if (out.get(i).equals("--session")) out.set(i + 1, "(session)");
        for (int i = 0; i + 1 < out.size(); i++) if (out.get(i).equals("-cp")) { String cp = out.get(i + 1); if (cp.length() > 160) out.set(i + 1, cp.substring(0, 160) + "..."); }
        return out;
    }

    /** The face of a skin (with its hat layer), scaled with hard pixels and rounded corners. */
    static Icon skinHead(Path skinPath, int size) {
        BufferedImage face = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = face.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setClip(new RoundRectangle2D.Float(0, 0, size, size, size / 4f, size / 4f));
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        try {
            BufferedImage sheet = Files.exists(skinPath) ? ImageIO.read(skinPath.toFile()) : null;
            if (sheet != null) { g.drawImage(sheet, 0, 0, size, size, 8, 8, 16, 16, null); g.drawImage(sheet, 0, 0, size, size, 40, 8, 48, 16, null); }
            else { g.setPaint(new GradientPaint(0, 0, ROSE, size, size, PLUM)); g.fillRect(0, 0, size, size); }
        } catch (Exception e) { g.setColor(PLUM); g.fillRect(0, 0, size, size); }
        g.dispose();
        return new ImageIcon(face);
    }

    /** A rounded button drawn the same with or without FlatLaf: card colour, or the colour given with setBackground. */
    static class PillButton extends JButton {
        private static final long serialVersionUID = 1L;
        Color fill;
        PillButton(String t) {
            super(t); setContentAreaFilled(false); setFocusPainted(false); setBorderPainted(false); setOpaque(false);
            setForeground(TEXT); setBorder(new EmptyBorder(9, 16, 9, 16)); setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }
        @Override public void setBackground(Color c) { if (!(c instanceof javax.swing.plaf.UIResource)) fill = c; super.setBackground(c); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color base = fill != null ? fill : CARD;
            if (!isEnabled()) base = new Color(base.getRed(), base.getGreen(), base.getBlue(), 110);
            else if (getModel().isPressed()) base = base.darker();
            else if (getModel().isRollover()) base = fill != null ? base.brighter() : new Color(0x36, 0x2A, 0x42);
            if (Boolean.TRUE.equals(getClientProperty("marsh.gradient")) && isEnabled()) {
                boolean hot = getModel().isRollover() && !getModel().isPressed();
                Color a = hot ? ROSE.brighter() : ROSE, b = hot ? PLUM.brighter() : PLUM;
                if (getModel().isPressed()) { a = a.darker(); b = b.darker(); }
                g.setPaint(new GradientPaint(0, 0, a, getWidth(), getHeight(), b));
            } else g.setColor(base);
            g.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 14, 14));
            if (fill == null) { g.setColor(LINE); g.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 14, 14)); }
            g.dispose();
            super.paintComponent(g0);
        }
    }

    /** A sidebar page button: plain text, a soft highlight when hovered and a rose bar when selected. */
    static final class NavButton extends JToggleButton {
        private static final long serialVersionUID = 1L;
        NavButton(String t) {
            super(t); setContentAreaFilled(false); setFocusPainted(false); setBorderPainted(false); setOpaque(false);
            setHorizontalAlignment(SwingConstants.LEFT); setBorder(new EmptyBorder(9, 14, 9, 12)); setForeground(MUTED); setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addChangeListener(e -> setForeground(isSelected() ? TEXT : MUTED));
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (isSelected() || getModel().isRollover()) { g.setColor(isSelected() ? CARD : new Color(0x26, 0x1E, 0x2E)); g.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 12, 12)); }
            if (isSelected()) { g.setColor(ROSE); g.fill(new RoundRectangle2D.Float(0, 8, 4, getHeight() - 16, 4, 4)); }
            if (Boolean.TRUE.equals(getClientProperty("marsh.badge"))) { g.setColor(ROSE); int d = 9; g.fillOval(getWidth() - 22, (getHeight() - d) / 2, d, d); }
            g.dispose();
            super.paintComponent(g0);
        }
    }

    /** A panel with rounded corners. */
    static final class RoundPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        final Color fill, edge;
        RoundPanel(Color fill) { this(fill, LINE); }
        RoundPanel(Color fill, Color edge) { this.fill = fill; this.edge = edge; setOpaque(false); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(fill); g.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 18, 18));
            g.setColor(edge); g.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 18, 18));
            g.dispose();
            super.paintComponent(g0);
        }
    }

    // ---- Modern look (v0.1.64) ------------------------------------------------------------------

    /** A thin split-pane divider with no grip, the same with or without FlatLaf. */
    static void thinDivider(JSplitPane sp) {
        sp.setContinuousLayout(true); sp.setDividerSize(6);
        sp.setUI(new javax.swing.plaf.basic.BasicSplitPaneUI() {
            @Override public javax.swing.plaf.basic.BasicSplitPaneDivider createDefaultDivider() {
                return new javax.swing.plaf.basic.BasicSplitPaneDivider(this) {
                    private static final long serialVersionUID = 1L;
                    @Override public void paint(Graphics g) { g.setColor(BG); g.fillRect(0, 0, getWidth(), getHeight()); }
                };
            }
        });
        sp.setBorder(null);
    }

    /** Without FlatLaf: thin rounded scroll bars and flat drop-downs everywhere under {@code c}. */
    static void modernize(Component c) {
        if (c instanceof JScrollBar sb) {
            sb.setUI(new ThinScrollBarUI());
            sb.setPreferredSize(sb.getOrientation() == JScrollBar.VERTICAL ? new Dimension(10, 10) : new Dimension(10, 10));
        } else if (c instanceof JComboBox<?> cb) {
            cb.setUI(new javax.swing.plaf.basic.BasicComboBoxUI() {
                // the closed box shows its value plainly, never in the bright selection colour
                @Override public void paintCurrentValue(Graphics g, Rectangle bounds, boolean hasFocus) { super.paintCurrentValue(g, bounds, false); }
                @Override public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) { g.setColor(comboBox.getBackground()); g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height); }
                @Override protected JButton createArrowButton() {
                    JButton b = new JButton() {
                        private static final long serialVersionUID = 1L;
                        @Override protected void paintComponent(Graphics g0) {
                            Graphics2D g = (Graphics2D) g0.create(); g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                            g.setColor(MUTED); int x = getWidth() / 2, y = getHeight() / 2;
                            g.fillPolygon(new int[]{x - 5, x + 5, x}, new int[]{y - 2, y - 2, y + 4}, 3); g.dispose();
                        }
                    };
                    b.setBorder(new EmptyBorder(0, 0, 0, 0)); b.setContentAreaFilled(false); b.setFocusPainted(false); b.setOpaque(false);
                    return b;
                }
            });
            cb.setBackground(new Color(0x11, 0x0D, 0x15)); cb.setForeground(TEXT);
            cb.setBorder(BorderFactory.createCompoundBorder(new RoundLine(LINE, 10), new EmptyBorder(2, 6, 2, 2)));
        }
        if (c instanceof Container k) for (Component ch : k.getComponents()) modernize(ch);
        if (c instanceof JScrollPane sp) { modernize(sp.getVerticalScrollBar()); modernize(sp.getHorizontalScrollBar()); }
    }

    /** A rounded one-pixel border. */
    static final class RoundLine extends javax.swing.border.AbstractBorder {
        private static final long serialVersionUID = 1L;
        final Color c; final int arc;
        RoundLine(Color c, int arc) { this.c = c; this.arc = arc; }
        @Override public void paintBorder(Component comp, Graphics g0, int x, int y, int w, int h) {
            Graphics2D g = (Graphics2D) g0.create(); g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(c); g.draw(new RoundRectangle2D.Float(x, y, w - 1, h - 1, arc, arc)); g.dispose();
        }
        @Override public Insets getBorderInsets(Component comp) { return new Insets(3, 3, 3, 3); }
    }

    /** A scroll bar with a rounded thumb and no arrow buttons. */
    static final class ThinScrollBarUI extends javax.swing.plaf.basic.BasicScrollBarUI {
        @Override protected JButton createDecreaseButton(int o) { return zero(); }
        @Override protected JButton createIncreaseButton(int o) { return zero(); }
        static JButton zero() { JButton b = new JButton(); b.setPreferredSize(new Dimension(0, 0)); b.setMinimumSize(new Dimension(0, 0)); b.setMaximumSize(new Dimension(0, 0)); return b; }
        @Override protected void paintTrack(Graphics g, JComponent c, Rectangle r) { g.setColor(SURFACE); g.fillRect(r.x, r.y, r.width, r.height); }
        @Override protected void paintThumb(Graphics g0, JComponent c, Rectangle r) {
            if (r.isEmpty()) return;
            Graphics2D g = (Graphics2D) g0.create(); g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(isThumbRollover() ? MUTED : LINE.brighter());
            g.fill(new RoundRectangle2D.Float(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 8, 8)); g.dispose();
        }
    }

    /** Pill-shaped tabs over a card stack: a modern stand-in for JTabbedPane. */
    static final class Segmented extends JPanel {
        private static final long serialVersionUID = 1L;
        final CardLayout cards = new CardLayout(); final JPanel stack = new JPanel(cards); final JPanel strip = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        final ButtonGroup group = new ButtonGroup();
        Segmented() {
            super(new BorderLayout(0, 10)); setOpaque(false); stack.setOpaque(false); strip.setOpaque(false);
            add(strip, BorderLayout.NORTH); add(stack, BorderLayout.CENTER);
        }
        void addTab(String name, JComponent c) {
            JToggleButton b = new JToggleButton(name) {
                private static final long serialVersionUID = 1L;
                @Override protected void paintComponent(Graphics g0) {
                    Graphics2D g = (Graphics2D) g0.create(); g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    if (isSelected()) { g.setColor(CARD); g.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight())); g.setColor(ROSE); g.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight())); }
                    else if (getModel().isRollover()) { g.setColor(new Color(0x26, 0x1E, 0x2E)); g.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight())); }
                    g.dispose(); super.paintComponent(g0);
                }
            };
            b.setContentAreaFilled(false); b.setFocusPainted(false); b.setBorderPainted(false); b.setOpaque(false);
            b.setBorder(new EmptyBorder(7, 18, 7, 18)); b.setForeground(MUTED); b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            b.addChangeListener(e -> b.setForeground(b.isSelected() ? TEXT : MUTED));
            b.addActionListener(e -> cards.show(stack, name));
            group.add(b); strip.add(b); stack.add(c, name);
            if (group.getButtonCount() == 1) b.setSelected(true);
        }
    }

    /** The Play page's hero: in-game shots that cross-fade every few seconds, with a title over a soft shade. */
    static final class HeroPanel extends JComponent {
        private static final long serialVersionUID = 1L;
        final List<java.awt.image.BufferedImage> shots = new ArrayList<>();
        final String title, sub;
        int cur; float fade = 1f;
        HeroPanel(String title, String sub) {
            this.title = title; this.sub = sub;
            // hero/01.jpg, 02.jpg, ...: each release adds its best shot as the next number; the 12 newest are shown
            for (int i = 1; i <= 9999; i++) {   /* v0.1.158: past hero 99 too */
                try (java.io.InputStream in = MarshLauncherApp.class.getResourceAsStream(String.format("hero/%02d.jpg", i))) {
                    if (in == null) break;
                    java.awt.image.BufferedImage im = ImageIO.read(in); if (im != null) shots.add(im);
                } catch (IOException ignored) { }
            }
            while (shots.size() > 12) shots.remove(0);
            cur = shots.isEmpty() ? 0 : shots.size() - 1;   // open on the newest release's shot
            setPreferredSize(new Dimension(10, 210));
            if (shots.size() > 1) {
                javax.swing.Timer next = new javax.swing.Timer(9000, e -> { fade = 0f; cur = (cur + 1) % shots.size(); });
                javax.swing.Timer anim = new javax.swing.Timer(30, e -> { if (fade < 1f) { fade = Math.min(1f, fade + 0.04f); repaint(); } });
                next.start(); anim.start();
            }
        }
        void cover(Graphics2D g, java.awt.image.BufferedImage im, int w, int h) {
            double s = Math.max(w / (double) im.getWidth(), h / (double) im.getHeight());
            int dw = (int) Math.ceil(im.getWidth() * s), dh = (int) Math.ceil(im.getHeight() * s);
            g.drawImage(im, (w - dw) / 2, (h - dh) / 2, dw, dh, null);
        }
        @Override protected void paintComponent(Graphics g0) {
            int w = getWidth(), h = getHeight();
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            Shape clip = new RoundRectangle2D.Float(0, 0, w - 1, h - 1, 22, 22);
            g.setClip(clip);
            g.setColor(CARD); g.fillRect(0, 0, w, h);
            if (!shots.isEmpty()) {
                if (fade < 1f && shots.size() > 1) cover(g, shots.get((cur - 1 + shots.size()) % shots.size()), w, h);
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, fade));
                cover(g, shots.get(cur), w, h);
                g.setComposite(AlphaComposite.SrcOver);
            }
            g.setPaint(new GradientPaint(0, h * 0.25f, new Color(0x18, 0x13, 0x1D, 0), 0, h, new Color(0x18, 0x13, 0x1D, 235)));
            g.fillRect(0, 0, w, h);
            g.setPaint(new GradientPaint(0, 0, new Color(0x18, 0x13, 0x1D, 170), w * 0.6f, 0, new Color(0x18, 0x13, 0x1D, 0)));
            g.fillRect(0, 0, w, h);
            Font f = getFont() != null ? getFont() : new Font(Font.SANS_SERIF, Font.PLAIN, 15);
            g.setFont(f.deriveFont(Font.BOLD, HEAD_PT * 1.5f)); g.setColor(TEXT);
            g.drawString(title, 26, h - 52);
            g.setFont(f.deriveFont(Font.PLAIN, BODY_PT)); g.setColor(new Color(0xF2, 0xE6, 0xF0));
            g.drawString(sub, 28, h - 26);
            if (shots.size() > 1) {   // page dots, the current one a longer rose pill
                int x = w - 26 - (shots.size() - 1) * 13 - 18;
                for (int i = 0; i < shots.size(); i++) {
                    int dw = i == cur ? 18 : 7;
                    g.setColor(i == cur ? ROSE : new Color(255, 255, 255, 110));
                    g.fill(new RoundRectangle2D.Float(x, h - 26, dw, 7, 7, 7));
                    x += dw + 6;
                }
            }
            g.setClip(null); g.setColor(LINE); g.draw(clip);
            g.dispose();
        }
    }
}
