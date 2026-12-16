package openhouse.mod.beta.server;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.net.NetworkManager;
import net.minecraft.core.net.handler.PacketHandler;
import net.minecraft.core.net.packet.PacketCustomPayload;
import openhouse.mod.ModWrap;
import openhouse.mod.beta.Beta;
import openhouse.mod.beta.ml.ModLoader;
import openhouse.mod.beta.mp.Numbers;
import openhouse.mod.beta.mp.Wire;

import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.WeakHashMap;

public final class Door {
    private Door() { }

    private static final boolean ANYONE = Boolean.getBoolean("openhouse.beta.anyone");
    private static final Map<PacketHandler, Set<String>> have = Collections.synchronizedMap(new WeakHashMap<>());

    private static Set<String> need;
    private static synchronized Set<String> need() {
        if (need == null) {
            Set<String> s = new TreeSet<>();
            for (String k : Numbers.table().keySet()) s.add(Numbers.mod(k));
            s.addAll(ModLoader.mob_mods);
            need = s;
        }
        return need;
    }

    public static void ask(NetworkManager to) {
        if (ANYONE || !ModLoader.any() || need().isEmpty()) return;
        for (byte[] b : Wire.pieces(new byte[] { Wire.ASK })) to.addToSendQueue(new PacketCustomPayload(Wire.CHANNEL, b));
    }
    public static void got(PacketHandler h, List<String> mods) { have.put(h, new TreeSet<>(mods)); }

    public static String refusal(PacketHandler h, NetworkManager nm, String name) {
        if (ANYONE || !ModLoader.any() || other_game(nm)) return null;
        Set<String> got = have.remove(h), gone = new TreeSet<>(need());
        if (got != null) gone.removeAll(got);
        if (gone.isEmpty()) return null;
        List<String> l = new ArrayList<>();
        for (String k : gone) l.add(said(k));
        Beta.log(name + " hasn't got " + String.join(", ", l) + (got == null ? " (no OpenHouse, or an old one)" : "") + ": turned away");

        if (got == null) return "Beta mods here. Get the newest OpenHouse, join by code.";
        String some = l.get(0); int n = 1;
        for (; n < l.size() && some.length() + l.get(n).length() < 24; n++) some += ", " + l.get(n);
        return "You don't have " + some + (n < l.size() ? " +" + (l.size() - n) + " more" : "") + ". Join by room code.";
    }

    private static boolean other_game(NetworkManager nm) {
        if (ModWrap.bridged(nm)) return true;
        Object a = nm.getRemoteAddress();
        return a instanceof InetSocketAddress && openhouse.Host.WEB_PORTS.contains(((InetSocketAddress) a).getPort());
    }
    private static String said(String ns) {
        return FabricLoader.getInstance().getModContainer(ns).map(m -> m.getMetadata().getName().replace(" (beta 1.7.3)", "")).orElse(ns.substring(5));
    }
}
