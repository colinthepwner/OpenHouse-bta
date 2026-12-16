package openhouse.mod.beta.game;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.util.phys.Vec3;
import net.minecraft.core.world.World;
import openhouse.mod.beta.SEntity;
import openhouse.mod.beta.SVec3;
import openhouse.mod.beta.SWorld;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class Explosion {
    public boolean isFlaming;
    public final Random ExplosionRNG = new Random();
    public final World worldObj;
    public double explosionX, explosionY, explosionZ;
    public Entity exploder;
    public float explosionSize;
    public Set<Object> destroyedBlockPositions = new HashSet<>();

    public Explosion(World w, Entity e, double x, double y, double z, float size) {
        worldObj = w; exploder = e; explosionSize = size; explosionX = x; explosionY = y; explosionZ = z;
    }

    public void doExplosionA() {
        if (worldObj.isClientSide) return;
        float was = explosionSize;
        for (int i = 0; i < 16; i++) for (int j = 0; j < 16; j++) for (int k = 0; k < 16; k++) {
            if (i != 0 && i != 15 && j != 0 && j != 15 && k != 0 && k != 15) continue;
            double dx = i / 15.0F * 2.0F - 1.0F, dy = j / 15.0F * 2.0F - 1.0F, dz = k / 15.0F * 2.0F - 1.0F;
            double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
            dx /= len; dy /= len; dz /= len;
            float left = explosionSize * (0.7F + worldObj.rand.nextFloat() * 0.6F);
            double x = explosionX, y = explosionY, z = explosionZ;
            for (float step = 0.3F; left > 0.0F; left -= step * 0.75F) {
                int bx = MathHelper.floor_double(x), by = MathHelper.floor_double(y), bz = MathHelper.floor_double(z);
                int id = SWorld.getBlockId(worldObj, bx, by, bz);
                if (id > 0 && Block.blocksList[id] != null) left -= (Block.blocksList[id].getExplosionResistance(exploder) + 0.3F) * step;
                if (left > 0.0F) destroyedBlockPositions.add(new ChunkPosition(bx, by, bz));
                x += dx * step; y += dy * step; z += dz * step;
            }
        }
        explosionSize *= 2.0F;
        double r = explosionSize + 1.0;
        List<Entity> near = SWorld.getEntitiesWithinAABBExcludingEntity(worldObj, exploder, net.minecraft.core.util.phys.AABB.getPermanentBB(
            Math.floor(explosionX - r), Math.floor(explosionY - r), Math.floor(explosionZ - r), Math.floor(explosionX + r), Math.floor(explosionY + r), Math.floor(explosionZ + r)));
        Vec3 at = SVec3.make(explosionX, explosionY, explosionZ);
        for (Entity e : near) {
            double far = e.distanceTo(explosionX, explosionY, explosionZ) / explosionSize;
            if (far > 1.0) continue;
            double dx = e.x - explosionX, dy = e.y - explosionY, dz = e.z - explosionZ;
            double len = Math.max(MathHelper.sqrt_double(dx * dx + dy * dy + dz * dz), 1.0E-4);
            double hit = (1.0 - far) * SWorld.method_163(worldObj, at, SEntity.get_boundingBox(e));
            e.hurt(exploder, (int) ((hit * hit + hit) / 2.0 * 8.0 * explosionSize + 1.0), net.minecraft.core.util.helper.DamageType.BLAST);
            e.xd += dx / len * hit; e.yd += dy / len * hit; e.zd += dz / len * hit;
        }
        explosionSize = was;
        if (!isFlaming) return;
        for (Object o : new ArrayList<>(destroyedBlockPositions)) {
            ChunkPosition p = (ChunkPosition) o;
            if (SWorld.getBlockId(worldObj, p.x, p.y, p.z) == 0 && Block.opaqueCubeLookup[SWorld.getBlockId(worldObj, p.x, p.y - 1, p.z)] && ExplosionRNG.nextInt(3) == 0)
                SWorld.setBlockWithNotify(worldObj, p.x, p.y, p.z, Block.fire.blockID);
        }
    }

    public void doExplosionB(boolean smoke) {
        if (worldObj.isClientSide) return;
        Random r = worldObj.rand;

        boolean told = SWorld.tell_blast(this, worldObj);
        SWorld.playSoundEffect(worldObj, explosionX, explosionY, explosionZ, "random.explode", 4.0F, (1.0F + (r.nextFloat() - r.nextFloat()) * 0.2F) * 0.7F);
        for (Object o : new ArrayList<>(destroyedBlockPositions)) {
            ChunkPosition p = (ChunkPosition) o;
            int id = SWorld.getBlockId(worldObj, p.x, p.y, p.z);
            if (smoke && !told) {
                double x = p.x + r.nextFloat(), y = p.y + r.nextFloat(), z = p.z + r.nextFloat();
                double dx = x - explosionX, dy = y - explosionY, dz = z - explosionZ;
                double len = MathHelper.sqrt_double(dx * dx + dy * dy + dz * dz);
                double v = 0.5 / (len / explosionSize + 0.1) * (r.nextFloat() * r.nextFloat() + 0.3F) / len;
                dx *= v; dy *= v; dz *= v;
                SWorld.spawnParticle(worldObj, "explode", (x + explosionX) / 2.0, (y + explosionY) / 2.0, (z + explosionZ) / 2.0, dx, dy, dz);
                SWorld.spawnParticle(worldObj, "smoke", x, y, z, dx, dy, dz);
            }
            if (id <= 0 || Block.blocksList[id] == null) continue;
            Block.blocksList[id].dropBlockAsItemWithChance(worldObj, p.x, p.y, p.z, SWorld.getBlockMetadata(worldObj, p.x, p.y, p.z), 0.3F);
            SWorld.setBlockWithNotify(worldObj, p.x, p.y, p.z, 0);
            Block.blocksList[id].onBlockDestroyedByExplosion(worldObj, p.x, p.y, p.z);
        }
    }
}
