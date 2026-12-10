package openhouse.mod;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.option.GameSettings;
import net.minecraft.client.render.EntityRendererDispatcher;
import net.minecraft.client.render.renderer.BlendFactor;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.client.render.renderer.Shaders;
import net.minecraft.client.render.renderer.State;
import net.minecraft.client.render.tessellator.TessellatorGeneral;
import openhouse.mod.cmds.Homes;
import openhouse.mod.cmds.Spot;

public final class Marks {
    private Marks() { }

    static final class Mark { String name, owner; boolean mine, pub; int x, y, z; int col, ic; String[] icon; }

    static volatile List<Mark> got = Collections.emptyList();
    static volatile boolean heard;

    public static void got(byte[] d) {
        try {
            int n = (d[1] & 0xFF) << 8 | d[2] & 0xFF, o = 3;
            List<Mark> l = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                Mark m = new Mark();
                int f = d[o++] & 0xFF;
                m.mine = (f & 1) != 0; m.pub = (f & 2) != 0;
                m.ic = d[o++] & 0xFF;
                m.x = Afk.get(d, o); m.y = Afk.get(d, o + 4); m.z = Afk.get(d, o + 8); o += 12;
                int ln = d[o++] & 0xFF; m.name = new String(d, o, ln, StandardCharsets.UTF_8); o += ln;
                int lo = d[o++] & 0xFF; m.owner = new String(d, o, lo, StandardCharsets.UTF_8); o += lo;
                look(m);
                l.add(m);
            }
            got = l;
            heard = true;
        } catch (RuntimeException e) { }
    }

    public static void reset() { got = Collections.emptyList(); heard = false; }

    private static List<Mark> sp = Collections.emptyList();
    private static int sp_stamp = -1, sp_dim = Integer.MIN_VALUE;
    private static Object sp_world;

    static List<Mark> list(Minecraft mc) {
        if (mc.isMultiplayerWorld() && (heard || !PlainServer.is(mc))) return got;
        int st = Homes.stamp, dim = mc.thePlayer.dimension;
        if (st != sp_stamp || dim != sp_dim || sp_world != mc.currentWorld) {
            sp_stamp = st; sp_dim = dim; sp_world = mc.currentWorld;
            List<Mark> l = new ArrayList<>();
            for (Map.Entry<String, Spot> e : Homes.peek(mc.thePlayer, "#marks").entrySet()) {
                Spot s = e.getValue();
                if (s.dim != dim) continue;
                Mark m = new Mark();
                m.name = e.getKey(); m.owner = ""; m.mine = true; m.pub = s.pub; m.ic = Spot.icon_id(s.icon);
                m.x = (int) Math.floor(s.x); m.y = (int) Math.floor(s.y); m.z = (int) Math.floor(s.z);
                look(m);
                l.add(m);
            }
            sp = l;
        }
        return sp;
    }

    static final boolean ON = !"0".equals(System.getProperty("openhouse.waypoints"));
    private static Boolean on;

    public static boolean on() {
        Boolean b = on;
        if (b == null) on = b = !"false".equals(OpenHouseMod.setting("waypoints", "true"));
        return b;
    }

    public static void set_on(boolean v) {
        on = v;
        OpenHouseMod.put_setting("waypoints", v ? "true" : "false");
    }

    static boolean active(Minecraft mc) {
        return ON && on() && mc != null && mc.currentWorld != null && mc.thePlayer != null && GameSettings.IMMERSIVE_MODE.drawNames();
    }

    static final String[] PIN = { ".###.", "#####", "#####", ".###.", "..#..", "..#.." };
    static final String[] HOUSE = { "..#..", ".###.", "#####", ".###.", ".#.#." };
    static final String[] PICK = { ".###.", "#.#.#", "..#..", "..#..", "..#.." };
    static final String[] WHEAT = { "##.##", ".###.", "..#..", "..#..", "..#.." };
    static final String[] STAR = { "..#..", "#####", ".###.", ".#.#.", "#...#" };
    static final String[] SKULL = { ".###.", "#####", "#.#.#", "#####", ".#.#." };
    static final String[] FLAG = { "####.", "#####", "#....", "#....", "#...." };

    static final String[][] SHAPES = { PIN, HOUSE, PICK, WHEAT, SKULL, STAR, FLAG };

    static void look(Mark m) {
        m.col = Locator.color_of(m.name);
        m.icon = SHAPES[m.ic < SHAPES.length ? m.ic : 0];
    }

    static final float SIZE = 0.0016F;
    static final int PX = 3;
    static final double LABEL_NEAR = 64;
    static final double LABEL_AIM = 0.9962;

    static void draw(Minecraft mc, EntityRendererDispatcher rd, float pt) {
        List<Mark> l = list(mc);
        if (l.isEmpty()) return;
        double yaw = Math.toRadians(rd.viewLerpYaw), pitch = Math.toRadians(rd.viewLerpPitch);
        double fx = -Math.sin(yaw) * Math.cos(pitch), fy = -Math.sin(pitch), fz = Math.cos(yaw) * Math.cos(pitch);
        for (Mark m : l) {
            double x = m.x + 0.5 - EntityRendererDispatcher.renderPosX;
            double y = m.y + 1.5 - EntityRendererDispatcher.renderPosY;
            double z = m.z + 0.5 - EntityRendererDispatcher.renderPosZ;
            double d = Math.sqrt(x * x + y * y + z * z);
            if (d < 1.5) continue;
            float a = (float) Math.min(1, (d - 1.5) / 3);
            boolean aim = (x * fx + y * fy + z * fz) / d > LABEL_AIM;
            one(rd, m, x, y, z, d, a, d < LABEL_NEAR || aim || Locator.looking > 0.5F);
        }
    }

    static void one(EntityRendererDispatcher rd, Mark m, double x, double y, double z, double d, float a, boolean label) {
        float s = SIZE * (float) d * Locator.swell(d);
        if (d > Locator.PULL_IN) { double k = Locator.PULL_IN / d; x *= k; y *= k; z *= k; s *= (float) k; }
        GLRenderer.pushFrame();
        GLRenderer.modelM4f().translate((float) x, (float) y, (float) z);
        GLRenderer.modelM4f().rotateY((float) Math.toRadians(-rd.viewLerpYaw));
        GLRenderer.modelM4f().rotateX((float) Math.toRadians(rd.viewLerpPitch));
        GLRenderer.modelM4f().scale(-s, -s, s);
        GLRenderer.globalSetLightEnabled(false);
        GLRenderer.setDepthMask(false);
        GLRenderer.disableState(State.DEPTH_TEST);
        GLRenderer.enableState(State.BLEND);
        GLRenderer.setBlendFunc(BlendFactor.SRC_ALPHA, BlendFactor.ONE_MINUS_SRC_ALPHA);
        TessellatorGeneral t = GLRenderer.getTessellator();
        GLRenderer.pushFrame();
        GLRenderer.setShader(Shaders.COLOR);
        t.startDrawingQuads();

        int rows = m.icon.length, cols = m.icon[0].length(), ox = -cols * PX / 2, oy = -rows * PX / 2;
        t.setColor4f(0.07F, 0.06F, 0.08F, a);
        for (int r = 0; r < rows; r++) for (int c = 0; c < cols; c++) if (m.icon[r].charAt(c) == '#') Locator.quad(t, ox + c * PX - 1, oy + r * PX - 1, ox + c * PX + PX + 1, oy + r * PX + PX + 1);
        Locator.rgba(t, m.col, a);
        for (int r = 0; r < rows; r++) for (int c = 0; c < cols; c++) if (m.icon[r].charAt(c) == '#') Locator.quad(t, ox + c * PX, oy + r * PX, ox + c * PX + PX, oy + r * PX + PX);
        t.draw();
        GLRenderer.popFrame();
        if (label) {
            String far = d >= 1000 ? String.format(Locale.ROOT, "%.1fk", d / 1000) : String.valueOf((int) Math.round(d));
            String txt = m.name + (m.owner.isEmpty() ? "" : " (" + m.owner + ")");
            String all = txt + " " + far + "m";
            int half = Txt.width(all) / 2, ty = oy + rows * PX + 3;
            GLRenderer.pushFrame();
            GLRenderer.setShader(Shaders.COLOR);
            t.startDrawingQuads();
            t.setColor4f(0x12 / 255F, 0x10 / 255F, 0x14 / 255F, 0.6F * a);
            Locator.quad(t, -half - 2, ty - 2, half + 2, ty + 9);
            t.draw();
            GLRenderer.popFrame();
            int al = (int) (255 * a) << 24;
            Txt.draw(txt, -half, ty, al | m.col, false);
            Txt.draw(" " + far + "m", -half + Txt.width(txt), ty, al | 0xB0B0B0, false);
        }
        GLRenderer.popFrame();
    }
}
