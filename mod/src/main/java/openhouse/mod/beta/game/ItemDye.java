package openhouse.mod.beta.game;

import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.world.World;
import openhouse.mod.beta.SItemStack;
import openhouse.mod.beta.SWorld;

public class ItemDye extends Item {
    public static final String[] dyeColors = { "black", "red", "green", "brown", "blue", "purple", "cyan", "silver", "gray", "pink", "lime", "yellow", "lightBlue", "magenta", "orange", "white" };
    public static final int[] field_908 = { 1973019, 11743532, 3887386, 5320730, 2437522, 8073150, 2651799, 2651799, 4408131, 14188952, 4312372, 14602026, 6719955, 12801229, 15435844, 15790320 };

    public ItemDye(int id) { super(id); setHasSubtypes(true); setMaxDamage(0); }
    @Override public int getIconFromDamage(int d) { return iconIndex + d % 8 * 16 + d / 8; }
    @Override public String getItemNameIS(ItemStack s) { return getItemName() + "." + dyeColors[SItemStack.get_itemDamage(s) & 15]; }
    @Override public boolean onItemUse(ItemStack s, Player p, World w, int x, int y, int z, int side) {
        if (SItemStack.get_itemDamage(s) != 15) return false;
        int id = SWorld.getBlockId(w, x, y, z);
        if (id != Block.sapling.blockID && id != Block.crops.blockID && id != Block.grass.blockID) return false;
        if (w.isClientSide) return true;
        s.consumeItem(p);
        if (id == Block.sapling.blockID) ((BlockSapling) Block.sapling).growTree(w, x, y, z, w.rand);
        else if (id == Block.crops.blockID) ((BlockCrops) Block.crops).fertilize(w, x, y, z);
        else grow_grass(w, x, y, z);
        return true;
    }

    static void grow_grass(World w, int x, int y, int z) {
        walk: for (int i = 0; i < 128; i++) {
            int a = x, b = y + 1, c = z;
            for (int k = 0; k < i / 16; k++) {
                a += itemRand.nextInt(3) - 1;
                b += (itemRand.nextInt(3) - 1) * itemRand.nextInt(3) / 2;
                c += itemRand.nextInt(3) - 1;
                if (SWorld.getBlockId(w, a, b - 1, c) != Block.grass.blockID || SWorld.isBlockNormalCube(w, a, b, c)) continue walk;
            }
            if (SWorld.getBlockId(w, a, b, c) != 0) continue;
            if (itemRand.nextInt(10) != 0) SWorld.setBlockAndMetadataWithNotify(w, a, b, c, Block.tallGrass.blockID, 1);
            else SWorld.setBlockWithNotify(w, a, b, c, itemRand.nextInt(3) != 0 ? Block.plantYellow.blockID : Block.plantRed.blockID);
        }
    }
    @Override public void saddleEntity(ItemStack s, Mob m) {
        if (!(m instanceof net.minecraft.core.entity.animal.MobSheep)) return;
        net.minecraft.core.entity.animal.MobSheep sh = (net.minecraft.core.entity.animal.MobSheep) m;
        net.minecraft.core.util.helper.DyeColor c = net.minecraft.core.util.helper.DyeColor.colorFromItemMeta(SItemStack.get_itemDamage(s));
        if (sh.getSheared() || sh.getFleeceColor() == c) return;
        sh.setFleeceColor(c);
        s.stackSize--;
    }
}
