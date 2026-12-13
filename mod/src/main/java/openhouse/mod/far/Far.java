package openhouse.mod.far;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.option.GameSettings;
import net.minecraft.client.render.FogManager;
import net.minecraft.client.render.LightmapHelper;
import net.minecraft.client.render.camera.ICamera;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.client.render.renderer.State;
import net.minecraft.client.render.renderer.CullFace;
import net.minecraft.client.render.renderer.FrontFace;
import net.minecraft.client.render.renderer.CompareFunc;
import net.minecraft.client.render.texture.stitcher.AtlasStitcher;
import net.minecraft.client.render.texture.stitcher.TextureRegistry;
import net.minecraft.core.world.World;
import net.minecraft.core.world.chunk.Chunk;
import net.minecraft.core.world.chunk.ChunkSection;
import org.joml.FrustumIntersection;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL41;

public final class Far {
    public static final boolean ON = openhouse.gate.Speed.on("farlod");
    static final int RADIUS = Math.max(8, Math.min(128, Integer.getInteger("openhouse.far.chunks", 48)));
    static final boolean LOG = Boolean.getBoolean("openhouse.far.log");

    static FarWorld fw;
    static FarGl gl;
    static boolean broken;
    static int dbg_n;
    static int vao0;
    static final Map<Long, Reg> regs = new HashMap<>();
    static float fog_far;
    static int cap_i, frames;
    static byte[] mask = new byte[0];
    static final HashMap<Long, Long> ring_t = new HashMap<>();
    static final int[] ub_x = new int[1 << 14], ub_z = new int[1 << 14], ub_f = new int[1 << 14];

    static final class Reg { int vao, vbo, quads, lvl, rx, rz; float miny, maxy; long born; }

    static final long FADE = 600_000_000L;

    static final long HAND = Long.getLong("openhouse.far.hand", 800) * 1_000_000L;
    static final int[] hs_x = new int[1 << 14], hs_z = new int[1 << 14];
    static final long[] hs_t = new long[1 << 14];
    static boolean hand_on;
    static final boolean HAND_RED = Boolean.getBoolean("openhouse.far.handred");
    static double h_cx, h_cy, h_cz;
    static int h_pcx, h_pcz, h_rd;
    static final java.util.ArrayList<Reg> fading = new java.util.ArrayList<>();

    static boolean[] hide = new boolean[0];
    static int hide_x0, hide_z0, hide_side, n_hid, edge_x0 = Integer.MIN_VALUE, edge_z0;
    static long t_max, t_sum;
    static final long[] tp = new long[5];
    static FarColors last_cols;
    static long vram_kb() { long q = 0; for (Reg r : regs.values()) q += r.quads; return q * 4 * FarMesh.STRIDE / 1024; }

    public static boolean hidden(int cx, int cz) {
        int x = cx - hide_x0, z = cz - hide_z0, s = hide_side;
        boolean h = x >= 0 && z >= 0 && x < s && z < s && hide[z * s + x];
        if (h) n_hid++;
        return h;
    }

    static void edge(int pcx, int pcz, int rd) {
        int r = rd + 2, s = 2 * r + 1;

        boolean moved = pcx - r != edge_x0 || pcz - r != edge_z0 || hide.length != s * s;
        edge_x0 = pcx - r; edge_z0 = pcz - r;
        hide_x0 = edge_x0; hide_z0 = edge_z0; hide_side = s;
        if (!moved && frames % 10 != 0) return;
        if (hide.length != s * s) hide = new boolean[s * s];
        boolean on = fog_far > rd * 16 + 32;
        for (int dz = 0; dz < s; dz++) for (int dx = 0; dx < s; dx++) {
            int ox = dx - r, oz = dz - r, cx = pcx + ox, cz = pcz + oz;
            hide[dz * s + dx] = on && Math.max(Math.abs(ox), Math.abs(oz)) >= rd && fw.store.containsKey(FarMesh.key(cx, cz))
                    && regs.containsKey(FarMesh.key(cx >> 3, cz >> 3));
        }
    }

