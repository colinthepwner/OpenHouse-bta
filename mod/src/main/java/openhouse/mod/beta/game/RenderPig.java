package openhouse.mod.beta.game;

import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.animal.MobPig;

public class RenderPig extends RenderLiving {
    public RenderPig(ModelBase m, ModelBase saddle, float shadow) { super(m, shadow); setRenderPassModel(saddle); }
    public boolean renderSaddledPig(MobPig p, int pass, float pt) {
        loadTexture("/mob/saddle.png");
        return pass == 0 && p.getSaddled();
    }
    @Override public boolean shouldRenderPass(Mob e, int pass, float pt) { return e instanceof MobPig && renderSaddledPig((MobPig) e, pass, pt); }
}
