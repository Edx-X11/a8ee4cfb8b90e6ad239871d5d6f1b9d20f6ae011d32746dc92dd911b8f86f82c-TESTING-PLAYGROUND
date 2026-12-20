package xyz.etworks.marshintine;

public class MarshintineBoatTypes {

    public enum HullType {
        HIGHLAND_ROWBOAT("Highland Oak Rowboat",      0.56f, 0.38f, 0.22f, 7.2f, false, false),
        CHERRY_SKIFF("E_DX Cherry Blossom Skiff",     0.92f, 0.54f, 0.72f, 8.4f, false, false),
        CRAFTER_CHEST_BOAT("Crofter Cargo Chest Boat",0.50f, 0.34f, 0.20f, 6.8f, true,  false),
        LOCH_SAIL_SLOOP("Loch Lomond Rose Sloop",     0.44f, 0.30f, 0.18f, 11.2f,true,  true),
        FROST_ICEBREAKER("Cairngorm Cobalt Icebreaker",0.34f, 0.48f, 0.68f, 9.6f, true,  true);

        public final String title;
        public final float r, g, b;
        public final float maxSpeed;
        public final boolean hasCargoHold;
        public final boolean hasWindSail;

        HullType(String title, float r, float g, float b, float maxSpeed, boolean cargo, boolean sail) {
            this.title = title;
            this.r = r; this.g = g; this.b = b;
            this.maxSpeed = maxSpeed;
            this.hasCargoHold = cargo;
            this.hasWindSail = sail;
        }
    }
}