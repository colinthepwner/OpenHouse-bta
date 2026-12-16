package openhouse.mod.beta.game;

import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.monster.MobSlime;
import openhouse.mod.beta.client.GL11;

public class RenderSlime extends RenderLiving {
    public ModelBase scaleAmount;
    public RenderSlime(ModelBase m, ModelBase outer, float shadow) { super(m, shadow); scaleAmount = outer; }
    public boolean renderSlimePassModel(MobSlime s, int pass, float pt) {
        if (pass == 1) { GL11.glDisable(3042); GL11.glColor4f(1f, 1f, 1f, 1f); }
        if (pass != 0) return false;
        setRenderPassModel(scaleAmount);
        GL11.glEnable(3042);
        GL11.glBlendFunc(770, 771);
        return true;
    }
    public void scaleSlime(MobSlime s, float pt) {
        int n = s.getSlimeSize();
        float f = 1f / (lerp(s.oSquish, s.squish, pt) / (n * 0.5f + 1f) + 1f);
        GL11.glScalef(f * n, 1f / f * n, f * n);
    }
    @Override public void preRenderCallback(Mob e, float pt) { if (e instanceof MobSlime) scaleSlime((MobSlime) e, pt); }
    @Override public boolean shouldRenderPass(Mob e, int pass, float pt) { return e instanceof MobSlime && renderSlimePassModel((MobSlime) e, pass, pt); }
}
