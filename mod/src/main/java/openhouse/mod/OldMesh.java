package openhouse.mod;

import net.minecraft.client.render.terrain.ChunkRenderer;
import net.minecraft.client.render.tessellator.TessellatorTerrainImpl;
import net.minecraft.core.block.Block;
import net.minecraft.core.world.chunk.ChunkCache;
import net.minecraft.core.world.pos.TilePos;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class OldMesh {
    private OldMesh() { }

    public static boolean off, drew, wide;
    static MethodHandle cell;
    static final int[] n = new int[10];

    static boolean ask() {
        try {
            Field f = ChunkRenderer.class.getDeclaredField("oh7$mesh");
            f.setAccessible(true);
            if (!f.getBoolean(null)) return false;
            for (Method m : ChunkRenderer.class.getDeclaredMethods()) if (m.getName().equals("oh7$cell")) cell = MethodHandles.lookup().unreflect(m);
            return cell != null;
        } catch (Throwable t) { return false; }
    }

    public static void cell(Object cr, ChunkCache cc, TessellatorTerrainImpl t, TilePos min, TilePos max, TilePos pos, int pass, Block<?> b) {
        if (cell == null && !ask()) { off = true; return; }
        if (b == null || b.id() <= 0) return;
        n[0] = min.x; n[1] = min.y; n[2] = min.z;
        n[3] = max.x; n[4] = max.y; n[5] = max.z;
        n[6] = pass;
        n[7] = pos.x; n[8] = pos.y; n[9] = pos.z;
        int had = t.data.vertexCount;
        try { cell.invoke((ChunkRenderer) cr, cc, t, n, b); }
        catch (Throwable e) {
            off = true;
            System.out.println("[OpenHouse] an older mod's hook in the section mesh failed, left out from here on: " + e);
            e.printStackTrace(System.out);
            return;
        }
        if (t.data.vertexCount == had) return;
        drew = true;
        if (!wide && openhouse.mod.mesh.Mesh.worker_block(b)) {
            wide = true;
            System.out.println("[OpenHouse] an older mod draws into the mesh at the game's own blocks: sections are meshed on the main thread for it");
        }
    }
}
