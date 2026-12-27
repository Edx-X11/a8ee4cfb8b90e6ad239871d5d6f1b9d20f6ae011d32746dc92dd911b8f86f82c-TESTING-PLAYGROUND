package xyz.etworks.marshserver.api;

/** A jar plugin's main class: public, with a public no-argument constructor. */
public interface MarshServerPlugin {
    /** The server started (or the plugin was reloaded). Register commands and listeners here. */
    void onEnable(ServerContext ctx) throws Exception;
    /** The server is stopping or the plugin is being reloaded; its commands, listeners and tasks are removed after. */
    default void onDisable() throws Exception { }
}
