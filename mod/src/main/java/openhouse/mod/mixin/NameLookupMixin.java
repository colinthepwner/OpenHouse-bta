package openhouse.mod.mixin;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.world.World;
import openhouse.mod.cmds.fuzz.Who;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = World.class, remap = false)
public abstract class NameLookupMixin {
    @Shadow public java.util.List<Player> players;

    @Inject(method = "getPlayerEntityByName", at = @At("RETURN"), cancellable = true, require = 0)
    private void openhouse$loose(String name, CallbackInfoReturnable<Player> cir) {
        if (cir.getReturnValue() != null || name == null || !Who.in_cmd()) return;
        Map<String, Player> by = new LinkedHashMap<>();
        for (Player p : new ArrayList<>(players)) if (p != null && p.username != null) by.putIfAbsent(p.username, p);
        String n = Who.name(by.keySet(), name);
        if (n != null) cir.setReturnValue(by.get(n));
    }
}
