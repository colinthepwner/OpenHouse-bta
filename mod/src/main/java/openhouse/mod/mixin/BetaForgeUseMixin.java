package openhouse.mod.mixin;

import net.minecraft.core.world.pos.TilePos;
import net.minecraft.core.block.Block;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.util.helper.Side;
import net.minecraft.core.world.World;
import net.minecraft.core.world.pos.TilePosc;
import openhouse.mod.beta.forge.IUseItemFirst;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Block.class, remap = false)
public abstract class BetaForgeUseMixin {
    @Inject(method = "onInteracted", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$beta_first(World w, TilePosc at, Player p, Side side, double hx, double hy, CallbackInfoReturnable<Boolean> ci) {
        ItemStack s = p == null ? null : p.inventory.getCurrentItem();
        if (s == null || !(s.getItem() instanceof IUseItemFirst)) return;
        try { if (((IUseItemFirst) s.getItem()).onItemUseFirst(s, p, w, at.x(), at.y(), at.z(), side == null ? 1 : side.id)) ci.setReturnValue(true); }
        catch (Throwable t) { openhouse.mod.beta.Beta.log_once("use first " + s.getItem() + ": " + t); }
    }
    @Inject(method = "onBlockRightClicked(Lnet/minecraft/core/world/World;IIILnet/minecraft/core/entity/player/Player;Lnet/minecraft/core/util/helper/Side;DD)Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$beta_first7(World w, int x, int y, int z, Player p, Side side, double hx, double hy, CallbackInfoReturnable<Boolean> ci) { openhouse$beta_first(w, new TilePos(x, y, z), p, side, hx, hy, ci); }
}
