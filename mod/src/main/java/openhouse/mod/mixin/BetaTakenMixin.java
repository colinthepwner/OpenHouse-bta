package openhouse.mod.mixin;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.util.helper.Side;
import net.minecraft.core.world.World;
import net.minecraft.core.world.pos.TilePosc;
import openhouse.mod.beta.SItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Item.class, remap = false)
public abstract class BetaTakenMixin {
    @Inject(method = "onUseOnBlock", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$beta_on(ItemStack s, World w, Player p, TilePosc at, Side side, double hx, double hy, CallbackInfoReturnable<Boolean> ci) {
        Item i = SItem.INSTEAD.isEmpty() ? null : SItem.INSTEAD.get((Item) (Object) this);
        if (i != null) ci.setReturnValue(i.onUseOnBlock(s, w, p, at, side, hx, hy));
    }
    @Inject(method = "onUse", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$beta_use(ItemStack s, World w, Player p, CallbackInfoReturnable<ItemStack> ci) {
        Item i = SItem.INSTEAD.isEmpty() ? null : SItem.INSTEAD.get((Item) (Object) this);
        if (i != null) ci.setReturnValue(i.onUse(s, w, p));
    }
}
