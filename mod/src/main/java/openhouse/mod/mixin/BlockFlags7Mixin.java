package openhouse.mod.mixin;

import net.minecraft.core.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(value = Block.class, remap = false)
public abstract class BlockFlags7Mixin implements openhouse.mod.Flags7 {
    @Unique public boolean openhouse$immovable7;
    @Unique public boolean openhouse$tells7;
    @Unique public int openhouse$drop7;

    @Override public boolean openhouse$immovable() { return openhouse$immovable7; }
    @Override public int openhouse$drop() { return openhouse$drop7; }
}
