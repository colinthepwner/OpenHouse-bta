package openhouse.mod.mixin;

import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.util.helper.DamageType;
import net.minecraft.core.world.World;
import openhouse.mod.beta.forge.ArmorProperties;
import openhouse.mod.beta.forge.ForgeHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Player.class, remap = false)
public abstract class BetaForgeArmorMixin extends Mob {
    private BetaForgeArmorMixin(World w) { super(w); }
    @Unique private boolean openhouse$beta_done;

    @Inject(method = "damageEntity", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$beta_armor(int dmg, DamageType type, CallbackInfo ci) {
        if (openhouse$beta_done) return;
        ArmorProperties left = ForgeHooks.special_armor((Player) (Object) this, dmg);
        if (left == null) return;
        ci.cancel();
        if (!left.allowRegularComputation) { super.damageEntity(left.damageRemove, type); return; }
        openhouse$beta_done = true;
        try { damageEntity(left.damageRemove, type); } finally { openhouse$beta_done = false; }
    }
}
