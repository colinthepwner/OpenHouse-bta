package openhouse.mod;

import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.ByteBuffer;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL41;

public final class WorldShots {
    private WorldShots() { }

    public static final int W = 256, H = 144;
    static final long SHOT_MS = 30_000L;

    private static volatile BufferedImage last;
    private static volatile String last_world;
    private static volatile long last_at;
    private static boolean had_screen;
    private static volatile boolean shrinking;

    public static void frame(Minecraft mc) {
        String world = OpenHouseMod.singlePlayerWorld;

        openhouse.OpenHostList.Server oh = OpenHostWorlds.playing;
        if (oh != null && mc.currentWorld != null && mc.isMultiplayerWorld()) world = OH + oh.folder.getAbsolutePath();

        else if (world == null || mc.currentWorld == null || (mc.currentWorld.isClientSide && !LocalServer.ours())) { had_screen = mc.currentScreen != null; return; }
        boolean screen = mc.currentScreen != null;
        long now = System.currentTimeMillis();
        boolean menu_opened = screen && !had_screen;
        had_screen = screen;
        if (shrinking) return;
        if (!menu_opened && (screen || now - last_at < SHOT_MS)) return;
        last_at = now;
        try { grab(mc, world); } catch (Throwable t) { OpenHouseMod.LOG.debug("world shot failed: {}", t.toString()); }
    }

    private static Boolean old_r;
    private static boolean has_old(Object r) {
        if (old_r == null) {
            boolean h = false;
            for (Class<?> c = r.getClass(); c != null && !h; c = c.getSuperclass())
                try { c.getDeclaredField("worldFramebuffer"); h = true; } catch (NoSuchFieldException ignored) { }
            old_r = h;
        }
        return old_r;
    }

    private static int[] old_fb(Object r) {
        try {
            java.lang.reflect.Field f = null;
            for (Class<?> c = r.getClass(); c != null && f == null; c = c.getSuperclass())
                try { f = c.getDeclaredField("worldFramebuffer"); } catch (NoSuchFieldException ignored) { }
            if (f == null) return null;
            f.setAccessible(true);
            Object fbo = f.get(r);
            if (fbo == null) return null;
            java.lang.reflect.Field id = fbo.getClass().getDeclaredField("id");
            id.setAccessible(true);
            int w = r.getClass().getField("renderWidth").getInt(r), h = r.getClass().getField("renderHeight").getInt(r);
            int n = id.getInt(fbo);
            return n <= 0 ? null : new int[] { n, w, h };
        } catch (Throwable t) {
            return null;
        }
    }

    static final String OH = "openhost:";

    static void toServer(String key, BufferedImage img) {
        openhouse.OpenHostList.Server oh = OpenHostWorlds.playing;
        if (oh == null || !key.equals(OH + oh.folder.getAbsolutePath())) return;
        try {
            File d = WorldGuard.backupsRoot(oh.world());
            d.mkdirs();
            File tmp = new File(d, "shot.png.part"), f = new File(d, WorldGuard.SHOT);
            ImageIO.write(img, "png", tmp);

            java.nio.file.Files.move(tmp.toPath(), f.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (Throwable ignored) { }
    }

    private static void grab(Minecraft mc, String world) {

        int fb = 0, w, h;
        if (mc.renderer instanceof net.minecraft.client.render.shader.ShadersRenderer && has_old(mc.renderer)) {

            int[] o = old_fb(mc.renderer);
            if (o == null) return;
            fb = o[0]; w = o[1]; h = o[2];
        } else if (mc.renderer instanceof net.minecraft.client.render.shader.ShadersRenderer) {
            net.minecraft.client.render.shader.framebuffer.FrameBuffer wf = ((openhouse.mod.mixin.ShadersRendererAccessor) mc.renderer).openhouse$world_fb();
            if (wf == null || wf.isDeleted()) return;
            net.minecraft.client.render.shader.framebuffer.FrameBuffer o = wf.getOutputBuffer();
            if (o == null || o.isDeleted()) return;
            fb = o.getId();
            w = o.getSize().x(); h = o.getSize().y();
        } else { w = mc.gameWindow.getWidthPixels(); h = mc.gameWindow.getHeightPixels(); }
        if (w < 16 || h < 16) return;
        ByteBuffer buf = BufferUtils.createByteBuffer(w * h * 4);
        int read_fb = GL41.glGetInteger(GL41.GL_READ_FRAMEBUFFER_BINDING);
        GL41.glBindFramebuffer(GL41.GL_READ_FRAMEBUFFER, fb);
        int read_buf = GL41.glGetInteger(GL41.GL_READ_BUFFER);
        GL41.glReadBuffer(fb == 0 ? GL41.GL_BACK : GL41.GL_COLOR_ATTACHMENT0);
        GL41.glPixelStorei(GL41.GL_PACK_ALIGNMENT, 1);
        GL41.glReadPixels(0, 0, w, h, GL41.GL_RGBA, GL41.GL_UNSIGNED_BYTE, buf);
        GL41.glReadBuffer(read_buf);
        GL41.glBindFramebuffer(GL41.GL_READ_FRAMEBUFFER, read_fb);
        final int fw = w, fh = h;
        shrinking = true;
        Thread t = new Thread(() -> {
            try {
                BufferedImage img = shrink(buf, fw, fh);
                if (img != null) { last = img; last_world = world; if (world.startsWith(OH)) toServer(world, img); }
                else last_at = System.currentTimeMillis() - SHOT_MS + 2000;
            } catch (Throwable ignored) {
            } finally { shrinking = false; }
        }, "OpenHouse world shot");
        t.setDaemon(true);
        t.start();
    }

    static BufferedImage shrink(ByteBuffer b, int w, int h) {
        int cw = w, ch = w * 9 / 16;
        if (ch > h) { ch = h; cw = h * 16 / 9; }
        int ox = (w - cw) / 2, oy = (h - ch) / 2;
        BufferedImage out = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        long lit = 0;
        for (int y = 0; y < H; y++) {
            int y0 = oy + y * ch / H, y1 = Math.max(y0 + 1, oy + (y + 1) * ch / H);
            for (int x = 0; x < W; x++) {
                int x0 = ox + x * cw / W, x1 = Math.max(x0 + 1, ox + (x + 1) * cw / W);
                long r = 0, g = 0, bl = 0; int n = 0;

                for (int sy = y0; sy < y1; sy += 2) {
                    int row = (h - 1 - sy) * w;
                    for (int sx = x0; sx < x1; sx += 2) {
                        int i = (row + sx) * 4;
                        r += b.get(i) & 255; g += b.get(i + 1) & 255; bl += b.get(i + 2) & 255; n++;
                    }
                }
                if (n == 0) n = 1;
                int c = (int) (r / n) << 16 | (int) (g / n) << 8 | (int) (bl / n);
                lit += (r + g + bl) / n;
                out.setRGB(x, y, c);
            }
        }

        return lit < (long) W * H * 3 ? null : out;
    }

    public static boolean write(String world, File f) {
        BufferedImage img = last;
        if (img == null || world == null || !world.equals(last_world)) return false;
        try { return ImageIO.write(img, "png", f); } catch (Exception e) { return false; }
    }
}
