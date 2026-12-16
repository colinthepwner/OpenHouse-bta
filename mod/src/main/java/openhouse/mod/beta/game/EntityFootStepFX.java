package openhouse.mod.beta.game;

import net.minecraft.core.world.World;
import openhouse.mod.beta.SWorld;
import openhouse.mod.beta.client.GL11;

public class EntityFootStepFX extends EntityFX {
    public int field_849 = 0, field_850 = 200;
    public RenderEngine field_851;
    public EntityFootStepFX(RenderEngine re, World w, double x, double y, double z) {
        super(w, x, y, z, 0, 0, 0);
        field_851 = re;
        xd = yd = zd = 0;
    }
    @Override public void renderParticle(Tessellator t, float pt, float rx, float rxz, float rz, float ryz, float rxy) {
        float f = (field_849 + pt) / field_850, a = Math.min(2f - f * f * 2f, 1f) * 0.2f, s = 0.125f;
        double px = x - interpPosX, py = y - interpPosY, pz = z - interpPosZ;
        float b = SWorld.getLightBrightness(world, MathHelper.floor_double(x), MathHelper.floor_double(y), MathHelper.floor_double(z));
        field_851.bindTexture(field_851.getTexture("/misc/footprint.png"));
        GL11.glDisable(2896);
        GL11.glEnable(3042);
        GL11.glBlendFunc(770, 771);
        t.startDrawingQuads();
        t.setColorRGBA_F(b, b, b, a);
        t.addVertexWithUV(px - s, py, pz + s, 0, 1);
        t.addVertexWithUV(px + s, py, pz + s, 1, 1);
        t.addVertexWithUV(px + s, py, pz - s, 1, 0);
        t.addVertexWithUV(px - s, py, pz - s, 0, 0);
        t.draw();
        GL11.glDisable(3042);
        GL11.glEnable(2896);
    }
    @Override public void onUpdate() { if (++field_849 == field_850) setEntityDead(); }
    @Override public int getFXLayer() { return 3; }
    @Override String kind() { return "footstep"; }
}
