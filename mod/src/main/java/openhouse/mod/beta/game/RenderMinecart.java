package openhouse.mod.beta.game;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.vehicle.EntityMinecart;
import openhouse.mod.beta.client.GL11;

public class RenderMinecart extends Render {
    public ModelBase modelMinecart = new ModelMinecart();
    public RenderMinecart() { shadowSize = 0.5f; }
    public void method_1908(EntityMinecart c, double x, double y, double z, float yaw, float pt) {
        GL11.glPushMatrix();
        double px = c.xo + (c.x - c.xo) * pt, py = c.yo + (c.y - c.yo) * pt, pz = c.zo + (c.z - c.zo) * pt;
        float tilt = c.xRotO + (c.xRot - c.xRotO) * pt;
        org.joml.Vector3dc at = c.getPos(px, py, pz);
        if (at != null) {
            org.joml.Vector3d m = new org.joml.Vector3d(at), a = m, b = m;
            org.joml.Vector3dc v = c.getPosOffs(px, py, pz, 0.3);
            if (v != null) a = new org.joml.Vector3d(v);
            v = c.getPosOffs(px, py, pz, -0.3);
            if (v != null) b = new org.joml.Vector3d(v);
            x += m.x - px; y += (a.y + b.y) / 2 - py; z += m.z - pz;
            org.joml.Vector3d d = new org.joml.Vector3d(b).sub(a);
            if (d.length() != 0) { d.normalize(); yaw = (float) Math.toDegrees(Math.atan2(d.z, d.x)); tilt = (float) (Math.atan(d.y) * 73); }
        }
        GL11.glTranslatef((float) x, (float) y, (float) z);
        GL11.glRotatef(180f - yaw, 0f, 1f, 0f);
        GL11.glRotatef(-tilt, 0f, 0f, 1f);
        float t = c.timeSinceHit - pt, h = Math.max(0f, c.currentDamage - pt);
        if (t > 0) GL11.glRotatef(MathHelper.sin(t) * t * h / 10f * c.hurtDirection, 1f, 0f, 0f);
        if (c.getType() != 0) {
            loadTexture("/terrain.png");
            GL11.glPushMatrix();
            GL11.glScalef(0.75f, 0.75f, 0.75f);
            GL11.glTranslatef(0f, 0.3125f, 0f);
            GL11.glRotatef(90f, 0f, 1f, 0f);
            new RenderBlocks().renderBlockOnInventory(c.getType() == 1 ? Block.chest : Block.stoneOvenIdle, 0, openhouse.mod.beta.SEntity.getEntityBrightness(c, pt));
            GL11.glPopMatrix();
        }
        loadTexture("/item/cart.png");
        GL11.glScalef(-1f, -1f, 1f);
        modelMinecart.render(0f, 0f, -0.1f, 0f, 0f, 0.0625f);
        GL11.glPopMatrix();
    }
    @Override public void doRender(Entity e, double x, double y, double z, float yaw, float pt) { if (e instanceof EntityMinecart) method_1908((EntityMinecart) e, x, y, z, yaw, pt); }
}
