package openhouse.mod.beta.game;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.world.World;
import openhouse.mod.beta.SEntity;
import openhouse.mod.beta.SWorld;

import java.util.Random;

public class Teleporter {
    public Random field_1772 = new Random();

    public void method_1530(World w, Entity e) { if (!method_1531(w, e)) { method_1532(w, e); method_1531(w, e); } }

    public boolean method_1531(World w, Entity e) {
        int px = MathHelper.floor_double(e.x), pz = MathHelper.floor_double(e.z), bx = 0, by = -1, bz = 0;
        double best = -1;
        for (int x = px - 128; x <= px + 128; x++) for (int z = pz - 128; z <= pz + 128; z++) for (int y = 127; y >= 0; y--) {
            if (SWorld.getBlockId(w, x, y, z) != Block.portal.blockID) continue;
            while (SWorld.getBlockId(w, x, y - 1, z) == Block.portal.blockID) y--;
            double dx = x + 0.5 - e.x, dy = y + 0.5 - e.y, dz = z + 0.5 - e.z, d = dx * dx + dy * dy + dz * dz;
            if (best < 0 || d < best) { best = d; bx = x; by = y; bz = z; }
        }
        if (best < 0) return false;
        double x = bx + 0.5, z = bz + 0.5;
        if (portal(w, bx - 1, by, bz)) x -= 0.5;
        if (portal(w, bx + 1, by, bz)) x += 0.5;
        if (portal(w, bx, by, bz - 1)) z -= 0.5;
        if (portal(w, bx, by, bz + 1)) z += 0.5;
        e.moveTo(x, by + 0.5, z, e.yRot, 0f);
        e.xd = e.yd = e.zd = 0;
        return true;
    }
    static boolean portal(World w, int x, int y, int z) { return SWorld.getBlockId(w, x, y, z) == Block.portal.blockID; }

    public boolean method_1532(World w, Entity e) {
        int px = MathHelper.floor_double(e.x), py = MathHelper.floor_double(SEntity.get_boundingBox(e).minY), pz = MathHelper.floor_double(e.z);
        int[] at = null;
        double best = -1;
        for (int x = px - 16; x <= px + 16; x++) for (int z = pz - 16; z <= pz + 16; z++) for (int y = 120; y > 0; y--) {
            if (!SWorld.isAirBlock(w, x, y, z)) continue;
            while (y > 0 && SWorld.isAirBlock(w, x, y - 1, z)) y--;
            double dx = x + 0.5 - e.x, dy = y - e.y, dz = z + 0.5 - e.z, d = dx * dx + dy * dy + dz * dz;
            if (best >= 0 && d >= best) continue;
            for (int turn = 0; turn < 2; turn++) if (room(w, x, y, z, turn)) { best = d; at = new int[] { x, y, z, turn }; break; }
        }
        boolean hang = at == null;
        if (hang) at = new int[] { px, Math.max(70, Math.min(118, py)), pz, field_1772.nextInt(2) };
        int ax = at[3] == 0 ? 1 : 0, az = 1 - ax, x = at[0], y = at[1], z = at[2];
        if (hang) for (int s = -1; s <= 1; s++) for (int l = 0; l < 2; l++) for (int h = -1; h < 3; h++)
            SWorld.setBlock(w, x + l * ax + s * az, y + h, z + l * az + s * ax, h < 0 ? Block.obsidian.blockID : 0);
        for (int l = -1; l < 3; l++) for (int h = -1; h < 4; h++) if (l < 0 || l > 1 || h < 0 || h > 2) SWorld.setBlock(w, x + l * ax, y + h, z + l * az, Block.obsidian.blockID);
        for (int l = 0; l < 2; l++) for (int h = 0; h < 3; h++) SWorld.setBlock(w, x + l * ax, y + h, z + l * az, Block.portal.blockID);
        for (int l = -1; l < 3; l++) for (int h = -1; h < 4; h++) SWorld.markBlockNeedsUpdate(w, x + l * ax, y + h, z + l * az);
        return true;
    }

    static boolean room(World w, int x, int y, int z, int turn) {
        int ax = turn == 0 ? 1 : 0, az = 1 - ax;
        for (int s = -1; s <= 1; s++) for (int l = -1; l < 3; l++) for (int h = -1; h < 4; h++) {
            int a = x + l * ax + s * az, b = y + h, c = z + l * az + s * ax;
            if (h < 0 ? !SWorld.getBlockMaterial(w, a, b, c).getIsSolid() : !SWorld.isAirBlock(w, a, b, c)) return false;
        }
        return true;
    }
}
