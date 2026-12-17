package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.world.chunk.ChunkLoaderLegacy;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ChunkLoaderLegacy.class)
public abstract class TileSaveMixin {
    @WrapOperation(method = "storeChunkInCompound", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/block/entity/TileEntity;writeToNBT(Lcom/mojang/nbt/tags/CompoundTag;)V"), require = 0)
    private static void openhouse$tile(TileEntity te, CompoundTag tag, Operation<Void> op) {
        try { op.call(te, tag); } catch (RuntimeException | LinkageError e) { openhouse.mod.MissingKeep.bad_tile(te, e); }
    }
}
