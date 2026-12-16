package openhouse.mod.mixin;

import net.minecraft.client.gui.container.ScreenContainerAbstract;
import openhouse.mod.beta.ml.ModLoader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = ScreenContainerAbstract.class, remap = false)
public abstract class BetaTipMixin {
    private static final String TIP = "Lnet/minecraft/client/gui/TooltipElement;render(Ljava/lang/CharSequence;IIII)V";
    @ModifyArg(method = "render", at = @At(value = "INVOKE", target = TIP), index = 3, require = 0)
    private int openhouse$tip_x(int x) { return ModLoader.over_screens() ? 12 : x; }
    @ModifyArg(method = "render", at = @At(value = "INVOKE", target = TIP), index = 4, require = 0)
    private int openhouse$tip_y(int y) { return ModLoader.over_screens() ? -12 : y; }
}
