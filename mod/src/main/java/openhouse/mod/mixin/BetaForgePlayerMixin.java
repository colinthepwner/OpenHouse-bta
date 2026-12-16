package openhouse.mod.mixin;

import net.minecraft.core.block.Block;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.enums.EnumSleepStatus;
import openhouse.mod.beta.forge.ForgeHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Player.class, remap = false)
public abstract class BetaForgePlayerMixin {
    @Inject(method = "canHarvestBlock", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$beta_harvest(Block<?> b, CallbackInfoReturnable<Boolean> ci) {
        if (b == null || !(b.getLogic() instanceof openhouse.mod.beta.game.Block)) return;
        try { Boolean r = ForgeHooks.harvest((openhouse.mod.beta.game.Block) b.getLogic(), (Player) (Object) this); if (r != null) ci.setReturnValue(r); } catch (Throwable t) { openhouse.mod.beta.Beta.log_once("harvest check: " + t); }
    }

    @Inject(method = "destroyCurrentEquippedItem", at = @At("HEAD"), require = 0)
    private void openhouse$beta_tool_broke(CallbackInfo ci) {
        if (!ForgeHooks.any_tool_break()) return;
        Player p = (Player) (Object) this;
        if (p.inventory.getCurrentItem() != null) ForgeHooks.onDestroyCurrentItem(p, p.inventory.getCurrentItem());
    }

    @Inject(method = "sleepInBedAt", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$beta_sleep(int x, int y, int z, CallbackInfoReturnable<EnumSleepStatus> ci) {
        if (!ForgeHooks.any_sleeper()) return;
        openhouse.mod.beta.game.EnumStatus s = ForgeHooks.sleepInBedAt((Player) (Object) this, x, y, z);
        if (s != null) ci.setReturnValue(EnumSleepStatus.valueOf(s.name()));
    }
}
