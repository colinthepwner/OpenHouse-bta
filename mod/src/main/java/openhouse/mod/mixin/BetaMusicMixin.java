package openhouse.mod.mixin;

import net.minecraft.client.sound.MusicCategory;
import net.minecraft.client.sound.SoundEngine;
import net.minecraft.client.sound.SoundEvent;
import net.minecraft.client.sound.SoundRepository;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Mixin(value = SoundEngine.class, remap = false)
public abstract class BetaMusicMixin {
    @Inject(method = "getMusicTrackFromCategory", at = @At("RETURN"), cancellable = true, require = 0)
    private void openhouse$beta_music(MusicCategory c, CallbackInfoReturnable<SoundEvent> ci) {
        List<String> l = openhouse.mod.beta.Beta.music();
        if (l.isEmpty()) return;
        int n = 13;
        SoundEvent[] e = new SoundEvent[l.size()];
        for (int i = 0; i < e.length; i++) { e[i] = SoundRepository.SOUNDS.getSoundEvent(l.get(i)); if (e[i] != null) n += e[i].getEntryBag().getEntries().size(); }
        int at = ThreadLocalRandom.current().nextInt(n) - 13;
        for (SoundEvent x : e) if (x != null && at >= 0) { int k = x.getEntryBag().getEntries().size(); if (at < k) { ci.setReturnValue(x); return; } at -= k; }
    }
}
