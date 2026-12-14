package openhouse.mod.mixin;

import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.entity.Entity;
import openhouse.mod.Stamped;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(value = {Entity.class, TileEntity.class}, remap = false)
public abstract class WorldThreadStampMixin implements Stamped {
    @Unique private int openhouse$wt_stamp;
    @Override public int openhouse$stamp() { return openhouse$wt_stamp; }
    @Override public void openhouse$stamp(int t) { openhouse$wt_stamp = t; }
}
