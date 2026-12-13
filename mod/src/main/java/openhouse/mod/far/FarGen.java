package openhouse.mod.far;

import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import net.minecraft.core.world.World;
import net.minecraft.core.world.chunk.Chunk;
import net.minecraft.core.world.pos.ChunkPos;

public final class FarGen {
    private FarGen() { }
    public interface Prov { boolean openhouse$fg_busy(); boolean openhouse$fg_exists(int x, int z); World openhouse$fg_world(); }

    static final int CAP = 40, NONE_R = Integer.MIN_VALUE, DECO_GAP = Integer.getInteger("openhouse.far.decogap", 20);
    static final long NONE = Long.MIN_VALUE;

    static final LinkedHashSet<Long> held = new LinkedHashSet<>();
    static final HashSet<Long> fail = new HashSet<>();

    static long job = NONE;
    static boolean job_deco;
    static int job_t, cool, last_deco, still, at_x, at_z;
    static final int[] sh = { 0, 0, NONE_R, 0, 0 }, dc = { 0, 0, NONE_R, 0, 0 };
    static World last_w;
    static boolean dead;
    public static int made, shaped, gave_up;

    public static boolean held(int x, int z) { return !held.isEmpty() && held.contains(FarMesh.key(x, z)); }

    public static void off(Throwable t) {
        if (dead) return;
        dead = true; held.clear(); job = NONE;
        System.out.println("[openhouse] far terrain stops making land ahead for this run: " + t);
    }

    static void drop() { held.clear(); fail.clear(); job = NONE; sh[2] = NONE_R; dc[2] = NONE_R; }

    public static void tick(Prov p) {
        if (dead) return;
        World w = p.openhouse$fg_world();
        FarWorld f = Far.fw;
        if (w != last_w) { drop(); last_w = w; }
        if (f == null || Far.broken || f.net || f.w != w || !openhouse.mod.OpenHouseMod.far_on()) { if (!held.isEmpty() || job != NONE) drop(); return; }
        last_deco++;
        if (f.pcx != at_x || f.pcz != at_z) { at_x = f.pcx; at_z = f.pcz; still = 0; } else still++;

        if (job != NONE) {
            int jx = (int) (job >> 32), jz = (int) job;
            Chunk c = w.isChunkLoaded(jx, jz) ? w.getChunkFromChunkCoords(jx, jz) : null;
            if (!job_deco && c != null) { Far.grab(c); shaped++; held.remove(job); job = NONE; }
            else if (job_deco && c != null && c.isTerrainPopulated) {

                for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) if (w.isChunkLoaded(jx + a, jz + b)) Far.grab(w.getChunkFromChunkCoords(jx + a, jz + b));
                made++; job = NONE; cool = 2; trim();
            }
            else if (++job_t > 400) { fail.add(job); gave_up++; if (!job_deco) held.remove(job); job = NONE; trim(); }
            else if (job_t % 40 == 0) ask(w, jx, jz, job_deco);
            return;
        }
        if (cool > 0) { cool--; return; }
        if (p.openhouse$fg_busy()) return;

        if (last_deco >= DECO_GAP && still >= 100) { long k = next(p, w, f, dc, true); if (k != NONE) { start(w, k, true); last_deco = 0; return; } }
        long k = next(p, w, f, sh, false);
        if (k != NONE) start(w, k, false);
    }

    static void start(World w, long k, boolean deco) {
        int x = (int) (k >> 32), z = (int) k;
        job = k; job_t = 0; job_deco = deco;
        if (deco) { for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) { long q = FarMesh.key(x + a, z + b); held.remove(q); held.add(q); } }
        else held.add(k);
        ask(w, x, z, deco);
    }

    static long next(Prov p, World w, FarWorld f, int[] c, boolean deco) {
        int pcx = f.pcx, pcz = f.pcz, lim = Far.RADIUS;
        if (pcx != c[2] || pcz != c[3] || (c[0] > lim && ++c[4] > 200)) { c[2] = pcx; c[3] = pcz; c[0] = 1; c[1] = 0; c[4] = 0; }
        for (int n = 0; n < 256 && c[0] <= lim; n++) {
            int r = c[0], i = c[1], dx, dz;
            if (i < 2 * r) { dx = -r + i; dz = -r; }
            else if (i < 4 * r) { dx = r; dz = -r + (i - 2 * r); }
            else if (i < 6 * r) { dx = r - (i - 4 * r); dz = r; }
            else { dx = -r; dz = r - (i - 6 * r); }
            if (++c[1] >= 8 * r) { c[1] = 0; c[0]++; }
            int x = pcx + dx, z = pcz + dz;
            long k = FarMesh.key(x, z);
            if (fail.contains(k) || w.isChunkLoaded(x, z)) continue;
            FarCol col = f.store.get(k);

            if (deco ? col != null && col.bare : col == null && !p.openhouse$fg_exists(x, z)) return k;
        }
        return NONE;
    }

    static void ask(World w, int x, int z, boolean deco) {
        int r = deco ? 1 : 0;
        for (int a = -r; a <= r; a++) for (int b = -r; b <= r; b++)
            if (!w.isChunkLoaded(x + a, z + b)) w.getChunkProvider().provideChunk(new ChunkPos(x + a, z + b), false);
    }

    static void trim() {
        for (Iterator<Long> it = held.iterator(); it.hasNext() && held.size() > CAP; ) { it.next(); it.remove(); }
    }
}
