package openhouse.mod.mixin;

import net.minecraft.core.block.Blocks;
import net.minecraft.core.block.Block;
import net.minecraft.core.world.World;
import net.minecraft.core.world.pos.TilePosc;
import openhouse.mod.beta.ml.SAPI;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = World.class, remap = false)
public abstract class BetaBlockSetMixin {
    @ModifyVariable(method = { "setBlockType", "setBlockTypeData", "setBlockTypeDataRaw" }, at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private Block<?> openhouse$beta_swap(Block<?> b, TilePosc p) { return SAPI.watched() && !((World) (Object) this).isClientSide ? SAPI.set((World) (Object) this, p.x(), p.y(), p.z(), b) : b; }

    @ModifyVariable(method = { "setBlock(IIII)Z", "setBlockAndMetadata(IIIII)Z" }, at = @At("HEAD"), argsOnly = true, ordinal = 3, require = 0)
    private int openhouse$beta_swap7(int id, int x, int y, int z) {
        if (id <= 0 || !SAPI.watched() || ((World) (Object) this).isClientSide) return id;
        Block<?> b = Blocks.getBlock(id), to = SAPI.set((World) (Object) this, x, y, z, b);
        return to == b ? id : to == null || to == Blocks.AIR ? 0 : to.id();
    }
}
