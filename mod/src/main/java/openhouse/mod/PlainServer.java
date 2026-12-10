package openhouse.mod;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.net.command.ClientCommandSource;
import net.minecraft.core.net.command.TextFormatting;
import openhouse.mod.cmds.Homes;
import openhouse.mod.cmds.client.Fix;
import openhouse.mod.cmds.fuzz.Aliases;
import openhouse.mod.cmds.fuzz.Resolver;
import openhouse.mod.cmds.fuzz.ServerRoots;

public final class PlainServer {
    private PlainServer() {}

    static final Set<String> LOCAL = new HashSet<>(Arrays.asList("mark", "marks", "unmark", "markicon", "way", "coords", "dist", "clock", "calc"));

    private static final boolean EIGHT = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("minecraft")
        .map(c -> c.getMetadata().getVersion().getFriendlyString().startsWith("8.")).orElse(false);

    public static boolean is(Minecraft mc) {
        if (!EIGHT || mc == null || !mc.isMultiplayerWorld()) return false;

        if (!ServerRoots.heard()) { try { openhouse.mod.cmds.client.ChatProbe.maybe_ask(); } catch (Throwable ignored) { } return false; }
        return !ServerRoots.has("mark");
    }

    public static void connected(String host, int port) {
        Homes.client_key = "server " + String.valueOf(host).toLowerCase(Locale.ROOT) + ":" + port;
    }

    static boolean local(String root) {
        if (ServerRoots.has(root)) return false;
        String t = Aliases.target(root);
        return LOCAL.contains(root) || t != null && LOCAL.contains(t);
    }

    public static boolean chat(String msg) {
        if (msg == null || Fix.sending || !msg.startsWith("/")) return false;
        Minecraft mc = Minecraft.getMinecraft();
        try {
            if (!is(mc) || mc.currentWorld == null || mc.thePlayer == null) return false;
            String cmd = msg.trim().substring(1), shown = null;
            if (!local(root(cmd))) {

                Resolver.Result r = Fix.get(msg.trim());
                if (r == null || !r.changed || !local(root(r.cmd))) return false;
                cmd = shown = r.cmd;
            }
            mc.thePlayer.addToSendHistory(msg);
            if (shown != null && mc.hudIngame != null) mc.hudIngame.addChatMessage(TextFormatting.LIGHT_GRAY + "» /" + shown);
            try { mc.currentWorld.getCommandManager().execute(cmd, new Src(mc)); }
            catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) { if (mc.hudIngame != null) mc.hudIngame.addChatMessage(TextFormatting.RED + e.getMessage()); }
            return true;
        } catch (Throwable t) {
            OpenHouseMod.LOG.warn("couldn't run {} on this side, sending it to the server instead", msg, t);
            return false;
        }
    }

    static final class Src extends ClientCommandSource {
        private final Minecraft mc;
        Src(Minecraft mc) { super(mc); this.mc = mc; }
        @Override public void sendMessage(String s) { if (mc.hudIngame != null) mc.hudIngame.addChatMessage(s); }
        @Override public void sendMessageToAllPlayers(String s) { if (mc.thePlayer != null) mc.thePlayer.sendChatMessage(s.replaceAll("\u00a7.", "")); }
    }

    static String root(String cmd) {
        int sp = cmd.indexOf(' ');
        return (sp < 0 ? cmd : cmd.substring(0, sp)).toLowerCase(Locale.ROOT);
    }

    private static Set<String> hurt, death;
    private static boolean said;

    public static boolean sound(int id, double x, double y, double z, float pitch) {
        Minecraft mc = Minecraft.getMinecraft();
        try {
            if (!is(mc) || mc.thePlayer == null || openhouse.mod.voice.Voice.server_has_voice()) return false;
            double dx = x - mc.thePlayer.x, dz = z - mc.thePlayer.z, dy = y - mc.thePlayer.y;
            if (dx * dx + dz * dz > 1 || Math.abs(dy) > 3) return false;
            if (hurt == null) {
                Set<String> h = new HashSet<>(), d = new HashSet<>();
                for (net.minecraft.core.entity.player.Player.PlayerConfig.HurtSound s : net.minecraft.core.entity.player.Player.PlayerConfig.HurtSound.values()) {
                    if (s.hurtSound != null) h.add(s.hurtSound);
                    if (s.deathSound != null) d.add(s.deathSound);
                }
                death = d; hurt = h;
            }
            String n = net.minecraft.core.sound.SoundTypes.getSoundById(id);
            if (n == null) return false;
            boolean dead = death.contains(n);
            if (!dead && !hurt.contains(n)) return false;
            boolean ok = openhouse.mod.voice.Voice.play_mine(pitch, dead);
            if (ok && !said) { said = true; OpenHouseMod.LOG.info("playing your own hurt sound here (this server has no OpenHouse, only you hear it)"); }
            return ok;
        } catch (Throwable t) {
            return false;
        }
    }
}
