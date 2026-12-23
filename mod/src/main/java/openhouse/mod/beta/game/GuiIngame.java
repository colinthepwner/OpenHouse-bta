package openhouse.mod.beta.game;

import openhouse.mod.beta.Beta;
import openhouse.mod.beta.Guis;
import openhouse.mod.beta.client.ClientGuis;

import java.util.ArrayList;
import java.util.List;

public class GuiIngame extends Gui {
    public static RenderItem itemRenderer = new RenderItem();
    public List<ChatLine> chatMessageList = new ArrayList<>();
    public java.util.Random rand = new java.util.Random();
    public Minecraft mc;
    public String field_2541 = null;
    public int updateCounter = 0;
    public String recordPlaying = "";
    public int recordPlayingUpFor = 0;
    public boolean field_2551 = false;
    public float damageGuiPartialTime;
    public float prevVignetteBrightness = 1.0F;

    public GuiIngame(Minecraft mc) { this.mc = mc; }

    public static GuiIngame of(net.minecraft.client.gui.hud.HudIngame h) { Minecraft m = (Minecraft) openhouse.mod.beta.jar.JarRun.mc(h); return m == null ? null : m.field_2820; }
    public void renderGameOverlay(float pt, boolean screen, int x, int y) { }
    public void updateTick() { updateCounter++; }
    public void clearChatMessages() { chatMessageList.clear(); if (!Beta.server()) ClientGuis.chat_clear(); }

    private static boolean twice() {
        net.minecraft.core.world.World w = Beta.server() || Minecraft.theMinecraft == null ? null : Minecraft.theMinecraft.field_2806 == null ? null : Minecraft.theMinecraft.field_2806.world;
        if (w == null || !w.isClientSide) return false;
        return StackWalker.getInstance().walk(f -> f.anyMatch(x -> x.getClassName().startsWith("net.minecraft.client.player.controller.") || x.getMethodName().equals("tick") && (x.getClassName().startsWith(Beta.GAME + "Entity") || x.getClassName().startsWith(Beta.GAME + "TileEntity"))));
    }
    public void addChatMessage(String s) {
        if (Item.ECHO.get() > 0 || twice()) return;
        chatMessageList.add(0, new ChatLine(s));
        while (chatMessageList.size() > 50) chatMessageList.remove(50);
        if (Beta.server()) Guis.say(mc.field_2806, s); else ClientGuis.chat(s);
    }
    public void setRecordPlayingMessage(String s) { recordPlaying = "Now playing: " + s; if (!Beta.server()) ClientGuis.playing(s); }
    public void addChatMessageTranslate(String k) { addChatMessage(StringTranslate.getInstance().translateKey(k)); }
}
