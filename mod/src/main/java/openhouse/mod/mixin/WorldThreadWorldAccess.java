package openhouse.mod.mixin;

import net.minecraft.core.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(value = World.class, remap = false)
public interface WorldThreadWorldAccess {
    @Invoker("updateSleepingPlayers") void openhouse$wt_sleep();
}
