package openhouse.mod.beta.client;

import net.minecraft.client.render.worldtype.WorldTypeFX;
import net.minecraft.client.render.worldtype.WorldTypeFXDispatcher;
import net.minecraft.core.util.phys.Vec3;
import net.minecraft.core.world.World;
import net.minecraft.core.world.type.WorldType;
import openhouse.mod.beta.Dims;
import openhouse.mod.beta.game.WorldProvider;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class DimFx extends WorldTypeFX {
    private World w;
    private DimFx(WorldType t) { super(t); setHasAurora(false); }

    private static int had;
    static void add() {
        java.util.List<WorldType> all = Dims.types();
        for (; had < all.size(); had++) WorldTypeFXDispatcher.getInstance().addDispatch(new DimFx(all.get(had)));
    }

    @Override public boolean hasSky() { return w == null || Dims.ask(w, p -> !p.isNether); }
    @Override public boolean hasClouds() { return hasSky(); }
    @Override public boolean hasGround() { return w == null || Dims.ask(w, WorldProvider::method_1763); }
    @Override public float getCloudHeight(World w) { this.w = w; return Dims.ask(w, WorldProvider::getCloudHeight); }
    @Override public Vector3fc getFogColor(World w, double x, double y, double z, float a, float f) {
        this.w = w;
        Vec3 v = Dims.ask(w, p -> p.method_1762(a, f));
        return new Vector3f((float) v.x, (float) v.y, (float) v.z);
    }
    @Override public float[] getSunriseColor(float a, float f) { return w == null ? null : Dims.ask(w, p -> p.calcSunriseSunsetColors(a, f)); }
}
