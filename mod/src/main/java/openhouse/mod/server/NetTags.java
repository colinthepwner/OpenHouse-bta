package openhouse.mod.server;

import net.minecraft.core.net.command.TextFormatting;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.entity.player.PlayerServer;
import net.minecraft.server.player.PlayerListBox;

public final class NetTags {
    private NetTags() { }

    static int ticks;
    static boolean showing;

    public static void tick(MinecraftServer s) {
        if (++ticks % 100 != 0) return;
        boolean any = !openhouse.Host.NET.isEmpty();
        if (!any && !showing) return;
        showing = any;
        PlayerListBox.updateList();
    }

    public static int[] of(PlayerServer p) {
        try {
            java.net.SocketAddress a = p.playerNetServerHandler.netManager.getRemoteAddress();
            if (!(a instanceof java.net.InetSocketAddress)) return null;
            java.net.InetSocketAddress ia = (java.net.InetSocketAddress) a;
            if (ia.getAddress() == null || !ia.getAddress().isLoopbackAddress()) return null;
            return openhouse.Host.NET.get(ia.getPort());
        } catch (Throwable t) {
            return null;
        }
    }

    public static String tag(PlayerServer p) {
        int[] n = of(p);
        if (n == null) return "";
        return "  " + TextFormatting.LIGHT_GRAY + n[0] + "ms" + (n[1] == 1 ? " " + TextFormatting.ORANGE + "relay" : "") + TextFormatting.RESET;
    }

    public static String plain(PlayerServer p) {
        int[] n = of(p);
        return n == null ? "" : n[0] + " ms" + (n[1] == 1 ? ", relay" : "");
    }

    public static String[] scores(String[] scores) {
        try {
            java.util.List<PlayerServer> ps = MinecraftServer.getInstance().playerList.playerEntities;
            for (int i = 0; i < scores.length && i < ps.size(); i++) scores[i] = scores[i] + tag(ps.get(i));
        } catch (Throwable ignored) { }
        return scores;
    }
}
