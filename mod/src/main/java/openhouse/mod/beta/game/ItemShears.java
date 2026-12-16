package openhouse.mod.beta.game;

import net.minecraft.core.entity.Mob;
import net.minecraft.core.item.ItemStack;

public class ItemShears extends Item {
    public ItemShears(int id) { super(id); setMaxStackSize(1); setMaxDamage(238); }
    @Override public boolean onBlockDestroyed(ItemStack s, int id, int x, int y, int z, Mob m) {
        if (id == Block.leaves.blockID || id == Block.web.blockID) s.damageItem(1, m);
        return super.onBlockDestroyed(s, id, x, y, z, m);
    }
    @Override public boolean canHarvestBlock(Block b) { return b != null && b.blockID == Block.web.blockID; }
    @Override public float getStrVsBlock(ItemStack s, Block b) {
        if (b == null) return 1f;
        if (b.blockID == Block.web.blockID || b.blockID == Block.leaves.blockID) return 15f;
        return b.blockID == Block.cloth.blockID ? 5f : super.getStrVsBlock(s, b);
    }
}
