package openhouse.mod.mesh;

import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.render.LightingCache;
import net.minecraft.client.render.block.model.RenderBlocks;
import net.minecraft.client.render.texture.stitcher.IconCoordinate;
import net.minecraft.client.render.texture.stitcher.TextureRegistry;
import net.minecraft.core.util.phys.Vec3;
import net.minecraft.core.world.pos.TilePos;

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
