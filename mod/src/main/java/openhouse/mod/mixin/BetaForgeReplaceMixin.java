package openhouse.mod.mixin;

import net.minecraft.core.block.Block;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.world.chunk.Chunk;
import net.minecraft.core.world.pos.ChunkPos;
import net.minecraft.core.world.pos.ChunkTilePosc;
import openhouse.mod.beta.Beta;
import openhouse.mod.beta.forge.ForgeHooks;
import openhouse.mod.beta.forge.IOverrideReplace;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Chunk.class, remap = false)
public abstract class BetaForgeReplaceMixin {
    @Inject(method = "setBlockIdData(Lnet/minecraft/core/world/pos/ChunkTilePosc;IIZ)Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$beta_replace(ChunkTilePosc at, int id, int data, boolean raw, CallbackInfoReturnable<Boolean> ci) {
        if (ForgeHooks.any_replace) ask(at.x(), at.y(), at.z(), id, ci);
    }

    @Inject(method = { "setBlockIDWithMetadata(IIIII)Z", "setBlockIDWithMetadataRaw(IIIII)Z" }, at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$beta_replace7(int x, int y, int z, int id, int data, CallbackInfoReturnable<Boolean> ci) {
        if (ForgeHooks.any_replace) ask(x, y, z, id, ci);
    }

    @Unique private void ask(int x, int y, int z, int id, CallbackInfoReturnable<Boolean> ci) {
        if (x < 0 || x > 15 || z < 0 || z > 15 || y < 0 || y > 255) return;
        Chunk c = (Chunk) (Object) this;
        Block<?> b = Blocks.getBlock(c.getBlockID(x, y, z));
        if (b == null || !(b.getLogic() instanceof IOverrideReplace)) return;
        IOverrideReplace o = (IOverrideReplace) b.getLogic();
        ChunkPos p = c.pos;
        try { if (!o.canReplaceBlock(c.world, p.x * 16 + x, y, p.z * 16 + z, Beta.to_beta(id))) ci.setReturnValue(o.getReplacedSuccess()); }
        catch (Throwable t) { Beta.log_once("replacing " + o.getClass().getName() + ": " + t); }
    }
}
