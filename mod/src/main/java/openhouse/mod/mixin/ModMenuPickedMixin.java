package openhouse.mod.mixin;

import net.minecraft.client.gui.Screen;
import openhouse.mod.ModStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "io.github.prospector.modmenu.gui.ModListScreen", remap = false)
public abstract class ModMenuPickedMixin {
    @Inject(method = { "render", "drawScreen" }, at = @At("TAIL"), require = 0)
    private void openhouse$picked(int mx, int my, float delta, CallbackInfo ci) { ModStatus.draw_picked((Screen) (Object) this); }
}
