package openhouse.mod.beta.game;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.item.ItemStack;

public class ItemSword extends Item {
    public int weaponDamage;

    public ItemSword(int id, EnumToolMaterial mat) {
        super(id);
        setMaxStackSize(1);
        setMaxDamage(mat.getMaxUses());
        weaponDamage = 4 + mat.getDamageVsEntity() * 2;
    }
    @Override protected void view(int beta) { super.view(beta); weaponDamage = 4 + EnumToolMaterial.of(beta).getDamageVsEntity() * 2; }

    @Override public float getStrVsBlock(ItemStack s, Block b) { return b == Block.web ? 15.0F : 1.5F; }
    @Override public boolean hitEntity(ItemStack s, Mob hit, Mob by) { s.damageItem(1, by); return true; }
    @Override public boolean onBlockDestroyed(ItemStack s, int id, int x, int y, int z, Mob m) { s.damageItem(2, m); return true; }
    @Override public int getDamageVsEntity(Entity e) { return weaponDamage; }
    @Override public boolean isFull3D() { return true; }
    @Override public boolean canHarvestBlock(Block b) { return b == Block.web; }
}
