package openhouse.mod.mixin;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemBucket;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.util.phys.HitResult;
import net.minecraft.core.world.World;
import openhouse.mod.beta.forge.ForgeHooks;
import openhouse.mod.beta.forge.MinecraftForge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ItemStack.class, remap = false)
public abstract class BetaForgeBucketMixin {
    @Inject(method = {"useItem(Lnet/minecraft/core/world/World;Lnet/minecraft/core/entity/player/Player;)Lnet/minecraft/core/item/ItemStack;", "useItemRightClick(Lnet/minecraft/core/world/World;Lnet/minecraft/core/entity/player/Player;)Lnet/minecraft/core/item/ItemStack;"}, at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$beta_fill(World w, Player p, CallbackInfoReturnable<ItemStack> ci) {
        ItemStack s = (ItemStack) (Object) this;
        if (!ForgeHooks.any_bucket() || !(s.getItem() instanceof ItemBucket || s.getItem().getClass().getSimpleName().equals("ItemBucketEmpty")) || !ItemBucket.STATE_EMPTY.equals(ItemBucket.getState(s))) return;
        HitResult h = p.rayCast(p.getGamemode().getBlockReachDistance(), 1.0F, true, false, false);
        if (!(h instanceof HitResult.Tile)) return;
        HitResult.Tile t = (HitResult.Tile) h;
        if (!w.canMineBlock(p, t.tilePos)) return;
        ItemStack got = MinecraftForge.fillCustomBucket(w, t.tilePos.x(), t.tilePos.y(), t.tilePos.z());
        if (got == null) return;
        p.swingItem();

        if (s.stackSize > 1) {
            s.stackSize--;
            p.inventory.insertItem(got, false);
            if (got.stackSize > 0 && !w.isClientSide) p.dropPlayerItem(got);
            got = s;
        }
        ci.setReturnValue(got);
    }
}
