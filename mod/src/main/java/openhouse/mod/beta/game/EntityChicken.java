package openhouse.mod.beta.game;

import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.entity.EntityLightning;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.util.helper.DamageType;
import net.minecraft.core.util.phys.AABB;
import net.minecraft.core.util.phys.Vec3;
import net.minecraft.core.world.World;
import net.minecraft.core.world.pos.TilePos;
import net.minecraft.core.world.pos.TilePosc;

public class EntityChicken extends net.minecraft.core.entity.animal.MobChicken implements openhouse.mod.beta.SEntity.Beta, net.minecraft.core.entity.ICollidable {
    public EntityChicken(World w) { super(w); }

    public DamageType beta_dmg;

    public openhouse.mod.beta.Mirror beta_mirror;
    @Override public openhouse.mod.beta.Mirror mirror() { return beta_mirror; }
    @Override public net.minecraft.core.world.data.SynchedEntityData getEntityData() { if (beta_mirror != null) beta_mirror.send(); return entityData; }
    public int beta_bad;
    @Override public void tick() {
        if (beta_mirror != null) beta_mirror.before();
        if (!world.isClientSide && noClip != super.hasNoPhysics()) super.setNoPhysics(noClip);
        net.minecraft.core.entity.Entity rid = passenger;

        boolean copy = beta_mirror != null && beta_mirror.copy(), was = removed;
        int hp = openhouse.mod.beta.SEntity.get_health(this);
        beta_ticked = false;
        try { if (copy && beta_bad >= 20) super.tick(); else { onUpdate(); beta_bad = 0; } }
        catch (Throwable t) {
            openhouse.mod.beta.SEntity.broke(this, t, ++beta_bad);
            if (copy && !beta_ticked) try { super.tick(); } catch (Throwable no) { }
        }
        if (copy && !was) openhouse.mod.beta.SEntity.not_yet(this, hp);
        if (rid != null) openhouse.mod.beta.Ride.after(this, rid);
        if (beta_mirror != null) beta_mirror.after();
    }
    public boolean beta_ticked;
    public void onUpdate() { beta_ticked = true; super.tick(); }
    @Override public void baseTick() { onEntityUpdate(); }
    public void onEntityUpdate() { super.baseTick(); }
    @Override public boolean hurt(net.minecraft.core.entity.Entity e, int n, DamageType t) {
        DamageType o = beta_dmg; beta_dmg = t;
        try { return attackEntityFrom(e, n); } finally { beta_dmg = o; }
    }
    public boolean attackEntityFrom(net.minecraft.core.entity.Entity e, int n) { return super.hurt(e, n, beta_dmg != null ? beta_dmg : DamageType.COMBAT); }
    @Override public void defineSynchedData() { super.defineSynchedData(); entityInit(); beta_mirror = openhouse.mod.beta.Mirror.on(this, entityData); }
    public void entityInit() { }
    @Override public void addAdditionalSaveData(CompoundTag t) {
        try { writeEntityToNBT(t); } catch (RuntimeException e) { openhouse.mod.beta.Beta.log_once(getClass().getSimpleName() + " save: " + e); }
    }
    public void writeEntityToNBT(CompoundTag t) { super.addAdditionalSaveData(t); }
    @Override public void readAdditionalSaveData(CompoundTag t) { readEntityFromNBT(t); }
    public void readEntityFromNBT(CompoundTag t) { super.readAdditionalSaveData(t); }
    @Override public boolean isPickable() { return canBeCollidedWith(); }
    public boolean canBeCollidedWith() { return super.isPickable(); }
    @Override public boolean isPushable() { return canBePushed(); }
    public boolean canBePushed() { return super.isPushable(); }
    @Override public void playerTouch(Player p) { onCollideWithPlayer(p); }
    public void onCollideWithPlayer(Player p) { super.playerTouch(p); }
    @Override public void push(net.minecraft.core.entity.Entity e) { applyEntityCollision(e); }
    public void applyEntityCollision(net.minecraft.core.entity.Entity e) { super.push(e); }
    @Override public void causeFallDamage(float d) { fall(d); }
    public void fall(float d) { super.causeFallDamage(d); }
    @Override public float getShadowHeightOffs() { return getShadowSize(); }
    public float getShadowSize() { return super.getShadowHeightOffs(); }
    @Override public boolean isAlive() { return isEntityAlive(); }
    public boolean isEntityAlive() { return super.isAlive(); }
    @Override public void rideTick() { updateRidden(); }
    public void updateRidden() { super.rideTick(); }
    @Override public void positionRider() { updateRiderPosition(); }
    public void updateRiderPosition() { super.positionRider(); }
    @Override public double getRidingHeight() { return getYOffset(); }
    public double getYOffset() { return super.getRidingHeight(); }
    @Override public double getRideHeight() { return getMountedYOffset(); }
    public double getMountedYOffset() { return super.getRideHeight(); }

