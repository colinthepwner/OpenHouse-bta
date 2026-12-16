package openhouse.mod.beta.ml;

import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.world.World;
import net.minecraft.core.world.WorldSource;
import openhouse.mod.beta.SWorld;

import java.util.ArrayList;

@SuppressWarnings({"rawtypes", "unchecked"})
public class Loc {
    public final double x, y, z;
    public Loc() { this(0.0, 0.0, 0.0); }
    public Loc(int x, int z) { this((double) x, 0, (double) z); }
    public Loc(int x, int y, int z) { this((double) x, (double) y, (double) z); }
    public Loc(double x, double z) { this(x, 0, z); }
    public Loc(World w) { this(w.getSpawnPoint().x, w.getSpawnPoint().y, w.getSpawnPoint().z); }
    public Loc(double x, double y, double z) { this.x = x; this.y = y; this.z = z; }
    public int x() { return (int) x; }
    public int y() { return (int) y; }
    public int z() { return (int) z; }
    public Loc add(int a, int b, int c) { return new Loc(x + a, y + b, z + c); }
    public Loc add(double a, double b, double c) { return new Loc(x + a, y + b, z + c); }
    public Loc add(Loc l) { return add(l.x, l.y, l.z); }
    public Loc subtract(int a, int b, int c) { return new Loc(x - a, y - b, z - c); }
    public Loc subtract(double a, double b, double c) { return new Loc(x - a, y - b, z - c); }
    public Loc subtract(Loc l) { return subtract(l.x, l.y, l.z); }
    public Loc multiply(double a, double b, double c) { return new Loc(x * a, y * b, z * c); }
    public Loc getSide(int s) { return s == 0 ? add(0, -1, 0) : s == 1 ? add(0, 1, 0) : s == 2 ? add(0, 0, -1) : s == 3 ? add(0, 0, 1) : s == 4 ? add(-1, 0, 0) : s == 5 ? add(1, 0, 0) : this; }
    @Override public boolean equals(Object o) { return o instanceof Loc && ((Loc) o).x == x && ((Loc) o).y == y && ((Loc) o).z == z; }
    @Override public int hashCode() { return Double.hashCode(x) * 31 * 31 + Double.hashCode(y) * 31 + Double.hashCode(z); }
    @Override public String toString() { return "(" + x + "," + y + "," + z + ")"; }
    public int distSimple(Loc l) { return (int) (Math.abs(x - l.x) + Math.abs(y - l.y) + Math.abs(z - l.z)); }
    public double distAdv(Loc l) { return Math.sqrt((x - l.x) * (x - l.x) + (y - l.y) * (y - l.y) + (z - l.z) * (z - l.z)); }

    static final int[][] SIX = { { 0, 0, 1 }, { 0, 0, -1 }, { 0, 1, 0 }, { 0, -1, 0 }, { 1, 0, 0 }, { -1, 0, 0 } }, FOUR = { { 0, 0, 1 }, { 0, 0, -1 }, { 1, 0, 0 }, { -1, 0, 0 } };
    private static Loc[] by(Loc at, int[][] d) { Loc[] r = new Loc[d.length]; for (int i = 0; i < d.length; i++) r[i] = at.add(d[i][0], d[i][1], d[i][2]); return r; }
    public static Loc[] vecAdjacent() { return by(new Loc(), SIX); }
    public Loc[] adjacent() { return by(this, SIX); }
    public static Loc[] vecAdjacent2D() { return by(new Loc(), FOUR); }
    public Loc[] adjacent2D() { return by(this, FOUR); }
    private static ArrayList ball(Loc at, int r, boolean round, boolean flat) {
        ArrayList l = new ArrayList();
        for (int a = -r; a <= r; a++) for (int b = flat ? 0 : -r; b <= (flat ? 0 : r); b++) for (int c = -r; c <= r; c++)
            if (round ? a * a + b * b + c * c <= r * r : Math.abs(a) + Math.abs(b) + Math.abs(c) <= r) l.add(at.add(a, b, c));
        return l;
    }
    public static ArrayList vecInRadius(int r, boolean round) { return ball(new Loc(), r, round, false); }
    public ArrayList inRadius(int r, boolean round) { return ball(this, r, round, false); }
    public static ArrayList vecInRadius2D(int r, boolean round) { return ball(new Loc(), r, round, true); }
    public ArrayList inRadius2D(int r, boolean round) { return ball(this, r, round, true); }

    public int getBlock(WorldSource w) { return SWorld.getBlockId(w, x(), y(), z()); }
    public Loc setBlockNotify(World w, int id) { SWorld.setBlockWithNotify(w, x(), y(), z(), id); return this; }
    public Loc setBlock(World w, int id) { SWorld.setBlock(w, x(), y(), z(), id); return this; }
    public int getMeta(WorldSource w) { return SWorld.getBlockMetadata(w, x(), y(), z()); }
    public Loc setMeta(World w, int m) { SWorld.setBlockMetadata(w, x(), y(), z(), m); return this; }
    public Loc setMetaNotify(World w, int m) { SWorld.setBlockMetadataWithNotify(w, x(), y(), z(), m); return this; }
    public Loc setBlockAndMeta(World w, int id, int m) { SWorld.setBlockAndMetadata(w, x(), y(), z(), id, m); return this; }
    public Loc setBlockAndMetaNotify(World w, int id, int m) { SWorld.setBlockAndMetadataWithNotify(w, x(), y(), z(), id, m); return this; }
    public TileEntity getTileEntity(WorldSource w) { return SWorld.getBlockTileEntity(w, x(), y(), z()); }
    public Loc setTileEntity(World w, TileEntity t) { SWorld.setBlockTileEntity(w, x(), y(), z(), t); return this; }
    public Loc removeTileEntity(World w) { SWorld.removeBlockTileEntity(w, x(), y(), z()); return this; }
    public int getLight(World w) { return SWorld.getFullBlockLightValue(w, x(), y(), z()); }
    public Loc notify(World w) { SWorld.notifyBlocksOfNeighborChange(w, x(), y(), z(), getBlock(w)); return this; }
    public Loc setSpawnPoint(World w) { SWorld.setSpawnPoint(w, new openhouse.mod.beta.game.ChunkCoordinates(x(), y(), z())); return this; }
}
