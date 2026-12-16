package openhouse.mod.beta.game;

public class NextTickListEntry implements Comparable<Object> {
    public static long next;
    public final long nr = next++;
    public int xCoord, yCoord, zCoord, blockID;
    public long scheduledTime;

    public NextTickListEntry(int x, int y, int z, int id) { xCoord = x; yCoord = y; zCoord = z; blockID = id; }
    public NextTickListEntry setScheduledTime(long t) { scheduledTime = t; return this; }
    public int comparer(NextTickListEntry o) { int n = Long.compare(scheduledTime, o.scheduledTime); return n != 0 ? n : Long.compare(nr, o.nr); }
    @Override public int compareTo(Object o) { return comparer((NextTickListEntry) o); }
    @Override public boolean equals(Object o) {
        if (!(o instanceof NextTickListEntry)) return false;
        NextTickListEntry e = (NextTickListEntry) o;
        return xCoord == e.xCoord && yCoord == e.yCoord && zCoord == e.zCoord && blockID == e.blockID;
    }
    @Override public int hashCode() { return (xCoord * 31 + zCoord) * 31 + yCoord ^ blockID; }
}
