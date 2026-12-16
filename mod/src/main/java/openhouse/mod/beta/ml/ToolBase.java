package openhouse.mod.beta.ml;

import openhouse.mod.beta.game.Block;
import openhouse.mod.beta.game.Material;

import java.util.ArrayList;

@SuppressWarnings({"rawtypes", "unchecked"})
public class ToolBase {
    public static final ToolBase Pickaxe = new ToolBase(), Shovel = new ToolBase(), Axe = new ToolBase();
    public ArrayList mineBlocks = new ArrayList(), mineMaterials = new ArrayList();
    static {
        Pickaxe.add(20, 1, 4, 16, 21, 22, 23, 24, 43, 44, 45, 48, 52, 61, 62, 67, 77, 79, 87, 89, 93, 94);
        Pickaxe.add(40, 15, 42, 71);
        Pickaxe.add(60, 14, 41, 56, 57, 73, 74);
        Pickaxe.add(80, 49);
        Shovel.add(20, 2, 3, 12, 13, 78, 80, 82);
        Axe.add(20, 5, 17, 25, 47, 53, 54, 58, 63, 64, 65, 66, 68, 69, 81, 84, 85);
    }
    private void add(float power, int... ids) { for (int i : ids) mineBlocks.add(new BlockHarvestPower(i, power)); }

    public boolean canHarvest(Block b, float power) { return digs(mineBlocks, mineMaterials, b, power); }

    static boolean digs(ArrayList blocks, ArrayList mats, Block b, float power) {
        for (Object m : mats) if ((Material) m == b.blockMaterial) return true;
        for (Object o : blocks) if (b.blockID == ((BlockHarvestPower) o).blockID || power >= ((BlockHarvestPower) o).percentage) return true;
        return false;
    }
}
