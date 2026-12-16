package openhouse.mod.beta.game;

import net.minecraft.core.world.World;
import openhouse.mod.beta.SWorld;

final class Hung {
    public static final int[][] D = { { 0, -1, 0 }, { -1, 0, 0 }, { 1, 0, 0 }, { 0, 0, -1 }, { 0, 0, 1 }, { 0, -1, 0 }, { 0, -1, 0 }, { 0, -1, 0 } };
    static boolean on(World w, int x, int y, int z, int at) { int[] d = D[at]; return SWorld.isBlockNormalCube(w, x + d[0], y + d[1], z + d[2]); }
    static boolean any(World w, int x, int y, int z) { return on(w, x, y, z, 1) || on(w, x, y, z, 2) || on(w, x, y, z, 3) || on(w, x, y, z, 4); }
    static void fall(Block b, World w, int x, int y, int z) {
        b.dropBlockAsItem(w, x, y, z, SWorld.getBlockMetadata(w, x, y, z));
        SWorld.setBlockWithNotify(w, x, y, z, 0);
    }

    static void told(Block b, World w, int x, int y, int z, int m, float pitch) {
        int[] d = D[m & 7];
        if (pitch > 0) {
            SWorld.markBlocksDirty(w, x, y, z, x, y, z);
            SWorld.playSoundEffect(w, x + 0.5, y + 0.5, z + 0.5, "random.click", 0.3F, pitch);
        }
        SWorld.notifyBlocksOfNeighborChange(w, x, y, z, b.blockID);
        SWorld.notifyBlocksOfNeighborChange(w, x + d[0], y + d[1], z + d[2], b.blockID);
    }
    static boolean through(int m, int side) { int at = m & 7; return (m & 8) != 0 && side == (at >= 5 ? 1 : 6 - at); }
}
