package openhouse.mod.beta;

import net.minecraft.client.entity.player.PlayerLocal;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;

public final class SEye {
    public static final float UP = 1.62f;
    private static final class Cli { static boolean is(Player p) { return p instanceof PlayerLocal; } }

    public static final boolean OLD = openhouse.gate.Gate.copy().equals("7");
    public static boolean local(Entity e) { return !OLD && e instanceof Player && !Beta.server() && Cli.is((Player) e); }

    private static float low;
    public static void moved() { low = 0f; }
    public static float low() { return low; }

    static double y(Entity e, double feet) { return local(e) ? feet + UP + low : feet; }
    static void y(Entity e, double v, boolean now) {
        if (!local(e)) { if (now) e.y = v; else e.yo = v; return; }
        if (!now) e.yo = v - UP - low;
        else if (e instanceof openhouse.mod.beta.ml.Papi.Me && Math.abs(v - UP - e.y) < 3) low = (float) (v - UP - e.y);
        else e.y = v - UP;
    }

    public static double draw(Entity e, double y) { return local(e) ? y + UP + low : y; }
    private SEye() { }
}
