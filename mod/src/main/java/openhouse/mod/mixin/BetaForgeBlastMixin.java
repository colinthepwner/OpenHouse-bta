package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.block.Block;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.world.Explosion;
import net.minecraft.core.world.World;
import net.minecraft.core.world.pos.TilePos;
import openhouse.mod.beta.Beta;
import openhouse.mod.beta.forge.ISpecialResistance;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = Explosion.class, remap = false)
public abstract class BetaForgeBlastMixin {
    @Shadow @Final protected World world;
    @Shadow public double explosionX, explosionY, explosionZ;

    @WrapOperation(method = "calculateBlocksToDestroy", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/block/Block;getBlastResistance(Lnet/minecraft/core/entity/Entity;)F"), require = 0)
    private float openhouse$beta_blast(Block<?> b, Entity by, Operation<Float> was, @Local TilePos at) {
        if (b.getLogic() instanceof ISpecialResistance) try { return ((ISpecialResistance) b.getLogic()).getSpecialExplosionResistance(world, at.x, at.y, at.z, explosionX, explosionY, explosionZ, by); }
        catch (Throwable t) { Beta.log_once("blast on " + b.getLogic().getClass().getName() + ": " + t); }
        return was.call(b, by);
    }
}
