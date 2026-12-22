package openhouse.mod.mixin;

import net.fabricmc.loader.api.metadata.ModMetadata;
import openhouse.mod.Holiday;
import openhouse.mod.ModIcons;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "io.github.prospector.modmenu.gui.ModListEntry", remap = false)
public abstract class ModMenuIconMixin {
    @Shadow @Final protected ModMetadata metadata;

    @Inject(method = "render", at = @At("TAIL"), require = 0)
    private void openhouse$status(int index, int y, int x, int w, int h, int mx, int my, boolean sel, float delta, CallbackInfo ci) {
        if (metadata != null) openhouse.mod.ModStatus.draw(metadata.getId(), x, y);
    }

    @Inject(method = "createIcon", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$holiday(CallbackInfoReturnable<java.awt.image.BufferedImage> cir) {
        if (metadata == null) return;
        if (!"openhouse".equals(metadata.getId())) {
            java.awt.image.BufferedImage made = ModIcons.missing(metadata);
            if (made != null) cir.setReturnValue(made);
            return;
        }
        String p = Holiday.icon512();
        if (p == null) return;
        try (java.io.InputStream in = Holiday.class.getResourceAsStream(p)) {
            if (in != null) cir.setReturnValue(javax.imageio.ImageIO.read(in));
        } catch (Exception ignored) { }
    }
}
