package openhouse.mod.beta.server;

import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.player.Player;
import net.minecraft.server.entity.player.PlayerServer;
import openhouse.mod.beta.Beta;
import openhouse.mod.beta.Priv;
import openhouse.mod.beta.Turns;
import openhouse.mod.beta.mp.Wire;

import java.io.DataInputStream;
import java.io.IOException;
import java.lang.invoke.MethodHandle;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public final class Feel {
    private Feel() { }

    static final class Me { boolean jump, on, fresh; float fwd, side, xd, yd, zd, foot = 0.5F; }
    private static final Map<Player, Me> all = new WeakHashMap<>();
    static Me of(Player p) { return all.computeIfAbsent(p, k -> new Me()); }
    static void got(Player p, DataInputStream in) throws IOException {
        Me m = of(p);
        m.on = m.fresh = true;
        m.jump = in.readBoolean(); m.fwd = in.readFloat(); m.side = in.readFloat();
        m.xd = in.readFloat(); m.yd = in.readFloat(); m.zd = in.readFloat();
    }

    private static MethodHandle fwd, side, jump;
    private static void keys(Player p, float f, float s, boolean j) {
        try {
            if (fwd == null) { fwd = Priv.field(Mob.class, "moveForward", true); side = Priv.field(Mob.class, "moveStrafing", true); jump = Priv.field(Mob.class, "isJumping", true); }
            fwd.invoke((Mob) p, f); side.invoke((Mob) p, s); jump.invoke((Mob) p, j);
        } catch (Throwable t) { Beta.log_once("player keys: " + t); }
    }

    private static int brake(double was, double is) { return is == was ? 0 : was != 0 && is * was >= 0 && Math.abs(is) < Math.abs(was) ? 1 : 2; }

    public static void around(Player pl, Runnable mods) {
        PlayerServer p = (PlayerServer) pl;
        Me m = of(p);
        double xd = p.xd, yd = p.yd, zd = p.zd, x = p.x, y = p.y, z = p.z;
        float foot = p.footSize;
        int air = p.airSupply;
        if (m.on) { p.xd = m.xd; p.yd = m.yd; p.zd = m.zd; keys(p, m.fwd, m.side, m.jump); }
        p.footSize = m.foot;
        double ax = p.xd, ay = p.yd, az = p.zd;
        try { mods.run(); }
        finally {
            openhouse.mod.beta.Dims.lift(p);
            int tx = brake(ax, p.xd), ty = brake(ay, p.yd), tz = brake(az, p.zd), t = (tx & 1) | (ty & 1) << 1 | (tz & 1) << 2;
            boolean fresh = m.fresh || !m.on;
            int f = (tx > 0 && (tx > 1 || fresh) ? 1 : 0) | (ty > 0 && (ty > 1 || fresh) ? 2 : 0) | (tz > 0 && (tz > 1 || fresh) ? 4 : 0) | (p.footSize != m.foot ? 8 : 0) | (p.airSupply != air ? 16 : 0);
            if (p.x != x || p.y != y || p.z != z) if (p.playerNetServerHandler != null) p.playerNetServerHandler.teleportAndRotate(p.x, p.y, p.z, p.yRot, p.xRot);
            double nx = p.xd, ny = p.yd, nz = p.zd;
            m.fresh = false;
            m.foot = p.footSize;
            if (f != 0) MpServer.send(p, Wire.make(Wire.FEEL, o -> {
                o.writeByte(f);
                o.writeByte(t);
                if ((f & 1) != 0) o.writeFloat((float) ((t & 1) != 0 ? nx / ax : nx));
                if ((f & 2) != 0) o.writeFloat((float) ((t & 2) != 0 ? ny / ay : ny));
                if ((f & 4) != 0) o.writeFloat((float) ((t & 4) != 0 ? nz / az : nz));
                if ((f & 8) != 0) o.writeFloat(m.foot);
                if ((f & 16) != 0) o.writeShort(p.airSupply);
            }));

            m.xd = (float) nx; m.yd = (float) ny; m.zd = (float) nz;
            p.xd = xd; p.yd = yd; p.zd = zd; p.footSize = foot;
            if (m.on) keys(p, 0, 0, p.vehicle != null && m.jump);
            if (MpServer.has(p)) { List<Object[]> n = Turns.news(p); if (!n.isEmpty()) MpServer.send(p, Wire.make(Wire.TURN, o -> Turns.put(o, n))); }
        }
    }
}
