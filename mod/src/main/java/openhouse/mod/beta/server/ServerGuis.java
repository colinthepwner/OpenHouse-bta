package openhouse.mod.beta.server;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.net.packet.PacketCustomPayload;
import net.minecraft.core.player.inventory.menu.MenuAbstract;
import net.minecraft.core.world.World;
import net.minecraft.server.entity.player.PlayerServer;
import openhouse.mod.beta.Beta;
import openhouse.mod.beta.Guis;
import openhouse.mod.beta.Keys;
import openhouse.mod.beta.Mice;
import openhouse.mod.beta.Wire;
import openhouse.mod.beta.game.GuiContainer;
import openhouse.mod.beta.game.GuiScreen;
import openhouse.mod.beta.game.Minecraft;
import openhouse.mod.beta.ml.ModLoader;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.BitSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

public final class ServerGuis {
    private ServerGuis() { }

    static final class Sess {
        int sid, w, h, dw = 854, dh = 480;
        GuiScreen gui;
        MenuAbstract menu;
        Guis.Made made;
        Map<String, Object> last = new HashMap<>();
    }

    static final class At { Sess s; BitSet held = new BitSet(); boolean busy; Set<Integer> asked = new HashSet<>(); }
    static final Map<Player, At> AT = new WeakHashMap<>();
    static final GuiScreen OTHER = new GuiScreen();
    static int next = 1;
    static Field win;
    static Method next_win;

    public static boolean jumping(Player p) { Keys.ASKED.add(Keys.JUMP); return at(p).held.get(Keys.JUMP); }
    static At at(Player p) { return AT.computeIfAbsent(p, k -> new At()); }

    interface Job { void run() throws Exception; }

    static void as(Player p, boolean quiet, String what, Job r) {
        Minecraft mc = Minecraft.theMinecraft;
        Player was = mc.field_2806;
        GuiScreen scr = mc.field_2816;
        BitSet keys = Keys.held();
        boolean q = Guis.quiet;
        At a = at(p);
        be(mc, p, a);
        Guis.quiet = quiet;
        try { r.run(); }
        catch (Throwable t) { Beta.log(what + " for " + p.username + ": " + t); t.printStackTrace(); }
        Guis.quiet = q;
        if (was != null && was.isAlive()) { openhouse.mod.beta.Turns.to(was); mc.field_2806 = was; mc.field_2807 = was; mc.field_2804 = was.world; mc.field_2816 = scr; Keys.hold(keys); }
    }
    static void be(Minecraft mc, Player p, At a) {
        openhouse.mod.beta.Turns.to(p);
        mc.field_2806 = p; mc.field_2807 = p; mc.field_2804 = p.world;
        mc.field_2809.username = p.username;
        mc.field_2816 = a.s != null ? a.s.gui : a.busy ? OTHER : null;
        if (a.s != null) { mc.field_2802 = a.s.dw; mc.field_2803 = a.s.dh; }
        Keys.hold(a.held);
    }
    public static void low() { openhouse.mod.beta.Low.say(net.minecraft.server.MinecraftServer.getInstance().getDimensionWorld(0)); }

    public static void turn(Player p) { if (ModLoader.any()) be(Minecraft.theMinecraft, p, at(p)); }

    public static void near(World w, Entity e) {
        if (!ModLoader.any() || w.isClientSide || e instanceof Player || e != null && !openhouse.mod.beta.Wire.modded(e.getClass())) return;
        Player best = null;
        double far = Double.MAX_VALUE;
        for (Player p : w.players) {
            double d = e == null ? 0 : e.distanceToSqr(p);
            if (d < far) { far = d; best = p; }
        }
        Minecraft mc = Minecraft.theMinecraft;
        if (best != null) turn(best);
        else { mc.field_2806 = null; mc.field_2807 = null; mc.field_2816 = null; mc.field_2804 = w; }
    }

