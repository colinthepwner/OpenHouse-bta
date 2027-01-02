package openhouse.mod.beta.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.PlayerLocalMultiplayer;
import net.minecraft.client.gui.Screen;
import net.minecraft.client.gui.container.ScreenContainer;
import net.minecraft.client.gui.container.ScreenContainerAbstract;
import net.minecraft.client.option.GameSettings;
import net.minecraft.core.InventoryAction;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.net.packet.PacketCustomPayload;
import net.minecraft.core.util.helper.Side;
import net.minecraft.core.world.World;
import net.minecraft.core.world.pos.TilePos;
import openhouse.mod.beta.Beta;
import openhouse.mod.beta.Guis;
import openhouse.mod.beta.Keys;
import openhouse.mod.beta.Wire;
import openhouse.mod.beta.game.GuiContainer;
import openhouse.mod.beta.game.GuiScreen;
import openhouse.mod.beta.game.PlayerControllerMP;
import openhouse.mod.beta.game.PlayerControllerSP;
import openhouse.mod.beta.ml.ModLoader;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.BitSet;

public final class ClientGuis {
    private ClientGuis() { }
    static Minecraft mc() { return Minecraft.getMinecraft(); }

    static int sid = -1;
    static GuiScreen cur;
    static Object[] args;

    static GuiScreen parked;
    static int parked_for;

    static volatile Thread peek;
    public static boolean held(String what) {
        if (peek != Thread.currentThread()) return false;
        Beta.log_once("a mod's screen that isn't up wanted to " + what + ", held back");
        return true;
    }

    static Thread peek_on() {
        Thread was = peek;
        if (was == null) options(openhouse.mod.beta.game.Minecraft.theMinecraft.field_2824, false);
        peek = Thread.currentThread();
        return was;
    }
    static void peek_off(Thread was) {
        peek = was;
        if (was != null) return;
        opt_was = null;
        options(openhouse.mod.beta.game.Minecraft.theMinecraft.field_2824, false);
    }

    public static void open(Player p, GuiScreen g) {
        if (held("open a screen")) return;
        Minecraft mc = mc();
        if (g == null) {
            if (mc.thePlayer != null && mc.currentScreen instanceof ScreenContainerAbstract) mc.thePlayer.closeScreen();
            else mc.displayScreen(null);
            seen();
            return;
        }
        Screen v = Views.bta(g);
        if (v != null) { mc.displayScreen(v); seen(); return; }
        boolean far = mc.currentWorld != null && mc.currentWorld.isClientSide;

        if (far && g instanceof GuiContainer && !alone && g != cur && (p == null || ((GuiContainer) g).inventorySlots != p.inventoryMenu)) { parked = g; parked_for = 0; return; }
        if (p != null && Guis.vanilla(p, g)) return;
        show(g);
    }
    static void show(GuiScreen g) {
        if (g instanceof GuiContainer && ((GuiContainer) g).inventorySlots == null) { Beta.log(g.getClass().getName() + " has no container, not opened"); return; }

        if (g instanceof GuiContainer && BetaCreativeScreen.is((GuiContainer) g) && !BetaCreativeScreen.fits((GuiContainer) g) && mc().currentScreen instanceof net.minecraft.client.gui.container.ScreenInventoryCreative) {
            if (wide.add(g.getClass().getName())) Beta.log(g.getClass().getName() + " is too big to sit beside the creative list, that stays");
            return;
        }
        mc().displayScreen(host(g));
        seen();
    }
    static final java.util.Set<String> wide = new java.util.HashSet<>();
    static Screen host(GuiScreen g) {
        if (!(g instanceof GuiContainer)) return new BetaScreen(g);
        GuiContainer c = (GuiContainer) g;
        if (BetaCreativeScreen.is(c) && BetaCreativeScreen.fits(c)) return c.host instanceof BetaCreativeScreen ? (BetaCreativeScreen) c.host : new BetaCreativeScreen(c);
        return c.host instanceof BetaContainerScreen ? (BetaContainerScreen) c.host : new BetaContainerScreen(c);
    }

