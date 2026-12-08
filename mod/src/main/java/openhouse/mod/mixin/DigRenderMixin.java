package openhouse.mod.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.render.WorldRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = WorldRenderer.class, remap = false)
public abstract class DigRenderMixin {
    @Unique private boolean openhouse$drawn;

    @Inject(method = "renderWorld", at = @At("HEAD"), require = 0)
    private void openhouse$frame(float pt, long until, CallbackInfo ci) { openhouse$drawn = false; }

    @ModifyArg(method = "renderWorld", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/util/debug/Debug;change(Ljava/lang/String;)V"), index = 0, require = 0)
    private String openhouse$cracks(String step) {
        if (!openhouse$drawn && "outline".equals(step)) {
            openhouse$drawn = true;
            try { openhouse.mod.Dig.render(Minecraft.getMinecraft(), openhouse$pt()); } catch (Throwable ignored) { }
        }
        return step;
    }

    @Unique
    private static float openhouse$pt() {
        try { return Minecraft.getMinecraft().timer.partialTicks; } catch (Throwable t) { return 1f; }
    }
}
