package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.block.Block;
import net.minecraft.core.block.BlockLogic;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = BlockLogic.class, remap = false)
public abstract class BlockDrop7Mixin {
    @Shadow @Final public Block<?> block;

    @ModifyExpressionValue(method = "dropWithCause", require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/core/block/BlockLogic;getBreakResult(Lnet/minecraft/core/world/World;Lnet/minecraft/core/enums/EnumDropCause;Lnet/minecraft/core/world/pos/TilePosc;ILnet/minecraft/core/block/entity/TileEntity;)[Lnet/minecraft/core/item/ItemStack;"))
    private ItemStack[] openhouse$other(ItemStack[] was) {
        int id = ((openhouse.mod.Flags7) (Object) this.block).openhouse$drop();
        Item it = id > 0 && id < Item.itemsList.length ? Item.itemsList[id] : null;
        return it == null ? was : new ItemStack[] { it.getDefaultStack() };
    }
}