    public static void frame(Minecraft mc, float pt) {
        if (LOG && dbg_n++ % 600 == 0) System.out.println("[openhouse] far: on=" + ON + " broken=" + broken + " fw=" + (fw != null) + " cols=" + (fw == null || fw.cols == null ? "-" : fw.cols.done + "/" + fw.cols.next)
                + " store=" + (fw == null ? 0 : fw.store.size()) + " regs=" + regs.size() + " cover=" + (fw == null ? 0 : fw.cover) + " fog_far=" + fog_far + " saves=" + (fw != null && fw.saves != null) + " ok/none/bad=" + FarSaves.n_ok + "/" + FarRegion.n_none + "/" + FarSaves.n_bad + " " + FarSaves.last_bad + " vram=" + vram_kb() + "k" + " hid=" + n_hid + " live=" + (fw == null ? 0 : fw.n_live) + " built=" + (fw == null ? 0 : fw.n_built) + " tmax=" + t_max / 1000 + "us tavg=" + (t_sum / 600 / 1000) + "us cap/temp/up/edge/draw=" + tp[0] / 600000 + "/" + tp[1] / 600000 + "/" + tp[2] / 600000 + "/" + tp[3] / 600000 + "/" + tp[4] / 600000 + " net=" + (fw == null ? 0 : fw.n_net) + "/" + (fw == null ? 0 : fw.n_nil)+ " missing=" + (fw == null ? 0 : fw.missing.size()) + " gen=" + FarGen.shaped + "+" + FarGen.made + "/" + FarGen.gave_up + " held=" + FarGen.held.size() + " rings " + (fw == null ? "" : fw.ring_dbg) + " at " + (fw == null ? "" : fw.pcx + "," + fw.pcz + " rd " + fw.rd));
        if (LOG && dbg_n % 600 == 1) { t_max = 0; t_sum = 0; java.util.Arrays.fill(tp, 0); }
        hide_side = 0;
        if (!ON || broken) return;

        if (!openhouse.mod.OpenHouseMod.far_on()) { if (fw != null || !regs.isEmpty() || !fading.isEmpty()) reset(); return; }
        long t0 = System.nanoTime();
        try { frame0(mc, pt); }
        catch (Throwable t) {
            broken = true;
            System.out.println("[openhouse] far terrain off for this run: " + t);
            try { reset(); } catch (Throwable t2) { }
        }
        if (LOG) { long dt = System.nanoTime() - t0; t_sum += dt; if (dt > t_max) t_max = dt; }
    }

    static void reset() {
        edge_x0 = Integer.MIN_VALUE; hide_side = 0;
        if (fw != null) { fw.stop(); fw = null; }
        for (Reg r : regs.values()) free(r);
        regs.clear();
        for (Reg r : fading) free(r);
        ring_t.clear();
        fading.clear();
        fog_far = 0;
    }

    static void free(Reg r) {
        if (r.vao != 0) GL41.glDeleteVertexArrays(r.vao);
        if (r.vbo != 0) GL41.glDeleteBuffers(r.vbo);
        r.vao = r.vbo = 0;
    }

    public static void net_got(byte[] d) {
        FarWorld f = fw;
        if (f != null && f.net && d.length > 1 && f.net_in.size() < 64) f.net_in.add(d);
    }

    static void ask(Minecraft mc, long[] k) {
        try {
            java.nio.ByteBuffer b = java.nio.ByteBuffer.allocate(3 + k.length * 8);
            b.put(openhouse.mod.voice.VoiceWire.FAR_WANT).putShort((short) k.length);
            for (long v : k) b.putInt((int) (v >> 32)).putInt((int) v);
            ((net.minecraft.client.entity.player.PlayerLocalMultiplayer) mc.thePlayer).sendQueue
                    .addToSendQueue(new net.minecraft.core.net.packet.PacketCustomPayload(openhouse.mod.voice.VoiceWire.CHANNEL, b.array()));
        } catch (Throwable t) { }
    }

