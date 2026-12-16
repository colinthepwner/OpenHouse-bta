package openhouse.mod.beta.ml;

import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.block.Block;
import net.minecraft.core.block.entity.TileEntityDispenser;
import net.minecraft.core.block.entity.TileEntityFurnace;
import net.minecraft.core.block.entity.TileEntitySign;
import net.minecraft.core.block.material.Material;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.enums.EnumSleepStatus;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.player.inventory.container.Container;
import net.minecraft.core.util.helper.DamageType;
import net.minecraft.core.world.pos.TilePosc;
import openhouse.mod.beta.STileEntity;
import openhouse.mod.beta.game.EnumStatus;
import openhouse.mod.beta.jar.JarRun;

public final class Papi {
    public interface Me {
        boolean papi$hurt(Entity by, int n, DamageType t);
        void papi$onDeath(Entity by);
        void papi$heal(int n);
        void papi$damageEntity(int n, DamageType t);
        void papi$causeFallDamage(float f);
        void papi$remove();
        void papi$setupScale();
        float papi$getHeadHeight();
        void papi$onLivingUpdate();
        void papi$addAdditionalSaveData(CompoundTag t);
        void papi$readAdditionalSaveData(CompoundTag t);
        int papi$getPlayerProtectionAmount();
        float papi$getCurrentPlayerStrVsBlock(Block<?> b);
        boolean papi$canHarvestBlock(Block<?> b);
        void papi$attackTargetEntityWithCurrentItem(Entity e);
        void papi$dropPlayerItem(ItemStack s);
        void papi$dropItem(ItemStack s, boolean far);
        void papi$dropCurrentItem(boolean all);
        EnumSleepStatus papi$sleepInBedAt(int x, int y, int z);
        String papi$getHurtSound();
        boolean papi$isInLava();
        boolean papi$checkAndHandleWater(boolean push);
        void papi$displayContainerScreen(Container c);
        void papi$displayWorkbenchScreen(TilePosc p);
        void papi$displayFurnaceScreen(TileEntityFurnace f);
        void papi$displayDispenserScreen(TileEntityDispenser d);
        void papi$displaySignEditorScreen(TileEntitySign s);
        void papi$tick();
        void papi$onUpdateEntity();
        void papi$respawnPlayer();
        void papi$closeScreen();
        void papi$sendChatMessage(String s);
        void papi$updateAI();
        boolean papi$wantSneak();
        void papi$move(double x, double y, double z);
        void papi$moveRelative(float a, float b, float c);
        void papi$moveEntityWithHeading(float a, float b);
        void papi$jump();
        boolean papi$canClimb();
        boolean papi$makeStepSound();
        boolean papi$isInWater();
        boolean papi$isUnderLiquid(Material m);
        float papi$calcBrightness(float f);
        double papi$distanceToSqr(double x, double y, double z);
        double papi$distanceToSqr(Entity e);
        boolean papi$checkAndPushInTile(double x, double y, double z);
        void papi$up_updateAI();
        void papi$up_onLivingUpdate();
        void papi$up_tick();
    }
    static Me me(Player p) { return (Me) p; }
    static boolean took(Player p, String what, java.util.function.Predicate<PlayerBase> f) { return PlayerAPI.took(p, what, f); }
    static openhouse.mod.beta.game.Block beta(Block<?> b) { return (openhouse.mod.beta.game.Block) JarRun.block(b); }

    public static void made(Player p) { PlayerAPI.made(p); }

    public static boolean hurt(Player p, Entity by, int n, DamageType t) { return !took(p, "attackEntityFrom", b -> b.attackEntityFrom(by, n)) && me(p).papi$hurt(by, n, t); }
    public static void onDeath(Player p, Entity by) { if (!took(p, "onDeath", b -> b.onDeath(by))) me(p).papi$onDeath(by); }
    public static void heal(Player p, int n) { if (!took(p, "heal", b -> b.heal(n))) me(p).papi$heal(n); }
    public static void damageEntity(Player p, int n, DamageType t) { if (!took(p, "damageEntity", b -> b.damageEntity(n))) me(p).papi$damageEntity(n, t); }
    public static void causeFallDamage(Player p, float f) { if (!took(p, "fall", b -> b.fall(f))) me(p).papi$causeFallDamage(f); }

    public static void remove(Player p) { if (openhouse.mod.beta.Beta.server() && p.getHealth() > 0 || !took(p, "setEntityDead", PlayerBase::setEntityDead)) me(p).papi$remove(); }
    public static void respawnPlayer(Player p) { if (!took(p, "respawn", PlayerBase::respawn)) me(p).papi$respawnPlayer(); }
    public static int getPlayerProtectionAmount(Player p) { return PlayerAPI.pass(p, "getPlayerArmorValue", me(p).papi$getPlayerProtectionAmount(), PlayerBase::getPlayerArmorValue); }
    public static void addAdditionalSaveData(Player p, CompoundTag t) { if (!took(p, "writeEntityToNBT", b -> b.writeEntityToNBT(t))) me(p).papi$addAdditionalSaveData(t); }
    public static void readAdditionalSaveData(Player p, CompoundTag t) { if (!took(p, "readEntityFromNBT", b -> b.readEntityFromNBT(t))) me(p).papi$readAdditionalSaveData(t); }

