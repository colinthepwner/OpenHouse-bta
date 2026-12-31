package openhouse.mod.beta.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Screen;
import net.minecraft.client.gui.ScreenCreateWorld;
import net.minecraft.client.gui.ScreenGameOver;
import net.minecraft.client.gui.ScreenMainMenu;
import net.minecraft.client.gui.ScreenPause;
import net.minecraft.client.gui.ScreenSelectWorld;
import net.minecraft.client.gui.ScreenStats;
import net.minecraft.client.gui.achievements.ScreenAchievements;
import net.minecraft.client.gui.chat.ScreenChat;
import net.minecraft.client.gui.container.ScreenContainer;
import net.minecraft.client.gui.container.ScreenContainerAbstract;
import net.minecraft.client.gui.container.ScreenCrafting;
import net.minecraft.client.gui.container.ScreenDispenser;
import net.minecraft.client.gui.container.ScreenFurnace;
import net.minecraft.client.gui.container.ScreenInventory;
import net.minecraft.client.gui.options.ScreenOptions;
import net.minecraft.client.gui.options.data.OptionsPages;
import net.minecraft.client.gui.server.ScreenSelectServer;
import net.minecraft.core.block.entity.TileEntityDispenser;
import net.minecraft.core.block.entity.TileEntityFurnace;
import net.minecraft.core.player.inventory.container.ContainerInventory;
import openhouse.mod.beta.STileEntity;
import openhouse.mod.beta.game.*;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public final class Views {
    private Views() { }

    static final Map<Screen, java.lang.ref.WeakReference<GuiScreen>> SEEN = new WeakHashMap<>();
    static GuiScreen twin(Screen s) { java.lang.ref.WeakReference<GuiScreen> r = SEEN.get(s); return r == null ? null : r.get(); }
    public static GuiScreen of(Screen s) {
        if (s == null) return null;
        if (s instanceof Beta_) return ((Beta_) s).beta_gui();
        GuiScreen g = twin(s);
        if (g == null) { SEEN.put(s, new java.lang.ref.WeakReference<>(g = make(s))); g.bta = s; }
        if (g.width != s.width || g.height != s.height || g.mc == null) {
            extra(g, s.width, s.height);
            g.mc = openhouse.mod.beta.game.Minecraft.theMinecraft;
            g.fontRenderer = g.mc.field_2815;
            g.width = s.width;
            g.height = s.height;
        }
        if (s instanceof ScreenContainerAbstract && g instanceof GuiContainer) {
            ScreenContainerAbstract c = (ScreenContainerAbstract) s;
            GuiContainer gc = (GuiContainer) g;
            gc.inventorySlots = c.inventorySlots; gc.xSize = c.xSize; gc.ySize = c.ySize;
        }
        return g;
    }

    static final class Other extends GuiContainer {
        Other(ScreenContainerAbstract s) { super(s.inventorySlots); }
        @Override public void drawGuiContainerBackgroundLayer(float pt) { }
    }
    static GuiScreen make(Screen s) {
        net.minecraft.client.entity.player.PlayerLocal p = Minecraft.getMinecraft().thePlayer;
        try {
            if (p != null && s instanceof ScreenContainerAbstract) {
                net.minecraft.core.player.inventory.container.Container c = ((ScreenContainerAbstract) s).inventorySlots.slots.isEmpty() ? null : ((ScreenContainerAbstract) s).inventorySlots.slots.get(0).getContainer();
                ContainerInventory i = p.inventory;
                if (s instanceof ScreenInventory) return new GuiInventory(p);
                if (s instanceof ScreenCrafting) return new GuiCrafting(i, p.world, 0, 0, 0);
                if (s instanceof ScreenFurnace && c instanceof TileEntityFurnace) return new GuiFurnace(i, (TileEntityFurnace) c);
                if (s instanceof ScreenDispenser && c instanceof TileEntityDispenser) return new GuiDispenser(i, (TileEntityDispenser) c);
                if (s instanceof ScreenContainer && c != null) return new GuiChest(STileEntity.as_inv(i), STileEntity.as_inv(c));
                return new Other((ScreenContainerAbstract) s);
            }
        } catch (RuntimeException e) { return new Other((ScreenContainerAbstract) s); }
        if (s instanceof ScreenMainMenu) return new GuiMainMenu();
        if (s instanceof ScreenPause) return new GuiIngameMenu();
        if (s instanceof ScreenChat) return new GuiChat();
        if (s instanceof ScreenGameOver) return new GuiGameOver();
        if (s instanceof ScreenOptions) return new GuiOptions(null, openhouse.mod.beta.game.Minecraft.theMinecraft.field_2824);
        if (s instanceof ScreenSelectWorld) return new GuiSelectWorld(null);
        if (s instanceof ScreenSelectServer) return new GuiMultiplayer(null);
        return new GuiScreen();
    }

    static Screen bta(GuiScreen g) {
        Class<?> c = g.getClass();
        Minecraft mc = Minecraft.getMinecraft();
        GuiScreen of = PATCH.get(g);
        if (of != null) return bta(of);
        if (!c.getName().startsWith("openhouse.")) return null;
        if (g.bta != null) return (Screen) g.bta;
        Screen at = mc.currentScreen;
        if (c == GuiInventory.class && mc.thePlayer != null) return new ScreenInventory(mc.thePlayer);
        if (c == GuiMainMenu.class) return new ScreenMainMenu();
        if (c == GuiIngameMenu.class) return new ScreenPause();
        if (c == GuiChat.class) return new ScreenChat();
        if (c == GuiGameOver.class) return new ScreenGameOver();
        if (c == GuiSelectWorld.class) return new ScreenSelectWorld(at);
        if (c == GuiCreateWorld.class) return new ScreenCreateWorld(at);
        if (c == GuiMultiplayer.class) return new ScreenSelectServer(at);
        if (c == GuiOptions.class || c == GuiVideoSettings.class) return new ScreenOptions(at);
        if (c == GuiControls.class) return new ScreenOptions(at, OptionsPages.CONTROLS);
        if (c == GuiTexturePacks.class) return new ScreenOptions(at, OptionsPages.ASSET_PACKS);
        if (c == GuiAchievements.class) return new ScreenAchievements(at, mc.statsCounter);
        if (c == GuiStats.class) return new ScreenStats(at, mc.statsCounter);
        return null;
    }

    static Map<String, java.util.List<String>> theirs;
    static final Map<GuiScreen, GuiScreen> PATCH = new WeakHashMap<>();
    static final Map<GuiButton, GuiScreen> FROM = new WeakHashMap<>();
    static boolean vanilla(String k, int id) {
        switch (k) {
            case "GuiOptions": return id <= 101 || id == 200;
            case "GuiMainMenu": case "GuiSelectWorld": return id <= 9;
            case "GuiIngameMenu": case "GuiGameOver": case "GuiMultiplayer": return id <= 6;
            default: return true;
        }
    }
    static void extra(GuiScreen g, int w, int h) {
        if (theirs == null) {
            theirs = new java.util.HashMap<>();
            for (String id : openhouse.mod.beta.ml.Boot.ids()) try (java.io.InputStream in = Views.class.getResourceAsStream("/rubeb/" + id + "/screens.txt")) {
                if (in != null) for (String l : new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).split("\n")) {
                    String[] t = l.trim().split(" ");
                    if (t.length == 2) theirs.computeIfAbsent(t[0], k -> new java.util.ArrayList<>()).add(t[1]);
                }
            } catch (java.io.IOException ignored) { }
        }
        g.controlList.removeIf(b -> FROM.containsKey(b));
        if (FROM.size() > 40) { FROM.clear(); PATCH.clear(); }
        String k = g.getClass().getSimpleName();
        int y = h - 24;
        openhouse.mod.beta.game.Minecraft mc = openhouse.mod.beta.game.Minecraft.theMinecraft;
        GuiScreen up = mc.field_2816;
        List<String> l = theirs.getOrDefault(k, java.util.Collections.emptyList());
        if (l.isEmpty()) return;
        Thread was = ClientGuis.peek_on();
        for (String n : l) try {
            java.lang.reflect.Constructor<?> c = Class.forName(n).getConstructors()[0];
            Object[] a = new Object[c.getParameterCount()];
            for (int i = 0; i < a.length; i++) { Class<?> t = c.getParameterTypes()[i]; a[i] = t == GameSettings.class ? mc.field_2824 : t == int.class ? (Object) 0 : t == boolean.class ? (Object) false : null; }
            GuiScreen p = (GuiScreen) c.newInstance(a);
            p.setWorldAndResolution(mc, w, h);
            for (GuiButton b : p.controlList) {
                if (vanilla(k, b.id)) continue;
                b.width = Math.min(b.width, 120); b.xPosition = 4; b.yPosition = y;
                y -= 22;
                FROM.put(b, p); PATCH.put(p, g);
                g.controlList.add(b);
            }
        } catch (Throwable t) { openhouse.mod.beta.Beta.log_once(n + " didn't make: " + t); }
        finally { mc.field_2816 = up; }
        ClientGuis.peek_off(was);
    }

    public static void drawn(Screen s, int x, int y) {
        LowNote.draw(s);
        GuiScreen g = s instanceof Beta_ ? null : twin(s);
        if (g == null || g.controlList.isEmpty()) return;
        try { for (GuiButton b : new java.util.ArrayList<>(g.controlList)) b.drawButton(g.mc, x, y); }
        catch (Throwable t) { openhouse.mod.beta.Beta.log("a mod's button: " + t); g.controlList.clear(); }
    }
    public static boolean clicked(Screen s, int x, int y, int btn) {
        GuiScreen g = s instanceof Beta_ ? null : twin(s);
        if (g == null || btn != 0) return false;
        for (GuiButton b : new java.util.ArrayList<>(g.controlList)) if (b.mousePressed(g.mc, x, y)) {
            GuiScreen p = FROM.get(b);
            if (p != null) { ClientGuis.alone = true; try { p.actionPerformed(b); ClientGuis.taken(); } catch (Throwable t) { openhouse.mod.beta.Beta.log("a mod's button: " + t); t.printStackTrace(); } ClientGuis.alone = false; }
            return true;
        }
        return false;
    }
}
