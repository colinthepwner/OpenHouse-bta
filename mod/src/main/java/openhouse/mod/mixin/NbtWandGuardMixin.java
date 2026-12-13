package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.item.ItemWandNBT;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ItemWandNBT.class, remap = false)
public abstract class NbtWandGuardMixin {
    @WrapOperation(method = "lambda$useOnEntity$2", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/entity/Mob;load(Lcom/mojang/nbt/tags/CompoundTag;)V"), require = 0)
    private static void openhouse$mob(Mob m, CompoundTag t, Operation<Void> op) {
        CompoundTag was = new CompoundTag();
        try { m.save(was); } catch (Throwable e) { was = null; }
        try { op.call(m, t); }
        catch (Throwable e) {
            if (was != null) try { m.load(was); } catch (Throwable ignored) { }
            said(e);
        }
    }

    @WrapOperation(method = "lambda$onUseOnBlock$1", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/block/entity/TileEntity;readAdditionalData(Lcom/mojang/nbt/tags/CompoundTag;)V"), require = 0)
    private static void openhouse$tile(TileEntity te, CompoundTag t, Operation<Void> op) {
        CompoundTag was = new CompoundTag();
        try { te.writeAdditionalData(was); } catch (Throwable e) { was = null; }
        try { op.call(te, t); }
        catch (Throwable e) {
            if (was != null) try { te.readAdditionalData(was); } catch (Throwable ignored) { }
            said(e);
        }
    }

    @WrapOperation(method = "lambda$onInventoryInteract$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/item/ItemStack;readFromNBT(Lcom/mojang/nbt/tags/CompoundTag;)V"), require = 0)
    private static void openhouse$item(ItemStack st, CompoundTag t, Operation<Void> op) {
        CompoundTag was = new CompoundTag();
        try { st.writeToNBT(was); } catch (Throwable e) { was = null; }
        try { op.call(st, t); }
        catch (Throwable e) {
            if (was != null) try { st.readFromNBT(was); } catch (Throwable ignored) { }
            said(e);
        }
    }

    private static void said(Throwable e) {
        openhouse.mod.OpenHouseMod.LOG.warn("the NBT editor's change couldn't be read, put back what was there", e);
        try { net.minecraft.client.Minecraft.getMinecraft().hudIngame.addChatMessage("§c[OpenHouse] That NBT edit isn't valid (" + e.getClass().getSimpleName() + "), so nothing was changed."); }
        catch (Throwable ignored) { }
    }
}