    public static boolean alone;
    static GuiScreen put;
    static void seen() { openhouse.mod.beta.game.Minecraft.theMinecraft.field_2816 = put = Views.of(mc().currentScreen); }

    public static void taken() {
        GuiScreen g = openhouse.mod.beta.game.Minecraft.theMinecraft.field_2816;
        if (g == put) return;
        put = g;
        Minecraft mc = mc();
        if (g == null) { mc.currentScreen = null; mc.setIngameFocus(); seen(); return; }
        Screen s = Views.bta(g);
        mc.currentScreen = s != null ? s : host(g);
        mc.setIngameNotInFocus();
        int[] wh = openhouse.mod.OpenHouseMod.gui_size(mc);
        mc.currentScreen.opened(wh[0], wh[1]);
        mc.skipRenderWorld = false;
        seen();
    }

    public static void got(byte[] b) {
        Minecraft mc = mc();
        if (b == null || b.length == 0 || mc.thePlayer == null) return;
        try {
            DataInputStream i = new DataInputStream(new ByteArrayInputStream(b));
            char k = (char) i.readByte();
            if (k == 'P') { if ((b = Wire.joined(i)) != null) got(b); return; }
            if (k == 'T') { openhouse.mod.beta.Ties.got(mc.thePlayer, b); return; }
            if (k == 'K') { Keys.ASKED.add(i.readUnsignedByte()); return; }
            int id = i.readInt();
            if (k == 'X') { if (id == sid && mc.currentScreen instanceof Beta_) { sid = -1; mc.displayScreen(null); } return; }
            if (k == 'D') {
                if (id != sid || args == null) return;
                for (String p; !(p = Wire.str(i)).isEmpty(); ) Wire.apply(args, p, new Wire(mc.thePlayer).get(i));
                return;
            }
            if (k != 'O' && k != 'I') return;
            int win = i.readInt();
            GuiScreen g;
            Object[] a = null;
            try {
                fields();
                Wire w = new Wire(mc.thePlayer);
                if (k == 'O') {
                    String cls = Wire.str(i), desc = Wire.str(i);
                    a = new Object[i.readUnsignedByte()];
                    for (int j = 0; j < a.length; j++) a[j] = w.get(i);
                    Screen s = mc.currentScreen;

                    if (win < 0 && s instanceof BetaScreen && sid < 0 && ((BetaScreen) s).gui.getClass().getName().equals(cls.replace('/', '.')) && Guis.MADE.get(((BetaScreen) s).gui) != null) {
                        link(id, ((BetaScreen) s).gui, Guis.MADE.get(((BetaScreen) s).gui).args);
                        return;
                    }
                    Class<?> c = Class.forName(cls.replace('/', '.'), false, ClientGuis.class.getClassLoader());
                    if (!GuiScreen.class.isAssignableFrom(c)) throw new IOException(cls + " isn't a screen");
                    g = (GuiScreen) Guis.make(cls, desc, a);
                } else {
                    String who = Wire.str(i);
                    int n = i.readInt();
                    Object[] d = new Object[i.readUnsignedByte()];
                    for (int j = 0; j < d.length; j++) d[j] = w.get(i);
                    g = Guis.by_id(mc.thePlayer, who, n, d);
                }
            } catch (Throwable t) {
                Beta.log("the server's screen didn't make here: " + t);
                t.printStackTrace();
                g = null;
            }
            parked = null;
            if (g == null) {
                if (win >= 0) { mc.thePlayer.containerMenu.containerId = win; mc.thePlayer.closeScreen(); } else say('x', id);
                return;
            }
            if (g instanceof GuiContainer && win >= 0) ((GuiContainer) g).inventorySlots.containerId = win;
            sid = -1;
            cur = null;
            show(g);
            link(id, g, a);
        } catch (Throwable t) { Beta.log_once("a screen message from the server: " + t); }
    }
    static void link(int id, GuiScreen g, Object[] a) {
        sid = id; cur = g; args = a;
        sized(g);
    }

