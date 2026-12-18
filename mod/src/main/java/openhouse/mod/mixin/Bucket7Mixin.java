package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ItemStack.class, remap = false)
public abstract class Bucket7Mixin {
    @WrapOperation(method = "<init>(III)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/item/Item;getDefaultTag()Lcom/mojang/nbt/tags/CompoundTag;"), require = 0)
    private static CompoundTag openhouse$twin_tag(Item item, Operation<CompoundTag> op, int id, int n, int meta) {
        if (item == null && openhouse.mod.Bucket7Hook.is(id)) return new CompoundTag();

        if (item == null && id >= 0 && id < net.minecraft.core.block.Blocks.blocksList.length && net.minecraft.core.block.Blocks.blocksList[id] != null) return new CompoundTag();

        if (item == null && id >= 0 && net.minecraft.core.item.Items.STICK == null) return new CompoundTag();
        return op.call(item);
    }

    @WrapOperation(method = "getItem()Lnet/minecraft/core/item/Item;", at = @At(value = "INVOKE", target = "Ljava/util/Objects;requireNonNull(Ljava/lang/Object;)Ljava/lang/Object;"), require = 0)
    private Object openhouse$early(Object i, Operation<Object> op) {
        return op.call(i != null ? i : openhouse.mod.Bucket7Hook.early(itemID));
    }

    @Shadow public int itemID;

    @Inject(method = "<init>(IIILcom/mojang/nbt/tags/CompoundTag;)V", at = @At("RETURN"), require = 0)
    private void openhouse$twin(int id, int n, int meta, CompoundTag tag, CallbackInfo ci) {
        if (openhouse.mod.Bucket7Hook.is(id) && Item.itemsList[id] == null) openhouse.mod.Bucket7Hook.fix(this);
    }
}
