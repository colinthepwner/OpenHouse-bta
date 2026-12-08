package openhouse.mod.server;

import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;

public final class Addons {
    static final String KEY = "openhouse_server" + openhouse.gate.Gate.copy();

    private Addons() { }

    public interface Server {
        default void tick(MinecraftServer s) { }
        default void stopping(MinecraftServer s) { }
    }

    static List<Server> all;
    static final java.util.Set<String> said = new java.util.HashSet<>();

    static List<Server> all() {
        List<Server> a = all;
        if (a == null) {
            try { a = FabricLoader.getInstance().getEntrypoints(KEY, Server.class); }
            catch (Throwable e) { ServerRoom.LOG.warn("addons: {}", e.toString(), e); a = List.of(); }
            for (Server x : a) ServerRoom.LOG.info("addon on the server tick: {}", x.getClass().getName());
            all = a;
        }
        return a;
    }

    public static void tick(MinecraftServer s) {
        for (Server x : all()) {
            try { x.tick(s); } catch (Throwable e) {
                if (said.add(x.getClass().getName() + e)) ServerRoom.LOG.warn("addon {} tick: {}", x.getClass().getName(), e.toString(), e);
            }
        }
    }

    public static void stopping(MinecraftServer s) {
        for (Server x : all()) { try { x.stopping(s); } catch (Throwable ignored) { } }
    }
}