    public static void unbuilt(int cx, int cz) {
        int i = (cx & 127) << 7 | cz & 127;
        ub_x[i] = cx; ub_z[i] = cz; ub_f[i] = frames;
    }
    static boolean is_unbuilt(int cx, int cz) {
        int i = (cx & 127) << 7 | cz & 127;
        return ub_x[i] == cx && ub_z[i] == cz && frames - ub_f[i] <= 20;
    }

    static Chunk filled(World w, int x, int z) {
        if (!w.isChunkLoaded(x, z)) return null;
        Chunk ch = w.getChunkFromChunkCoords(x, z);
        if (ch == null) return null;
        try { for (int s = 0; s < 16; s++) { ChunkSection sc = ch.getSection(s); if (sc != null && sc.blocks != null) return ch; } } catch (Throwable t) { return ch; }
        return null;
    }

    static boolean wanted(World w) {
        try { return w != null && !w.getWorldType().hasCeiling(); } catch (Throwable t) { return false; }
    }

    static void frame0(Minecraft mc, float pt) {
        World w = mc.currentWorld;
        int rd = GameSettings.RENDER_DISTANCE.value;
        if (fw != null && fw.w != w) reset();
        if (w == null || !wanted(w) || rd >= RADIUS) { if (fw != null) reset(); return; }

        if (fw == null) { fw = new FarWorld(w, RADIUS); fw.cols = last_cols; fw.start(); if (LOG) System.out.println("[openhouse] far terrain on, save reads: " + (fw.saves != null)); }
        if (gl == null) { gl = new FarGl(); gl.init(); vao0 = GL41.glGenVertexArrays(); }
        ICamera cam = mc.activeCamera;
        if (cam == null) return;
        double cx = cam.getX(pt), cy = cam.getY(pt), cz = cam.getZ(pt);
        int pcx = (int) Math.floor(cx) >> 4, pcz = (int) Math.floor(cz) >> 4;
        fw.pcx = pcx; fw.pcz = pcz; fw.rd = rd;
        if (fw.net) { long[] k = fw.ask_out.poll(); if (k != null) ask(mc, k); }

        AtlasStitcher at = TextureRegistry.worldAtlas;
        FarColors fc = fw.cols;
        if (at != null && (fc == null || fc.atlas != at || fc.aw != at.getAtlasWidth() || fc.ah != at.getAtlasHeight())) {
            int prev_unit = GL41.glGetInteger(GL41.GL_ACTIVE_TEXTURE);
            GL41.glActiveTexture(GL41.GL_TEXTURE4);
            try { fc = new FarColors(at); } finally { GL41.glActiveTexture(prev_unit); }
            fw.cols = fc; last_cols = fc;
            fw.rebuild_all = true;
        }
        if (fc == null) return;
        if (!fc.done) { fc.step(1_000_000L); return; }

        long q0 = System.nanoTime();
        capture(w, pcx, pcz, rd);
        long q1 = System.nanoTime();
        temps(w);
        long q2 = System.nanoTime();
        upload();
        long q3 = System.nanoTime();
        if (LOG) { tp[0] += q1 - q0; tp[1] += q2 - q1; tp[2] += q3 - q2; }
        if (++frames % 30 == 0) drop(pcx, pcz);

        float want = fw.cover > rd ? fw.cover * 16f : 0f;
        float base = rd * 16f;
        if (want <= 0) fog_far = fog_far <= base + 1 ? 0 : fog_far + (base - fog_far) * 0.05f;
        else fog_far = fog_far <= 0 ? base + (want - base) * 0.05f : fog_far + (want - fog_far) * 0.05f;

        long q4 = System.nanoTime();
        edge(pcx, pcz, rd);
        long q5 = System.nanoTime();
        draw(mc, cx, cy, cz, pcx, pcz, rd);
        if (LOG) { long q6 = System.nanoTime(); tp[3] += q5 - q4; tp[4] += q6 - q5; }
    }

