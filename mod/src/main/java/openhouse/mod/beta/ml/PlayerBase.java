package openhouse.mod.beta.ml;

import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.block.entity.TileEntityDispenser;
import net.minecraft.core.block.entity.TileEntityFurnace;
import net.minecraft.core.block.entity.TileEntitySign;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import openhouse.mod.beta.game.Block;
import openhouse.mod.beta.game.EnumStatus;
import openhouse.mod.beta.game.IInventory;
import openhouse.mod.beta.game.Material;

public abstract class PlayerBase {
    public Player player;
    public PlayerBase(Player p) { player = p; }
    public void playerInit() { }
    public boolean onLivingUpdate() { return false; }
    public boolean updatePlayerActionState() { return false; }
    public boolean handleKeyPress(int k, boolean down) { return false; }
    public boolean writeEntityToNBT(CompoundTag t) { return false; }
    public boolean readEntityFromNBT(CompoundTag t) { return false; }
    public boolean setEntityDead() { return false; }
    public boolean onDeath(Entity by) { return false; }
    public boolean respawn() { return false; }
    public boolean attackEntityFrom(Entity by, int dmg) { return false; }
    public double getDistanceSq(double x, double y, double z, double d) { return d; }
    public boolean isInWater(boolean b) { return b; }
    public boolean onExitGUI() { return false; }
    public boolean heal(int n) { return false; }
    public boolean canTriggerWalking(boolean b) { return b; }
    public int getPlayerArmorValue(int n) { return n; }
    public float getCurrentPlayerStrVsBlock(Block b, float f) { return f; }
    public boolean moveFlying(float a, float b, float c) { return false; }
    public boolean moveEntity(double x, double y, double z) { return false; }
    public EnumStatus sleepInBedAt(int x, int y, int z, EnumStatus s) { return s; }
    public float getEntityBrightness(float f, float b) { return b; }
    public boolean pushOutOfBlocks(double x, double y, double z) { return false; }
    public boolean onUpdate() { return false; }
    public void afterUpdate() { }
    public boolean moveEntityWithHeading(float a, float b) { return false; }
    public boolean isOnLadder(boolean b) { return b; }
    public boolean isInsideOfMaterial(Material m, boolean b) { return b; }
    public boolean isSneaking(boolean b) { return b; }
    public boolean dropCurrentItem() { return false; }
    public boolean dropPlayerItem(ItemStack s) { return false; }
    public boolean displayGUIEditSign(TileEntitySign s) { return false; }
    public boolean displayGUIFurnace(TileEntityFurnace f) { return false; }
    public boolean displayGUIDispenser(TileEntityDispenser d) { return false; }
    public boolean displayGUIChest(IInventory i) { return false; }
    public boolean displayWorkbenchGUI(int x, int y, int z) { return false; }
    public boolean sendChatMessage(String s) { return false; }
    public String getHurtSound(String s) { return null; }
    public Boolean canHarvestBlock(Block b, Boolean r) { return null; }
    public boolean fall(float f) { return false; }
    public boolean jump() { return false; }
    public boolean damageEntity(int n) { return false; }
    public Double getDistanceSqToEntity(Entity e, Double d) { return null; }
    public boolean attackTargetEntityWithCurrentItem(Entity e) { return false; }
    public Boolean handleWaterMovement(Boolean b) { return null; }
    public Boolean handleLavaMovement(Boolean b) { return null; }
    public boolean dropPlayerItemWithRandomChoice(ItemStack s, boolean b) { return false; }
    public void beforeUpdate() { }
    public void beforeMoveEntity(double x, double y, double z) { }
    public void afterMoveEntity(double x, double y, double z) { }
    public void beforeSleepInBedAt(int x, int y, int z) { }
}
