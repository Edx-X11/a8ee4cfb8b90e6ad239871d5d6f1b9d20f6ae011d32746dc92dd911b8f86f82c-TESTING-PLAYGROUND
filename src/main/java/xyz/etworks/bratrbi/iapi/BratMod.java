package xyz.etworks.bratrbi.iapi;

/**
 * BratRBI-iAPI: a mod. The game calls the three stages once each at start-up, every mod's stage before the next
 * stage of any mod: {@link #preInit} (register listeners and registry entries), {@link #init} (everything is
 * registered; set up what depends on others) and {@link #postInit} (the game is ready). Built-in modules such as
 * Better Light are BratMods too.
 */
public interface BratMod {
    /** A unique lower-case id, e.g. {@code betterlight}; it is also the owner name in reports. */
    String id();
    default String name() { return id(); }
    default String version() { return "1.0.0"; }
    default String description() { return ""; }
    default void preInit() {}
    default void init() {}
    default void postInit() {}
}
