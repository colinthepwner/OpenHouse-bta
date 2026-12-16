package openhouse.mod.beta.game;

import net.minecraft.core.world.World;

import java.util.Random;

public class WorldGenTaiga2 extends WorldGenerator {
    @Override public boolean generate(World w, Random r, int x, int y, int z) {
        int h = r.nextInt(4) + 6, bare = 1 + r.nextInt(2), max = 2 + r.nextInt(2);
        if (!Trunks.spruce_room(w, x, y, z, h, bare, max)) return false;
        int rad = r.nextInt(2), to = 1, back = 0;
        for (int i = 0; i <= h - bare; i++) {
            Trunks.layer(w, x, y + h - i, z, rad, 1, null, false);
            if (rad >= to) { rad = back; back = 1; to = Math.min(to + 1, max); } else rad++;
        }
        Trunks.trunk(w, x, y, z, h - r.nextInt(3), 1);
        return true;
    }
}
