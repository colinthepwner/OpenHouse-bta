package openhouse.mod.mixin;

import net.minecraft.core.block.Block;
import net.minecraft.core.world.pos.TilePosc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.minecraft.client.world.WorldClientMP$WorldBlockPositionType", remap = false)
public interface BetaGuessAt {
    @Accessor("blockPos") TilePosc oh_at();
    @Accessor("block") Block<?> oh_block();
    @Accessor("delayTicks") void oh_wait(int n);
}
