package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.render.RenderGlobal;
import net.minecraft.client.render.block.model.BlockModel;
import net.minecraft.client.render.tessellator.TessellatorGeneral;
import net.minecraft.client.render.texture.stitcher.IconCoordinate;
import net.minecraft.core.world.WorldSource;
import net.minecraft.core.world.pos.TilePosc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = RenderGlobal.class, remap = false)
public abstract class CrackGuardMixin {
    @WrapOperation(method = "drawBlockBreaking", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/block/model/BlockModel;renderWithOverrideTexture(Lnet/minecraft/client/render/tessellator/TessellatorGeneral;Lnet/minecraft/core/world/WorldSource;Lnet/minecraft/core/world/pos/TilePosc;Lnet/minecraft/client/render/texture/stitcher/IconCoordinate;)Z"), require = 0)
    private boolean openhouse$guard(BlockModel<?> m, TessellatorGeneral t, WorldSource w, TilePosc at, IconCoordinate icon, Operation<Boolean> op) {
        return openhouse.mod.CrackGuard.render(t, m, () -> op.call(m, t, w, at, icon));
    }
}
