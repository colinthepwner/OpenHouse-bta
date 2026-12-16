package openhouse.mod.beta.game;

import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.monster.MobGhast;
import openhouse.mod.beta.client.GL11;

public class RenderGhast extends RenderLiving {
    public RenderGhast() { super(new ModelGhast(), 0.5f); }
    public void method_1812(MobGhast g, float pt) {
        float f = Math.max(0f, lerp(g.attackChargeO, g.attackCharge, pt) / 20f);
        f = 1f / (f * f * f * f * f * 2f + 1f);
        GL11.glScalef((8f + 1f / f) / 2f, (8f + f) / 2f, (8f + 1f / f) / 2f);
        GL11.glColor4f(1f, 1f, 1f, 1f);
    }
    @Override public void preRenderCallback(Mob e, float pt) { if (e instanceof MobGhast) method_1812((MobGhast) e, pt); }
}
