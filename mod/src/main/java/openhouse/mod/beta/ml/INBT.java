package openhouse.mod.beta.ml;

import com.mojang.nbt.tags.CompoundTag;

public interface INBT {
    String getFnameNBT();
    void saveNBT(CompoundTag t);
    void loadNBT(CompoundTag t);
}
