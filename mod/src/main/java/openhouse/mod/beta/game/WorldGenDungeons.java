package openhouse.mod.beta.game;

import net.minecraft.core.world.World;
import openhouse.mod.beta.SWorld;
import openhouse.mod.beta.SItemStack;
import net.minecraft.core.block.entity.TileEntityChest;
import net.minecraft.core.block.entity.TileEntityMobSpawner;
import net.minecraft.core.item.ItemStack;

import java.util.Random;

public class WorldGenDungeons extends WorldGenerator {
    private static boolean solid(World w, int x, int y, int z) { return SWorld.getBlockMaterial(w, x, y, z).isSolid(); }
    @Override public boolean generate(World w, Random r, int x, int y, int z) {
        int rx = r.nextInt(2) + 2, rz = r.nextInt(2) + 2, doors = 0;
        for (int a = x - rx - 1; a <= x + rx + 1; a++) for (int c = z - rz - 1; c <= z + rz + 1; c++) {
            if (!solid(w, a, y - 1, c) || !solid(w, a, y + 4, c)) return false;
            boolean wall = Math.abs(a - x) == rx + 1 || Math.abs(c - z) == rz + 1;
            if (wall && SWorld.isAirBlock(w, a, y, c) && SWorld.isAirBlock(w, a, y + 1, c)) doors++;
        }
        if (doors < 1 || doors > 5) return false;
        for (int a = x - rx - 1; a <= x + rx + 1; a++) for (int b = y + 3; b >= y - 1; b--) for (int c = z - rz - 1; c <= z + rz + 1; c++) {
            boolean shell = b == y - 1 || Math.abs(a - x) == rx + 1 || Math.abs(c - z) == rz + 1;
            if (!shell || b > 0 && !solid(w, a, b - 1, c)) SWorld.setBlockWithNotify(w, a, b, c, 0);
            else if (solid(w, a, b, c)) SWorld.setBlockWithNotify(w, a, b, c, b == y - 1 && r.nextInt(4) != 0 ? Block.cobblestoneMossy.blockID : Block.cobblestone.blockID);
        }
        for (int n = 0; n < 2; n++) for (int t = 0; t < 3; t++) {
            int a = x + r.nextInt(rx * 2 + 1) - rx, c = z + r.nextInt(rz * 2 + 1) - rz;
            if (!SWorld.isAirBlock(w, a, y, c)) continue;
            int by = (solid(w, a - 1, y, c) ? 1 : 0) + (solid(w, a + 1, y, c) ? 1 : 0) + (solid(w, a, y, c - 1) ? 1 : 0) + (solid(w, a, y, c + 1) ? 1 : 0);
            if (by != 1) continue;
            SWorld.setBlockWithNotify(w, a, y, c, Block.chest.blockID);
            if (w.getTileEntity(a, y, c) instanceof TileEntityChest) {
                TileEntityChest box = (TileEntityChest) w.getTileEntity(a, y, c);
                for (int i = 0; i < 8; i++) { ItemStack s = loot(r); if (s != null) box.setItem(r.nextInt(box.getContainerSize()), s); }
            }
            break;
        }
        SWorld.setBlockWithNotify(w, x, y, z, Block.mobSpawner.blockID);
        if (w.getTileEntity(x, y, z) instanceof TileEntityMobSpawner) ((TileEntityMobSpawner) w.getTileEntity(x, y, z)).setMobId(new String[]{ "Skeleton", "Zombie", "Zombie", "Spider" }[r.nextInt(4)]);
        return true;
    }
    private static ItemStack loot(Random r) {
        switch (r.nextInt(11)) {
            case 0: return SItemStack.make(329, 1, 0);
            case 1: return SItemStack.make(265, r.nextInt(4) + 1, 0);
            case 2: return SItemStack.make(297, 1, 0);
            case 3: return SItemStack.make(296, r.nextInt(4) + 1, 0);
            case 4: return SItemStack.make(289, r.nextInt(4) + 1, 0);
            case 5: return SItemStack.make(287, r.nextInt(4) + 1, 0);
            case 6: return SItemStack.make(325, 1, 0);
            case 7: return r.nextInt(100) == 0 ? SItemStack.make(322, 1, 0) : null;
            case 8: return r.nextInt(2) == 0 ? SItemStack.make(331, r.nextInt(4) + 1, 0) : null;
            case 9: return r.nextInt(10) == 0 ? SItemStack.make(2256 + r.nextInt(2), 1, 0) : null;
            default: return SItemStack.make(351, 1, 3);
        }
    }
}
