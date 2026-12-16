package openhouse.mod.beta.ml;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.item.ItemStack;
import openhouse.mod.beta.SItemStack;
import openhouse.mod.beta.game.Block;
import openhouse.mod.beta.game.Item;

import java.util.ArrayList;

@SuppressWarnings("rawtypes")
public class Tool extends Item {
    public final boolean usingSAPI;
    public ToolBase toolBase;
    public float baseDamage, basePower, defaultSpeed, toolSpeed;
    public ArrayList mineBlocks = new ArrayList(), mineMaterials = new ArrayList();

    public Tool(boolean sapi, ToolBase base, int id, int uses, float dmg, float power, float speed) { this(sapi, base, id, uses, dmg, power, speed, 1f); }
    public Tool(boolean sapi, ToolBase base, int id, int uses, float dmg, float power, float speed, float slow) {
        super(id);
        setMaxDamage(uses);
        setMaxStackSize(1);
        usingSAPI = sapi; toolBase = base;
        baseDamage = dmg; basePower = power; toolSpeed = speed; defaultSpeed = slow;
    }
    @Override public boolean isFull3D() { return true; }
    @Override public boolean hitEntity(ItemStack s, Mob hit, Mob by) { SItemStack.damageItem(s, 2, by); return true; }
    @Override public boolean onBlockDestroyed(ItemStack s, int id, int x, int y, int z, Mob by) { SItemStack.damageItem(s, 1, by); return true; }
    @Override public int getDamageVsEntity(Entity e) { return (int) Math.floor(baseDamage); }
    public float getPower() { return basePower; }
    @Override public float getStrVsBlock(ItemStack s, Block b) { return canHarvest(b) ? toolSpeed : defaultSpeed; }
    public boolean canHarvest(Block b) { return toolBase != null && toolBase.canHarvest(b, getPower()) || ToolBase.digs(mineBlocks, mineMaterials, b, getPower()); }
    @Override public boolean canHarvestBlock(Block b) { return canHarvest(b); }
}
