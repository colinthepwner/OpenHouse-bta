package openhouse.mod.beta.game;

import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.monster.MobCreeper;
import openhouse.mod.beta.client.GL11;

public class RenderCreeper extends RenderLiving {
    public ModelBase field_1685 = new ModelCreeper(2f);
    public RenderCreeper() { super(new ModelCreeper(), 0.5f); }
    public void updateCreeperScale(MobCreeper c, float pt) {
        float f = c.getSwelling(pt), w = 1f + MathHelper.sin(f * 100f) * f * 0.01f;
        f = Math.max(0f, Math.min(f, 1f));
        f *= f; f *= f;
        GL11.glScalef((1f + f * 0.4f) * w, (1f + f * 0.1f) / w, (1f + f * 0.4f) * w);
    }
    public int updateCreeperColorMultiplier(MobCreeper c, float bright, float pt) {
        float f = c.getSwelling(pt);
        if ((int) (f * 10f) % 2 == 0) return 0;
        return Math.max(0, Math.min(255, (int) (f * 0.2f * 255f))) << 24 | 0xFFFFFF;
    }
    public boolean method_1407(MobCreeper c, int pass, float pt) {
        if (!c.getPowered() || pass != 1 && pass != 2) return false;
        GL11.glMatrixMode(5890);
        GL11.glLoadIdentity();
        if (pass == 1) {
            loadTexture("/armor/power.png");
            float f = (c.tickCount + pt) * 0.01f;
            GL11.glTranslatef(f, f, 0f);
            setRenderPassModel(field_1685);
        }
        GL11.glMatrixMode(5888);
        if (pass == 2) { GL11.glEnable(2896); GL11.glDisable(3042); return false; }
        GL11.glEnable(3042);
        GL11.glColor4f(0.5f, 0.5f, 0.5f, 1f);
        GL11.glDisable(2896);
        GL11.glBlendFunc(1, 1);
        return true;
    }
    public boolean method_1408(MobCreeper c, int pass, float pt) { return false; }
    @Override public void preRenderCallback(Mob e, float pt) { if (e instanceof MobCreeper) updateCreeperScale((MobCreeper) e, pt); }
    @Override public int getColorMultiplier(Mob e, float b, float pt) { return e instanceof MobCreeper ? updateCreeperColorMultiplier((MobCreeper) e, b, pt) : 0; }
    @Override public boolean shouldRenderPass(Mob e, int pass, float pt) { return e instanceof MobCreeper && method_1407((MobCreeper) e, pass, pt); }
    @Override public boolean method_819(Mob e, int pass, float pt) { return e instanceof MobCreeper && method_1408((MobCreeper) e, pass, pt); }
}
