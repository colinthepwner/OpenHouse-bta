package openhouse.mod.beta.game;

public class ChunkPosition {
    public final int x, y, z;
    public ChunkPosition(int x, int y, int z) { this.x = x; this.y = y; this.z = z; }
    @Override public boolean equals(Object o) { return o instanceof ChunkPosition && ((ChunkPosition) o).x == x && ((ChunkPosition) o).y == y && ((ChunkPosition) o).z == z; }
    @Override public int hashCode() { return x * 8976890 + y * 981131 + z; }
}
