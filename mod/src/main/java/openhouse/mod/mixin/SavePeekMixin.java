package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.world.save.LevelStorageBase;
import openhouse.mod.SaveFileGuard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = LevelStorageBase.class, remap = false)
public abstract class SavePeekMixin {
    @WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/world/save/LevelStorageBase;lockSession()V"), require = 0)
    private void openhouse$no_lock(LevelStorageBase self, Operation<Void> op) { if (!SaveFileGuard.peeking()) op.call(self); }
}