    @Override public void remove() { setEntityDead(); if (!removed && world != null && world.isClientSide) super.remove(); }
    public void setEntityDead() { super.remove(); }
    @Override public void move(double x, double y, double z) { moveEntity(x, y, z); }
    public void moveEntity(double x, double y, double z) { super.move(x, y, z); }
    @Override public float getHeadHeight() { return getEyeHeight(); }
    public float getEyeHeight() { return super.getHeadHeight(); }
    @Override public void animateHurt() { performHurtAnimation(); }
    public void performHurtAnimation() { super.animateHurt(); }
    @Override public void handleEntityEvent(byte b, float f) { beta_event_f = f; handleHealthUpdate(b); }
    public float beta_event_f;
    public void handleHealthUpdate(byte b) { super.handleEntityEvent(b, beta_event_f); }
    @Override public void thunderHit(EntityLightning l) { onStruckByLightning(l); }
    public void onStruckByLightning(EntityLightning l) { super.thunderHit(l); }
    @Override public void killed(Mob m) { onKillEntity(m); }
    public void onKillEntity(Mob m) { super.killed(m); }
    @Override public void outOfWorld() { kill(); }
    public void kill() { super.outOfWorld(); }
    @Override public boolean isInWall() { return isEntityInsideOpaqueBlock(); }
    public boolean isEntityInsideOpaqueBlock() { return super.isInWall(); }
    @Override public boolean makeStepSound() { return canTriggerWalking(); }
    public boolean canTriggerWalking() { return super.makeStepSound(); }
    public boolean noClip;
    public String skinUrl, cloakUrl;
    @Override public boolean hasNoPhysics() { return noClip || super.hasNoPhysics(); }
    @Override public void setNoPhysics(boolean b) { noClip = b; super.setNoPhysics(b); }
    @Override public void setPos(double x, double y, double z) { setPosition(x, y, z); }
    public void setPosition(double x, double y, double z) { super.setPos(x, y, z); }
    @Override public void absMoveTo(double x, double y, double z, float a, float b) { setPositionAndRotation(x, y, z, a, b); }
    public void setPositionAndRotation(double x, double y, double z, float a, float b) { super.absMoveTo(x, y, z, a, b); }
    @Override public void moveTo(double x, double y, double z, float a, float b) { setLocationAndAngles(x, y, z, a, b); }
    public void setLocationAndAngles(double x, double y, double z, float a, float b) { super.moveTo(x, y, z, a, b); }
    @Override public void lerpTo(double x, double y, double z, float a, float b, int n) { setPositionAndRotation2(x, openhouse.mod.beta.SEntity.lift(this, x, y, z), z, a, b, n); }

    public void setPositionAndRotation2(double x, double y, double z, float a, float b, int n) {
        if (noClip) { setPos(x, y, z); setRot(a, b); } else super.lerpTo(x, y, z, a, b, n);
    }
    @Override public void lerpMotion(double x, double y, double z) { setVelocity(x, y, z); }
    public void setVelocity(double x, double y, double z) { super.lerpMotion(x, y, z); }
    @Override public void push(double x, double y, double z) { addVelocity(x, y, z); }
    public void addVelocity(double x, double y, double z) { super.push(x, y, z); }
    @Override public void saveWithoutId(CompoundTag t) { writeToNBT(t); }
    public void writeToNBT(CompoundTag t) { super.saveWithoutId(t); }
    @Override public void load(CompoundTag t) { readFromNBT(t); }
    public void readFromNBT(CompoundTag t) { super.load(t); }

    public boolean beta_still;
    @Override public boolean checkAndHandleWater(boolean push) {
        boolean o = beta_still; beta_still = !push;
        try { return handleWaterMovement(); } finally { beta_still = o; }
    }
    public boolean handleWaterMovement() { return super.checkAndHandleWater(!beta_still); }
    @Override public boolean isInLava() { return handleLavaMovement(); }
    public boolean handleLavaMovement() { return super.isInLava(); }
    @Override public boolean isOnFire() { return isBurning(); }
    public boolean isBurning() { return super.isOnFire(); }
    @Override public void burn(int n) { dealFireDamage(n); }
    public void dealFireDamage(int n) { super.burn(n); }
    @Override public void checkFallDamage(double d, boolean g) { updateFallState(d, g); }
    public void updateFallState(double d, boolean g) { super.checkFallDamage(d, g); }
    @Override public void resetPos() { preparePlayerToSpawn(); }
    public void preparePlayerToSpawn() { super.resetPos(); }
    @Override public float getPickRadius() { return getCollisionBorderSize(); }
    public float getCollisionBorderSize() { return super.getPickRadius(); }
    @Override public void awardKillScore(net.minecraft.core.entity.Entity e, int n) { addToPlayerScore(e, n); }
    public void addToPlayerScore(net.minecraft.core.entity.Entity e, int n) { super.awardKillScore(e, n); }
    public double beta_view = 1;
    @Override public boolean shouldRenderAtSqrDistance(double d, double v) { beta_view = v; return isInRangeToRenderDist(d); }
    public boolean isInRangeToRenderDist(double d) { return super.shouldRenderAtSqrDistance(d, beta_view); }
    @Override public boolean shouldRender(org.joml.Vector3dc c, double v) { beta_view = v; return isInRangeToRenderVec3D(openhouse.mod.beta.SVec3.make(c.x(), c.y(), c.z())); }
    public boolean isInRangeToRenderVec3D(Vec3 c) { return super.shouldRender(new org.joml.Vector3d(c.x, c.y, c.z), beta_view); }
    @Override public float getBrightness(float f) { return getEntityBrightness(f); }
    public float getEntityBrightness(float f) { return super.getBrightness(f); }

