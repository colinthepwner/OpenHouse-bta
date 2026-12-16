package openhouse.mod.beta.game;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.world.World;
import openhouse.mod.beta.SWorld;

public class ItemHoe extends Item {
    public ItemHoe(int id, EnumToolMaterial mat) { super(id); setMaxStackSize(1); setMaxDamage(mat.getMaxUses()); }

    @Override public boolean onItemUse(ItemStack s, Player p, World w, int x, int y, int z, int side) {
        int id = SWorld.getBlockId(w, x, y, z), up = SWorld.getBlockId(w, x, y + 1, z);
        if ((side == 0 || up != 0 || id != Block.grass.blockID) && id != Block.dirt.blockID) return false;
        StepSound snd = Block.tilledField.stepSound;
        SWorld.playSoundEffect(w, x + 0.5, y + 0.5, z + 0.5, snd.method_1978(), (snd.getVolume() + 1.0F) / 2.0F, snd.getPitch() * 0.8F);
        if (w.isClientSide) return true;
        SWorld.setBlockWithNotify(w, x, y, z, Block.tilledField.blockID);
        s.damageItem(1, p);
        return true;
    }
    @Override public boolean isFull3D() { return true; }
}
