package openhouse.mod.beta.game;

import net.minecraft.core.data.registry.Registries;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.player.inventory.container.ContainerCrafting;
import net.minecraft.core.player.inventory.container.ContainerInventory;
import net.minecraft.core.player.inventory.slot.Slot;
import net.minecraft.core.world.World;
import openhouse.mod.beta.SSlot;
import openhouse.mod.beta.STileEntity;

public class ContainerWorkbench extends Container {
    public ContainerCrafting craftMatrix = new ContainerCrafting(this, 3, 3);
    public IInventory craftResult = new InventoryCraftResult();
    public World field_710;
    public int field_711;
    public int field_712;
    public int field_713;

    public ContainerWorkbench(ContainerInventory pi, World w, int bx, int by, int bz) {
        field_710 = w; field_711 = bx; field_712 = by; field_713 = bz;
        IInventory m = STileEntity.as_inv(craftMatrix), p = STileEntity.as_inv(pi);
        addSlot(SSlot.make(pi.player, m, craftResult, 0, 124, 35));
        for (int y = 0; y < 3; y++) for (int x = 0; x < 3; x++) addSlot(SSlot.make(m, x + y * 3, 30 + x * 18, 17 + y * 18));
        for (int y = 0; y < 3; y++) for (int x = 0; x < 9; x++) addSlot(SSlot.make(p, x + y * 9 + 9, 8 + x * 18, 84 + y * 18));
        for (int x = 0; x < 9; x++) addSlot(SSlot.make(p, x, 8 + x * 18, 142));
        onCraftMatrixChanged(m);
    }
    @Override public void onCraftMatrixChanged(IInventory i) { craftResult.setInventorySlotContents(0, Registries.RECIPES.findMatchingRecipe(craftMatrix)); }
    @Override public void onCraftGuiClosed(Player p) {
        super.onCraftGuiClosed(p);
        if (field_710 != null && field_710.isClientSide) return;
        for (int i = 0; i < 9; i++) if (craftMatrix.getItem(i) != null) p.dropPlayerItem(craftMatrix.getItem(i));
    }
    @Override public boolean isUsableByPlayer(Player p) {
        return openhouse.mod.beta.SWorld.getBlockId(field_710, field_711, field_712, field_713) == Block.workbench.blockID
            && p.distanceToSqr(field_711 + 0.5, field_712 + 0.5, field_713 + 0.5) <= 64.0;
    }
    @Override public ItemStack getStackInSlot(int i) {
        Slot s = slots.get(i);
        if (s == null || !s.hasItem()) return null;
        ItemStack in = s.getItemStack(), was = in.copy();
        if (i == 0) method_2081(in, 10, 46, true);
        else if (i >= 10 && i < 37) method_2081(in, 37, 46, false);
        else method_2081(in, 10, i >= 37 ? 37 : 46, false);
        if (in.stackSize == 0) s.set(null); else s.setChanged();
        if (in.stackSize == was.stackSize) return null;
        s.onTake(in);
        return was;
    }
}
