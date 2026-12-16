package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import net.minecraft.client.render.block.model.BlockModel;
import net.minecraft.client.render.terrain.ChunkRendererMultiDraw;
import openhouse.mod.beta.client.BetaModels;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ChunkRendererMultiDraw.class, remap = false)
public abstract class BetaDrawPassMixin {
    @WrapOperation(method = "rebuild", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/block/model/BlockModel;renderLayer()I"), require = 0)
    private int openhouse$beta_passes(BlockModel<?> m, Operation<Integer> op, @Local(index = 7) int pass, @Local(index = 8) LocalBooleanRef more) {
        if (!BetaModels.both_passes(m)) return op.call(m);
        if (pass == 0) more.set(true);
        return BetaModels.in_pass(m, pass) ? pass : 1 - pass;
    }
}
