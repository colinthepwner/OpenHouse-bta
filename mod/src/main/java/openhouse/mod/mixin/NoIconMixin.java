package openhouse.mod.mixin;

import net.minecraft.client.render.item.model.ItemModelStandard;
import net.minecraft.client.render.tessellator.TessellatorGeneral;
import net.minecraft.client.render.texture.stitcher.IconCoordinate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ItemModelStandard.class, remap = false)
public abstract class NoIconMixin {
    @Unique private static boolean openhouse$told;

    @Inject(method = "renderCoordinate", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$no_icon(TessellatorGeneral t, IconCoordinate c, byte light, int color, boolean items3d, boolean mirror, CallbackInfo ci) {
        if (c != null) return;
        ci.cancel();
        if (!openhouse$told) {
            openhouse$told = true;
            System.out.println("[OpenHouse] an item with no picture was asked to be drawn (a mod's item without a model): left out");
        }
    }
}
