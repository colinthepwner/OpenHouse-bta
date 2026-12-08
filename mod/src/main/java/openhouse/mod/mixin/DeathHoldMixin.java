package openhouse.mod.mixin;

import net.minecraft.client.gui.ButtonElement;
import net.minecraft.client.gui.Screen;
import net.minecraft.client.gui.ScreenGameOver;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ScreenGameOver.class, remap = false)
public abstract class DeathHoldMixin {
    @Unique private static final long HOLD_MS = Long.getLong("openhouse.deathHold", 1500);
    @Unique private long openhouse$opened;
    @Unique private boolean[] openhouse$was;

    @Unique private boolean openhouse$held() { return System.currentTimeMillis() - openhouse$opened < HOLD_MS; }

    @Inject(method = "init", at = @At("TAIL"), require = 0)
    private void openhouse$grey(CallbackInfo ci) {
        if (openhouse$opened == 0) openhouse$opened = System.currentTimeMillis();
        if (!openhouse$held()) return;
        java.util.List<ButtonElement> bs = ((Screen) (Object) this).buttons;
        openhouse$was = new boolean[bs.size()];
        for (int i = 0; i < bs.size(); i++) { openhouse$was[i] = bs.get(i).enabled; bs.get(i).enabled = false; }
    }

    @Inject(method = "render", at = @At("HEAD"), require = 0)
    private void openhouse$ungrey(int mx, int my, float pt, CallbackInfo ci) {
        if (openhouse$was == null || openhouse$held()) return;
        java.util.List<ButtonElement> bs = ((Screen) (Object) this).buttons;

        for (int i = 0; i < bs.size() && i < openhouse$was.length; i++) bs.get(i).enabled = openhouse$was[i];
        openhouse$was = null;
    }
}
