package openhouse.mod.server;

import net.minecraft.core.world.World;
import net.minecraft.server.MinecraftServer;

public final class EmptySeasons {
    private EmptySeasons() { }

    static volatile boolean empty;
    private static boolean said;
    private static int cnt;
    private static Boolean synced_s, synced_d;

    public static void tick(MinecraftServer s) {
        boolean e = s.playerList != null && s.playerList.playerEntities.isEmpty();
        if (e != empty) {
            empty = e;

            if (said || !e) ServerRoom.LOG.info(e ? "nobody's on: the world clock waits (seasons, day and night)" : "someone joined: the world clock goes again");
            said = true;
        }
        if (cnt++ % 20 == 0) try { sync(s); } catch (Throwable ignored) { }
    }

    static void sync(MinecraftServer s) {
        World w = s.getDimensionWorld(0);
        if (w == null) return;
        ServerRoom r = ServerRoom.get();
        boolean ch = false;
        Boolean[] a = pair(s, w, r, openhouse.mod.voice.VoiceWire.PAUSE_SEASONS, r.pauseSeasons, synced_s);
        if (a[1] != null) { r.pauseSeasons = a[1]; ch = true; }
        synced_s = a[0];
        Boolean[] b = pair(s, w, r, openhouse.mod.voice.VoiceWire.PAUSE_DAYLIGHT, r.pauseDaylight, synced_d);
        if (b[1] != null) { r.pauseDaylight = b[1]; ch = true; }
        synced_d = b[0];
        if (ch) r.save();
    }

    private static Boolean[] pair(MinecraftServer s, World w, ServerRoom r, net.minecraft.core.data.gamerule.GameRuleBoolean rule, boolean cfg, Boolean last) {
        boolean on = !Boolean.FALSE.equals(w.getLevelData().getGameRules().getValue(rule));
        if (last == null || cfg != last) {
            if (on != cfg) {
                w.getLevelData().getGameRules().setValue(rule, cfg);
                try { s.playerList.sendPacketToAllPlayers(new net.minecraft.core.net.packet.PacketGameRule(w.getLevelData().getGameRules())); } catch (Throwable ignored) { }
            }
            return new Boolean[] { cfg, null };
        }
        if (on != last) {
            ServerRoom.LOG.info("gamerule {} is now {}: config/openhouse.properties says the same", rule.getKey(), on);
            return new Boolean[] { on, on };
        }
        return new Boolean[] { last, null };
    }

    public static boolean paused(World w) {
        if (!empty || w.isClientSide) return false;

        if (!Boolean.FALSE.equals(w.getGameRuleValue(openhouse.mod.voice.VoiceWire.PAUSE_SEASONS))) return true;
        return !Boolean.FALSE.equals(w.getGameRuleValue(openhouse.mod.voice.VoiceWire.PAUSE_DAYLIGHT));
    }
}
