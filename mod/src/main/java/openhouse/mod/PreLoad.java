package openhouse.mod;

import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Screen;
import net.minecraft.client.gui.ScreenDownloadTerrain;
import net.minecraft.client.render.terrain.ChunkRenderer;
import net.minecraft.client.render.tessellator.TessellatorGeneral;
import net.minecraft.client.world.WorldClient;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.world.World;
import net.minecraft.core.world.pos.TilePos;
import org.lwjgl.input.Keyboard;

public final class PreLoad {
    public static final boolean OFF = !openhouse.gate.Speed.on("preload");
    static final long MAX_MS = 4000;
    static final int R = 96;
    static final boolean TRACE = Boolean.getBoolean("openhouse.preload.trace");

    static long armed;
    public static long last_ms = -1, holds;
    public static String last_why = "";

    public static void entered(Minecraft mc, WorldClient w) {
        if (OFF || w == null || w.isClientSide) return;

        if (mc.currentScreen instanceof Hold h) h.done = true;

        if (mc.currentScreen == null || mc.currentScreen instanceof Hold) { armed = 0; mc.displayScreen(new Hold(false)); }
        else armed = System.currentTimeMillis();
    }

    public static Screen screen(Minecraft mc, Screen s) {
        if (OFF) return s;
        Screen cur = mc.currentScreen;
        if (s != null || mc.currentWorld == null || mc.thePlayer == null) {
            armed = 0;
            if (cur instanceof Hold h && s != cur) h.done = true;
            return s;
        }
        if (cur instanceof Hold h) return h.done ? null : h;
        if (cur instanceof ScreenDownloadTerrain) return new Hold(true);
        if (armed != 0) {
            boolean fresh = System.currentTimeMillis() - armed < 2000;
            armed = 0;
            if (fresh && !mc.currentWorld.isClientSide) return new Hold(false);
        }
        return null;
    }

    public static TilePos spawn(Minecraft mc, WorldClient w, TilePos sp) {
        if (OFF || sp == null || mc.thePlayer != null || w == null || w.isClientSide) return sp;
        try {
            com.mojang.nbt.tags.CompoundTag tag = w.getLevelStorage().getPlayerData(mc.session.username, mc.session.uuid);
            if (tag == null || !tag.containsKey("Pos")) return sp;
            com.mojang.nbt.tags.ListTag pos = tag.getList("Pos");
            if (pos.tagCount() < 3) return sp;
            double x = (Double) ((com.mojang.nbt.tags.DoubleTag) pos.tagAt(0)).getValue(), y = (Double) ((com.mojang.nbt.tags.DoubleTag) pos.tagAt(1)).getValue(), z = (Double) ((com.mojang.nbt.tags.DoubleTag) pos.tagAt(2)).getValue();
            if (!Double.isFinite(x) || !Double.isFinite(z) || Math.abs(x) > 3.0E7 || Math.abs(z) > 3.0E7) return sp;
            if (TRACE) OpenHouseMod.LOG.info("preload: spawn {},{} -> saved {},{}", sp.x, sp.z, (int) x, (int) z);
            return new TilePos((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z));
        } catch (Throwable t) { return sp; }
    }

