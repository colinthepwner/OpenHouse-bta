package openhouse.mod.beta.game;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.player.inventory.container.Container;
import net.minecraft.core.player.inventory.container.ContainerCrafting;
import net.minecraft.core.player.inventory.slot.SlotResult;
import openhouse.mod.beta.STileEntity;

public class SlotCrafting extends SlotResult {
    public final Container grid;
    public final Player who;
    public SlotCrafting(Player p, IInventory grid, IInventory out, int i, int x, int y) {
        super(p, STileEntity.as_container(grid), STileEntity.as_container(out), i, x, y);
        this.grid = STileEntity.as_container(grid); who = p;
    }
    @Override public void onTake(ItemStack s) {
        if (grid instanceof ContainerCrafting) { super.onTake(s); return; }
        s.onCrafting(who.world, who);
        openhouse.mod.beta.ml.ModLoader.took_craft(who, s);
        for (int i = 0; i < grid.getContainerSize(); i++) {
            ItemStack in = grid.getItem(i);
            if (in == null) continue;
            net.minecraft.core.item.Item back = in.getItem().hasContainerItem() ? in.getItem().getContainerItem() : null;
            grid.removeItem(i, 1);
            if (back != null) grid.setItem(i, new ItemStack(back));
        }
    }
}
