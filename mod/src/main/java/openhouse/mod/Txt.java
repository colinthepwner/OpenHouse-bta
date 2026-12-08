package openhouse.mod;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.font.FontRenderer;
import net.minecraft.client.render.font.RenderIntegerBase;

public final class Txt {
    private Txt() { }

    static final boolean NEW_W = !FontRenderer.class.getName().contains(".stub.");
    static final boolean NEW_DRAW = NEW_W && !RenderIntegerBase.class.getName().contains(".stub.");

    public interface Drawer { void draw(String s, int x, int y, int argb, boolean shadow); }
    public static volatile java.util.function.ToIntFunction<String> width_fn;
    public static volatile Drawer draw_fn;

    private static Object old;
    private static Method old_w, old_draw, old_shadow;
    private static boolean looked;
    private static int tries;
    private static long next_look;

    public static int width(CharSequence s) {
        if (s == null) return 0;
        java.util.function.ToIntFunction<String> wf = width_fn;
        if (wf != null) return wf.applyAsInt(s.toString());
        if (NEW_W) {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc != null && mc.font != null) return mc.font.stringWidth(s);
        }
        if (find()) try { return (Integer) old_w.invoke(old, s.toString()); } catch (Throwable ignored) { }
        return s.length() * 6;
    }

    static final int BETA_BLUE = 0x7C9BE6;
    static final String BETA = "(Beta)";

    public static void draw(CharSequence s, int x, int y, int argb, boolean shadow) {
        if (s == null) return;

        String str = s.toString();
        int at = str.indexOf("RUBE " + BETA);
        if (at >= 0) {
            at += 5;
            String a = str.substring(0, at), b = str.substring(at + BETA.length());
            draw1(a, x, y, argb, shadow);
            draw1(BETA, x + width(a), y, argb & 0xFF000000 | BETA_BLUE, shadow);
            if (!b.isEmpty()) draw1(b, x + width(a) + width(BETA), y, argb, shadow);
            return;
        }
        draw1(s, x, y, argb, shadow);
    }

    static void draw1(CharSequence s, int x, int y, int argb, boolean shadow) {
        Drawer df = draw_fn;
        if (df != null) { df.draw(s.toString(), x, y, argb, shadow); return; }
        if (NEW_DRAW) {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc == null || mc.font == null) return;
            RenderIntegerBase r = mc.font.render(s, x, y).setColor(argb);
            if (shadow) r.setShadow();
            r.call();
            return;
        }
        if (!find()) return;
        try { (shadow && old_shadow != null ? old_shadow : old_draw).invoke(old, s.toString(), x, y, argb); } catch (Throwable ignored) { }
    }

    private static synchronized boolean find() {
        if (looked) return old != null;
        if (System.currentTimeMillis() < next_look) return false;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null) return false;
        try {
            for (Class<?> c = mc.getClass(); c != null && old == null; c = c.getSuperclass()) for (Field f : c.getDeclaredFields()) {
                Method w;
                try { w = f.getType().getMethod("getStringWidth", String.class); } catch (NoSuchMethodException e) { continue; }
                if (w.getReturnType() != int.class) continue;
                f.setAccessible(true);
                Object v = f.get(mc);
                if (v == null) continue;
                old = v; old_w = w;
                try { old_draw = f.getType().getMethod("drawString", String.class, int.class, int.class, int.class); } catch (NoSuchMethodException ignored) { }
                try { old_shadow = f.getType().getMethod("drawStringWithShadow", String.class, int.class, int.class, int.class); } catch (NoSuchMethodException ignored) { }
                if (old_draw == null) old_draw = old_shadow;
                break;
            }
        } catch (Throwable ignored) { }

        if (old != null) looked = true;
        else {
            next_look = System.currentTimeMillis() + 1000;
            if (++tries == 30) OpenHouseMod.LOG.info("no font found for OpenHouse's own text on this release");
        }
        return old != null;
    }
}
