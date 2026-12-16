package openhouse.mod.beta.game;

import net.minecraft.core.enums.LightLayer;

public enum EnumSkyBlock {
    Sky(15), Block(0);
    public final int field_2759;
    EnumSkyBlock(int n) { field_2759 = n; }
    public LightLayer bta() { return this == Sky ? LightLayer.Sky : LightLayer.Block; }
}
