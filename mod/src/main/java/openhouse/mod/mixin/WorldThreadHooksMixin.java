package openhouse.mod.mixin;

import org.spongepowered.asm.mixin.Mixin;

@Mixin(targets = { "net.minecraft.core.world.World", "net.minecraft.client.world.WorldClient" }, priority = Integer.MAX_VALUE, remap = false)
public abstract class WorldThreadHooksMixin { }
