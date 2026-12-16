package openhouse.mod.beta;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.util.helper.DamageType;
import openhouse.mod.beta.game.Block;
import openhouse.mod.beta.game.EnumStatus;
import openhouse.mod.beta.game.Material;
import openhouse.mod.beta.game.Minecraft;
import openhouse.mod.beta.jar.JarRun;
import openhouse.mod.beta.ml.Papi;

import java.lang.invoke.MethodHandle;
import java.util.Random;

public final class SPlayerSP {
    private static Papi.Me me(Player p) { return (Papi.Me) p; }
    private static net.minecraft.core.block.Block<?> bta(Block b) { return b == null ? null : b.block; }

    public static void superUpdatePlayerActionState(Player p) { me(p).papi$up_updateAI(); }
    public static void superOnLivingUpdate(Player p) { me(p).papi$up_onLivingUpdate(); }
    public static void superOnUpdate(Player p) { me(p).papi$up_tick(); }
    public static void superMoveFlying(Player p, float a, float b, float c) { me(p).papi$moveRelative(a, b, c); }
    public static void superMoveEntity(Player p, double x, double y, double z) { openhouse.mod.beta.ml.Papi.bta_move(p, x, y, z); }
    public static EnumStatus superSleepInBedAt(Player p, int x, int y, int z) { return SEntity.status(me(p).papi$sleepInBedAt(x, y, z)); }
    public static float superGetEntityBrightness(Player p, float f) { return me(p).papi$calcBrightness(f); }
    public static boolean superIsInsideOfMaterial(Player p, Material m) { return me(p).papi$isUnderLiquid(m.bta()); }
    public static String superGetHurtSound(Player p) { return me(p).papi$getHurtSound(); }
    public static float superGetCurrentPlayerStrVsBlock(Player p, Block b) { return me(p).papi$getCurrentPlayerStrVsBlock(bta(b)); }
    public static boolean superCanHarvestBlock(Player p, Block b) { return me(p).papi$canHarvestBlock(bta(b)); }
    public static void superFall(Player p, float f) { me(p).papi$causeFallDamage(f); }
    public static void superJump(Player p) { me(p).papi$jump(); }
    public static void superDamageEntity(Player p, int n) { me(p).papi$damageEntity(n, DamageType.COMBAT); }
    public static double superGetDistanceSqToEntity(Player p, Entity e) { return me(p).papi$distanceToSqr(e); }
    public static void superAttackTargetEntityWithCurrentItem(Player p, Entity e) { me(p).papi$attackTargetEntityWithCurrentItem(e); }
    public static boolean superHandleWaterMovement(Player p) { return me(p).papi$checkAndHandleWater(true); }
    public static boolean superHandleLavaMovement(Player p) { return me(p).papi$isInLava(); }
    public static void superDropPlayerItemWithRandomChoice(Player p, ItemStack s, boolean b) { me(p).papi$dropItem(s, b); }

    public static void doFall(Player p, float f) { me(p).papi$causeFallDamage(f); }
    public static void doJump(Player p) { Papi.jump(p); }
    public static Minecraft getMc(Player p) { return SEntity.get_mc(p); }
    public static float getFallDistance(Player p) { return p.fallDistance; }
    public static void setFallDistance(Player p, float f) { p.fallDistance = f; }

    public static void setYSize(Player p, float f) { p.ySlideOffset = f > 0 && (p.isSneaking() || Cli.sneaks(p)) ? 0 : f; }
    public static void handleKeyPress(Player p, int key, boolean down) { if (p.world != null && !Beta.server()) Cli.key(p, key, down); }
    private static final class Cli { static boolean sneaks(Player p) { net.minecraft.client.input.PlayerInput i = openhouse.mod.beta.client.SMove.input(p); return i != null && i.sneak; }
        static void key(Player p, int key, boolean down) { net.minecraft.client.input.PlayerInput i = openhouse.mod.beta.client.SMove.input(p); if (i != null) i.keyEvent(key, -1, down); } }
    public static boolean getSleeping(Player p) { return p.isPlayerSleeping(); }
    public static boolean getJumping(Player p) { return p.isJumping(); }
    public static Random getRandom(Player p) { try { return (Random) RANDOM.invoke(p); } catch (Throwable t) { throw new IllegalStateException(t); } }
    public static void setMoveForward(Player p, float f) { set(AHEAD, p, f); }
    public static void setMoveStrafing(Player p, float f) { set(STRAFE, p, f); }
    public static void setIsJumping(Player p, boolean b) { set(JUMPING, p, b); }
    public static void setActionState(Player p, float strafe, float ahead, boolean jump) { setMoveStrafing(p, strafe); setMoveForward(p, ahead); setIsJumping(p, jump); }

    private static final MethodHandle RANDOM = field("random", false), AHEAD = field("moveForward", true), STRAFE = field("moveStrafing", true), JUMPING = field("isJumping", true);
    private static MethodHandle field(String n, boolean set) { try { return Priv.field(Player.class, n, set); } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); } }
    private static void set(MethodHandle h, Player p, Object v) { try { h.invoke(p, v); } catch (Throwable t) { throw new IllegalStateException(t); } }

    private SPlayerSP() { }
}
