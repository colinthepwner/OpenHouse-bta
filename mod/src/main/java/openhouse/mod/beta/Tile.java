package openhouse.mod.beta;

import com.mojang.nbt.tags.CompoundTag;

public interface Tile {
    void beta_readFromNBT(CompoundTag t);
    void beta_writeToNBT(CompoundTag t);
}
