package openhouse.mod.beta.game;

import com.mojang.nbt.tags.CompoundTag;

public abstract class MapDataBase extends net.minecraft.core.world.saveddata.SavedData {
    public MapDataBase(String n) { super(n); }

    @Override public void load(CompoundTag t) { readFromNBT(t); }
    @Override public void save(CompoundTag t) { writeToNBT(t); }

    public abstract void readFromNBT(CompoundTag t);
    public abstract void writeToNBT(CompoundTag t);
}
