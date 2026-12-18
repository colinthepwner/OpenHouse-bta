package openhouse.mod.mixin;

import org.spongepowered.asm.mixin.injection.ModifyArg;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.block.Block;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.util.helper.DamageType;
import openhouse.mod.beta.Picks;
import openhouse.mod.beta.game.ItemArmor;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Player.class, remap = false)
public abstract class BetaPlayerMixin {
    @Unique private int openhouse$hit;

    @Inject(method = "canHarvestBlock", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$beta_harvest(Block<?> b, CallbackInfoReturnable<Boolean> cir) {
        Boolean can = Picks.can((Player) (Object) this, b);
        if (can != null) cir.setReturnValue(can);
    }
    @Inject(method = "damageEntity", at = @At("HEAD"), require = 0)
    private void openhouse$beta_hit(int dmg, DamageType t, CallbackInfo ci) { openhouse$hit = dmg; }

    @ModifyExpressionValue(method = "damageEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/entity/player/Player;getTotalProtectionAmount(Lnet/minecraft/core/util/helper/DamageType;)F"), require = 0)
    private float openhouse$beta_soak(float sum, int dmg, DamageType t) { return sum + ItemArmor.soak((Player) (Object) this, t); }
    @WrapOperation(method = "damageEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/entity/player/Player;damageArmor(I)V"), require = 0)
    private void openhouse$beta_wear(Player p, int dmg, Operation<Void> op) { op.call(p, dmg); ItemArmor.wear(p, openhouse$hit, dmg); }

    @ModifyExpressionValue(method = "damageEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/player/inventory/container/ContainerInventory;getTotalProtectionAmount(Lnet/minecraft/core/util/helper/DamageType;)F"), require = 0)
    private float openhouse$beta_soak7(float sum, int dmg, DamageType t) { return sum + ItemArmor.soak((Player) (Object) this, t); }
    @ModifyArg(method = "damageEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/player/inventory/container/ContainerInventory;damageArmor(I)V"), require = 0)
    private int openhouse$beta_wear7(int took) { ItemArmor.wear((Player) (Object) this, openhouse$hit, took); return took; }
}