    public static void onLivingUpdate(Player p) { if (!took(p, "onLivingUpdate", PlayerBase::onLivingUpdate)) me(p).papi$onLivingUpdate(); }
    public static void tick(Player p) { tick(p, me(p)::papi$tick); }

    public static void onUpdateEntity(Player p) { tick(p, me(p)::papi$onUpdateEntity); }
    private static void tick(Player p, Runnable bta) {
        PlayerAPI.each(p, "beforeUpdate", PlayerBase::beforeUpdate);
        if (!took(p, "onUpdate", PlayerBase::onUpdate)) bta.run();
        PlayerAPI.each(p, "afterUpdate", PlayerBase::afterUpdate);
    }
    public static void updateAI(Player p) { if (!took(p, "updatePlayerActionState", PlayerBase::updatePlayerActionState)) me(p).papi$updateAI(); }

    public static float getCurrentPlayerStrVsBlock(Player p, Block<?> k) { return PlayerAPI.pass(p, "getCurrentPlayerStrVsBlock", me(p).papi$getCurrentPlayerStrVsBlock(k), (b, v) -> b.getCurrentPlayerStrVsBlock(beta(k), v)); }
    public static boolean canHarvestBlock(Player p, Block<?> k) { Boolean r = PlayerAPI.last(p, "canHarvestBlock", (b, v) -> b.canHarvestBlock(beta(k), v)); return r != null ? r : me(p).papi$canHarvestBlock(k); }
    public static void attackTargetEntityWithCurrentItem(Player p, Entity e) { if (!took(p, "attackTargetEntityWithCurrentItem", b -> b.attackTargetEntityWithCurrentItem(e))) me(p).papi$attackTargetEntityWithCurrentItem(e); }
    public static void dropPlayerItem(Player p, ItemStack s) { if (!took(p, "dropPlayerItem", b -> b.dropPlayerItem(s))) me(p).papi$dropPlayerItem(s); }
    public static void dropItem(Player p, ItemStack s, boolean far) { if (!took(p, "dropPlayerItemWithRandomChoice", b -> b.dropPlayerItemWithRandomChoice(s, far))) me(p).papi$dropItem(s, far); }
    public static void dropCurrentItem(Player p, boolean all) { if (!took(p, "dropCurrentItem", PlayerBase::dropCurrentItem)) me(p).papi$dropCurrentItem(all); }
    public static String getHurtSound(Player p) { String s = PlayerAPI.last(p, "getHurtSound", PlayerBase::getHurtSound); return s != null ? s : me(p).papi$getHurtSound(); }
    public static EnumSleepStatus sleepInBedAt(Player p, int x, int y, int z) {
        PlayerAPI.each(p, "beforeSleepInBedAt", b -> b.beforeSleepInBedAt(x, y, z));
        EnumStatus s = PlayerAPI.pass(p, "sleepInBedAt", null, (b, v) -> b.sleepInBedAt(x, y, z, v));
        return s != null ? (EnumSleepStatus) JarRun.bta(s) : me(p).papi$sleepInBedAt(x, y, z);
    }

    public static void displayContainerScreen(Player p, Container c) { if (!took(p, "displayGUIChest", b -> b.displayGUIChest(STileEntity.as_inv(c)))) me(p).papi$displayContainerScreen(c); }
    public static void displayWorkbenchScreen(Player p, TilePosc at) { if (!took(p, "displayWorkbenchGUI", b -> b.displayWorkbenchGUI(at.x(), at.y(), at.z()))) me(p).papi$displayWorkbenchScreen(at); }
    public static void displayFurnaceScreen(Player p, TileEntityFurnace f) { if (!took(p, "displayGUIFurnace", b -> b.displayGUIFurnace(f))) me(p).papi$displayFurnaceScreen(f); }
    public static void displayDispenserScreen(Player p, TileEntityDispenser d) { if (!took(p, "displayGUIDispenser", b -> b.displayGUIDispenser(d))) me(p).papi$displayDispenserScreen(d); }
    public static void displaySignEditorScreen(Player p, TileEntitySign s) { if (!took(p, "displayGUIEditSign", b -> b.displayGUIEditSign(s))) me(p).papi$displaySignEditorScreen(s); }
    public static void closeScreen(Player p) { if (!took(p, "onExitGUI", PlayerBase::onExitGUI)) me(p).papi$closeScreen(); }
    public static void sendChatMessage(Player p, String s) { if (!took(p, "sendChatMessage", b -> b.sendChatMessage(s))) me(p).papi$sendChatMessage(s); }

    public static void setupScale(Player p) {
        if (bent(p)) {

            if (at(p, 0.5F)) { p.bbHeight = 0.8F; p.setPos(p.x, p.y, p.z); }
            if (p.bbHeight > 0.2F) return;
        }
        me(p).papi$setupScale();
    }
    private static boolean at(Player p, float h) { return Math.abs(p.bbHeight - h) < 0.001F; }
    static boolean bent(Player p) { return !(p.isPlayerSleeping() || at(p, 1.8F) || at(p, 1.825F) || at(p, 1.5F) || at(p, 0.2F) || p.isDwarf() && (at(p, 0.8F) || at(p, 0.5F))); }

