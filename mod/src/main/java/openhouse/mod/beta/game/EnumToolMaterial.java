package openhouse.mod.beta.game;

public class EnumToolMaterial implements Comparable<EnumToolMaterial> {
    private static final java.util.List<EnumToolMaterial> all = new java.util.ArrayList<>();
    public static EnumToolMaterial WOOD = new EnumToolMaterial("WOOD", 0, 0, 59, 2.0F, 0), STONE = new EnumToolMaterial("STONE", 1, 1, 131, 4.0F, 1), IRON = new EnumToolMaterial("IRON", 2, 2, 250, 6.0F, 2),
        EMERALD = new EnumToolMaterial("EMERALD", 3, 3, 1561, 8.0F, 3), GOLD = new EnumToolMaterial("GOLD", 4, 0, 32, 12.0F, 0);

    public int harvestLevel, maxUses, damageVsEntity;
    public float efficiencyOnProperMaterial;
    private final String name;
    private final int ord;

    public EnumToolMaterial(String n, int o) { name = n; ord = o; synchronized (all) { all.removeIf(m -> m.name.equals(n)); all.add(this); all.sort(null); } }
    public EnumToolMaterial(String n, int o, int lvl, int uses, float eff, int dmg) { this(n, o); harvestLevel = lvl; maxUses = uses; efficiencyOnProperMaterial = eff; damageVsEntity = dmg; }

    public int getMaxUses() { return maxUses; }
    public float getEfficiencyOnProperMaterial() { return efficiencyOnProperMaterial; }
    public int getDamageVsEntity() { return damageVsEntity; }
    public int getHarvestLevel() { return harvestLevel; }

    public static EnumToolMaterial[] values() { synchronized (all) { return all.toArray(new EnumToolMaterial[0]); } }
    public static EnumToolMaterial valueOf(String n) { for (EnumToolMaterial m : values()) if (m.name.equals(n)) return m; throw new IllegalArgumentException("no tool material " + n); }
    public final String name() { return name; }
    public final int ordinal() { return ord; }
    @Override public final int compareTo(EnumToolMaterial o) { return ord - o.ord; }
    @Override public String toString() { return name; }

    static EnumToolMaterial of(int beta) {
        if (beta >= 268 && beta <= 271 || beta == 290) return WOOD;
        if (beta >= 272 && beta <= 275 || beta == 291) return STONE;
        if (beta >= 276 && beta <= 279 || beta == 293) return EMERALD;
        if (beta >= 283 && beta <= 286 || beta == 294) return GOLD;
        return IRON;
    }
}
