package openhouse.mod.beta.game;

public class ChunkCoordIntPair {
    public final int chunkXPos, chunkZPos;
    public ChunkCoordIntPair(int x, int z) { chunkXPos = x; chunkZPos = z; }
    public static int chunkXZ2Int(int x, int z) { return (x < 0 ? Integer.MIN_VALUE : 0) | (x & 32767) << 16 | (z < 0 ? 32768 : 0) | z & 32767; }
    @Override public int hashCode() { return chunkXZ2Int(chunkXPos, chunkZPos); }
    @Override public boolean equals(Object o) { return o instanceof ChunkCoordIntPair && ((ChunkCoordIntPair) o).chunkXPos == chunkXPos && ((ChunkCoordIntPair) o).chunkZPos == chunkZPos; }
}
