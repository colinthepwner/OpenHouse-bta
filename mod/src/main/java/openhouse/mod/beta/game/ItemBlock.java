package openhouse.mod.beta.game;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.world.World;
import openhouse.mod.beta.Beta;
import openhouse.mod.beta.SWorld;

public class ItemBlock extends Item {
    public int blockID;

    public ItemBlock(int id) {
        super(256 + id, ns(256 + id), key(256 + id), slot(256 + id));
        blockID = 256 + id;
    }

    @Override protected void view(int beta) { super.view(beta); blockID = beta; }
    static Block own_block(int beta) { Block b = beta > 0 && beta < 256 ? Block.blocksList[beta] : null; return b != null && !b.view ? b : null; }
    static net.minecraft.core.util.collection.NamespaceID ns(int beta) {
        Block b = own_block(beta);
        return b != null ? b.block.namespaceId() : net.minecraft.core.util.collection.NamespaceID.getPermanent("beta_" + Beta.mod, "item/i" + beta);
    }
    static String key(int beta) { Block b = own_block(beta); return b != null ? b.block.getKey() : "beta_" + Beta.mod + ".i" + beta; }

    static int slot(int beta) {
        Block b = beta > 0 && beta < 256 ? Block.blocksList[beta] : null;
        if (b != null && !b.view) {
            int t = b.block.id();
            net.minecraft.core.item.Item old = t < net.minecraft.core.item.Item.itemsList.length ? net.minecraft.core.item.Item.itemsList[t] : null;
            if (old != null) { net.minecraft.core.item.Item.itemsMap.remove(old.namespaceID); net.minecraft.core.item.Item.itemsList[t] = null; }
            return t;
        }
        Beta.gap("an item of its own for vanilla block " + beta + " (the game's stays)");
        boolean[] taken = new boolean[net.minecraft.core.item.Item.itemsList.length];
        for (int i = 0; i < taken.length; i++) taken[i] = net.minecraft.core.item.Item.itemsList[i] != null || i < 20000;
        return Beta.bta_id("item", "beta_" + Beta.mod + ":" + beta, 20000, taken.length, taken);
    }

    public int getBlockID() { return blockID; }

    @Override public int getIconFromDamage(int d) {
        if (iconIndex != 0) return iconIndex;
        Block b = blockID < 256 ? Block.blocksList[blockID] : null;
        return b == null ? 0 : b.getBlockTextureFromSide(2);
    }

    @Override public boolean onItemUse(ItemStack s, Player p, World w, int x, int y, int z, int side) {
        return place(s, p, w, x, y, z, side, blockID, getPlacedBlockMetadata(openhouse.mod.beta.SItemStack.get_itemDamage(s)));
    }

    static boolean place(ItemStack s, Player p, World w, int x, int y, int z, int side, int id, int meta) {
        if (SWorld.getBlockId(w, x, y, z) == Block.snow.blockID) side = 0;
        else switch (side) {
            case 0: y--; break; case 1: y++; break; case 2: z--; break;
            case 3: z++; break; case 4: x--; break; case 5: x++; break;
        }
        if (s.stackSize <= 0) return false;
        if (!SWorld.canBlockBePlacedAt(w, id, x, y, z, false, side)) return false;
        Block b = Block.blocksList[id];
        if (b == null) return false;
        if (SWorld.setBlockAndMetadataWithNotify(w, x, y, z, id, meta)) {
            b.onBlockPlaced(w, x, y, z, side);
            b.onBlockPlacedBy(w, x, y, z, p);
            try { w.playBlockSoundEffect(p, x + 0.5, y + 0.5, z + 0.5, b.block, net.minecraft.core.enums.EnumBlockSoundEffectType.PLACE); } catch (Throwable ignored) { }
            if (p != null) s.consumeItem(p); else s.stackSize--;
        }
        return true;
    }
    @Override public String toString() { return "beta item block " + blockID; }
}
