package openhouse.mod.beta.game;

import net.minecraft.core.world.World;

public class EntityDiggingFX extends EntityFX {
    public Block field_2383;
    public int field_2384 = 0;
    public final int meta;
    public EntityDiggingFX(World w, double x, double y, double z, double vx, double vy, double vz, Block b, int side, int meta) {
        super(w, x, y, z, vx, vy, vz);
        field_2383 = b; field_2384 = side; this.meta = meta;
        particleTextureIndex = b.getBlockTextureFromSideAndMetadata(0, meta);
        particleGravity = b.blockParticleGravity;
        particleRed = particleGreen = particleBlue = 0.6f;
        particleScale /= 2f;
    }
    public EntityDiggingFX method_1856(int x, int y, int z) {
        if (field_2383 == Block.grass) return this;
        int c = field_2383.colorMultiplier(world, x, y, z);
        particleRed *= (c >> 16 & 255) / 255f; particleGreen *= (c >> 8 & 255) / 255f; particleBlue *= (c & 255) / 255f;
        return this;
    }
    @Override public int getFXLayer() { return 1; }
    @Override public void renderParticle(Tessellator t, float pt, float rx, float rxz, float rz, float ryz, float rxy) { crumb(t, pt, rx, rxz, rz, ryz, rxy); }
    @Override String kind() { return "block"; }
    @Override int kind_data() {
        return net.minecraft.core.util.helper.BlockParticleHelper.encodeBlockData(openhouse.mod.beta.Beta.to_bta(field_2383.blockID, meta), openhouse.mod.beta.Beta.to_bta_meta(field_2383.blockID, meta), net.minecraft.core.util.helper.Side.fromId(field_2384));
    }
}
