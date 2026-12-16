package openhouse.mod.beta;

import net.minecraft.core.enums.ArtType;

public final class SArt {
    private SArt() { }
    public static ArtType[] values() { return ArtType.values.toArray(new ArtType[0]); }
    public static ArtType valueOf(String n) {
        ArtType a = ArtType.map.get(n);
        if (a == null) throw new IllegalArgumentException(n);
        return a;
    }
    public static String get_title(ArtType a) { return a.key; }
    public static int ordinal(ArtType a) { return ArtType.values.indexOf(a); }
    public static String name(ArtType a) { return a.key; }
}