    public static void open(Player pl, GuiScreen g, Guis.Made made) {
        PlayerServer p = (PlayerServer) pl;
        if (g == null && made == null) { close(p, true); return; }
        if (g != null && Guis.vanilla(p, g)) { end(p); return; }
        if (made == null) { Beta.log("no idea how " + g.getClass().getName() + " was made, its screen stays shut"); return; }
        if (g != null && g.getClass().getName().startsWith("openhouse.")) return;
        try {
            Sess s = fresh(p, g, g instanceof GuiContainer ? ((GuiContainer) g).inventorySlots : null);
            s.made = made;
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            DataOutputStream o = new DataOutputStream(bo);
            o.writeByte('O'); o.writeInt(s.sid); o.writeInt(s.menu == null ? -1 : s.menu.containerId);
            Wire.str(o, made.cls); Wire.str(o, made.desc); o.writeByte(made.args.length);
            Wire.args(p, o, made.args);
            Wire.leaves(made.args, s.last);
            go(p, s, bo);
        } catch (Throwable t) { Beta.log("opening " + made.cls + " for " + p.username + ": " + t); t.printStackTrace(); }
    }
    public static void open_id(Player pl, MenuAbstract menu, String who, int id, Object[] data) {
        PlayerServer p = (PlayerServer) pl;
        try {
            Sess s = fresh(p, null, menu);
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            DataOutputStream o = new DataOutputStream(bo);
            o.writeByte('I'); o.writeInt(s.sid); o.writeInt(menu == null ? -1 : menu.containerId);
            Wire.str(o, who); o.writeInt(id); o.writeByte(data.length);
            Wire w = new Wire(p);
            for (Object a : data) w.put(o, a);
            go(p, s, bo);
        } catch (Throwable t) { Beta.log("opening " + who + " #" + id + " for " + p.username + ": " + t); t.printStackTrace(); }
    }
    static Sess fresh(PlayerServer p, GuiScreen g, MenuAbstract menu) throws ReflectiveOperationException {
        end(p);
        if (p.containerMenu != p.inventoryMenu) p.closeCraftingGui();
        Sess s = new Sess();
        s.sid = next++; s.gui = g; s.menu = menu;
        if (menu == null) return s;
        if (win == null) {
            win = PlayerServer.class.getDeclaredField("currentWindowId"); win.setAccessible(true);
            next_win = PlayerServer.class.getDeclaredMethod("getNextWindowId"); next_win.setAccessible(true);
        }
        next_win.invoke(p);
        menu.containerId = win.getInt(p);
        return s;
    }
    static void go(PlayerServer p, Sess s, ByteArrayOutputStream bo) {
        if (bo.size() > Wire.BIG) { Beta.log("screen " + (s.gui == null ? "" : s.gui.getClass().getName()) + " is " + bo.size() + " bytes to send, too much"); return; }
        send(p, bo);
        at(p).s = s;
        if (s.menu == null) return;
        p.containerMenu = s.menu;
        s.menu.addSlotListener(p);
    }
    public static void send(PlayerServer p, ByteArrayOutputStream bo) {
        if (p.playerNetServerHandler != null) for (byte[] b : Wire.pieces(bo.toByteArray())) p.playerNetServerHandler.sendPacket(new PacketCustomPayload(Guis.CH, b));
    }

    static void end(PlayerServer p) {
        At a = at(p);
        Sess s = a.s;
        a.s = null;
        if (s != null && s.gui != null && s.gui.mc != null) as(p, true, "closing " + s.gui.getClass().getName(), s.gui::onGuiClosed);
    }
    static void close(PlayerServer p, boolean tell) {
        Sess s = at(p).s;
        end(p);
        if (s != null && s.menu == null && tell) {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            DataOutputStream o = new DataOutputStream(bo);
            try { o.writeByte('X'); o.writeInt(s.sid); } catch (IOException ignored) { }
            send(p, bo);
        }
        if (p.containerMenu != p.inventoryMenu) p.usePersonalCraftingInventory();
    }

