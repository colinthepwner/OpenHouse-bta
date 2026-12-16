package openhouse.mod.beta.game;

import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.monster.MobGiant;
import openhouse.mod.beta.client.GL11;

public class RenderGiantZombie extends RenderLiving {
    public float scale;
    public RenderGiantZombie(ModelBase m, float shadow, float scale) { super(m, shadow * scale); this.scale = scale; }
    public void preRenderScale(MobGiant g, float pt) { GL11.glScalef(scale, scale, scale); }
    @Override public void preRenderCallback(Mob e, float pt) { if (e instanceof MobGiant) preRenderScale((MobGiant) e, pt); }
}
