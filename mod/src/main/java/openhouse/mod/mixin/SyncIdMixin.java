package openhouse.mod.mixin;

import net.minecraft.core.world.data.SynchedEntityData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = SynchedEntityData.class, remap = false)
public abstract class SyncIdMixin {
    @Unique private int openhouse$used, openhouse$split;
    @Unique private java.util.HashMap<String, Integer> openhouse$moved;

    @ModifyVariable(method = "define", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private int openhouse$def(int id) {
        if (id < 0 || id > 31) return id;
        int n = id;
        if ((openhouse$used & 1 << id) != 0) {
            n = openhouse.mod.SyncIds.spare(openhouse$used);
            String who = n < 0 ? "" : openhouse.mod.SyncIds.who();
            if (who.isEmpty()) return id;
            String k = who + "#" + id;
            if (openhouse$moved == null) openhouse$moved = new java.util.HashMap<>();

            if (openhouse$moved.containsKey(k)) return id;
            openhouse$moved.put(k, n);
            openhouse$split |= 1 << id;
            openhouse.mod.SyncIds.told(who, id, n);
        }
        openhouse$used |= 1 << n;
        return n;
    }

    @ModifyVariable(method = {"getByte", "getShort", "getInt", "getString", "getItemStack", "getUUID", "set"}, at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private int openhouse$at(int id) {
        if (openhouse$split == 0 || id < 0 || id > 31 || (openhouse$split & 1 << id) == 0) return id;
        Integer n = openhouse$moved.get(openhouse.mod.SyncIds.who() + "#" + id);
        return n == null ? id : n;
    }
}
