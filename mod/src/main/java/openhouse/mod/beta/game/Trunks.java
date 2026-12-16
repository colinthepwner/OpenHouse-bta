package openhouse.mod.beta.game;

import net.minecraft.core.world.World;
import openhouse.mod.beta.SWorld;

import java.util.Random;

final class Trunks {
    private Trunks() { }
    public static final int TOP = 256;
    static boolean air(World w, int x, int y, int z) { int id = SWorld.getBlockId(w, x, y, z); return id == 0 || id == Block.leaves.blockID; }
    static boolean room(World w, int x, int y, int z, int r) {
        if (y < 0 || y >= TOP) return false;
        for (int a = x - r; a <= x + r; a++) for (int c = z - r; c <= z + r; c++) if (!air(w, a, y, c)) return false;
        return true;
    }
    static boolean soil(World w, int x, int y, int z) {
        int id = SWorld.getBlockId(w, x, y - 1, z);
        if (id != Block.grass.blockID && id != Block.dirt.blockID) return false;
        SWorld.setBlock(w, x, y - 1, z, Block.dirt.blockID);
        return true;
    }

    static void layer(World w, int x, int y, int z, int rad, int meta, Random r, boolean cut) {
        for (int a = x - rad; a <= x + rad; a++) for (int c = z - rad; c <= z + rad; c++) {
            boolean corner = Math.abs(a - x) == rad && Math.abs(c - z) == rad;
            if (corner && (r == null ? rad > 0 : r.nextInt(2) == 0 || cut)) continue;
            if (!Block.opaqueCubeLookup[SWorld.getBlockId(w, a, y, c)]) SWorld.setBlockAndMetadata(w, a, y, c, Block.leaves.blockID, meta);
        }
    }
    static void trunk(World w, int x, int y, int z, int h, int meta) {
        for (int i = 0; i < h; i++) if (air(w, x, y + i, z)) SWorld.setBlockAndMetadata(w, x, y + i, z, Block.wood.blockID, meta);
    }

    static boolean round(World w, Random r, int x, int y, int z, int h, int meta) {
        if (y < 1 || y + h + 1 > TOP) return false;
        for (int b = y; b <= y + 1 + h; b++) if (!room(w, x, b, z, b == y ? 0 : b >= y + h - 1 ? 2 : 1)) return false;
        if (y >= TOP - h - 1 || !soil(w, x, y, z)) return false;
        for (int b = y - 3 + h; b <= y + h; b++) { int d = b - (y + h); layer(w, x, b, z, 1 - d / 2, meta, r, d == 0); }
        trunk(w, x, y, z, h, meta);
        return true;
    }
    static boolean spruce_room(World w, int x, int y, int z, int h, int bare, int rad) {
        if (y < 1 || y + h + 1 > TOP) return false;
        for (int b = y; b <= y + 1 + h; b++) if (!room(w, x, b, z, b - y < bare ? 0 : rad)) return false;
        return y < TOP - h - 1 && soil(w, x, y, z);
    }
}
