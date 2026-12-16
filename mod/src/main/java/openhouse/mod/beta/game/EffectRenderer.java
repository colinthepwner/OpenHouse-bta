package openhouse.mod.beta.game;

import net.minecraft.core.world.World;
import openhouse.mod.beta.Beta;
import openhouse.mod.beta.SWorld;
import openhouse.mod.beta.client.GL11;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@SuppressWarnings({"rawtypes", "unchecked"})
public class EffectRenderer {
    public World worldObj;
    public List[] fxLayers = new List[4];
    public RenderEngine renderer;
    public Random rand = new Random();

    public EffectRenderer(World w, RenderEngine re) {
        worldObj = w; renderer = re;
        for (int i = 0; i < 4; i++) fxLayers[i] = new ArrayList();
    }

    public static boolean used;
    public void addEffect(EntityFX f) {
        if (f == null) return;
        used = true;
        if (Beta.server() || f.world != null && !f.world.isClientSide && f.world != world()) { tell(f); return; }
        List l = fxLayers[f.getFXLayer() & 3];
        synchronized (this) {
            if (l.size() >= 4000) l.remove(0);
            l.add(f);
        }
    }
    static World world() { return Minecraft.theMinecraft.field_2804; }

    static void tell(EntityFX f) {
        String k = f.kind();
        if (k == null || f.world == null) return;
        double a = f.vx, b = f.vy, c = f.vz;
        if (f instanceof EntityReddustFX) { float[] v = ((EntityReddustFX) f).rgb(); a = v[0]; b = v[1]; c = v[2]; }
        f.world.spawnParticle(k, f.x, f.y, f.z, a, b, c, f.kind_data(), true);
    }

    public synchronized void updateEffects() {
        for (List l : fxLayers) for (int i = 0; i < l.size(); i++) {
            EntityFX f = (EntityFX) l.get(i);
            try { f.onUpdate(); } catch (Throwable t) { f.removed = true; Beta.log_once("particle " + f.getClass().getName() + ": " + t); }
            if (f.removed) l.remove(i--);
        }
    }
    public boolean any() { for (List l : fxLayers) if (!l.isEmpty()) return true; return false; }

    static void look(double x, double y, double z) { EntityFX.interpPosX = x; EntityFX.interpPosY = y; EntityFX.interpPosZ = z; }
    public void renderParticles(net.minecraft.core.entity.Entity e, float pt) {
        look(e.xo + (e.x - e.xo) * pt, e.yo + (e.y - e.yo) * pt, e.zo + (e.z - e.zo) * pt);
        flat(e.yRot, e.xRot, pt);
    }
    public void method_327(net.minecraft.core.entity.Entity e, float pt) { self(pt); }

    public void flat_from(double x, double y, double z, float yaw, float pitch, float pt) { look(x, y, z); flat(yaw, pitch, pt); }
    public void self_from(double x, double y, double z, float pt) { look(x, y, z); self(pt); }

    synchronized void flat(float yaw, float pitch, float pt) {
        float a = yaw * (float) Math.PI / 180f, b = pitch * (float) Math.PI / 180f;
        float rx = MathHelper.cos(a), rz = MathHelper.sin(a), ryz = -rz * MathHelper.sin(b), rxy = rx * MathHelper.sin(b), rxz = MathHelper.cos(b);
        for (int i = 0; i < 3; i++) {
            if (fxLayers[i].isEmpty()) continue;
            GL11.glBindTexture(3553, renderer.getTexture(i == 0 ? "/particles.png" : i == 1 ? "/terrain.png" : "/gui/items.png"));
            Tessellator t = Tessellator.instance;
            t.startDrawingQuads();
            for (Object o : new ArrayList<>(fxLayers[i])) draw((EntityFX) o, t, pt, rx, rxz, rz, ryz, rxy);
            if (t.isDrawing) t.draw();
        }
    }
    synchronized void self(float pt) { for (Object o : new ArrayList<>(fxLayers[3])) draw((EntityFX) o, Tessellator.instance, pt, 0, 0, 0, 0, 0); }
    void draw(EntityFX f, Tessellator t, float pt, float rx, float rxz, float rz, float ryz, float rxy) {
        try { f.renderParticle(t, pt, rx, rxz, rz, ryz, rxy); }
        catch (Throwable e) { f.removed = true; Beta.log_once("particle " + f.getClass().getName() + ": " + e); }
    }

    public synchronized void clearEffects(World w) { worldObj = w; for (List l : fxLayers) l.clear(); }

    public void addBlockDestroyEffects(int x, int y, int z, int id, int meta) {
        Block b = id > 0 && id < Block.blocksList.length ? Block.blocksList[id] : null;
        World w = world();
        if (b == null || w == null) return;
        for (int i = 0; i < 64; i++) {
            double dx = ((i & 3) + 0.5) / 4, dy = ((i >> 2 & 3) + 0.5) / 4, dz = ((i >> 4) + 0.5) / 4;
            addEffect(new EntityDiggingFX(w, x + dx, y + dy, z + dz, dx - 0.5, dy - 0.5, dz - 0.5, b, rand.nextInt(6), meta).method_1856(x, y, z));
        }
    }
    public void addBlockHitEffects(int x, int y, int z, int side) {
        World w = world();
        int id = w == null ? 0 : SWorld.getBlockId(w, x, y, z);
        Block b = id > 0 && id < Block.blocksList.length ? Block.blocksList[id] : null;
        if (b == null) return;
        float f = 0.1f;
        double px = x + rand.nextDouble() * (b.maxX - b.minX - f * 2) + f + b.minX, py = y + rand.nextDouble() * (b.maxY - b.minY - f * 2) + f + b.minY, pz = z + rand.nextDouble() * (b.maxZ - b.minZ - f * 2) + f + b.minZ;
        switch (side) {
            case 0: py = y + b.minY - f; break;
            case 1: py = y + b.maxY + f; break;
            case 2: pz = z + b.minZ - f; break;
            case 3: pz = z + b.maxZ + f; break;
            case 4: px = x + b.minX - f; break;
            case 5: px = x + b.maxX + f; break;
        }
        addEffect(new EntityDiggingFX(w, px, py, pz, 0, 0, 0, b, side, SWorld.getBlockMetadata(w, x, y, z)).method_1856(x, y, z).method_2000(0.2f).method_2001(0.6f));
    }
    public String getStatistics() { return "" + (fxLayers[0].size() + fxLayers[1].size() + fxLayers[2].size()); }
}
