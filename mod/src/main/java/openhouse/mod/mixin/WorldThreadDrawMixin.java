package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.render.EntityRendererDispatcher;
import net.minecraft.client.render.RenderGlobal;
import net.minecraft.client.render.TileEntityRenderDispatcher;
import net.minecraft.client.render.camera.ICamera;
import net.minecraft.client.render.tessellator.TessellatorGeneral;
import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.world.World;
import openhouse.mod.WorldThread;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = RenderGlobal.class, remap = false)
public abstract class WorldThreadDrawMixin {
    @WrapOperation(method = "renderEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/EntityRendererDispatcher;renderEntity(Lnet/minecraft/client/render/tessellator/TessellatorGeneral;Lnet/minecraft/core/entity/Entity;F)V"))
    private void openhouse$wt_ent(EntityRendererDispatcher d, TessellatorGeneral t, Entity e, float pt, Operation<Void> op) {
        if (WorldThread.passing && e.removed) return;
        op.call(d, t, e, WorldThread.pt(e, pt));
    }

    @WrapOperation(method = "renderEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/TileEntityRenderDispatcher;renderTileEntity(Lnet/minecraft/client/render/tessellator/TessellatorGeneral;Lnet/minecraft/client/render/camera/ICamera;Lnet/minecraft/core/world/World;Lnet/minecraft/core/block/entity/TileEntity;F)V"))
    private void openhouse$wt_te(TileEntityRenderDispatcher d, TessellatorGeneral t, ICamera c, World w, TileEntity te, float pt, Operation<Void> op) {
        op.call(d, t, c, w, te, WorldThread.pt(te, pt));
    }
}
