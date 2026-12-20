package xyz.etworks.marshintine;

public class MarshintineUndergroundBossRegistry {

    public enum BossKind {
        CAIRNGORM_GOLEM("Cairngorm Colossal Golem",   120f, 5.5f, 0.48f, 0.52f, 0.60f, 85),
        ABYSSAL_LEVIATHAN("Loch Abyssal Leviathan",   110f, 5.0f, 0.24f, 0.46f, 0.84f, 86),
        SULFUR_SOVEREIGN("Sulfur Infernal Sovereign", 130f, 6.5f, 0.94f, 0.36f, 0.22f, 92),
        ROSE_ARCHON("E_DX Rose-Crystal Archon",       150f, 7.0f, 0.96f, 0.45f, 0.71f, 93);

        public final String title;
        public final float maxHp;
        public final float attackDamage;
        public final float r, g, b;
        public final int primaryTrophyId;

        BossKind(String title, float maxHp, float dmg, float r, float g, float b, int trophyId) {
            this.title = title;
            this.maxHp = maxHp;
            this.attackDamage = dmg;
            this.r = r; this.g = g; this.b = b;
            this.primaryTrophyId = trophyId;
        }
    }
}