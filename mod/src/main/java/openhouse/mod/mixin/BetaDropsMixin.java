package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.WeightedRandomLootObject;
import net.minecraft.core.entity.Mob;
import openhouse.mod.beta.jar.Drops;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

@Mixin(value = Mob.class, remap = false)
public abstract class BetaDropsMixin {
    @WrapOperation(method = "onDeath", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/entity/Mob;dropDeathItems()V"), require = 0)
    private void openhouse$beta_drops(Mob m, Operation<Void> was) { if (!Drops.run(m)) was.call(m); }

    @ModifyExpressionValue(method = "dropDeathItems", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/entity/Mob;getMobDrops()Ljava/util/List;"), require = 0)
    private List<WeightedRandomLootObject> openhouse$beta_item(List<WeightedRandomLootObject> l) { return Drops.list((Mob) (Object) this, l); }
}
