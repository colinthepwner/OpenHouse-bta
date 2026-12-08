package openhouse.mod;

import org.lwjgl.opengl.GL11;

final class Rube {
    private Rube() { }

    static final String NAME = "RUBE (Beta)";
    static final String LOGO = "/assets/openhouse/gui/rube.png";

    static final int W = 193, H = 83;

    static int width(int h) { return Math.round(h * (float) W / H); }

    static void logo(int cx, int y, int h) {
        int w = width(h), x = cx - w / 2;
        if (ScreenRoomCode.CORE) {
            try {
                net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
                if (mc == null || mc.currentScreen == null) return;
                net.minecraft.client.render.TextureManager tm = mc.textureManager;
                tm.bindTexture(tm.loadTexture(LOGO));
                mc.currentScreen.drawTexturedModalRect(x, y, 0, 0, w, h, 1.0 / w, 1.0 / h);
            } catch (Throwable ignored) { }
            return;
        }
        int id = ScreenRoomCode.tex(LOGO);
        if (id <= 0) return;
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, id);
        GL11.glColor4f(1f, 1f, 1f, 1f);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glTexCoord2f(0, 1); GL11.glVertex2f(x, y + h);
        GL11.glTexCoord2f(1, 1); GL11.glVertex2f(x + w, y + h);
        GL11.glTexCoord2f(1, 0); GL11.glVertex2f(x + w, y);
        GL11.glTexCoord2f(0, 0); GL11.glVertex2f(x, y);
        GL11.glEnd();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
    }
}
