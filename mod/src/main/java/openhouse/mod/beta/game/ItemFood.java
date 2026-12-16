package openhouse.mod.beta.game;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.world.World;

public class ItemFood extends Item {
    public int healAmount;
    public boolean isWolfsFavoriteMeat;
    public ItemFood(int id, int heal, boolean wolf) { super(id); healAmount = heal; isWolfsFavoriteMeat = wolf; setMaxStackSize(1); }
    @Override protected void view(int beta) {
        super.view(beta);
        healAmount = openhouse.mod.beta.SItem.getHealAmount(van);
        isWolfsFavoriteMeat = openhouse.mod.beta.SItem.getIsWolfsFavoriteMeat(van);
    }
    @Override public ItemStack onItemRightClick(ItemStack s, World w, Player p) {
        s.consumeItem(p);
        p.heal(healAmount);
        return s;
    }
    public int getHealAmount() { return healAmount; }
    public boolean getIsWolfsFavoriteMeat() { return isWolfsFavoriteMeat; }
}
