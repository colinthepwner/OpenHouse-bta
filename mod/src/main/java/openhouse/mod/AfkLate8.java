package openhouse.mod;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.render.EntityRendererDispatcher;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.core.entity.Mob;

public final class AfkLate8 {
    private AfkLate8() { }
    static final List<Mob> held = new ArrayList<>();
    static long hook_at;
    static boolean now;

    public static boolean hold(Mob m) {
        if (now || System.nanoTime() - hook_at > 250_000_000L) return false;
        if (Afk.alpha(m) >= 1) return false;
        if (held.size() < 64) held.add(m);
        return true;
    }

    public static boolean waiting(net.minecraft.core.entity.Entity e) {
        if (now || held.isEmpty()) return false;
        for (int i = 0; i < held.size(); i++) if (held.get(i) == e) return true;
        return false;
    }

    public static void draw(float pt) {
        hook_at = System.nanoTime();
        if (held.isEmpty()) return;
        now = true;
        try { for (Mob m : held) EntityRendererDispatcher.instance.renderEntity(GLRenderer.getTessellator(), m, pt); }
        catch (Throwable ignored) { }
        finally { now = false; held.clear(); }
    }
}
