package openhouse.mod.beta.ml;

import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.world.World;
import openhouse.mod.beta.Beta;
import openhouse.mod.beta.mp.MpEntity;
import openhouse.mod.beta.mp.Wire;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ModLoaderMp {
    public static final String NAME = "ModLoaderMP", VERSION = "Beta 1.7.3 unofficial";
    static final Map<Integer, NetClientHandlerEntity> entities = Collections.synchronizedMap(new HashMap<>());
    static final Map<Integer, BaseModMp> guis = Collections.synchronizedMap(new HashMap<>());
    public static final int ME = "ModLoaderMP".hashCode(), SPAWN = "Spawn".hashCode();

    public static void Init() { }
    public static void InitModLoaderMp() { }
    public static void Log(String s) { Beta.log(s); }

    public static List<BaseModMp> mods() {
        List<BaseModMp> l = new ArrayList<>();
        for (BaseMod m : new ArrayList<>(ModLoader.getLoadedMods())) if (m instanceof BaseModMp) l.add((BaseModMp) m);
        return l;
    }
    static BaseModMp by_id(int id) { for (BaseModMp m : mods()) if (m.getId() == id) return m; return null; }
    public static BaseModMp GetModInstance(Class<?> c) { for (BaseModMp m : mods()) if (c.isInstance(m)) return m; return null; }

    public static void SendPacket(BaseModMp m, Packet230ModLoader p) {
        if (m == null) throw new IllegalArgumentException("baseModMp cannot be null.");
        p.modId = m.getId();
        to_server(p);
    }
    public static void SendKey(BaseModMp m, int key) {
        if (m == null) throw new IllegalArgumentException("baseModMp cannot be null.");
        Packet230ModLoader p = new Packet230ModLoader();
        p.modId = ME; p.packetType = 1; p.dataInt = new int[] { m.getId(), key };
        to_server(p);
    }
    static void to_server(Packet230ModLoader p) { if (!Beta.server()) openhouse.mod.beta.client.MpClient.send(p); }

    public static void RegisterGUI(BaseModMp m, int id) {
        if (guis.putIfAbsent(id, m) != null) Log("RegisterGUI: " + id + " is taken already (" + m + ")");
    }

    public static Object gui_for(int id) {
        BaseModMp m = guis.get(id);
        if (m == null) return null;
        for (java.lang.reflect.Method k : m.getClass().getMethods()) {
            if (!k.getName().equals("HandleGUI") || k.getParameterCount() != 1 || k.getParameterTypes()[0] != int.class) continue;
            try { k.setAccessible(true); return k.invoke(m, id); } catch (Throwable t) { Log(m + " HandleGUI " + id + ": " + (t.getCause() != null ? t.getCause() : t)); return null; }
        }
        return null;
    }

    public static void RegisterNetClientHandlerEntity(Class<?> c, int id) { RegisterNetClientHandlerEntity(c, false, id); }
    public static void RegisterNetClientHandlerEntity(Class<?> c, boolean owner, int id) {
        if (id > 255) { Log("RegisterNetClientHandlerEntity error: entityId cannot be greater than 255."); return; }
        if (id > 127) id -= 256;
        if (entities.putIfAbsent(id, new NetClientHandlerEntity(c, owner)) != null) { Log("RegisterNetClientHandlerEntity error: entityId already registered."); return; }
        MpEntity.add(c, 160, 5);
    }
    public static NetClientHandlerEntity HandleNetClientHandlerEntities(int id) { return entities.get(id); }

    public static void HandleAllPackets(Packet230ModLoader p) {
        if (p.modId == ME && p.packetType == 1) {
            if (p.dataInt.length < 5) { Log("Bad TileEntityPacket received."); return; }
            BaseModMp m = by_id(p.dataInt[0]);
            if (m != null) m.HandleTileEntityPacket(p.dataInt[1], p.dataInt[2], p.dataInt[3], p.dataInt[4], java.util.Arrays.copyOfRange(p.dataInt, 5, p.dataInt.length), p.dataFloat, p.dataString);
            return;
        }
        BaseModMp m = by_id(p.modId);
        if (m != null) m.HandlePacket(p); else Beta.log_once("a packet for a mod this game hasn't got (" + p.modId + ")");
    }

    public static void HandleAllPackets(Packet230ModLoader p, Player from) {
        if (p.modId == ME) {
            if (p.packetType != 1 || p.dataInt.length < 2) return;
            BaseModMp m = by_id(p.dataInt[0]);
            if (m == null) return;
            if (!has(m, "HandleSendKey", Player.class, int.class)) Beta.log_once(m + " sends keys to the server, but its server half isn't in this jar: they do nothing");
            m.HandleSendKey(from, p.dataInt[1]);
            return;
        }
        BaseModMp m = by_id(p.modId);
        if (m == null) return;
        if (!has(m, "HandlePacket", Packet230ModLoader.class, Player.class)) Beta.log_once(m + " sends packets to the server, but its server half isn't in this jar: they do nothing");
        m.HandlePacket(p, from);
    }
    static boolean has(BaseModMp m, String name, Class<?>... args) {
        try { return m.getClass().getMethod(name, args).getDeclaringClass() != BaseModMp.class; } catch (NoSuchMethodException | LinkageError e) { return false; }
    }
    public static void HandleAllLogins(Player p) {
        for (BaseModMp m : mods()) try { m.HandleLogin(p); } catch (Throwable t) { Log(m + " HandleLogin: " + t); }
    }

    public static void SendPacketToAll(BaseModMp m, Packet230ModLoader p) {
        if (m == null) throw new IllegalArgumentException("baseModMp cannot be null.");
        p.modId = m.getId();
        if (Beta.server()) openhouse.mod.beta.server.MpServer.send_all(Wire.mod_packet(p));
    }
    public static void SendPacketTo(BaseModMp m, Player to, Packet230ModLoader p) {
        if (m == null) throw new IllegalArgumentException("baseModMp cannot be null.");
        p.modId = m.getId();
        if (Beta.server()) openhouse.mod.beta.server.MpServer.send(to, Wire.mod_packet(p));
    }
    public static Packet230ModLoader GetTileEntityPacket(BaseModMp m, int x, int y, int z, int type, int[] ints, float[] floats, String[] strings) {
        Packet230ModLoader p = new Packet230ModLoader();
        p.modId = ME; p.packetType = 1; p.isChunkDataPacket = true;
        int n = ints == null ? 0 : ints.length;
        p.dataInt = new int[n + 5];
        p.dataInt[0] = m.getId(); p.dataInt[1] = x; p.dataInt[2] = y; p.dataInt[3] = z; p.dataInt[4] = type;
        if (n > 0) System.arraycopy(ints, 0, p.dataInt, 5, n);
        if (floats != null) p.dataFloat = floats;
        if (strings != null) p.dataString = strings;
        return p;
    }
    public static void SendTileEntityPacket(TileEntity t) { t.setChanged(); }
    public static World GetPlayerWorld(Player p) { return p == null ? null : p.world; }

    public static void RegisterEntityTracker(Class<?> c, int distance, int delay) { MpEntity.add(c, distance, delay); }
    public static void RegisterEntityTrackerEntry(Class<?> c, int id) { RegisterEntityTrackerEntry(c, false, id); }
    public static void RegisterEntityTrackerEntry(Class<?> c, boolean owner, int id) { RegisterNetClientHandlerEntity(c, owner, id); }

    private ModLoaderMp() { }
}