    static void capture(World w, int pcx, int pcz, int rd) {
        int r = rd + 2, side = r * 2 + 1, all = side * side;
        long t0 = System.nanoTime();
        int got = 0;
        for (int n = 0; n < 64 && got < 6; n++) {
            int i = cap_i++ % all;
            if (cap_i >= all) cap_i = 0;
            int x = pcx - r + i % side, z = pcz - r + i / side;

            FarCol old = fw.store.get(FarMesh.key(x, z));
            if (old != null && old.seen != 0 && t0 - old.seen < 4_000_000_000L) continue;
            Chunk ch = filled(w, x, z);
            if (ch == null) continue;
            got++;
            take(ch, x, z, old, t0);
            if (System.nanoTime() - t0 > 400_000L) break;
        }
    }

    static void grab(Chunk ch) {
        if (fw == null || fw.cols == null) return;
        int x = ch.pos.x, z = ch.pos.z;
        take(ch, x, z, fw.store.get(FarMesh.key(x, z)), System.nanoTime());
    }

    static void take(Chunk ch, int x, int z, FarCol old, long t0) {
        {
            short[][] blk = new short[16][];
            byte[][] dat = new byte[16][];
            for (int s = 0; s < 16; s++) {
                ChunkSection sec;
                try { sec = ch.getSection(s); } catch (Throwable t) { break; }
                if (sec == null) continue;
                blk[s] = sec.blocks;
                dat[s] = sec.data == null ? null : sec.data.data;
            }
            FarCol c = new FarCol(x, z);
            c.bare = !ch.isTerrainPopulated;
            c.fill(blk, dat, ch.heightMap, fw.cols);
            double[] tm = ch.temperature, hm = ch.humidity;
            if (tm != null && hm != null && tm.length == 256 && hm.length == 256)
                for (int q = 0; q < 16; q++) {
                    int lx = (q & 3) * 4 + 2, lz = (q >> 2) * 4 + 2;
                    c.th[q] = FarCol.th(tm[lx * 16 + lz], hm[lx * 16 + lz]);
                }

            if (old != null) for (int q = 0; q < 16; q++) if (c.th[q] < 0) c.th[q] = old.th[q];
            c.seen = t0;
            if (!fw.put(c, true) && old != null) { old.seen = t0; old.bare = c.bare; }
        }
    }

    static void temps(World w) {
        long t0 = System.nanoTime();
        Long k;
        while ((k = fw.need_th.poll()) != null) {
            FarCol c = fw.store.get(k);
            if (c == null || !c.needs_th()) continue;
            FarCol n = new FarCol(c.x, c.z);
            System.arraycopy(c.y, 0, n.y, 0, 256); System.arraycopy(c.id, 0, n.id, 0, 256); System.arraycopy(c.meta, 0, n.meta, 0, 256);
            System.arraycopy(c.id2, 0, n.id2, 0, 256); System.arraycopy(c.meta2, 0, n.meta2, 0, 256); System.arraycopy(c.lt, 0, n.lt, 0, 256);
            System.arraycopy(c.id3, 0, n.id3, 0, 256); System.arraycopy(c.meta3, 0, n.meta3, 0, 256); System.arraycopy(c.d3, 0, n.d3, 0, 256);
            System.arraycopy(c.th, 0, n.th, 0, 16);
            n.seen = c.seen;
            for (int q = 0; q < 16; q++) {
                if (n.th[q] >= 0) continue;
                int bx = c.x * 16 + (q & 3) * 4 + 2, bz = c.z * 16 + (q >> 2) * 4 + 2;
                short v;
                try { v = FarCol.th(w.getBiomeProvider().getTemperature(bx, bz), w.getBiomeProvider().getHumidity(bx, bz)); } catch (Throwable t) { v = -1; }
                n.th[q] = v < 0 ? (short) (179 << 8 | 128) : v;
            }

            if (fw.store.replace(k, c, n)) fw.put_dirty(n);
            if (System.nanoTime() - t0 > 600_000L) break;
        }
    }

