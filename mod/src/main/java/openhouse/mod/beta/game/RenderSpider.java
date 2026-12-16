package openhouse.mod.beta.game;

import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.monster.MobSpider;
import openhouse.mod.beta.client.GL11;

public class RenderSpider extends RenderLiving {
    public RenderSpider() { super(new ModelSpider(), 1f); setRenderPassModel(new ModelSpider()); }
    public float setSpiderDeathMaxRotation(MobSpider s) { return 180f; }
    public boolean setSpiderEyeBrightness(MobSpider s, int pass, float pt) {
        if (pass != 0) return false;
        loadTexture("/mob/spider_eyes.png");
        GL11.glEnable(3042);
        GL11.glDisable(3008);
        GL11.glBlendFunc(770, 771);
        GL11.glColor4f(1f, 1f, 1f, (1f - s.getBrightness(1f)) * 0.5f);
        return true;
    }
    @Override public float getDeathMaxRotation(Mob e) { return e instanceof MobSpider ? setSpiderDeathMaxRotation((MobSpider) e) : super.getDeathMaxRotation(e); }
    @Override public boolean shouldRenderPass(Mob e, int pass, float pt) { return e instanceof MobSpider && setSpiderEyeBrightness((MobSpider) e, pass, pt); }
}