    static int prep_cx = Integer.MIN_VALUE, prep_cz;
    public static void prep(TilePos c) { if (c != null) { prep_cx = Math.floorDiv(c.x, 16); prep_cz = Math.floorDiv(c.z, 16); } }
    public static void prep_done() { prep_cx = Integer.MIN_VALUE; }
    public static boolean keep(int cx, int cz) {
        if (OFF || prep_cx == Integer.MIN_VALUE) return false;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer != null || mc.currentWorld == null) return false;
        int rd = mc.currentWorld.renderDistance() + 1;
        return Math.abs(prep_cx - cx) <= rd && Math.abs(prep_cz - cz) <= rd;
    }

    static Field f_crs, f_pos, f_bg, f_title, f_tip;
    static boolean fields_bad;
    static void fields() throws Exception {
        if (f_crs != null) return;
        f_crs = net.minecraft.client.render.RenderGlobal.class.getDeclaredField("chunkRenderers"); f_crs.setAccessible(true);
        f_pos = ChunkRenderer.class.getDeclaredField("pos"); f_pos.setAccessible(true);
        Class<?> ls = net.minecraft.client.render.LoadingScreenRenderer.class;

        try { f_bg = ls.getDeclaredField("backgroundPath"); f_bg.setAccessible(true); } catch (Throwable t) { }
        try { f_title = ls.getDeclaredField("title"); f_title.setAccessible(true); } catch (Throwable t) { }
        try { f_tip = ls.getDeclaredField("tip"); f_tip.setAccessible(true); } catch (Throwable t) { }
    }

    static boolean loaded3(World w, int cx, int cz) {
        for (int k = -1; k <= 1; k++) for (int i = -1; i <= 1; i++) if (!w.isChunkLoaded(cx + i, cz + k)) return false;
        return true;
    }

    public static final class Hold extends Screen {
        final boolean mp;
        final long t0 = System.nanoTime();
        boolean done;
        int frames, left = -1, most, cols = -1;
        long calm, trace_t, best_t;
        int best = -1;
        final StringBuilder trace = new StringBuilder();
        String bg, title, tip;

        Hold(boolean mp) {
            this.mp = mp;
            holds++;
            Object ls = Minecraft.getMinecraft().loadingScreen;
            try { fields(); } catch (Throwable t) { fields_bad = true; }
            bg = str(f_bg, ls, "/assets/minecraft/textures/gui/background.png");
            title = str(f_title, ls, "");
            tip = str(f_tip, ls, "");
        }
        static String str(Field f, Object o, String def) {
            try { Object v = f == null ? null : f.get(o); return v instanceof String s ? s : def; } catch (Throwable t) { return def; }
        }

        @Override public boolean isPauseScreen() { return !mp; }
        @Override public void init() { buttons.clear(); }
        @Override public void keyPressed(char c, int key, int mx, int my) { if (key == Keyboard.KEY_ESCAPE) finish("skipped"); }

        void finish(String why) {
            if (done) return;
            done = true;
            last_ms = (System.nanoTime() - t0) / 1_000_000L;
            last_why = why == null ? "" : why;
            if (TRACE) OpenHouseMod.LOG.info("preload trace (ms:left/unloaded frames):{}", trace);
            if (why != null || last_ms > 1000) OpenHouseMod.LOG.info("terrain ready in {} ms{}", last_ms, why == null ? "" : " (" + why + ", " + left + " sections left)");
            mc.displayScreen(null);
        }

        void check() {
            frames++;
            long now = System.nanoTime();
            if (fields_bad || mc.thePlayer == null || mc.currentWorld == null) { finish("not available"); return; }
            if (now - t0 > MAX_MS * 1_000_000L) { finish("gave up"); return; }

            if (mc.thePlayer.getHealth() <= 0) { finish("dead"); return; }

            if (frames < 3) { calm = now; return; }
            int n = 0, c = 0, un = 0;
            try {
                Player p = mc.thePlayer;
                World w = mc.currentWorld;
                ChunkRenderer[] crs = (ChunkRenderer[]) f_crs.get(mc.renderGlobal);
                if (crs != null) for (ChunkRenderer cr : crs) {
                    if (cr == null || !cr.isDirty() || !cr.visible || cr.distanceToEntitySquared(p) >= R * R) continue;
                    TilePos q = (TilePos) f_pos.get(cr);

                    if (q == null || !loaded3(w, q.x >> 4, q.z >> 4)) { if (TRACE) un++; continue; }
                    n++;
                }
                if (mp) {
                    int px = (int) Math.floor(p.x) >> 4, pz = (int) Math.floor(p.z) >> 4, rc = R / 16 + 1;
                    for (int k = -rc; k <= rc; k++) for (int i = -rc; i <= rc; i++) if (w.isChunkLoaded(px + i, pz + k)) c++;
                }
            } catch (Throwable t) { fields_bad = true; finish("not available"); return; }
            left = n;
            if (TRACE && frames == 3) {
                Player p = mc.thePlayer; World w = mc.currentWorld; int px = (int) Math.floor(p.x) >> 4, pz = (int) Math.floor(p.z) >> 4, ld = 0;
                for (int k = -7; k <= 7; k++) for (int i = -7; i <= 7; i++) if (w.isChunkLoaded(px + i, pz + k)) ld++;
                trace.append(" [player chunk ").append(px).append(',').append(pz).append(" loaded ").append(ld).append("/225]");
            }
            if (TRACE && now - trace_t > 100_000_000L) { trace_t = now; trace.append(' ').append((now - t0) / 1_000_000L).append(':').append(n).append('/').append(un).append(" f").append(frames); }
            if (n > most) most = n;

            if (n != best) { best = n; best_t = now; }
            else if (n > 0 && now - best_t > 1_500_000_000L) { finish("stalled"); return; }
            if (n > 0 || c != cols) { calm = now; cols = c; return; }
            if (now - calm >= (mp ? 300_000_000L : 100_000_000L)) finish(null);
        }

        @Override
        public void render(int mx, int my, float pt) {
            if (!done) check();

            net.minecraft.client.render.renderer.GLRenderer.globalSetLightEnabled(false);
            TessellatorGeneral t = net.minecraft.client.render.renderer.GLRenderer.getTessellator();
            mc.textureManager.loadTexture(bg).bind();
            net.minecraft.client.render.renderer.GLRenderer.setColor4f(1f, 1f, 1f, 1f);
            t.startDrawingQuads();
            t.setColorOpaque1i(0x404040);
            t.addVertexWithUV(0, height, 0, 0, height / 32f);
            t.addVertexWithUV(width, height, 0, width / 32f, height / 32f);
            t.addVertexWithUV(width, 0, 0, width / 32f, 0);
            t.addVertexWithUV(0, 0, 0, 0, 0);
            t.draw();
            int cx = width / 2, cy = height / 2;
            int pc = most <= 0 ? 0 : Math.max(0, Math.min(100, (most - Math.max(0, left)) * 100 / most));
            drawRect(cx - 50, cy + 16, cx + 50, cy + 18, 0xFF808080);
            if (pc > 0) drawRect(cx - 50, cy + 16, cx - 50 + pc, cy + 18, 0xFF80FF80);
            if (!title.isEmpty()) drawStringCenteredShadow(fontRenderer, title, cx, cy - 4 - 16, 0xFFFFFF);
            drawStringCenteredShadow(fontRenderer, "Building terrain", cx, cy - 4 + 8, 0xFFFFFF);
            if (!tip.isEmpty()) drawStringCenteredShadow(fontRenderer, tip, cx, cy - 4 + 32, 0xFFFFFF);
        }
    }
}
