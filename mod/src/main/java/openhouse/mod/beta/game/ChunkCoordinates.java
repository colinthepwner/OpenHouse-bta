package openhouse.mod.beta.game;

public class ChunkCoordinates implements Comparable<Object> {
    public int x, y, z;
    public ChunkCoordinates() { }
    public ChunkCoordinates(int x, int y, int z) { this.x = x; this.y = y; this.z = z; }
    public ChunkCoordinates(ChunkCoordinates c) { this(c.x, c.y, c.z); }
    @Override public boolean equals(Object o) { return o instanceof ChunkCoordinates && ((ChunkCoordinates) o).x == x && ((ChunkCoordinates) o).y == y && ((ChunkCoordinates) o).z == z; }
    @Override public int hashCode() { return x + z << 8 + y << 16; }
    public int compareChunkCoordinate(ChunkCoordinates c) { return y != c.y ? y - c.y : z != c.z ? z - c.z : x - c.x; }
    @Override public int compareTo(Object o) { return compareChunkCoordinate((ChunkCoordinates) o); }
    public double getSqDistanceTo(int a, int b, int c) { int dx = x - a, dy = y - b, dz = z - c; return Math.sqrt(dx * dx + dy * dy + dz * dz); }
}
