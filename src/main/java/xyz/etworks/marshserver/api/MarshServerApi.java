package xyz.etworks.marshserver.api;

/**
 * MarshServerApi (Alpha v0.1.167): the plugin API of the Marshintine dedicated server, the server counterpart of the
 * game's MarshPlugApi. A jar plugin implements {@link MarshServerPlugin}; RBIScript and RbiJS plugins reach the same
 * features through their {@code server} / {@code marsh} globals.
 *
 * <p>A jar plugin carries {@code marsh-plugin.rbis} at the root of the jar:
 * <pre>
 * plugin({
 *   name: "welcome",            // letters, digits, - and _ (its config folder is plugins/config/welcome/)
 *   version: "1.0.0",
 *   main: "com.example.Welcome",
 *   api: 1,                     // the MarshServerApi version it was written for
 *   game_min: "0.1.167",        // optional: the oldest game version it runs on
 *   game_max: "",               // optional: the newest; a newer server disables it as outdated
 *   description: "Greets players"
 * })
 * </pre>
 */
public final class MarshServerApi {
    private MarshServerApi() {}
    /** Raised when the API changes in a way old plugins could notice; a plugin asking for a newer one is not loaded. */
    public static final int VERSION = 1;
    public static final String MANIFEST = "marsh-plugin.rbis";
}
