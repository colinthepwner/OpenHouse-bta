package openhouse.mod.mixin;

import net.minecraft.client.option.GameSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = GameSettings.class, remap = false)
public abstract class Settings7EarlyMixin {
    @Inject(method = "init", at = @At("TAIL"), require = 0)
    private static void openhouse$settings7(java.io.File dir, CallbackInfo ci) {
        try { Class.forName("openhouse.v8.Settings7").getMethod("get").invoke(null); }
        catch (ClassNotFoundException absent) { }
        catch (Throwable t) { openhouse.mod.OpenHouseMod.LOG.warn("7.3 mods' settings couldn't be made", t); }
    }
}
