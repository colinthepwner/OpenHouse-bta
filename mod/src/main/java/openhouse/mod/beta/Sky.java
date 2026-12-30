package openhouse.mod.beta;

import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.world.World;
import openhouse.mod.beta.ml.ModLoader;

public final class Sky {
    private Sky() { }

    public static int top(int y) { return ModLoader.GEN.get() > 0 ? y : y + 128; }
    public static float top(float y) { return top((int) y) + y % 1; }
    public static double top(double y) { return top((int) y) + y % 1; }

    public static int sea(int y, Object o) { return y + up(o); }
    public static float sea(float y, Object o) { return y + up(o); }
    public static double sea(double y, Object o) { return y + up(o); }

    public static int held(int y, Object o) { return y >= 120 && y <= 130 ? y + over(o) : o != null && y >= 33 && y < 120 ? sea(y, o) : y; }
    public static float held(float y, Object o) { return y >= 120 && y <= 130 ? y + over(o) : o != null && y >= 33 && y < 120 ? sea(y, o) : y; }
    public static double held(double y, Object o) { return y >= 120 && y <= 130 ? y + over(o) : o != null && y >= 33 && y < 120 ? sea(y, o) : y; }
    private static int over(Object o) {
        if (ModLoader.GEN.get() > 0) return 0;
        World w = o instanceof Entity ? ((Entity) o).world : o instanceof TileEntity ? ((TileEntity) o).worldObj : null;
        if (w == null) return 128;
        return w instanceof LowWorld ? 0 : Math.max(0, w.getWorldType().getMaxY(w) - 127);
    }

    public static int old(int y, Object o) { return Math.max(0, y - up(o)); }

    private static int up(Object o) {
        World w = o instanceof Entity ? ((Entity) o).world : o instanceof TileEntity ? ((TileEntity) o).worldObj : null;
        return w == null || ModLoader.GEN.get() > 0 ? 0 : LowWorld.up(w);
    }
}
