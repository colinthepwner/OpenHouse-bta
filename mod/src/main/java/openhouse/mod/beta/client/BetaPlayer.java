package openhouse.mod.beta.client;

import net.minecraft.client.render.EntityRendererDispatcher;
import net.minecraft.client.render.entity.MobRendererPlayer;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.client.render.renderer.State;
import net.minecraft.client.render.tessellator.TessellatorGeneral;
import net.minecraft.core.entity.player.Player;
import openhouse.mod.beta.Beta;
import openhouse.mod.beta.game.Render;
import openhouse.mod.beta.game.ModelRenderer;
import openhouse.mod.beta.game.RenderPlayer;

final class BetaPlayer extends MobRendererPlayer {
    final Render r;
    final boolean hand;
    BetaPlayer(Render r) { this.r = r; hand = r instanceof RenderPlayer && Beta.overrides(r, RenderPlayer.class, "drawFirstPersonHand"); }

    @Override public void drawFirstPersonHand(TessellatorGeneral t, Player p, boolean left) {
        if (!hand) { super.drawFirstPersonHand(t, p, left); return; }
        Brush.renderer("the hand of ", r, () -> {
            GLRenderer.modelM4f().translate(0f, -8f, 0f).translate(0f, 16f, 0f).rotateX((float) -Math.PI).translate(0f, -16f, 0f).scale(16f, 16f, -16f);
            if (left) { GLRenderer.modelM4f().scale(-1f, 1f, 1f); GLRenderer.disableState(State.CULL_FACE); }
            GLRenderer.setColor4f(1f, 1f, 1f, 1f);
            ((RenderPlayer) r).skin(p);
            ((RenderPlayer) r).drawFirstPersonHand();
            ModelRenderer.square = false;
        });
    }
    @Override public void init(Class<? extends Player> c, EntityRendererDispatcher d) { super.init(c, d); r.init(c, d); }
    @Override public void render(TessellatorGeneral t, Player p, double x, double y, double z, float yaw, float pt) { r.render(t, p, x, openhouse.mod.beta.SEye.draw(p, y), z, yaw, pt); }
    @Override public void renderPreview(TessellatorGeneral t, Player p, double x, double y, double z, float yaw, float pt) { r.render(t, p, x, openhouse.mod.beta.SEye.draw(p, y), z, yaw, pt); }
}
