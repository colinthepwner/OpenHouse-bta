package openhouse.mod.beta.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ItemElement;
import net.minecraft.client.render.Lighting;
import net.minecraft.client.render.renderer.BlendFactor;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.client.render.renderer.Shaders;
import net.minecraft.client.render.renderer.State;
import net.minecraft.client.render.tessellator.TessellatorGeneral;
import net.minecraft.core.player.inventory.slot.Slot;
import net.minecraft.core.sound.SoundCategory;
import openhouse.mod.beta.Pen;

public final class Draw extends Pen {
    static Minecraft mc() { return Minecraft.getMinecraft(); }
    static final Gui G = new Gui();
    static ItemElement el;

    @Override public void rect(int x0, int y0, int x1, int y1, int top, int bottom) {
        if (GL11.rec(() -> rect(x0, y0, x1, y1, top, bottom))) return;
        int l = Math.min(x0, x1), r = Math.max(x0, x1), u = Math.min(y0, y1), d = Math.max(y0, y1);
        GLRenderer.pushFrame();
        GLRenderer.setShader(Shaders.COLOR);
        GLRenderer.enableState(State.BLEND);
        GLRenderer.setBlendFunc(BlendFactor.SRC_ALPHA, BlendFactor.ONE_MINUS_SRC_ALPHA);
        GLRenderer.setColor1i(-1);
        TessellatorGeneral t = GLRenderer.getTessellator();
        t.startDrawingQuads();
        t.setColor1i(top);
        t.addVertex(r, u, 0);
        t.addVertex(l, u, 0);
        t.setColor1i(bottom);
        t.addVertex(l, d, 0);
        t.addVertex(r, d, 0);
        t.draw();
        GLRenderer.popFrame();
    }
    @Override public void modal(int x, int y, float z, int u, int v, int w, int h) {
        if (GL11.rec(() -> modal(x, y, z, u, v, w, h))) return;
        G.zLevel = z;
        G.drawTexturedModalRect(x, y, u, v, w, h);
    }
    @Override public void dirt(int x0, int y0, int x1, int y1, int scroll, int tint) {
        mc().textureManager.loadTexture("/assets/minecraft/textures/gui/background.png").bind();
        GLRenderer.setColor4f(1F, 1F, 1F, 1F);
        TessellatorGeneral t = GLRenderer.getTessellator();
        t.startDrawingQuads();
        t.setColorOpaque1i(tint);
        float v0 = (y0 + scroll) / 32F, v1 = (y1 + scroll) / 32F;
        t.addVertexWithUV(x0, y1, 0, x0 / 32F, v1);
        t.addVertexWithUV(x1, y1, 0, x1 / 32F, v1);
        t.addVertexWithUV(x1, y0, 0, x1 / 32F, v0);
        t.addVertexWithUV(x0, y0, 0, x0 / 32F, v0);
        t.draw();
    }
    @Override public void text(String s, int x, int y, int c, boolean shadow) {
        if (s.isEmpty() || GL11.rec(() -> text(s, x, y, c, shadow))) return;
        int k = (c & 0xFC000000) == 0 ? c | 0xFF000000 : c;
        boolean lit = GLRenderer.globalGetLightEnabled();
        GLRenderer.globalSetLightEnabled(false);

        int sky = GLRenderer.getLightIndex() & 255;
        GLRenderer.setLightmapCoord1i(255);
        if (shadow) mc().font.render(s, x, y).setShadow().setColor(k).call();
        else mc().font.render(s, x, y).setColor(k).call();
        GLRenderer.setLightmapCoord1i(sky);
        GLRenderer.globalSetLightEnabled(lit);

        GLRenderer.setColor4f(1F, 1F, 1F, 1F);
    }
    @Override public int width(String s) { return mc().font.stringWidth(s); }

    static ItemElement el() { return el == null ? el = new ItemElement(mc()) : el; }
    @Override public void slot(Slot s) { el().render(s.getItemStack(), s.x, s.y, false, s); done(); }
    static void done() { Lighting.disable(); GLRenderer.setColor4f(1F, 1F, 1F, 1F); }
    @Override public void flat() { GLRenderer.disableState(State.DEPTH_TEST); Lighting.disable(); GLRenderer.setColor4f(1F, 1F, 1F, 1F); }
    @Override public void deep() { GLRenderer.enableState(State.DEPTH_TEST); }

    @Override public void me(int x, int y, int scale, float dx, float dy) {
        net.minecraft.client.entity.player.PlayerLocal p = mc().thePlayer;
        if (p == null) return;
        GLRenderer.pushFrame();
        GLRenderer.setShader(Shaders.WORLD);
        GLRenderer.getFogState().disable();
        GLRenderer.enableState(State.DEPTH_TEST);
        GLRenderer.modelM4f().translate(x, y, 50F).scale(-scale, scale, scale).rotateZ((float) Math.PI);
        float by = p.yBodyRot, byo = p.yBodyRotO, yr = p.yRot, yro = p.yRotO, xr = p.xRot, xro = p.xRotO;
        Lighting.enableLight();
        GLRenderer.setLightMapStrength(0F);
        GLRenderer.modelM4f().rotateX((float) Math.toRadians(-Math.atan(dy / 40F) * 20));
        p.yBodyRotO = p.yBodyRot = (float) Math.atan(dx / 40F) * 20F;
        p.yRotO = p.yRot = (float) Math.atan(dx / 40F) * 40F;
        p.xRotO = p.xRot = (float) -Math.atan(dy / 40F) * 20F;
        GLRenderer.modelM4f().translate(0F, p.heightOffset, 0F);
        net.minecraft.client.render.EntityRendererDispatcher d = net.minecraft.client.render.EntityRendererDispatcher.instance;
        d.viewLerpYaw = 180F;
        net.minecraft.client.render.entity.EntityRenderer.renderShadows = false;
        GLRenderer.globalGetNormalTransformMatrix().scale(1F, -1F, 1F);
        GLRenderer.setLightmapCoord2i(15, 15);
        d.renderEntityPreviewWithPosYaw(GLRenderer.getTessellator(), p, 0, 0, 0, 0F, 1F);
        net.minecraft.client.render.entity.EntityRenderer.renderShadows = true;
        p.yBodyRot = by; p.yBodyRotO = byo; p.yRot = yr; p.yRotO = yro; p.xRot = xr; p.xRotO = xro;
        GLRenderer.popFrame();
        done();
    }

    @Override public void sound(String s, float vol, float pitch) { mc().sndManager.playSound(s, SoundCategory.GUI_SOUNDS, vol, pitch); }
    @Override public void sound_at(String s, float x, float y, float z, float vol, float pitch) { mc().sndManager.playSoundAt(s, SoundCategory.WORLD_SOUNDS, x, y, z, vol, pitch); }
    @Override public void record(String s, float x, float y, float z) {
        if (s == null) mc().sndManager.stopMusic(); else mc().sndManager.playMusic(s, x, y, z, 1F, 1F);
    }
    @Override public String clipboard() {
        try { return net.minecraft.core.Global.accessor.readFromClipboard(); }
        catch (Exception e) { return null; }
    }
}
