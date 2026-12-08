package openhouse.mod.mixin.server;

import net.minecraft.core.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import openhouse.mod.cmds.BackTracker;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

@Mixin(targets = "net.minecraft.server.MinecraftServer", remap = false)
public abstract class SovServerTickMixin {
	private static Field list_f, ents_f;

	@Inject(method = "doTick", at = @At("TAIL"))
	private void openhouse$sov_tick(CallbackInfo ci) {
		BackTracker.server_driven = true;
		try {
			if (list_f == null) {
				list_f = getClass().getField("playerList");
				ents_f = list_f.getType().getField("playerEntities");
			}
			List<?> ps = (List<?>) ents_f.get(list_f.get(this));
			for (Object o : new ArrayList<>(ps)) if (o instanceof Player) BackTracker.tick((Player) o);
		} catch (ReflectiveOperationException e) {
			BackTracker.server_driven = false;
		}
	}
}
