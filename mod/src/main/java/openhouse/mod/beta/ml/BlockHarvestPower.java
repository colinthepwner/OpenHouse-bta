package openhouse.mod.beta.ml;

public class BlockHarvestPower {
    public final int blockID;
    public final float percentage;
    public BlockHarvestPower(int id, float p) { blockID = id; percentage = p; }
    @Override public boolean equals(Object o) { return o instanceof BlockHarvestPower ? blockID == ((BlockHarvestPower) o).blockID : o instanceof Integer && blockID == (Integer) o; }
    @Override public int hashCode() { return blockID; }
}
