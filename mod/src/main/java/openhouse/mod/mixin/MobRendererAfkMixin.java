package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.render.entity.MobRenderer;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.core.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.useless.dragonfly.models.entity.StaticEntityModel;

@Mixin(value = MobRenderer.class, remap = false)
public abstract class MobRendererAfkMixin {
    @Inject(method = "getRenderAlpha", at = @At("RETURN"), cancellable = true, require = 0)
    private void openhouse$afk(Mob m, float pt, CallbackInfoReturnable<Float> cir) {
        try {
            float a = openhouse.mod.Afk.alpha(m);
            if (a < 1) cir.setReturnValue(cir.getReturnValue() * a);
        } catch (Throwable ignored) { }
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lorg/useless/dragonfly/models/entity/StaticEntityModel;render()V"), require = 0)
    private void openhouse$depth_first(StaticEntityModel model, Operation<Void> op) {
        if (GLRenderer.getDepthMask()) { op.call(model); return; }
        GLRenderer.setColorMask(false, false, false, false);
        GLRenderer.setDepthMask(true);

        org.lwjgl.opengl.GL11.glEnable(org.lwjgl.opengl.GL11.GL_POLYGON_OFFSET_FILL);
        org.lwjgl.opengl.GL11.glPolygonOffset(1f, 2f);
        op.call(model);
        org.lwjgl.opengl.GL11.glPolygonOffset(0f, 0f);
        org.lwjgl.opengl.GL11.glDisable(org.lwjgl.opengl.GL11.GL_POLYGON_OFFSET_FILL);
        GLRenderer.setColorMask(true, true, true, true);
        GLRenderer.setDepthMask(false);
        op.call(model);
    }
}