    static void sized(GuiScreen g) {
        if (g != cur || sid < 0) return;
        openhouse.mod.beta.game.Minecraft m = openhouse.mod.beta.game.Minecraft.theMinecraft;
        say('i', sid, g.width, g.height, m.field_2802, m.field_2803);
    }
    static void gone(GuiScreen g) {
        if (g != cur || sid < 0) return;
        int id = sid;
        sid = -1;
        cur = null;
        args = null;
        say('x', id);
    }

    interface Put { void to(DataOutputStream o) throws IOException; }
    static void send(Put p) {
        Minecraft mc = mc();
        if (!(mc.thePlayer instanceof PlayerLocalMultiplayer) || mc.currentWorld == null || !mc.currentWorld.isClientSide) return;
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        try { p.to(new DataOutputStream(bo)); } catch (IOException e) { return; }
        ((PlayerLocalMultiplayer) mc.thePlayer).sendQueue.addToSendQueue(new PacketCustomPayload(Guis.CH, bo.toByteArray()));
    }
    static void say(char k, int... v) { send(o -> { o.writeByte(k); for (int x : v) o.writeInt(x); }); }

    static boolean mirrored() { Screen s = mc().currentScreen; return sid >= 0 && s instanceof Beta_ && ((Beta_) s).beta_gui() == cur; }

    public static void key_read() {
        if (!mirrored()) return;
        char c = Keys.getEventCharacter();
        String clip = c == 22 ? Keys.clipboard() : null;
        send(o -> {
            o.writeByte('k'); o.writeInt(sid); o.writeInt(Keys.getEventKey()); o.writeChar(c); o.writeBoolean(Keys.getEventKeyState()); o.writeBoolean(clip != null);
            if (clip != null) Wire.str(o, clip.length() > 2000 ? clip.substring(0, 2000) : clip);
        });
    }
    public static void mouse_read() {
        if (!mirrored() || Mouse.getEventButton() < 0 && Mouse.getEventDWheel() == 0) return;
        send(o -> { o.writeByte('m'); o.writeInt(sid); o.writeInt(Mouse.getEventX()); o.writeInt(Mouse.getEventY()); o.writeByte(Mouse.getEventButton()); o.writeBoolean(Mouse.getEventButtonState()); o.writeInt(Mouse.getEventDWheel()); });
    }

    static void mouse_at(GuiScreen g, int x, int y, int b, boolean down) {
        if (!mirrored() || g.width == 0 || g.height == 0) return;
        openhouse.mod.beta.game.Minecraft m = openhouse.mod.beta.game.Minecraft.theMinecraft;
        int rx = (x * m.field_2802 + m.field_2802 / 2) / g.width, ry = ((g.height - 1 - y) * m.field_2803 + m.field_2803 / 2) / g.height;
        send(o -> { o.writeByte('m'); o.writeInt(sid); o.writeInt(rx); o.writeInt(ry); o.writeByte(b); o.writeBoolean(down); o.writeInt(0); });
    }
    static void key_at(char c, int k) {
        if (mirrored()) send(o -> { o.writeByte('k'); o.writeInt(sid); o.writeInt(k); o.writeChar(c); o.writeBoolean(true); o.writeBoolean(false); });
    }

    public static void key_event(String mod, int n) { send(o -> { o.writeByte('e'); Wire.str(o, mod); o.writeInt(n); o.writeBoolean(mc().currentScreen != null); }); }

