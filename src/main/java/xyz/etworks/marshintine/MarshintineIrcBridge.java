package xyz.etworks.marshintine;

import java.util.Locale;

/** Alpha v0.1.20: the chat-mesh channel a hosted realm's chat is bridged with: {@code #server-<realm>}. */
public final class MarshintineIrcBridge {
    private MarshintineIrcBridge() { }
    public static String channelFor(String realm) {
        String r = realm == null ? "" : realm.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]+", "-").replaceAll("(^-+|-+$)", "");
        if (r.isEmpty()) r = "realm";
        if (r.length() > 24) r = r.substring(0, 24);
        return "#server-" + r;
    }
}