    static void upload() {
        if (fw.done.isEmpty()) return;
        long t0 = System.nanoTime();
        FarMesh m;

        try {
            while ((m = fw.done.poll()) != null) {
                long k = FarMesh.key(m.rx, m.rz);
                Reg r = regs.get(k);
                if (m.quads == 0) { m.free(); if (r != null) { free(r); regs.remove(k); } continue; }
                long now = System.nanoTime();
                if (r == null) { r = new Reg(); r.born = now; regs.put(k, r); }
                else if (r.vao != 0 && r.lvl != m.lvl) { r.born = now; fading.add(r); r = new Reg(); r.born = now; regs.put(k, r); }
                r.rx = m.rx; r.rz = m.rz;
                GL41.glBindVertexArray(vao0);
                if (gl.need_ibo(m.quads)) {

                    for (Reg o : regs.values()) if (o.vao != 0) { GL41.glBindVertexArray(o.vao); GL41.glBindBuffer(GL41.GL_ELEMENT_ARRAY_BUFFER, gl.ibo); }
                    for (Reg o : fading) if (o.vao != 0) { GL41.glBindVertexArray(o.vao); GL41.glBindBuffer(GL41.GL_ELEMENT_ARRAY_BUFFER, gl.ibo); }
                }
                if (r.vbo == 0) r.vbo = GL41.glGenBuffers();
                if (r.vao == 0) r.vao = GL41.glGenVertexArrays();
                GL41.glBindVertexArray(r.vao);
                GL41.glBindBuffer(GL41.GL_ARRAY_BUFFER, r.vbo);
                try { GL41.glBufferData(GL41.GL_ARRAY_BUFFER, m.buf, GL41.GL_STATIC_DRAW); } finally { m.free(); }
                gl.attribs(r.vbo);
                r.quads = m.quads; r.lvl = m.lvl; r.miny = m.miny; r.maxy = m.maxy;
                if (System.nanoTime() - t0 > 1_500_000L) break;
            }
        } finally {
            GL41.glBindVertexArray(0);
            GL41.glBindBuffer(GL41.GL_ARRAY_BUFFER, 0);
        }
    }

    static void drop(int pcx, int pcz) {
        double reach = RADIUS * 16 + 256;
        for (Iterator<Map.Entry<Long, Reg>> it = regs.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Long, Reg> e = it.next();
            long k = e.getKey();
            if (fw.dist((int) (k >> 32), (int) k) > reach) { free(e.getValue()); it.remove(); }
        }
    }

    static final Matrix4f proj = new Matrix4f(), pv = new Matrix4f();
    static final FrustumIntersection fi = new FrustumIntersection();

    static void draw(Minecraft mc, double cx, double cy, double cz, int pcx, int pcz, int rd) {
        if (regs.isEmpty() || fog_far <= 0) return;
        proj.set(GLRenderer.projectionM4f());
        if (proj.m33() != 0f || proj.m23() != -1f) return;
        float n = 4f, f = RADIUS * 16 * 1.5f + 256;
        proj.m22((f + n) / (n - f)); proj.m32(2 * f * n / (n - f));
        proj.mul(GLRenderer.viewM4f(), pv);
        fi.set(pv);

        int in = rd - 2, side = 2 * rd + 1;
        if (mask.length != side * side) mask = new byte[side * side];
        World w = mc.currentWorld;
        long now = System.nanoTime();
        int hand = 0;
        for (int dz = 0; dz < side; dz++) for (int dx = 0; dx < side; dx++) {
            int ox = dx - rd, oz = dz - rd, cm = Math.max(Math.abs(ox), Math.abs(oz));
            boolean ld = filled(w, pcx + ox, pcz + oz) != null && !is_unbuilt(pcx + ox, pcz + oz);
            byte v = 0;
            int hi = ((pcz + oz) & 127) << 7 | ((pcx + ox) & 127);
            boolean mine = hs_x[hi] == pcx + ox && hs_z[hi] == pcz + oz && hs_t[hi] != 0;
            if (cm <= in && ld) {
                if (!mine) { hs_x[hi] = pcx + ox; hs_z[hi] = pcz + oz; hs_t[hi] = now; }
                long e = now - hs_t[hi];
                if (e >= HAND) v = (byte) 255; else { v = (byte) (128 + (int) (e * 100 / HAND)); hand++; }
            } else if (mine) hs_t[hi] = 0;
            if (cm == rd - 1) {
                long k = FarMesh.key(pcx + ox, pcz + oz);
                Long t = ring_t.get(k);
                if (!ld) { if (t != null) ring_t.remove(k); }
                else if (t == null) ring_t.put(k, now); else if (now - t > 1_000_000_000L) v = 96;
            }
            mask[dz * side + dx] = v;
        }
        hand_on = hand > 0; h_cx = cx; h_cy = cy; h_cz = cz; h_pcx = pcx; h_pcz = pcz; h_rd = rd;
        if (ring_t.size() > side * 8) ring_t.keySet().removeIf(k -> Math.max(Math.abs((int) (k >> 32) - pcx), Math.abs((int) (long) k - pcz)) != rd - 1);

        pass(cx, cy, cz, pcx, pcz, rd, pv, false, now);
    }

