package openhouse.mod.beta;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.item.tool.ItemTool;
import net.minecraft.core.item.tool.ItemToolPickaxe;
import net.minecraft.core.item.tool.ItemToolShovel;
import net.minecraft.core.item.tool.ItemToolSword;
import openhouse.mod.beta.game.Block;
import openhouse.mod.beta.game.ItemPickaxe;

public final class Picks {
    private Picks() { }
    static boolean can(Item it, Block b) {
        if (it instanceof openhouse.mod.beta.game.Item) return ((openhouse.mod.beta.game.Item) it).canHarvestBlock(b);
        if (it instanceof ItemToolPickaxe) return ItemPickaxe.can(Math.min(((ItemTool) it).getMaterial().getMiningLevel(), 3), b);
        if (it instanceof ItemToolShovel) return b == Block.snow || b == Block.blockSnow;
        return it instanceof ItemToolSword && b == Block.web;
    }

    public static Boolean can(Player p, net.minecraft.core.block.Block<?> b) {
        if (b == null || !(b.getLogic() instanceof Block)) return null;
        Block bb = (Block) (Object) b.getLogic();
        if (bb.view) return null;
        if (bb.blockMaterial.getIsHarvestable()) return true;
        ItemStack s = p.inventory.getCurrentItem();
        return s != null && can(s.getItem(), bb);
    }
}