    public static void fields() {
        Minecraft b = mc();
        openhouse.mod.beta.game.Minecraft m = openhouse.mod.beta.game.Minecraft.theMinecraft;
        taken();
        m.bta = b;
        if (m.field_2804 != b.currentWorld) m.field_2801 = b.currentWorld != null && b.currentWorld.isClientSide ? new PlayerControllerMP(m) : new PlayerControllerSP(m);
        m.field_2804 = b.currentWorld;
        m.field_2805.world(b.currentWorld);
        m.field_2806 = b.thePlayer;
        m.field_2807 = b.thePlayer;
        m.field_2792 = b.getSaveFormat();
        m.field_2802 = b.resolution.getWidthScreenCoords();
        m.field_2803 = b.resolution.getHeightScreenCoords();
        m.field_2813 = b.isGamePaused;
        m.field_2821 = b.skipRenderWorld;
        m.field_2778 = b.inGameHasFocus;
        m.field_2823 = openhouse.mod.beta.game.MovingObjectPosition.of(b.objectMouseOver);
        if (b.session != null) m.field_2809.username = b.session.username;
        seen();
        options(m.field_2824, false);
    }

    public static void frame(float pt) {
        Minecraft mc = mc();
        if (mc.skipRenderWorld) return;
        openhouse.mod.beta.game.Minecraft m = openhouse.mod.beta.game.Minecraft.theMinecraft;
        boolean hud = m.field_2820 != null && m.field_2820.getClass() != openhouse.mod.beta.game.GuiIngame.class && mc.currentWorld != null && !m.field_2824.hideGUI;
        if (!hud && !ModLoader.frames()) return;
        fields();
        net.minecraft.client.render.renderer.GLRenderer.pushFrame();
        int deep = GL11.deep();
        try {
            mc.worldRenderer.setupScaledResolution();
            if (hud) m.field_2820.renderGameOverlay(pt, mc.currentScreen != null, 0, 0);
            ModLoader.frame(mc.currentWorld != null, mc.currentScreen != null);
            taken();
        } catch (Throwable t) { Beta.log_once("a mod's hud: " + t); }
        GL11.back_to(deep);
        net.minecraft.client.render.renderer.GLRenderer.popFrame();
    }

    static BitSet held = new BitSet();
    static boolean busy;
    public static void tick() {
        Minecraft mc = mc();
        fields();
        if (mc.hudIngame != null) for (String s; (s = SAID.poll()) != null; ) mc.hudIngame.addChatMessage(s);
        Binds.tick();
        openhouse.mod.beta.Ties.client_tick(mc.thePlayer);
        if (parked != null && ++parked_for > 40) {
            GuiScreen g = parked;
            parked = null;
            if (mc.currentScreen == null && mc.thePlayer != null) { Beta.log("no " + g.getClass().getName() + " from the server, showing the client's"); show(g); }
        }
        if (mc.thePlayer == null) { sid = -1; cur = null; held.clear(); busy = false; return; }
        boolean scr = mc.currentScreen != null;
        BitSet now = new BitSet();
        if (!scr || mc.currentScreen instanceof Beta_) for (int k : Keys.ASKED) if (k == Keys.JUMP ? mc.thePlayer.isJumping() : Keyboard.isKeyDown(k)) now.set(k);
        if (now.equals(held) && scr == busy) return;
        held = now;
        busy = scr;
        send(o -> { o.writeByte('h'); o.writeBoolean(scr); o.writeByte(now.cardinality()); for (int k = now.nextSetBit(0); k >= 0; k = now.nextSetBit(k + 1)) o.writeByte(k); });
    }

    public static void focus(boolean on) { if (held("take the mouse")) return; if (on) mc().setIngameFocus(); else mc().setIngameNotInFocus(); }
    public static void fullscreen() { if (!held("go fullscreen")) mc().gameWindow.toggleFullscreen(); }
    public static void quit() { if (!held("quit")) mc().shutdown(); }
    public static void leave() { if (!held("leave the world")) mc().changeWorld(null); }
    public static net.minecraft.core.world.save.ISaveFormat saves() { return mc().getSaveFormat(); }

