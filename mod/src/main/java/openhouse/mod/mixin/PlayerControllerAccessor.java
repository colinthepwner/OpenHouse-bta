package openhouse.mod.mixin;

import net.minecraft.client.player.controller.PlayerController;
import net.minecraft.core.world.pos.TilePosc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = PlayerController.class, remap = false)
public interface PlayerControllerAccessor {
    @Accessor("mining") TilePosc openhouse$mining();
    @Accessor("destroyProgress") float openhouse$progress();
    @Accessor("destroyProgress") void openhouse$setProgress(float p);
}
