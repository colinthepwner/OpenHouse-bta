package openhouse.mod.beta.game;

import com.mojang.nbt.tags.CompoundTag;
import java.util.Random;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.block.entity.TileEntityDispatcher;
import net.minecraft.core.entity.Mob;
import openhouse.mod.beta.SWorld;
import org.joml.primitives.AABBd;

public class TileEntityMobSpawner extends net.minecraft.core.block.entity.TileEntityMobSpawner implements openhouse.mod.beta.Tile {
    public boolean known;
    @Override public void tick() {
        if (!known) { known = true; openhouse.mod.beta.ml.ModLoader.known_tile(getClass()); }
        try { updateEntity(); } catch (Throwable t) { broke("updateEntity", t); }
        if (openhouse.mod.beta.Beta.server()) openhouse.mod.beta.mp.TileSync.ticked(this);
    }

    static void known() {
        if (TileEntityDispatcher.getIDFromClass(TileEntityMobSpawner.class) == null) TileEntityDispatcher.addMapping(TileEntityMobSpawner.class, net.minecraft.core.util.collection.NamespaceID.getPermanent("beta_game", "mob_spawner"));
    }
    @Override public void setMobId(String n) { super.setMobId(openhouse.mod.beta.STileEntity.mob_id(n)); }

    public void updateEntity() {
        if (worldObj.getBlockId(tilePos.x, tilePos.y, tilePos.z) == Blocks.MOBSPAWNER.id()) { super.tick(); return; }
        yaw2 = yaw;
        if (!anyPlayerInRange()) return;
        Random r = worldObj.rand;
        double x = tilePos.x + r.nextFloat(), y = tilePos.y + r.nextFloat(), z = tilePos.z + r.nextFloat();
        SWorld.spawnParticle(worldObj, "smoke", x, y, z, 0, 0, 0);
        SWorld.spawnParticle(worldObj, "flame", x, y, z, 0, 0, 0);
        for (yaw += 1000.0F / (delay + 200.0F); yaw > 360; yaw2 -= 360) yaw -= 360;
        if (worldObj.isClientSide || !worldObj.getDifficulty().canHostileMobsSpawn()) return;
        if (delay == -1) rest();
        if (delay > 0) { delay--; return; }
        for (int i = 0; i < 4; i++) {
            if (!(EntityList.createEntityInWorld(getMobId(), worldObj) instanceof Mob m)) return;
            AABBd near = new AABBd(tilePos.x - 8, tilePos.y - 4, tilePos.z - 8, tilePos.x + 9, tilePos.y + 5, tilePos.z + 9);
            if (worldObj.getEntitiesWithinAABB(m.getClass(), near).size() >= 6) { rest(); return; }
            m.moveTo(tilePos.x + (r.nextDouble() - r.nextDouble()) * 4, tilePos.y + r.nextInt(3) - 1, tilePos.z + (r.nextDouble() - r.nextDouble()) * 4, r.nextFloat() * 360, 0);
            if (!m.canSpawnHere()) continue;
            m.spawnInit();
            worldObj.entityJoinedWorld(m);
            m.spawnExplosionParticle();
            rest();
        }
    }
    private void rest() { delay = 200 + worldObj.rand.nextInt(600); }
    @Override public net.minecraft.core.net.packet.Packet getDescriptionPacket() { return openhouse.mod.beta.mp.TileSync.packet(this); }
    public void method_1072() { super.invalidate(); }
    public void method_1073() { super.validate(); }
    @Override public void invalidate() { openhouse.mod.beta.mp.TileSync.gone(this); try { method_1072(); } catch (Throwable t) { super.invalidate(); broke("invalidate", t); } }
    @Override public void validate() { try { method_1073(); } catch (Throwable t) { super.validate(); broke("validate", t); } }
    @Override public void readAdditionalData(CompoundTag t) {
        try { if (worldObj != null && worldObj.isClientSide) openhouse.mod.beta.mp.TileSync.again(this, t); else { beta_readFromNBT(t); openhouse.mod.beta.mp.TileSync.loaded(this); } } catch (Throwable e) { broke("readFromNBT", e); }
    }
    @Override public void writeAdditionalData(CompoundTag t) { try { beta_writeToNBT(t); } catch (Throwable e) { broke("writeToNBT", e); } }
    private void broke(String what, Throwable t) { openhouse.mod.beta.STileEntity.broke(this, what, t); }
    @Override public void beta_readFromNBT(CompoundTag t) { super.readAdditionalData(t); }
    @Override public void beta_writeToNBT(CompoundTag t) { super.writeAdditionalData(t); }
    @Override public void setChanged() { onInventoryChanged(); }
    public void onInventoryChanged() { super.setChanged(); }
    public int getBlockMetadata() { return openhouse.mod.beta.STileEntity.getBlockMetadata(this); }
    public Block getBlockType() { return openhouse.mod.beta.STileEntity.getBlockType(this); }
}
