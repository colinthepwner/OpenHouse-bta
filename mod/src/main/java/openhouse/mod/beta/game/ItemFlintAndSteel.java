package openhouse.mod.beta.game;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.world.World;
import openhouse.mod.beta.SWorld;

public class ItemFlintAndSteel extends Item {
    public ItemFlintAndSteel(int id) { super(id); setMaxStackSize(1); setMaxDamage(64); }
    @Override public boolean onItemUse(ItemStack s, Player p, World w, int x, int y, int z, int side) {
        switch (side) { case 0: y--; break; case 1: y++; break; case 2: z--; break; case 3: z++; break; case 4: x--; break; case 5: x++; break; }
        if (SWorld.getBlockId(w, x, y, z) == 0) {
            SWorld.playSoundEffect(w, x + 0.5, y + 0.5, z + 0.5, "fire.ignite", 1.0F, itemRand.nextFloat() * 0.4F + 0.8F);
            SWorld.setBlockWithNotify(w, x, y, z, Block.fire.blockID);
        }
        s.damageItem(1, p);
        return true;
    }
}
