package openhouse.mod.beta.game;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.projectile.ProjectileArrow;
import openhouse.mod.beta.client.GL11;

public class RenderArrow extends Render {
    public void renderArrow(ProjectileArrow a, double x, double y, double z, float yaw, float pt) {
        if (a.yRotO == 0f && a.xRotO == 0f) return;
        loadTexture("/item/arrows.png");
        GL11.glPushMatrix();
        GL11.glTranslatef((float) x, (float) y, (float) z);
        GL11.glRotatef(a.yRotO + (a.yRot - a.yRotO) * pt - 90f, 0f, 1f, 0f);
        GL11.glRotatef(a.xRotO + (a.xRot - a.xRotO) * pt, 0f, 0f, 1f);
        float f = a.shake - pt, s = 0.05625f;
        if (f > 0f) GL11.glRotatef(-MathHelper.sin(f * 3f) * f, 0f, 0f, 1f);
        GL11.glRotatef(45f, 1f, 0f, 0f);
        GL11.glScalef(s, s, s);
        GL11.glTranslatef(-4f, 0f, 0f);
        Tessellator t = Tessellator.instance;
        for (int i = 1; i >= -1; i -= 2) {
            GL11.glNormal3f(s * i, 0f, 0f);
            t.startDrawingQuads();
            t.addVertexWithUV(-7, -2 * i, -2, 0, 5 / 32.0);
            t.addVertexWithUV(-7, -2 * i, 2, 5 / 32.0, 5 / 32.0);
            t.addVertexWithUV(-7, 2 * i, 2, 5 / 32.0, 10 / 32.0);
            t.addVertexWithUV(-7, 2 * i, -2, 0, 10 / 32.0);
            t.draw();
        }
        for (int i = 0; i < 4; i++) {
            GL11.glRotatef(90f, 1f, 0f, 0f);
            GL11.glNormal3f(0f, 0f, s);
            t.startDrawingQuads();
            t.addVertexWithUV(-8, -2, 0, 0, 0);
            t.addVertexWithUV(8, -2, 0, 0.5, 0);
            t.addVertexWithUV(8, 2, 0, 0.5, 5 / 32.0);
            t.addVertexWithUV(-8, 2, 0, 0, 5 / 32.0);
            t.draw();
        }
        GL11.glPopMatrix();
    }
    @Override public void doRender(Entity e, double x, double y, double z, float yaw, float pt) { if (e instanceof ProjectileArrow) renderArrow((ProjectileArrow) e, x, y, z, yaw, pt); }
}