    public static void play(String dir, String name, long seed) {
        if (held("start a world")) return;
        if (mc().getSaveFormat().getLevelData(dir) != null) {

            mc().playerController = new net.minecraft.client.player.controller.PlayerControllerSP(mc());
            mc().startWorld(dir);
            return;
        }
        net.minecraft.core.world.settings.WorldConfiguration c = new net.minecraft.core.world.settings.WorldConfiguration() {
            @Override public String getFolderName(net.minecraft.core.world.save.ISaveFormat f) { return dir; }
        };
        c.setWorldName(name == null ? dir : name);
        if (seed != 0L) c.setNumericSeed(seed);
        mc().createAndStartWorld(c);
    }
    public static void pick() {
        if (mc().thePlayer != null && mc().objectMouseOver instanceof net.minecraft.core.util.phys.HitResult.Tile h) mc().thePlayer.pickBlock(h.tilePos.x(), h.tilePos.y(), h.tilePos.z(), false);
    }
    public static void loading(String s) { mc().loadingScreen.progressStartNoAbort(s); mc().loadingScreen.progressStop(); mc().loadingScreen.progressStage(""); }
    public static void loading_line(String s) { mc().loadingScreen.progressStage(s); }
    public static void loading_done(int n) { mc().loadingScreen.progressStagePercentage(n); }
    public static int scale(int w, int h) { return w == mc().resolution.getWidthScreenCoords() && h == mc().resolution.getHeightScreenCoords() ? mc().resolution.getScale() : 0; }
    public static void say_chat(String s) { if (mc().thePlayer != null && !held("chat")) mc().thePlayer.sendChatMessage(s); }

    static final java.util.Queue<String> SAID = new java.util.concurrent.ConcurrentLinkedQueue<>();
    public static void chat(String s) { if (s == null) return; s = Beta.hues(s); if (mc().hudIngame != null) mc().hudIngame.addChatMessage(s); else SAID.add(s); }
    public static void chat_clear() { mc().hudIngame.clearChatMessages(); }
    public static void playing(String s) { mc().hudIngame.setRecordPlayingMessage(s); }

    public static void dig(int x, int y, int z, int side, boolean first) {
        TilePos at = new TilePos(x, y, z);
        if (first) mc().playerController.startDestroyBlock(at, Side.fromId(side), 0.5, 0.5, false);
        else mc().playerController.continueDestroyBlock(at, Side.fromId(side), 0.5, 0.5);
    }
    public static void dig_stop() { mc().playerController.stopDestroyBlock(); }
    public static boolean destroy(int x, int y, int z, int side) { return mc().playerController.destroyBlock(new TilePos(x, y, z), Side.fromId(side)); }
    public static boolean use(Player p, World w, ItemStack s) { return s != null && mc().playerController.useItemStackOnNothing(p, w, s); }
    public static boolean place(Player p, World w, ItemStack s, int x, int y, int z, int side) { return mc().playerController.useOrPlaceItemStackOnTile(p, w, s, new TilePos(x, y, z), Side.fromId(side), 0.5, 0.5); }
    public static void interact(Player p, Entity e, boolean use) { if (use) mc().playerController.interact(p, e); else mc().playerController.attack(p, e); }
    public static ItemStack click(int win, int slot, int btn, boolean shift, Player p) {
        InventoryAction a = slot == -999 ? btn == 0 ? InventoryAction.DROP_HELD_STACK : InventoryAction.DROP_HELD_SINGLE : shift ? InventoryAction.MOVE_STACK : btn == 0 ? InventoryAction.CLICK_LEFT : InventoryAction.CLICK_RIGHT;
        return mc().playerController.handleInventoryMouseClick(win, a, slot == -999 ? null : new int[]{ slot, 0 }, p);
    }
    public static void closed(int win, Player p) { mc().playerController.handleCloseInventory(win, p); }