    public static float getHeadHeight(Player p) { return (bent(p) && !openhouse.mod.beta.SEye.OLD ? openhouse.mod.beta.SEye.UP : me(p).papi$getHeadHeight()) + openhouse.mod.beta.SEye.low(); }

    public static void bta_move(Player p, double x, double y, double z) { openhouse.mod.beta.SEye.moved(); me(p).papi$move(x, y, z); }
    public static void move(Player p, double x, double y, double z) {
        PlayerAPI.each(p, "beforeMoveEntity", b -> b.beforeMoveEntity(x, y, z));
        if (!took(p, "moveEntity", b -> b.moveEntity(x, y, z))) bta_move(p, x, y, z);
        PlayerAPI.each(p, "afterMoveEntity", b -> b.afterMoveEntity(x, y, z));
    }

    private static Player theirs;
    public static void moveRelative(Player p, float a, float b, float c) {

        float v = p != theirs || !p.isSprinting() || p.isInWater() || p.isInLava() ? c : p.onGround ? c * p.speed / 0.1F : c * p.flySpeed / 0.02F;
        if (!took(p, "moveFlying", q -> q.moveFlying(a, b, v))) me(p).papi$moveRelative(a, b, v);
    }

    private static boolean new_to_beta(Player p) {
        return p.hasNoPhysics() || p.isInAcid() && !p.isInWater() || p.canSkate() && net.minecraft.core.block.tag.BlockTags.SKATEABLE.appliesTo(p.world.getBlock(
            net.minecraft.core.util.helper.MathHelper.floor(p.x), net.minecraft.core.util.helper.MathHelper.floor(p.bb.minY) - 1, net.minecraft.core.util.helper.MathHelper.floor(p.z)));
    }
    public static void moveEntityWithHeading(Player p, float a, float b) {
        if (new_to_beta(p)) { me(p).papi$moveEntityWithHeading(a, b); return; }
        theirs = p;
        boolean took;
        try { took = took(p, "moveEntityWithHeading", q -> q.moveEntityWithHeading(a, b)); } finally { theirs = null; }
        if (!took) me(p).papi$moveEntityWithHeading(a, b);
    }
    public static void jump(Player p) { if (!took(p, "jump", PlayerBase::jump)) me(p).papi$jump(); }
    public static boolean checkAndPushInTile(Player p, double x, double y, double z) { return !took(p, "pushOutOfBlocks", b -> b.pushOutOfBlocks(x, y, z)) && me(p).papi$checkAndPushInTile(x, y, z); }
    public static boolean canClimb(Player p) { return PlayerAPI.pass(p, "isOnLadder", me(p).papi$canClimb(), PlayerBase::isOnLadder); }
    public static boolean makeStepSound(Player p) { return PlayerAPI.pass(p, "canTriggerWalking", me(p).papi$makeStepSound(), PlayerBase::canTriggerWalking); }
    public static boolean wantSneak(Player p) { return p.hasNoPhysics() ? me(p).papi$wantSneak() : PlayerAPI.pass(p, "isSneaking", me(p).papi$wantSneak(), PlayerBase::isSneaking); }
    public static boolean isInWater(Player p) { return PlayerAPI.pass(p, "isInWater", me(p).papi$isInWater(), PlayerBase::isInWater); }
    public static boolean isUnderLiquid(Player p, Material m) { return PlayerAPI.pass(p, "isInsideOfMaterial", me(p).papi$isUnderLiquid(m), (b, v) -> b.isInsideOfMaterial((openhouse.mod.beta.game.Material) JarRun.beta(m), v)); }
    public static boolean isInLava(Player p) { Boolean r = PlayerAPI.last(p, "handleLavaMovement", PlayerBase::handleLavaMovement); return r != null ? r : me(p).papi$isInLava(); }
    public static boolean checkAndHandleWater(Player p, boolean push) { Boolean r = PlayerAPI.last(p, "handleWaterMovement", PlayerBase::handleWaterMovement); return r != null ? r : me(p).papi$checkAndHandleWater(push); }
    public static float calcBrightness(Player p, float f) { return PlayerAPI.pass(p, "getEntityBrightness", me(p).papi$calcBrightness(f), (b, v) -> b.getEntityBrightness(f, v)); }
    public static double distanceToSqr(Player p, double x, double y, double z) { return PlayerAPI.pass(p, "getDistanceSq", me(p).papi$distanceToSqr(x, y, z), (b, v) -> b.getDistanceSq(x, y, z, v)); }
    public static double distanceToSqr(Player p, Entity e) { Double r = PlayerAPI.last(p, "getDistanceSqToEntity", (b, v) -> b.getDistanceSqToEntity(e, v)); return r != null ? r : me(p).papi$distanceToSqr(e); }

    private Papi() { }
}
