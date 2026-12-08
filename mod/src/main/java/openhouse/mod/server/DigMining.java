package openhouse.mod.server;

public final class DigMining {
    private DigMining() { }

    public interface Access { int[] openhouse$mining(); }

    static int[] at(Object controller) { return controller instanceof Access ? ((Access) controller).openhouse$mining() : null; }
}
