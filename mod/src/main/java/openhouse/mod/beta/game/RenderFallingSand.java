package openhouse.mod.beta.game;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.EntityFallingBlock;
import openhouse.mod.beta.client.GL11;

public class RenderFallingSand extends Render {
    public RenderBlocks field_857 = new RenderBlocks();
    public RenderFallingSand() { shadowSize = 0.5f; }
    public void doRenderFallingSand(EntityFallingBlock f, double x, double y, double z, float yaw, float pt) {
        Block b = Block.blocksList[openhouse.mod.beta.Beta.to_beta(f.carriedBlock.blockId) & 255];
        if (b == null) return;
        GL11.glPushMatrix();
        GL11.glTranslatef((float) x, (float) y, (float) z);
        loadTexture("/terrain.png");
        GL11.glDisable(2896);
        field_857.renderBlockFallingSand(b, f.world, MathHelper.floor_double(f.x), MathHelper.floor_double(f.y), MathHelper.floor_double(f.z));
        GL11.glEnable(2896);
        GL11.glPopMatrix();
    }
    @Override public void doRender(Entity e, double x, double y, double z, float yaw, float pt) { if (e instanceof EntityFallingBlock) doRenderFallingSand((EntityFallingBlock) e, x, y, z, yaw, pt); }
}
