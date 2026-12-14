package openhouse.mod.mixin;

import java.util.List;
import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = World.class, remap = false)
public interface WorldThreadListAccess {
    @Mutable @Accessor("entities") void openhouse$wt_entities(List<Entity> l);
    @Mutable @Accessor("weatherEffects") void openhouse$wt_weather(List<Entity> l);
    @Mutable @Accessor("tileEntityList") void openhouse$wt_tiles(List<TileEntity> l);
}
