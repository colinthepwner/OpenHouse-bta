package openhouse.mod.beta.game;

import net.minecraft.core.block.entity.TileEntityDispenser;
import net.minecraft.core.entity.player.Player;
import openhouse.mod.beta.SSlot;
import openhouse.mod.beta.STileEntity;

public class ContainerDispenser extends Container {
    public TileEntityDispenser field_1551;

    public ContainerDispenser(IInventory p, TileEntityDispenser te) {
        field_1551 = te;
        IInventory d = STileEntity.as_inv(te);
        for (int y = 0; y < 3; y++) for (int x = 0; x < 3; x++) addSlot(SSlot.make(d, x + y * 3, 62 + x * 18, 17 + y * 18));
        for (int y = 0; y < 3; y++) for (int x = 0; x < 9; x++) addSlot(SSlot.make(p, x + y * 9 + 9, 8 + x * 18, 84 + y * 18));
        for (int x = 0; x < 9; x++) addSlot(SSlot.make(p, x, 8 + x * 18, 142));
    }
    @Override public boolean isUsableByPlayer(Player p) { return field_1551.stillValid(p); }
}
