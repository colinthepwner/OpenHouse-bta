package openhouse.mod.beta.game;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.world.World;
import openhouse.mod.beta.SItem;

public class ItemDoor extends Item {
    public Material doorMaterial;
    public ItemDoor(int id, Material m) { super(id); doorMaterial = m; setMaxStackSize(1); }
    @Override protected void view(int beta) { super.view(beta); doorMaterial = beta == 330 ? Material.iron : Material.wood; }
    @Override public boolean onItemUse(ItemStack s, Player p, World w, int x, int y, int z, int side) { return SItem.onItemUse(SItem.item(doorMaterial == Material.wood ? 324 : 330), s, p, w, x, y, z, side); }
}
