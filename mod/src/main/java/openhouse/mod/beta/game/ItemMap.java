package openhouse.mod.beta.game;

public class ItemMap extends ItemMapBase {
    public ItemMap(int id) { super(id); setMaxStackSize(1); }

    public net.minecraft.core.world.saveddata.maps.ItemMapSavedData method_1730(net.minecraft.core.item.ItemStack s, net.minecraft.core.world.World w) {
        return s == null || w == null || !(s.getItem() instanceof net.minecraft.core.item.ItemMap) ? null : ((net.minecraft.core.item.ItemMap) s.getItem()).getOrCreateSavedData(s, w);
    }
}
