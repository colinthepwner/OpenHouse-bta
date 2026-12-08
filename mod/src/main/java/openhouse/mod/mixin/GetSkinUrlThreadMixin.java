package openhouse.mod.mixin;

import java.util.UUID;
import net.minecraft.core.util.helper.GetSkinUrlThread;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = GetSkinUrlThread.class, remap = false)
public abstract class GetSkinUrlThreadMixin {
    @Shadow private UUID uuid;
    @Shadow private net.minecraft.core.entity.player.Player player;

    @Inject(method = "run", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$assist(CallbackInfo ci) {
        net.minecraft.core.entity.player.Player p = player;
        if (p == null || !openhouse.mod.AssistSkin.is(p.uuid, p.username)) return;
        p.skinURL = openhouse.mod.AssistSkin.URL;
        p.slimModel = false;
        p.capeURL = null;
        ci.cancel();
    }

    @Inject(method = "run", at = @At("HEAD"), require = 0)
    private void openhouse$steve_first(CallbackInfo ci) {
        net.minecraft.core.entity.player.Player p = player;
        if (p == null || p.skinURL != null || openhouse.mod.AssistSkin.is(p.uuid, p.username)) return;
        String u = openhouse.mod.SteveSkin.swap_for(p.username, p.chatColor, null);
        if (u != null) { p.skinURL = u; p.slimModel = false; }
    }

    @Inject(method = "run", at = @At("RETURN"), require = 0)
    private void openhouse$steve_after(CallbackInfo ci) {
        net.minecraft.core.entity.player.Player p = player;
        if (p == null || openhouse.mod.AssistSkin.is(p.uuid, p.username)) return;
        try {
            String u = openhouse.mod.SteveSkin.swap_for(p.username, p.chatColor, p.skinURL);
            if (u != null) { p.skinURL = u; p.slimModel = false; }
        } catch (Throwable t) { openhouse.mod.OpenHouseMod.LOG.info("steve skin: {}", t.toString()); }
    }

    @Inject(method = "getSkinObject", at = @At("HEAD"))
    private void openhouse$byNameWithoutAccount(String name, CallbackInfoReturnable<String> cir) {
        UUID u = uuid;
        if (u != null && ((u.getMostSignificantBits() == 0 && u.getLeastSignificantBits() == 0) || u.version() == 3)) uuid = null;
    }
}
