package openhouse.mod.beta.game;

import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;

public class TileEntityDispenser extends net.minecraft.core.block.entity.TileEntityDispenser implements IInventory, openhouse.mod.beta.Tile {
    public boolean known;
    @Override public void tick() {
        if (!known) { known = true; openhouse.mod.beta.ml.ModLoader.known_tile(getClass()); }
        try { updateEntity(); } catch (Throwable t) { broke("updateEntity", t); }
        if (openhouse.mod.beta.Beta.server()) openhouse.mod.beta.mp.TileSync.ticked(this);
    }
    public void updateEntity() { super.tick(); }
    @Override public net.minecraft.core.net.packet.Packet getDescriptionPacket() { return openhouse.mod.beta.mp.TileSync.packet(this); }
    public void method_1072() { super.invalidate(); }
    public void method_1073() { super.validate(); }
    @Override public void invalidate() { openhouse.mod.beta.mp.TileSync.gone(this); try { method_1072(); } catch (Throwable t) { super.invalidate(); broke("invalidate", t); } }
    @Override public void validate() { try { method_1073(); } catch (Throwable t) { super.validate(); broke("validate", t); } }
    @Override public void readAdditionalData(CompoundTag t) {
        try { if (worldObj != null && worldObj.isClientSide) openhouse.mod.beta.mp.TileSync.again(this, t); else { beta_readFromNBT(t); openhouse.mod.beta.mp.TileSync.loaded(this); } } catch (Throwable e) { broke("readFromNBT", e); }
    }
    @Override public void writeAdditionalData(CompoundTag t) { try { beta_writeToNBT(t); } catch (Throwable e) { broke("writeToNBT", e); } }
    private void broke(String what, Throwable t) { openhouse.mod.beta.STileEntity.broke(this, what, t); }
    @Override public void beta_readFromNBT(CompoundTag t) { super.readAdditionalData(t); }
    @Override public void beta_writeToNBT(CompoundTag t) { super.writeAdditionalData(t); }
    @Override public void setChanged() { onInventoryChanged(); }
    public void onInventoryChanged() { super.setChanged(); }
    public int getBlockMetadata() { return openhouse.mod.beta.STileEntity.getBlockMetadata(this); }
    public Block getBlockType() { return openhouse.mod.beta.STileEntity.getBlockType(this); }

    @Override public int getContainerSize() { return getSizeInventory(); }
    public int getSizeInventory() { return super.getContainerSize(); }
    @Override public ItemStack getItem(int i) { return getStackInSlot(i); }
    public ItemStack getStackInSlot(int i) { return super.getItem(i); }
    @Override public ItemStack removeItem(int i, int n) { return decrStackSize(i, n); }
    public ItemStack decrStackSize(int i, int n) { return super.removeItem(i, n); }
    @Override public void setItem(int i, ItemStack s) { setInventorySlotContents(i, s); }
    public void setInventorySlotContents(int i, ItemStack s) { super.setItem(i, s); }
    @Override public String getNameTranslationKey() { return getInvName(); }
    public String getInvName() { return openhouse.mod.beta.STileEntity.said(super.getNameTranslationKey()); }
    @Override public int getMaxStackSize() { return getInventoryStackLimit(); }
    public int getInventoryStackLimit() { return super.getMaxStackSize(); }
    @Override public boolean stillValid(Player p) { return canInteractWith(p); }
    public boolean canInteractWith(Player p) { return super.stillValid(p); }
}
