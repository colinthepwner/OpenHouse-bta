package openhouse.mod.beta.game;

import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.animal.MobSheep;
import openhouse.mod.beta.client.GL11;

public class RenderSheep extends RenderLiving {

    public static final float[][] WOOL = { { 1f, 1f, 1f }, { 0.95f, 0.7f, 0.2f }, { 0.9f, 0.5f, 0.85f }, { 0.6f, 0.7f, 0.95f }, { 0.9f, 0.9f, 0.2f }, { 0.5f, 0.8f, 0.1f }, { 0.95f, 0.7f, 0.8f }, { 0.3f, 0.3f, 0.3f },
        { 0.6f, 0.6f, 0.6f }, { 0.3f, 0.6f, 0.7f }, { 0.7f, 0.4f, 0.9f }, { 0.2f, 0.4f, 0.8f }, { 0.5f, 0.4f, 0.3f }, { 0.4f, 0.5f, 0.2f }, { 0.8f, 0.3f, 0.3f }, { 0.1f, 0.1f, 0.1f } };
    public RenderSheep(ModelBase m, ModelBase wool, float shadow) { super(m, shadow); setRenderPassModel(wool); }
    public boolean setWoolColorAndRender(MobSheep s, int pass, float pt) {
        if (pass != 0 || s.getSheared()) return false;
        loadTexture("/mob/sheep_fur.png");
        float b = openhouse.mod.beta.SEntity.getEntityBrightness(s, pt);
        float[] c = WOOL[s.getFleeceColor().blockMeta & 15];
        GL11.glColor3f(b * c[0], b * c[1], b * c[2]);
        return true;
    }
    @Override public boolean shouldRenderPass(Mob e, int pass, float pt) { return e instanceof MobSheep && setWoolColorAndRender((MobSheep) e, pass, pt); }
}
