package openhouse.mod.mixin;

import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.block.entity.TileEntityDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = TileEntityDispatcher.class, remap = false)
public abstract class KeepTileMixin {
    @Inject(method = "createAndLoadEntity", at = @At("RETURN"), require = 0)
    private static void openhouse$skipped(CompoundTag tag, CallbackInfoReturnable<TileEntity> cir) {
        if (cir.getReturnValue() != null) return;
        try { openhouse.mod.MissingKeep.skipped(tag); } catch (Throwable t) { openhouse.mod.MissingKeep.oops(t); }
    }
}
