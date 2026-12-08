package openhouse.mod.mixin;

import org.spongepowered.asm.mixin.Mixin;

@Mixin(value = { net.minecraft.core.entity.Entity.class, net.minecraft.core.entity.Mob.class, net.minecraft.core.entity.player.Player.class,
        net.minecraft.core.block.entity.TileEntity.class, net.minecraft.core.block.Block.class, net.minecraft.core.block.BlockLogic.class,
        net.minecraft.core.item.Item.class, net.minecraft.core.Timer.class, net.minecraft.core.data.registry.Registry.class }, remap = false)
public abstract class NewerUnfinalMixin {
}
