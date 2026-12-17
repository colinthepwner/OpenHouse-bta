package openhouse.mod.mixin;

import net.minecraft.core.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Items.class, remap = false)
public abstract class BetaBootMixin {
    @Inject(method = "init", at = @At("TAIL"), require = 0)
    private static void openhouse$beta_boot(CallbackInfo ci) {
        try { openhouse.mod.beta.ml.Boot.ready(); } catch (Throwable t) { System.out.println("[RUBE beta] start: " + t); }

        for (String n : new String[] { "openhouse.v8.Old71", "openhouse.v7.Old71" }) try { Class.forName(n).getMethod("items_ready").invoke(null); } catch (ReflectiveOperationException | LinkageError ignored) { }
    }
}
