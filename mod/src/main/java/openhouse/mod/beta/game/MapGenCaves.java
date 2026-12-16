package openhouse.mod.beta.game;

import net.minecraft.core.world.World;
import openhouse.mod.beta.SWorld;

import java.util.Random;

public class MapGenCaves extends MapGenBase {
    @Override public void method_396(World w, int x, int z, int cx, int cz, byte[] blocks) {
        int n = rand.nextInt(rand.nextInt(rand.nextInt(40) + 1) + 1);
        if (rand.nextInt(15) != 0) n = 0;
        for (int i = 0; i < n; i++) {
            double px = x * 16 + rand.nextInt(16), py = rand.nextInt(rand.nextInt(120) + 8), pz = z * 16 + rand.nextInt(16);
            int arms = 1;
            if (rand.nextInt(4) == 0) { method_1399(cx, cz, blocks, px, py, pz); arms += rand.nextInt(4); }
            for (int k = 0; k < arms; k++) {
                float yaw = rand.nextFloat() * (float) Math.PI * 2.0F, pitch = (rand.nextFloat() - 0.5F) * 2.0F / 8.0F, wide = rand.nextFloat() * 2.0F + rand.nextFloat();
                releaseEntitySkin(cx, cz, blocks, px, py, pz, wide, yaw, pitch, 0, 0, 1.0);
            }
        }
    }

    public void method_1399(int cx, int cz, byte[] blocks, double x, double y, double z) { releaseEntitySkin(cx, cz, blocks, x, y, z, 1.0F + rand.nextFloat() * 6.0F, 0.0F, 0.0F, -1, -1, 0.5); }

    public void releaseEntitySkin(int cx, int cz, byte[] blocks, double x, double y, double z, float wide, float yaw, float pitch, int at, int len, double flat) {
        double mx = cx * 16 + 8, mz = cz * 16 + 8;
        float dyaw = 0.0F, dpitch = 0.0F;
        Random r = new Random(rand.nextLong());
        if (len <= 0) { int l = field_330 * 16 - 16; len = l - r.nextInt(l / 4); }
        boolean room = at == -1;
        if (room) at = len / 2;
        int fork = r.nextInt(len / 2) + len / 4;
        for (boolean steep = r.nextInt(6) == 0; at < len; at++) {
            double rh = 1.5 + (float) Math.sin(at * (float) Math.PI / len) * wide, rv = rh * flat;
            x += Math.cos(yaw) * Math.cos(pitch); y += Math.sin(pitch); z += Math.sin(yaw) * Math.cos(pitch);
            pitch = pitch * (steep ? 0.92F : 0.7F) + dpitch * 0.1F;
            yaw += dyaw * 0.1F;
            dpitch = dpitch * 0.9F + (r.nextFloat() - r.nextFloat()) * r.nextFloat() * 2.0F;
            dyaw = dyaw * 0.75F + (r.nextFloat() - r.nextFloat()) * r.nextFloat() * 4.0F;
            if (!room && at == fork && wide > 1.0F) {
                releaseEntitySkin(cx, cz, blocks, x, y, z, r.nextFloat() * 0.5F + 0.5F, yaw - (float) (Math.PI / 2), pitch / 3.0F, at, len, 1.0);
                releaseEntitySkin(cx, cz, blocks, x, y, z, r.nextFloat() * 0.5F + 0.5F, yaw + (float) (Math.PI / 2), pitch / 3.0F, at, len, 1.0);
                return;
            }
            if (!room && r.nextInt(4) == 0) continue;
            double dx = x - mx, dz = z - mz, left = len - at, far = wide + 18.0F;
            if (dx * dx + dz * dz - left * left > far * far) return;
            if (Math.abs(dx) > 16.0 + rh * 2.0 || Math.abs(dz) > 16.0 + rh * 2.0) continue;
            if (dig(blocks, x - cx * 16, y, z - cz * 16, rh, rv) && room) break;
        }
    }

    private static boolean dig(byte[] blocks, double x, double y, double z, double rh, double rv) {
        int x0 = Math.max((int) Math.floor(x - rh) - 1, 0), x1 = Math.min((int) Math.floor(x + rh) + 1, 16), z0 = Math.max((int) Math.floor(z - rh) - 1, 0), z1 = Math.min((int) Math.floor(z + rh) + 1, 16);
        int y0 = Math.max((int) Math.floor(y - rv) - 1, 1), y1 = Math.min((int) Math.floor(y + rv) + 1, 120);
        for (int a = x0; a < x1; a++) for (int c = z0; c < z1; c++) for (int b = y1 + 1; b >= y0 - 1; b--) {
            int id = blocks[(a * 16 + c) * 128 + b];
            if (id == Block.waterMoving.blockID || id == Block.waterStill.blockID) return false;
            if (b != y0 - 1 && a != x0 && a != x1 - 1 && c != z0 && c != z1 - 1) b = Math.min(b, y0);
        }
        for (int a = x0; a < x1; a++) for (int c = z0; c < z1; c++) {
            double dx = (a + 0.5 - x) / rh, dz = (c + 0.5 - z) / rh;
            if (dx * dx + dz * dz >= 1.0) continue;
            boolean turf = false;
            for (int b = y1 - 1, i = (a * 16 + c) * 128 + y1; b >= y0; b--, i--) {
                double dy = (b + 0.5 - y) / rv;
                if (dy <= -0.7 || dx * dx + dy * dy + dz * dz >= 1.0) continue;
                int id = blocks[i];
                if (id == Block.grass.blockID) turf = true;
                if (id != Block.stone.blockID && id != Block.dirt.blockID && id != Block.grass.blockID) continue;
                blocks[i] = (byte) (b < 10 ? Block.lavaMoving.blockID : 0);
                if (b >= 10 && turf && blocks[i - 1] == Block.dirt.blockID) blocks[i - 1] = (byte) Block.grass.blockID;
            }
        }
        return true;
    }
}
