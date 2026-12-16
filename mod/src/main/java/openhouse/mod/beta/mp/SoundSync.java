package openhouse.mod.beta.mp;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.world.World;
import openhouse.mod.beta.Beta;
import openhouse.mod.beta.Res;
import openhouse.mod.beta.game.Minecraft;
import openhouse.mod.beta.game.SoundSystem;
import openhouse.mod.beta.server.MpServer;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.URL;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

public final class SoundSync {
    private SoundSync() { }

    static final byte START = 0, STOP = 1, MOVE = 2;
    static final int MAX = 4096;
    static final String FROM = "srv_", ONCE = "once ";

    static final class Src {
        String path, id;
        boolean loop, stream, on, fresh, once, moved;
        float x, y, z, dist, vol = 1f, pitch = 1f;
        int model;
        long at;
        World w;
        final Set<Player> heard = Collections.newSetFromMap(new WeakHashMap<>());
    }
    static final Map<String, Src> LIVE = new ConcurrentHashMap<>();
    static final Set<String> THEIRS = new HashSet<>();
    static int next;

    public static Object call(String what, Object[] a) {
        if (what.equals("newSource") || what.equals("newStreamingSource") || what.equals("quickPlay")) return made(what, a);
        Src s = a.length == 0 ? null : LIVE.get(a[0]);
        if (s == null) return null;
        switch (what) {
            case "play": s.on = s.fresh = true; s.at = System.nanoTime(); break;
            case "pause": case "stop": s.on = false; break;
            case "removeSource": s.on = false; if (Beta.server()) s.once = true; else LIVE.remove(a[0]); break;
            case "setLooping": s.loop = (Boolean) a[1]; break;
            case "setVolume": s.vol = (Float) a[1]; s.moved = true; break;
            case "setPitch": s.pitch = (Float) a[1]; s.moved = true; break;
            case "setPosition": s.moved |= s.x != (Float) a[1] || s.y != (Float) a[2] || s.z != (Float) a[3]; s.x = (Float) a[1]; s.y = (Float) a[2]; s.z = (Float) a[3]; break;
            case "getVolume": return s.vol;
            case "getPitch": return s.pitch;
            case "playing": return s.on;
            default:
        }
        return null;
    }
    static String made(String what, Object[] a) {
        boolean quick = what.equals("quickPlay");
        int i = quick ? 1 : 2;
        if (!(a[i] instanceof URL)) return null;
        Src s = new Src();
        String u = a[i].toString();
        s.path = u.contains("!/") ? u.substring(u.lastIndexOf("!/") + 2) : u;
        s.id = (String) a[i + 1];
        s.loop = (Boolean) a[i + 2];
        s.x = (Float) a[i + 3]; s.y = (Float) a[i + 4]; s.z = (Float) a[i + 5];
        s.model = (Integer) a[i + 6];
        s.dist = (Float) a[i + 7];
        s.stream = what.startsWith("newStr");
        s.w = Minecraft.theMinecraft.field_2804;
        s.at = System.nanoTime();
        s.on = s.fresh = s.once = quick;
        if (LIVE.size() > MAX) { Beta.log_once("over " + MAX + " sounds at once, the mod never takes them away"); return null; }
        String n = quick ? ONCE + next++ : (String) a[1];
        LIVE.put(n, s);
        return n;
    }

    public static void tick(List<Player> who) {
        for (Iterator<Map.Entry<String, Src>> it = LIVE.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<String, Src> e = it.next();
            Src s = e.getValue();
            String n = e.getKey();
            if (s.on) for (Player p : who) {
                double far = s.model == 2 ? s.dist + 8 : 48, d = p.distanceToSqr(s.x, s.y, s.z);
                boolean near = p.world == s.w && d < far * far, had = s.heard.contains(p);
                if (near && (s.loop ? !had : s.fresh)) { s.heard.add(p); MpServer.send(p, Wire.make(Wire.SOUND, o -> start(o, n, s))); }
                else if (had && !near && s.loop) { s.heard.remove(p); stop(p, n); }
                else if (had && s.moved) MpServer.send(p, Wire.make(Wire.SOUND, o -> { o.writeByte(MOVE); o.writeUTF(n); spot(o, s); }));
            } else if (!s.heard.isEmpty()) { for (Player p : s.heard) stop(p, n); s.heard.clear(); }
            s.fresh = s.moved = false;
            if (s.once) it.remove();
        }
    }
    static void stop(Player p, String n) { MpServer.send(p, Wire.make(Wire.SOUND, o -> { o.writeByte(STOP); o.writeUTF(n); })); }
    static void start(DataOutputStream o, String n, Src s) throws IOException {
        o.writeByte(START); o.writeUTF(n);
        spot(o, s);
        o.writeUTF(s.path); o.writeUTF(s.id); o.writeBoolean(s.loop); o.writeBoolean(s.stream); o.writeInt(s.model); o.writeFloat(s.dist);
    }
    static void spot(DataOutputStream o, Src s) throws IOException { o.writeFloat(s.x); o.writeFloat(s.y); o.writeFloat(s.z); o.writeFloat(s.vol); o.writeFloat(s.pitch); }

    public static void got(DataInputStream in) throws IOException {
        byte k = in.readByte();
        String n = FROM + in.readUTF();
        if (k == STOP) { if (THEIRS.remove(n)) real("removeSource", n); return; }
        float x = in.readFloat(), y = in.readFloat(), z = in.readFloat(), vol = in.readFloat() * Minecraft.theMinecraft.field_2824.soundVolume, pitch = in.readFloat();
        if (k == START) {
            String path = in.readUTF(), id = in.readUTF();
            boolean loop = in.readBoolean(), stream = in.readBoolean();
            int model = in.readInt();
            float dist = in.readFloat();
            URL u = path.contains(":") ? null : Res.res(SoundSync.class.getClassLoader(), path);
            if (u == null) { Beta.log_once("no sound " + path + " in here"); return; }
            if (mine(id, x, y, z)) return;
            if (THEIRS.remove(n)) real("removeSource", n);
            if (n.startsWith(FROM + ONCE)) { n = (String) real("quickPlay", false, u, id, false, x, y, z, model, dist); if (n == null) return; }
            else { THEIRS.add(n); real(stream ? "newStreamingSource" : "newSource", false, n, u, id, loop, x, y, z, model, dist); }
        } else if (!THEIRS.contains(n)) return;
        else real("setPosition", n, x, y, z);
        real("setVolume", n, vol);
        real("setPitch", n, pitch);
        if (k == START && THEIRS.contains(n)) real("play", n);
    }
    static Object real(String what, Object... a) { return SoundSystem.card(what, a); }

    static boolean mine(String id, float x, float y, float z) {
        long now = System.nanoTime();
        LIVE.values().removeIf(s -> s.once && now - s.at > 2_000_000_000L);
        for (Src s : LIVE.values()) if (s.id.equals(id) && s.on && (s.loop || now - s.at < 1_500_000_000L) && Math.abs(s.x - x) + Math.abs(s.y - y) + Math.abs(s.z - z) < 8) return true;
        return false;
    }

    public static void left() { for (String n : THEIRS) real("removeSource", n); THEIRS.clear(); }
}
