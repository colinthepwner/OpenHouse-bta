package openhouse.mod.server;

public final class SameDataTest {
    private SameDataTest() { }

    static final String TEST = System.getenv("OPENHOUSE_TEST_SAMEDATA");

    public static void tick(net.minecraft.server.MinecraftServer s) {
        if (TEST == null) return;
        String[] t = TEST.split(",");
        net.minecraft.core.world.World w = s.getDimensionWorld(0);
        net.minecraft.core.world.pos.TilePos p = new net.minecraft.core.world.pos.TilePos(Integer.parseInt(t[0].trim()), Integer.parseInt(t[1].trim()), Integer.parseInt(t[2].trim()));
        w.setBlockDataNotify(p, w.getBlockData(p));
    }
}
