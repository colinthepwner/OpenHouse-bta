package openhouse.mod.beta.game;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.world.World;
import net.minecraft.core.world.WorldSource;
import openhouse.mod.beta.SEntity;
import openhouse.mod.beta.STileEntity;
import openhouse.mod.beta.SWorld;

public class BlockChest extends BlockContainer {
    public java.util.Random random = new java.util.Random();
    public BlockChest(int id) { super(id, Material.wood); blockIndexInTexture = 26; }
    @Override public net.minecraft.core.block.entity.TileEntity getBlockEntity() { return new net.minecraft.core.block.entity.TileEntityChest(); }
    @Override public int getBlockTextureFromSide(int side) { return side <= 1 ? blockIndexInTexture - 1 : side == 3 ? blockIndexInTexture + 1 : blockIndexInTexture; }

    @Override public int getBlockTexture(WorldSource w, int x, int y, int z, int side) {
        if (view) return super.getBlockTexture(w, x, y, z, side);
        if (side <= 1) return blockIndexInTexture - 1;
        int t = blockIndexInTexture, n = SWorld.getBlockId(w, x, y, z - 1), s = SWorld.getBlockId(w, x, y, z + 1), we = SWorld.getBlockId(w, x - 1, y, z), e = SWorld.getBlockId(w, x + 1, y, z);
        boolean ns = n == blockID || s == blockID, ew = !ns && (we == blockID || e == blockID);
        if (!ns && !ew) {
            int at = 3;
            if (wall(s) && !wall(n)) at = 2;
            if (wall(we) && !wall(e)) at = 5;
            if (wall(e) && !wall(we)) at = 4;
            return side == at ? t + 1 : t;
        }
        if (ns ? side == 2 || side == 3 : side == 4 || side == 5) return t;
        int half, at;
        if (ns) {
            int oz = n == blockID ? z - 1 : z + 1, a = SWorld.getBlockId(w, x - 1, y, oz), b = SWorld.getBlockId(w, x + 1, y, oz);
            half = n == blockID ? -1 : 0;
            if (side == 4) half = -1 - half;
            at = (wall(e) || wall(b)) && !wall(we) && !wall(a) ? 4 : 5;
        } else {
            int ox = we == blockID ? x - 1 : x + 1, a = SWorld.getBlockId(w, ox, y, z - 1), b = SWorld.getBlockId(w, ox, y, z + 1);
            half = we == blockID ? -1 : 0;
            if (side == 3) half = -1 - half;
            at = (wall(s) || wall(b)) && !wall(n) && !wall(a) ? 2 : 3;
        }
        return (side == at ? t + 16 : t + 32) + half;
    }
    private static boolean wall(int id) { return id > 0 && id < 256 && opaqueCubeLookup[id]; }
    public static final int[] DX = { -1, 1, 0, 0 }, DZ = { 0, 0, -1, 1 };
    private int near(World w, int x, int y, int z) {
        int n = 0;
        for (int i = 0; i < 4; i++) if (SWorld.getBlockId(w, x + DX[i], y, z + DZ[i]) == blockID) n++;
        return n;
    }
    @Override public boolean canPlaceBlockAt(World w, int x, int y, int z) {
        if (view) return super.canPlaceBlockAt(w, x, y, z);
        if (near(w, x, y, z) > 1) return false;
        for (int i = 0; i < 4; i++) if (SWorld.getBlockId(w, x + DX[i], y, z + DZ[i]) == blockID && near(w, x + DX[i], y, z + DZ[i]) > 0) return false;
        return true;
    }
    @Override public boolean blockActivated(World w, int x, int y, int z, Player p) {
        if (view) return super.blockActivated(w, x, y, z, p);
        if (SWorld.isBlockNormalCube(w, x, y + 1, z)) return true;
        IInventory inv = STileEntity.as_inv(w.getTileEntity(x, y, z));
        for (int i = 0; i < 4; i++) {
            if (SWorld.getBlockId(w, x + DX[i], y, z + DZ[i]) != blockID) continue;
            if (SWorld.isBlockNormalCube(w, x + DX[i], y + 1, z + DZ[i])) return true;
            IInventory o = STileEntity.as_inv(w.getTileEntity(x + DX[i], y, z + DZ[i]));
            inv = i % 2 == 0 ? new InventoryLargeChest("Large chest", o, inv) : new InventoryLargeChest("Large chest", inv, o);
        }
        if (!w.isClientSide) SEntity.displayGUIChest(p, inv);
        return true;
    }
    public BlockChest(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
