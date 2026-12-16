package openhouse.mod.beta.game;

import net.minecraft.core.world.World;

import java.util.Random;

public class WorldGenTaiga1 extends WorldGenerator {
    @Override public boolean generate(World w, Random r, int x, int y, int z) {
        int h = r.nextInt(5) + 7, bare = h - r.nextInt(2) - 3, max = 1 + r.nextInt(h - bare + 1);
        if (!Trunks.spruce_room(w, x, y, z, h, bare, max)) return false;
        int rad = 0;
        for (int b = y + h; b >= y + bare; b--) {
            Trunks.layer(w, x, b, z, rad, 1, null, false);
            if (rad >= 1 && b == y + bare + 1) rad--; else if (rad < max) rad++;
        }
        Trunks.trunk(w, x, y, z, h - 1, 1);
        return true;
    }
}