    public static void hand() {
        if (!ON || broken || fw == null || !hand_on || regs.isEmpty() || fog_far <= 0) return;
        try {
            hv.set(GLRenderer.projectionM4f()).mul(GLRenderer.viewM4f());
            pass(h_cx, h_cy, h_cz, h_pcx, h_pcz, h_rd, hv, true, System.nanoTime());
        } catch (Throwable t) {
            broken = true;
            System.out.println("[openhouse] far terrain off for this run: " + t);
            try { reset(); } catch (Throwable t2) { }
        }
    }
    static final Matrix4f hv = new Matrix4f();

    static void pass(double cx, double cy, double cz, int pcx, int pcz, int rd, Matrix4f m, boolean over, long now) {
        int side = 2 * rd + 1;
        int drawn = 0;
        GLRenderer.pushFrame();
        try {
            GL41.glActiveTexture(GL41.GL_TEXTURE4);
            if (over) GL41.glBindTexture(GL41.GL_TEXTURE_2D, gl.mask_tex); else gl.mask(mask, side);
            GL41.glActiveTexture(GL41.GL_TEXTURE5);
            LightmapHelper lh = LightmapHelper.instance;
            GL41.glBindTexture(GL41.GL_TEXTURE_2D, lh == null ? 0 : lh.lightmapTexture);
            FarColors fc = fw.cols;
            GL41.glActiveTexture(GL41.GL_TEXTURE6);
            GL41.glBindTexture(GL41.GL_TEXTURE_2D, fc.atlas.colorTexture.id());
            GL41.glActiveTexture(GL41.GL_TEXTURE7);
            net.minecraft.client.render.texture.Texture mt = fc.atlas.layerTextureMap.get("maskColor");
            GL41.glBindTexture(GL41.GL_TEXTURE_2D, mt == null ? 0 : mt.id());
            GL41.glActiveTexture(GL41.GL_TEXTURE8);
            gl.icons(fc);

            GL41.glUseProgram(gl.prog);
            m.get(gl.mat.clear());
            GL41.glUniform1i(gl.u_ov, over ? (HAND_RED ? 2 : 1) : 0);
            GL41.glUniform1f(gl.u_pull, over ? 1f : 0f);
            GL41.glUniformMatrix4fv(gl.u_pv, false, gl.mat);
            GL41.glUniform1i(gl.u_mask, 4);
            GL41.glUniform1i(gl.u_light, 5);
            GL41.glUniform1i(gl.u_atlas, 6);
            GL41.glUniform1i(gl.u_amask, 7);
            GL41.glUniform1i(gl.u_icons, 8);
            GL41.glUniform2f(gl.u_moff, (float) (cx - (pcx - rd) * 16.0), (float) (cz - (pcz - rd) * 16.0));
            GL41.glUniform1i(gl.u_msz, side);
            FogManager.FogState fs = GLRenderer.getFogState();
            GL41.glUniform4f(gl.u_fogc, fs.fogColor.x, fs.fogColor.y, fs.fogColor.z, 1f);
            String mode = fs.fogMode == null ? "" : fs.fogMode.name();
            GL41.glUniform1i(gl.u_fogm, mode.equals("LINEAR") ? 0 : mode.equals("EXP") ? 1 : mode.equals("EXP2") ? 2 : -1);
            GL41.glUniform3f(gl.u_fogp, fs.fogStart, fs.fogEnd, fs.fogDensity);

            GLRenderer.enableState(State.CULL_FACE); GLRenderer.setCullFace(CullFace.BACK); GLRenderer.setFrontFace(FrontFace.CCW);
            GLRenderer.enableState(State.DEPTH_TEST); GLRenderer.setDepthFunc(CompareFunc.LESS_EQUAL); GLRenderer.setDepthMask(!over);
            GLRenderer.disableState(State.BLEND);

            float reach = fog_far + 128;
            if (!over) for (java.util.Iterator<Reg> it = fading.iterator(); it.hasNext(); ) { Reg r = it.next(); if (now - r.born >= FADE) { free(r); it.remove(); } }
            int nreg = regs.size();
            java.util.Iterator<Reg> all = regs.values().iterator(), old = fading.iterator();
            for (int i = 0; all.hasNext() || old.hasNext(); i++) {
                boolean out = i >= nreg;
                Reg r = out ? old.next() : all.next();
                if (r.vao == 0 || r.quads == 0) continue;
                int rx = r.rx, rz = r.rz;
                if (fw.inside(rx, rz) || fw.dist(rx, rz) > reach) continue;
                float ox = (float) (rx * 128 - cx), oz = (float) (rz * 128 - cz), oy = (float) -cy;
                if (!fi.testAab(ox, oy + r.miny, oz, ox + 128, oy + r.maxy, oz + 128)) continue;
                GL41.glUniform3f(gl.u_off, ox, oy, oz);
                GL41.glUniform2f(gl.u_dith, Math.min(1f, (now - r.born) / (float) FADE), out ? 1f : 0f);
                GL41.glBindVertexArray(r.vao);
                GL41.glDrawElements(GL41.GL_TRIANGLES, r.quads * 6, GL41.GL_UNSIGNED_INT, 0L);
                drawn++;
            }
        } finally {
            GL41.glBindVertexArray(0);
            GL41.glUseProgram(0);
            for (int u = 4; u >= 0; u--) { GL41.glActiveTexture(GL41.GL_TEXTURE4 + u); GL41.glBindTexture(GL41.GL_TEXTURE_2D, 0); }
            GL41.glActiveTexture(GL41.GL_TEXTURE0);

            if (drawn > 0 && !over) GL41.glClear(GL41.GL_DEPTH_BUFFER_BIT);
            GLRenderer.popFrame();
        }
    }