    @Override public byte getLightIndex(float f) {
        return getEntityBrightness(f) > super.getBrightness(f) + 0.01f ? net.minecraft.core.util.helper.LightIndexHelper.lightIndex2i(15, 15) : super.getLightIndex(f);
    }

    @Override public org.joml.primitives.AABBdc getCollisionAABB() { AABB b = getBoundingBox(); return b == null ? null : openhouse.mod.beta.SWorld.jbb(b); }
    public AABB getBoundingBox() { return openhouse.mod.beta.SWorld.bb(super.getCollisionAABB()); }
    @Override public boolean hasCollision() { return super.hasCollision() || getBoundingBox() != null; }

    @Override public AABB getCollisionBox(net.minecraft.core.entity.Entity e) { return null; }
    @Override public void moveRelative(float s, float f, float sp) { moveFlying(s, f, sp); }
    public void moveFlying(float s, float f, float sp) { super.moveRelative(s, f, sp); }

    public String texture;

    public int beta_max_hp = -1;
    @Override public void beta_max(int hp) { if (hp > beta_max_hp) beta_max_hp = hp; }
    @Override public int getMaxHealth() { return beta_max_hp > 0 ? beta_max_hp : super.getMaxHealth(); }
    @Override public void beta_tex(String s) { texture = s; }
    @Override public String beta_tex() { return texture; }
    @Override public String getEntityTexture() { return texture != null ? texture : super.getEntityTexture(); }
    @Override public void updateAI() { updatePlayerActionState(); }
    public void updatePlayerActionState() { super.updateAI(); }
    @Override public void damageEntity(int n, DamageType t) { DamageType o = beta_dmg; beta_dmg = t; try { damageEntity(n); } finally { beta_dmg = o; } }
    public void damageEntity(int n) { super.damageEntity(n, beta_dmg != null ? beta_dmg : DamageType.COMBAT); }
    @Override public int getAmbientSoundInterval() { return getTalkInterval(); }
    public int getTalkInterval() { return super.getAmbientSoundInterval(); }
    @Override public void dropDeathItems() { dropFewItems(); }

    public void dropFewItems() {
        int id = getDropItemId();
        if (id <= 0) { super.dropDeathItems(); return; }
        int n = random.nextInt(3);
        for (int i = 0; i < n; i++) openhouse.mod.beta.SEntity.dropItem(this, id, 1);
    }
    public int getDropItemId() { return 0; }
    @Override public boolean canClimb() { return isOnLadder(); }
    public boolean isOnLadder() { return super.canClimb(); }
    @Override public boolean canSpawnHere() { return getCanSpawnHere(); }
    public boolean getCanSpawnHere() { return super.canSpawnHere(); }
    @Override public void lookAt(net.minecraft.core.entity.Entity e, float a, float b) { faceEntity(e, a, b); }
    public void faceEntity(net.minecraft.core.entity.Entity e, float a, float b) { super.lookAt(e, a, b); }
    @Override public org.joml.Vector3dc getViewVector(float f) { return openhouse.mod.beta.SVec3.joml(getLook(f)); }
    public Vec3 getLook(float f) { return openhouse.mod.beta.SVec3.of(super.getViewVector(f)); }
    public Vec3 getLookVec() { return getLook(1f); }
    @Override public void beforeRemove() { onEntityDeath(); }
    public void onEntityDeath() { super.beforeRemove(); }
    @Override public void tryToDespawn() { method_920(); }
    public void method_920() { super.tryToDespawn(); }
    @Override public int getLookingTilt() { return method_941(); }
    public int method_941() { return super.getLookingTilt(); }

    @Override public int getMaxSpawnedInChunk() { return 4; }
    public net.minecraft.core.item.ItemStack getHeldItem() { return null; }

    @Override public float getBlockPathWeight(TilePosc p) { return getBlockPathWeight(p.x(), p.y(), p.z()); }
    public float getBlockPathWeight(int x, int y, int z) { return super.getBlockPathWeight(new TilePos(x, y, z)); }
    @Override public void roamRandomPath() { method_632(); }
    public void method_632() { super.roamRandomPath(); }

    @Override public void checkForPlayerHoldingItem() { }
}
