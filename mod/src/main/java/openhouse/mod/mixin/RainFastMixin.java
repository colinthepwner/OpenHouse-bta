package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.core.world.World;
import openhouse.mod.DirtyFast;
import openhouse.mod.FrameCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = WorldRenderer.class, remap = false)
public abstract class RainFastMixin {
    @WrapOperation(method = { "renderPrecipitation", "addRainParticles" }, at = @At(value = "INVOKE", target = "Lnet/minecraft/core/world/World;findTopSolidBlock(II)I"), require = 0)
    private int openhouse$top(World w, int x, int z, Operation<Integer> op) {
        if (FrameCache.RAIN_OFF || !DirtyFast.main()) return op.call(w, x, z);
        int tick = Minecraft.getMinecraft().ticksRan;
        int y = FrameCache.top(w, tick, x, z);
        if (y == Integer.MIN_VALUE) { y = op.call(w, x, z); FrameCache.put(w, tick, x, z, y); }
        else if (DirtyFast.CHECK) { FrameCache.checked++; if (op.call(w, x, z) != y) FrameCache.wrong++; }
        return y;
    }
}
