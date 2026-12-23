package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.render.block.model.BlockModelDispatcher;
import net.minecraft.client.render.block.model.generic.BlockModelGenericPiston;
import net.minecraft.client.render.block.model.generic.BlockModelGenericPistonHead;
import net.minecraft.client.render.tileentity.TileEntityRendererMovingPiston;
import net.minecraft.core.block.Block;
import net.minecraft.core.block.Blocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = TileEntityRendererMovingPiston.class, remap = false)
public abstract class Piston7Mixin {
    @Unique private static java.lang.reflect.Method openhouse$real;

    @ModifyExpressionValue(method = "doRender(Lnet/minecraft/client/render/tessellator/TessellatorGeneral;Lnet/minecraft/core/block/piston/TileEntityMovingPistonBlock;DDDF)V", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/block/model/BlockModelDispatcher;getDispatch(Ljava/lang/Object;)Ljava/lang/Object;", ordinal = 0))
    private Object openhouse$head(Object m) { return openhouse$as(m, BlockModelGenericPistonHead.class, Blocks.PISTON_HEAD); }

    @ModifyExpressionValue(method = "doRender(Lnet/minecraft/client/render/tessellator/TessellatorGeneral;Lnet/minecraft/core/block/piston/TileEntityMovingPistonBlock;DDDF)V", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/block/model/BlockModelDispatcher;getDispatch(Ljava/lang/Object;)Ljava/lang/Object;", ordinal = 2))
    private Object openhouse$base(Object m) { return openhouse$as(m, BlockModelGenericPiston.class, Blocks.PISTON_BASE); }

    @Unique private static Object openhouse$as(Object m, Class<?> want, Block<?> plain) {
        if (want.isInstance(m)) return m;
        try {
            if (openhouse$real == null) openhouse$real = Class.forName("openhouse.v8.Look7").getMethod("real", Object.class);
            Object r = openhouse$real.invoke(null, m);
            if (want.isInstance(r)) return r;
        } catch (Throwable ignored) { }
        return BlockModelDispatcher.getInstance().getDispatch(plain);
    }
}