    public static void got(PlayerServer p, byte[] b) {
        if (b == null || b.length == 0 || !ModLoader.any()) return;
        At a = at(p);
        try {
            DataInputStream i = new DataInputStream(new ByteArrayInputStream(b));
            char k = (char) i.readByte();
            if (k == 'h') {
                a.busy = i.readBoolean();
                a.held.clear();
                for (int n = i.readUnsignedByte(); n > 0; n--) a.held.set(i.readUnsignedByte());
                return;
            }
            if (k == 'e') {
                String mod = Wire.str(i);
                int n = i.readInt();
                a.busy = i.readBoolean();
                as(p, true, "a key of " + mod, () -> ModLoader.key_from(mod, n));
                return;
            }
            int sid = i.readInt();
            Sess s = a.s;
            if (s == null || s.sid != sid) return;
            switch (k) {
                case 'x': if (s.menu == null) end(p); break;
                case 'i':
                    s.w = i.readInt(); s.h = i.readInt(); s.dw = i.readInt(); s.dh = i.readInt();
                    if (s.gui != null) as(p, true, "screen " + s.gui.getClass().getName(), () -> s.gui.setWorldAndResolution(Minecraft.theMinecraft, s.w, s.h));
                    break;
                case 'm':
                    Mice.event(i.readInt(), i.readInt(), i.readByte(), i.readBoolean(), i.readInt());
                    if (s.gui != null && s.gui.mc != null) { drawn(p, s.gui); as(p, true, "a click in " + s.gui.getClass().getName(), s.gui::handleMouseInput); }
                    s.last.values().removeIf(v -> !(v instanceof Wire.Thing));
                    break;
                case 'k':
                    Keys.event(i.readInt(), i.readChar(), i.readBoolean(), i.readBoolean() ? Wire.str(i) : null);
                    if (s.gui != null && s.gui.mc != null) as(p, true, "a key in " + s.gui.getClass().getName(), s.gui::handleKeyboardInput);
                    s.last.values().removeIf(v -> !(v instanceof Wire.Thing));
                    break;
                default:
            }
        } catch (Throwable t) { Beta.log_once("a screen message from " + p.username + ": " + t); }
    }

    static void drawn(PlayerServer p, GuiScreen g) {
        if (!Beta.overrides(g, GuiScreen.class, "drawScreen", int.class, int.class, float.class)) return;
        Minecraft mc = Minecraft.theMinecraft;
        as(p, true, "screen " + g.getClass().getName(), () -> {
            try { g.drawScreen(Mice.getEventX() * g.width / mc.field_2802, g.height - Mice.getEventY() * g.height / mc.field_2803 - 1, 1f); }
            catch (Throwable t) { Beta.log_once(g.getClass().getName() + " can't be laid out here: " + t); }
        });
    }

    public static boolean late_close(PlayerServer p, int window) {
        Sess s = at(p).s;
        return s != null && s.menu != null && p.containerMenu == s.menu && window != s.menu.containerId;
    }

    public static void tick(PlayerServer p) {
        if (!ModLoader.any()) return;
        At a = at(p);
        Sess s = a.s;
        if (s != null && s.menu != null && p.containerMenu != s.menu) { end(p); s = null; }
        if (s != null) {
            Sess f = s;
            if (f.gui != null && f.gui.mc != null) as(p, true, "screen " + f.gui.getClass().getName(), f.gui::updateScreen);
            if (f.made != null) step(p, f);
        }

        if (a.asked.size() < Keys.ASKED.size()) for (int k : Keys.ASKED) if (a.asked.add(k)) {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            bo.write('K'); bo.write(k);
            send(p, bo);
        }
    }
    static void step(PlayerServer p, Sess s) {
        Map<String, Object> now = new HashMap<>();
        Wire.leaves(s.made.args, now);
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        DataOutputStream o = new DataOutputStream(bo);
        java.util.List<String> later = new java.util.ArrayList<>();
        boolean any = false;
        try {
            o.writeByte('D'); o.writeInt(s.sid);
            for (Map.Entry<String, Object> e : now.entrySet()) {
                if (Wire.same(e.getValue(), s.last.get(e.getKey()))) continue;
                ByteArrayOutputStream one = new ByteArrayOutputStream();
                DataOutputStream oo = new DataOutputStream(one);
                Wire.str(oo, e.getKey());
                Object v = e.getValue();
                new Wire(p).put(oo, v == Wire.NIL ? null : v instanceof Wire.Thing ? ((Wire.Thing) v).it : v);
                if (one.size() > 30000) { Beta.log_once(e.getKey() + " of a screen is " + one.size() + " bytes, too much"); continue; }
                if (bo.size() + one.size() > 31000) { later.add(e.getKey()); continue; }
                any = true;
                one.writeTo(o);
            }
            o.writeInt(0);
        } catch (IOException e) { return; }
        for (String k : later) now.remove(k);
        s.last = now;
        if (any) send(p, bo);
    }
}
