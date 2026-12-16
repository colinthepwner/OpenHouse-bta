package openhouse.mod.beta.game;

import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.world.World;
import openhouse.mod.beta.Light;
import openhouse.mod.beta.SEntity;

public class EntityFX extends Entity {
    public int particleTextureIndex;
    public float particleTextureJitterX, particleTextureJitterY;
    public int particleAge = 0, particleMaxAge = 0;
    public float particleScale, particleGravity, particleRed, particleGreen, particleBlue;
    public static double interpPosX, interpPosY, interpPosZ;
    public final double vx, vy, vz;

    public EntityFX(World w, double x, double y, double z, double vx, double vy, double vz) {
        super(w);
        this.vx = vx; this.vy = vy; this.vz = vz;
        setSize(0.2f, 0.2f);
        heightOffset = bbHeight / 2f;
        setPos(x, y, z);
        xo = x; yo = y; zo = z;
        particleRed = particleGreen = particleBlue = 1f;
        xd = vx + kick(0.4f);
        yd = vy + kick(0.4f);
        zd = vz + kick(0.4f);
        float f = (float) (Math.random() + Math.random() + 1) * 0.15f, l = MathHelper.sqrt_double(xd * xd + yd * yd + zd * zd);
        xd = xd / l * f * 0.4f;
        yd = yd / l * f * 0.4f + 0.1f;
        zd = zd / l * f * 0.4f;
        particleTextureJitterX = random.nextFloat() * 3f;
        particleTextureJitterY = random.nextFloat() * 3f;
        particleScale = (random.nextFloat() * 0.5f + 0.5f) * 2f;
        particleMaxAge = (int) (4f / (random.nextFloat() * 0.9f + 0.1f));
    }
    static double kick(float f) { return (float) (Math.random() * 2 - 1) * f; }

    public EntityFX method_2000(float f) { xd *= f; yd = (yd - 0.1f) * f + 0.1f; zd *= f; return this; }
    public EntityFX method_2001(float f) { setSize(0.2f * f, 0.2f * f); particleScale *= f; return this; }
    @Override public boolean canTriggerWalking() { return false; }
    @Override public void entityInit() { }

    void age() { xo = x; yo = y; zo = z; if (particleAge++ >= particleMaxAge) setEntityDead(); }
    void go(float drag, boolean stuck) {
        moveEntity(xd, yd, zd);
        if (stuck && y == yo) { xd *= 1.1; zd *= 1.1; }
        xd *= drag; yd *= drag; zd *= drag;
        if (onGround) { xd *= 0.7f; zd *= 0.7f; }
    }

    void puff() { particleTextureIndex = 7 - particleAge * 8 / Math.max(1, particleMaxAge); }
    static float ramp(float f) { return f < 0 ? 0 : Math.min(f, 1); }

    @Override public void onUpdate() {
        age();
        yd -= 0.04 * particleGravity;
        go(0.98f, false);
    }

    @Override public float getBrightness(float pt) { return getEntityBrightness(pt); }
    public float getEntityBrightness(float pt) { return SEntity.lit(this, calcBrightness(pt), pt); }

    float glow(float real, float g) {
        if (!Light.on() || Light.idx < 0) return real * (1f - g) + g;
        Light.idx = Light.idx & 0xF0 | Math.max(Light.idx & 15, Math.round(15 * ramp(g)));
        return Light.LIT;
    }

    public void renderParticle(Tessellator t, float pt, float rx, float rxz, float rz, float ryz, float rxy) {
        float u = particleTextureIndex % 16 / 16f, v = particleTextureIndex / 16 / 16f;
        board(t, pt, rx, rxz, rz, ryz, rxy, u + 0.0624375f, u, v, v + 0.0624375f);
    }

    void crumb(Tessellator t, float pt, float rx, float rxz, float rz, float ryz, float rxy) {
        float u = (particleTextureIndex % 16 + particleTextureJitterX / 4f) / 16f, v = (particleTextureIndex / 16 + particleTextureJitterY / 4f) / 16f;
        board(t, pt, rx, rxz, rz, ryz, rxy, u, u + 0.015609375f, v, v + 0.015609375f);
    }
    void board(Tessellator t, float pt, float rx, float rxz, float rz, float ryz, float rxy, double u0, double u1, double v0, double v1) {
        float s = 0.1f * particleScale;
        float px = (float) (xo + (x - xo) * pt - interpPosX), py = (float) (yo + (y - yo) * pt - interpPosY), pz = (float) (zo + (z - zo) * pt - interpPosZ);
        float b = getEntityBrightness(pt);
        t.setColorOpaque_F(particleRed * b, particleGreen * b, particleBlue * b);
        t.addVertexWithUV(px - rx * s - ryz * s, py - rxz * s, pz - rz * s - rxy * s, u0, v1);
        t.addVertexWithUV(px - rx * s + ryz * s, py + rxz * s, pz - rz * s + rxy * s, u0, v0);
        t.addVertexWithUV(px + rx * s + ryz * s, py + rxz * s, pz + rz * s + rxy * s, u1, v0);
        t.addVertexWithUV(px + rx * s - ryz * s, py - rxz * s, pz + rz * s - rxy * s, u1, v1);
    }

    public int getFXLayer() { return 0; }
    @Override public void writeEntityToNBT(CompoundTag t) { }
    @Override public void readEntityFromNBT(CompoundTag t) { }

    String kind() { return null; }
    int kind_data() { return 0; }
}
