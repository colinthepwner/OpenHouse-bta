package openhouse.mod.lod.mixin;

import net.minecraft.client.render.terrain.RenderList;
import net.minecraft.client.render.terrain.RenderRegion;
import openhouse.mod.lod.LodMesh;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(value = RenderRegion.class, remap = false)
public abstract class LodRegionMixin implements LodMesh.Region {
    @Unique private final RenderList<?>[] openhouse$l = new RenderList<?>[2];
    @Override public RenderList<?>[] openhouse$lists() { return openhouse$l; }
}
