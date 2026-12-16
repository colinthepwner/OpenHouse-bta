package openhouse.mod.beta;

import net.minecraft.core.world.saveddata.maps.ItemMapSavedData;

public final class SMap {
    private SMap() { }
    public static ItemMapSavedData make(String n) { return new ItemMapSavedData(n); }
    public static void readFromNBT(net.minecraft.core.world.saveddata.SavedData d, com.mojang.nbt.tags.CompoundTag t) { d.load(t); }
    public static void writeToNBT(net.minecraft.core.world.saveddata.SavedData d, com.mojang.nbt.tags.CompoundTag t) { d.save(t); }
    public static int get_field_720(ItemMapSavedData d) { return d.x; }
    public static int get_field_721(ItemMapSavedData d) { return d.z; }
    public static byte get_field_722(ItemMapSavedData d) { return (byte) d.dimension; }
    public static byte get_field_723(ItemMapSavedData d) { return d.scale; }
    public static void set_field_720(ItemMapSavedData d, int n) { d.x = n; }
    public static void set_field_721(ItemMapSavedData d, int n) { d.z = n; }
    public static void set_field_722(ItemMapSavedData d, byte n) { d.dimension = n; }
    public static void set_field_723(ItemMapSavedData d, byte n) { d.scale = n; }
}
