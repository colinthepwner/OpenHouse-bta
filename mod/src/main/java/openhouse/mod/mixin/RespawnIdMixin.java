package openhouse.mod.mixin;

import java.util.Set;
import net.minecraft.client.world.WorldClientMP;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.world.World;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = WorldClientMP.class, remap = false)
public abstract class RespawnIdMixin {
    @Shadow(aliases = "field_20914_E") @Final private Set<Entity> forced;
    @Shadow(aliases = "field_1053_F") @Final private Set<Entity> reEntries;
    @Shadow public abstract Entity getEntityFromId(int i);
    @Shadow protected abstract void releaseEntitySkin(Entity e);

    private static boolean openhouse$no_shadow;
    private static java.lang.reflect.Method openhouse$by_id_m;
    private Entity openhouse$by_id(int id) {
        if (!openhouse$no_shadow) try { return getEntityFromId(id); } catch (NoSuchMethodError e) { openhouse$no_shadow = true; }
        try {

            if (openhouse$by_id_m == null)
                for (String n : new String[] { "getEntityById", "getEntityFromId" })
                    for (Class<?> c = getClass(); c != null && openhouse$by_id_m == null; c = c.getSuperclass())
                        for (java.lang.reflect.Method m : c.getDeclaredMethods())
                            if (m.getName().equals(n) && m.getParameterCount() == 1 && m.getParameterTypes()[0] == int.class) { m.setAccessible(true); openhouse$by_id_m = m; break; }
            return openhouse$by_id_m == null ? null : (Entity) openhouse$by_id_m.invoke(this, id);
        } catch (Exception e) { return null; }
    }

    @Inject(method = { "addEntityToWorld", "func_712_a(ILnet/minecraft/core/entity/Entity;)V" }, at = @At("HEAD"), require = 0)
    private void openhouse$drop_old(int id, Entity e, CallbackInfo ci) {
        Entity old = openhouse$by_id(id);
        if (old == null || old == e) return;
        World w = (World) (Object) this;
        old.remove();
        w.players.removeIf(p -> p == old);
        w.entities.removeIf(x -> x == old);
        if (old.addedToChunk && w.isChunkLoaded(old.chunkCoordX, old.chunkCoordZ)) w.getChunkFromChunkCoords(old.chunkCoordX, old.chunkCoordZ).removeEntity(old);
        old.addedToChunk = false;
        forced.removeIf(x -> x == old);
        reEntries.removeIf(x -> x == old);
        releaseEntitySkin(old);
    }

    @Inject(method = "releaseEntitySkin", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$corpse_gone(Entity e, CallbackInfo ci) {
        if (e == null) return;
        if (!e.removed) return;
        Entity now = openhouse$by_id(e.id);
        if (now != null && now != e) { reEntries.removeIf(x -> x == e); ci.cancel(); }
    }

    @Inject(method = "tick", at = @At("TAIL"), require = 0)
    private void openhouse$heal(CallbackInfo ci) {
        World w = (World) (Object) this;
        w.players.removeIf(p -> p.removed && !(p instanceof net.minecraft.client.entity.player.PlayerLocal));
        for (int i = 0; i < w.players.size(); i++) {
            net.minecraft.core.entity.player.Player p = w.players.get(i);
            if (p.removed || p instanceof net.minecraft.client.entity.player.PlayerLocal || openhouse$by_id(p.id) != p) continue;
            boolean in = false;
            for (int j = 0; j < w.entities.size() && !in; j++) in = w.entities.get(j) == p;
            if (in) continue;
            w.entities.removeIf(x -> x.id == p.id && x != p);
            if (Boolean.getBoolean("openhouse.respawnlog")) openhouse.mod.OpenHouseMod.LOG.info("respawnid healed {} ({})", p.username, p.id);
            w.entities.add(p);
            p.addedToChunk = false;
        }
    }
}
