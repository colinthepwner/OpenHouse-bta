package openhouse.mod.mixin.server;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.player.Player;
import net.minecraft.server.entity.EntityTrackerEntryImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = EntityTrackerEntryImpl.class, remap = false)
public abstract class MobTrackEntryMixin {
    @Inject(method = "<init>(Lnet/minecraft/core/entity/Entity;IIZ)V", at = @At("RETURN"), require = 0)
    private void openhouse$every_tick(Entity e, int dist, int delay, boolean motion, CallbackInfo ci) {
        if (!(e instanceof Mob)) return;
        if (!(e instanceof Player) && "173".equals(openhouse.gate.Gate.copy())) return;
        EntityTrackerEntryImpl t = (EntityTrackerEntryImpl) (Object) this;
        if (t.movementPacketDelay > 1) t.movementPacketDelay = 1;
    }
}
