package openhouse.mod.mesh;

import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.render.LightingCache;
import net.minecraft.client.render.block.color.BlockColor;
import net.minecraft.client.render.block.model.RenderBlocks;
import net.minecraft.client.render.texture.stitcher.IconCoordinate;
import net.minecraft.client.render.texture.stitcher.TextureRegistry;
import net.minecraft.core.util.phys.Vec3;
import net.minecraft.core.world.WorldSource;
import net.minecraft.core.world.pos.TilePos;
import net.minecraft.core.world.pos.TilePosc;

public final class MeshTL {
    private MeshTL() { }

    public static RenderBlocks rb(RenderBlocks orig) {
        return Thread.currentThread() instanceof Mesh.Worker w ? w.rb : orig;
    }

    public static LightingCache lc(LightingCache orig) {
        return Thread.currentThread() instanceof Mesh.Worker w ? w.lc : orig;
    }

    public static TilePos portal(TilePos orig) {
        return Thread.currentThread() instanceof Mesh.Worker w ? w.portal_q : orig;
    }

    public static int color(BlockColor c, WorldSource ws, TilePosc p, int tint) {
        if (!(Thread.currentThread() instanceof Mesh.Worker w) || !Mesh.paints.contains(c)) return c.getWorldColor(ws, p, tint);
        Mesh.Job j = w.cur;
        if (j == null || j.pm == null || tint != 0) throw Mesh.bail("colour");
        int x = p.x() - j.x0, y = p.y() - j.y0, z = p.z() - j.z0;
        if ((x | y | z) < 0 || x > 15 || y > 15 || z > 15) throw Mesh.bail("colour");
        int i = y << 8 | z << 4 | x;
        if ((j.pm[i >> 6] >>> (i & 63) & 1L) == 0) throw Mesh.bail("colour");
        return j.pc[i];
    }
    public static int fallback(BlockColor c, int a, int b) {
        if (Thread.currentThread() instanceof Mesh.Worker && Mesh.paints.contains(c)) throw Mesh.bail("colour");
        return c.getFallbackColor(a, b);
    }

    @SuppressWarnings("deprecation")
    public static Vec3 vec3(double x, double y, double z) {
        return Thread.currentThread() instanceof Mesh.Worker ? Vec3.getPermanentVec3(x, y, z) : Vec3.getTempVec3(x, y, z);
    }

    static final ConcurrentHashMap<String, IconCoordinate> tex = new ConcurrentHashMap<>();
    public static IconCoordinate tex(String key) {
        if (Thread.currentThread() instanceof Mesh.Worker) {
            IconCoordinate c = tex.get(key);
            if (c == null) throw Mesh.bail("texture " + key);
            return c;
        }
        IconCoordinate c = TextureRegistry.getTexture(key);
        if (c != null) tex.put(key, c);
        return c;
    }
}
