package openhouse.mod.beta.game;

import net.minecraft.core.world.World;

public class EntitySlimeFX extends EntityFX {
    public final net.minecraft.core.item.Item item;
    public EntitySlimeFX(World w, double x, double y, double z, net.minecraft.core.item.Item i) {
        super(w, x, y, z, 0, 0, 0);
        item = i;
        particleTextureIndex = openhouse.mod.beta.SItem.getIconFromDamage(i, 0);
        particleGravity = Block.blockSnow.blockParticleGravity;
        particleScale /= 2f;
    }
    @Override public int getFXLayer() { return 2; }
    @Override public void renderParticle(Tessellator t, float pt, float rx, float rxz, float rz, float ryz, float rxy) { crumb(t, pt, rx, rxz, rz, ryz, rxy); }
    @Override String kind() { return "item"; }
    @Override int kind_data() { return item.id; }
}
