package openhouse.mod;

import java.nio.charset.StandardCharsets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.net.handler.PacketHandlerClient;
import net.minecraft.client.option.GameSettings;
import net.minecraft.core.net.packet.PacketCustomPayload;
import openhouse.mod.voice.VoiceWire;

public final class Nick {
    private Nick() { }

    private static volatile String mine = OpenHouseMod.setting("nickname", "");
    private static PacketHandlerClient link;
    private static String sent = "";

    public static String mine() { return mine; }

    public static void set(String s) {
        s = clean(s);
        if (s.equals(mine)) return;
        mine = s;
        OpenHouseMod.put_setting("nickname", s);
    }

    public static String clean(String s) { return NickRules.clean(s); }

    public static void frame(PacketHandlerClient l, boolean server_ok) {
        if (l != link) { link = l; sent = ""; }
        if (l == null || !server_ok || mine.equals(sent)) return;
        sent = mine;
        byte[] t = mine.getBytes(StandardCharsets.UTF_8);
        byte[] d = new byte[t.length + 1];
        d[0] = VoiceWire.NICK;
        System.arraycopy(t, 0, d, 1, t.length);
        try { l.addToSendQueue(new PacketCustomPayload(VoiceWire.CHANNEL, d)); } catch (Throwable ignored) { }
    }

    public static String real_of(String shown) {
        try {
            if (shown == null || !real_names()) return shown;
            Minecraft mc = Minecraft.getMinecraft();
            if (!(mc.thePlayer instanceof net.minecraft.client.entity.player.PlayerLocalMultiplayer)) return shown;
            for (net.minecraft.core.net.PlayerProfile p : ((net.minecraft.client.entity.player.PlayerLocalMultiplayer) mc.thePlayer).sendQueue.players)
                if (p.nickname != null && !p.nickname.isEmpty() && shown.equals(p.getDisplayName())) return net.minecraft.core.net.command.TextFormatting.get(p.chatColor) + p.playerName;
        } catch (Throwable ignored) { }
        return shown;
    }

    public static boolean real_names() {
        try {
            Minecraft mc = Minecraft.getMinecraft();
            return mc != null && mc.currentScreen == null && GameSettings.KEY_PLAYER_LIST.isPressed();
        } catch (Throwable t) { return false; }
    }
}