    static float last_mod = 1f;

    public static void fog(FogManager.FogState dest, int fog_mode, float far_plane) {
        if (!ON || broken || fw == null || fog_far <= 0 || far_plane <= 0 || (fog_mode != 0 && fog_mode != -1)) return;
        if (dest.fogMode != FogManager.FogState.Mode.LINEAR || dest.fogEnd <= 0) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc != null && mc.currentScreen instanceof net.minecraft.client.gui.ScreenPhotoMode) {
            float k = fog_far / far_plane;
            if (k > 1f) { dest.fogStart *= k; dest.fogEnd *= k; }
            return;
        }
        boolean clouds = fog_mode == -1;
        float base = clouds ? dest.fogEnd / 0.8f : dest.fogEnd;
        float mod = clouds ? last_mod : dest.fogStart / (0.25f * dest.fogEnd);
        if (!(mod > 0.01f) || mod > 1.01f) mod = 1f;
        if (!clouds) last_mod = mod;
        float cap = GameSettings.RENDER_DISTANCE.highest * 16f * mod;
        float dist = Math.min(fog_far, cap);
        if (dist <= base) return;
        if (clouds) dest.fogEnd = dist * 0.8f;
        else { dest.fogStart = dist * 0.25f * mod; dest.fogEnd = dist; }
    }
}
