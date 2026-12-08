package openhouse.mod.mixin;

import net.minecraft.client.net.thread.ThreadDownloadImage;
import openhouse.mod.AssistSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ThreadDownloadImage.class, remap = false)
public abstract class ThreadDownloadImageMixin {
    @Inject(method = "run", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$assist_skin(CallbackInfo ci) {
        ThreadDownloadImage self = (ThreadDownloadImage) (Object) this;
        if (openhouse.mod.SteveSkin.ours(self.url)) {
            ci.cancel();
            try {
                java.awt.image.BufferedImage im = openhouse.mod.SteveSkin.image(self.url);
                if (im != null) self.texture.image = self.imageParser != null ? self.imageParser.parseImage(im) : im;
            } catch (Exception e) { openhouse.mod.OpenHouseMod.LOG.info("steve skin: {}", e.toString()); }
            return;
        }
        if (!AssistSkin.URL.equals(self.url)) return;
        ci.cancel();
        try {
            java.awt.image.BufferedImage im = AssistSkin.image();
            self.texture.image = self.imageParser != null ? self.imageParser.parseImage(im) : im;
        } catch (Exception e) { openhouse.mod.OpenHouseMod.LOG.info("assistant skin: {}", e.toString()); }
    }
}
