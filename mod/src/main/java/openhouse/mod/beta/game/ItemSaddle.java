package openhouse.mod.beta.game;

import net.minecraft.core.entity.Mob;
import net.minecraft.core.item.ItemStack;

public class ItemSaddle extends Item {
    public ItemSaddle(int id) { super(id); setMaxStackSize(1); }
    @Override public void saddleEntity(ItemStack s, Mob m) {
        if (!(m instanceof net.minecraft.core.entity.animal.MobPig) || ((net.minecraft.core.entity.animal.MobPig) m).getSaddled()) return;
        ((net.minecraft.core.entity.animal.MobPig) m).setSaddled(true);
        s.stackSize--;
    }
    @Override public boolean hitEntity(ItemStack s, Mob hit, Mob by) { saddleEntity(s, hit); return true; }
}
