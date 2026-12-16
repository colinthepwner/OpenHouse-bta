package openhouse.mod.beta.game;

import net.minecraft.core.block.material.MaterialColor;

public class MapColor {
    public static final MapColor[] mapColorArray = new MapColor[16];
    public static final MapColor airColor = new MapColor(0, 0, MaterialColor.none), grassColor = new MapColor(1, 8368696, MaterialColor.grass),
        sandColor = new MapColor(2, 16247203, MaterialColor.sand), clothColor = new MapColor(3, 10987431, MaterialColor.wool),
        tntColor = new MapColor(4, 16711680, MaterialColor.fire), iceColor = new MapColor(5, 10526975, MaterialColor.ice),
        ironColor = new MapColor(6, 10987431, MaterialColor.metal), foliageColor = new MapColor(7, 31744, MaterialColor.plant),
        snowColor = new MapColor(8, 16777215, MaterialColor.snow), clayColor = new MapColor(9, 10791096, MaterialColor.clay),
        dirtColor = new MapColor(10, 12020271, MaterialColor.dirt), stoneColor = new MapColor(11, 7368816, MaterialColor.stone),
        waterColor = new MapColor(12, 4210943, MaterialColor.water), woodColor = new MapColor(13, 6837042, MaterialColor.wood);

    public final int colorValue, colorIndex;
    public final MaterialColor bta;

    MapColor(int idx, int rgb, MaterialColor bta) {
        colorIndex = idx; colorValue = rgb; this.bta = bta;
        mapColorArray[idx] = this;
    }
}