    static int[] opt_was;
    public static void options(openhouse.mod.beta.game.GameSettings g, boolean back) {
        if (held("save the settings")) return;
        if (opt_was != null) {
            int[] now = opt(g);
            if (now[0] != opt_was[0]) GameSettings.THIRD_PERSON_VIEW.value = now[0];
            if (now[1] != opt_was[1]) GameSettings.IMMERSIVE_MODE.value = now[1];
            if (now[2] != opt_was[2]) GameSettings.SMOOTH_CAMERA.value = now[2] == 1;
            if (now[3] != opt_was[3]) GameSettings.SHOW_DEBUG_SCREEN.value = now[3] == 1;
            if (now[4] != opt_was[4]) GameSettings.VIEW_BOBBING.value = now[4] == 1;
            if (now[5] != opt_was[5]) GameSettings.INVERT_MOUSE.value = now[5] == 1;
        }
        if (back) GameSettings.saveOptions();
        g.musicVolume = GameSettings.MUSIC_VOLUME.value;
        g.soundVolume = GameSettings.MASTER_VOLUME.value;
        g.mouseSensitivity = GameSettings.MOUSE_SENSITIVITY.value;
        g.invertMouse = GameSettings.INVERT_MOUSE.value;
        int far = GameSettings.RENDER_DISTANCE.value;
        g.renderDistance = far >= 12 ? 0 : far >= 7 ? 1 : far >= 4 ? 2 : 3;
        g.viewBobbing = GameSettings.VIEW_BOBBING.value;
        g.ambientOcclusion = GameSettings.AMBIENT_OCCLUSION.value;
        g.skin = GameSettings.SKIN.value;
        g.difficulty = GameSettings.DIFFICULTY.value.ordinal();
        g.hideGUI = GameSettings.IMMERSIVE_MODE.value != 0;
        g.thirdPersonView = GameSettings.THIRD_PERSON_VIEW.value != 0;
        g.showDebugInfo = GameSettings.SHOW_DEBUG_SCREEN.value;
        g.lastServer = GameSettings.LAST_SERVER.value;
        g.smoothCamera = GameSettings.SMOOTH_CAMERA.value;
        g.guiScale = Math.min(3, GameSettings.GUI_SCALE.value);
        g.keyBindForward.keyCode = key(GameSettings.KEY_FORWARD);
        g.keyBindLeft.keyCode = key(GameSettings.KEY_LEFT);
        g.keyBindBack.keyCode = key(GameSettings.KEY_BACK);
        g.keyBindRight.keyCode = key(GameSettings.KEY_RIGHT);
        g.keyBindJump.keyCode = key(GameSettings.KEY_JUMP);
        g.keyBindInventory.keyCode = key(GameSettings.KEY_INVENTORY);
        g.keyBindDrop.keyCode = key(GameSettings.KEY_DROP);
        g.keyBindChat.keyCode = key(GameSettings.KEY_CHAT);
        g.keyBindToggleFog.keyCode = key(GameSettings.KEY_TOGGLE_FOG);
        g.keyBindSneak.keyCode = key(GameSettings.KEY_SNEAK);
        opt_was = opt(g);
    }
    static int[] opt(openhouse.mod.beta.game.GameSettings g) { return new int[]{ g.thirdPersonView ? 1 : 0, g.hideGUI ? 1 : 0, g.smoothCamera ? 1 : 0, g.showDebugInfo ? 1 : 0, g.viewBobbing ? 1 : 0, g.invertMouse ? 1 : 0 }; }

    static int key(net.minecraft.client.option.KeyBinding k) {
        if (k.getInputDevice() == null || k.getKeyCode() < 0) return 0;
        return k.getInputDevice() == net.minecraft.client.input.InputDevice.mouse ? k.getKeyCode() - 100 : k.getKeyCode();
    }
}
