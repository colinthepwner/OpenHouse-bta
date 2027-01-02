package openhouse.mod.beta.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Screen;
import openhouse.mod.beta.Beta;
import openhouse.mod.beta.game.GuiScreen;

public interface Beta_ {
    GuiScreen beta_gui();

    static void run(Screen s, String what, Runnable r) {
        boolean was = ClientGuis.alone;
        ClientGuis.alone = !ClientGuis.mirrored();
        int deep = GL11.deep();
        try { r.run(); ClientGuis.taken(); }
        catch (Throwable t) {
            Beta.log("screen " + ((Beta_) s).beta_gui().getClass().getName() + " " + what + ": " + t);
            t.printStackTrace();
            Minecraft mc = Minecraft.getMinecraft();
            GL11.back_to(deep);
            if (mc.currentScreen != s || what.equals("close")) return;
            if (mc.thePlayer != null && s instanceof net.minecraft.client.gui.container.ScreenContainerAbstract) mc.thePlayer.closeScreen();
            else mc.displayScreen(null);
        }
        finally { ClientGuis.alone = was; }
    }
}
