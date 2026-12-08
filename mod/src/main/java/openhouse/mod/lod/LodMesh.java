package openhouse.mod.lod;

import net.minecraft.client.render.block.model.BlockModelDispatcher;
import net.minecraft.client.render.block.model.generic.BlockModelGenericLeaves;
import net.minecraft.client.render.terrain.RenderList;
import net.minecraft.client.render.terrain.RenderRegion;
import net.minecraft.client.render.terrain.TerrainRendererMultiDraw;
import net.minecraft.client.render.terrain.VertexBuffer;
import net.minecraft.client.render.tessellator.TessellatorGeneral;
import net.minecraft.client.render.tessellator.TessellatorTerrainImpl;
import net.minecraft.core.block.Block;
import net.minecraft.core.util.helper.Direction;
import net.minecraft.core.world.WorldSource;
import net.minecraft.core.world.pos.TilePos;
import net.minecraft.core.world.pos.TilePosc;

public final class LodMesh {
    private LodMesh() { }

    public interface Chunk {
        VertexBuffer.Entry<?>[] openhouse$lod();
        boolean[] openhouse$lodVis();
        TilePos openhouse$lodPos();
    }

    public interface Region {
        RenderList<?>[] openhouse$lists();
    }
    public static final int DEEP_I = 0, OUTER_I = 1;

    static final TessellatorTerrainImpl DEEP = new TessellatorTerrainImpl(2097152), OUTER = new TessellatorTerrainImpl(2097152);
    public static final LodSplit SPLIT = new LodSplit(OUTER, DEEP);
    static boolean started;
    public static boolean culled_any;

    public static boolean is_leaves_model(Object m) { return m instanceof BlockModelGenericLeaves; }

    static void start(TerrainRendererMultiDraw tr, TilePos sp) {
        RenderRegion<?> r = tr.getRenderRegionAtBlockPos(sp.x, sp.z);
        for (TessellatorTerrainImpl t : new TessellatorTerrainImpl[] { OUTER, DEEP }) {
            t.startDrawingQuads();
            t.setTranslation(-(r.posX << 9), 0.0, -(r.posZ << 9));
        }
        SPLIT.to = OUTER; SPLIT.corners = 0; SPLIT.next_deep = false;
    }

    public interface Render { boolean call(TessellatorGeneral t); }

    public static boolean split(TerrainRendererMultiDraw tr, TilePos sp, WorldSource w, TilePosc p, Render draw) {
        long t0 = System.nanoTime();
        try {
            if (!started) { start(tr, sp); depth_grid(w, sp); culled_any = false; started = true; }

            SPLIT.setLightmapCoord2i(15, 15);
            SPLIT.setColor4i(255, 255, 255, 255);
            SPLIT.setTextureUV(0.0, 0.0);
            SPLIT.setShade1i(255);
            Lod.mode = Lod.DEEP;
            try { return draw.call(SPLIT); } finally { Lod.mode = Lod.NORMAL; SPLIT.next_deep = false; }
        } finally { Lod.split_ns += System.nanoTime() - t0; Lod.split_calls++; }
    }

    static final int G = 18, CAP = 3;
    static final byte[] depth = new byte[G * G * G];
    static int gx, gy, gz;
    static final java.util.IdentityHashMap<Block<?>, Boolean> is_leaf = new java.util.IdentityHashMap<>();

    static boolean leaf(Block<?> b) {
        if (b == null) return false;
        Boolean v = is_leaf.get(b);
        if (v == null) { v = BlockModelDispatcher.getInstance().getDispatch(b) instanceof BlockModelGenericLeaves; is_leaf.put(b, v); }
        return v;
    }

    static void depth_grid(WorldSource w, TilePos sp) {
        gx = sp.x - 1; gy = sp.y - 1; gz = sp.z - 1;
        TilePos c = new TilePos(0, 0, 0);
        for (int i = 0; i < depth.length; i++) {
            int x = i % G, z = (i / G) % G, y = i / (G * G);
            c.x = gx + x; c.y = gy + y; c.z = gz + z;
            boolean lf;
            try { lf = leaf(w.getBlockType(c)); } catch (Throwable e) { lf = false; }
            depth[i] = (byte) (lf ? CAP : 0);
        }
        mark(1, 0);
        mark(2, 1);
    }

    static void mark(int level, int next_to) {
        for (int i = 0; i < depth.length; i++) {
            if (depth[i] != CAP) continue;
            int x = i % G, z = (i / G) % G, y = i / (G * G);
            if (level == 1 && (x == 0 || y == 0 || z == 0 || x == G - 1 || y == G - 1 || z == G - 1)) { depth[i] = 1; continue; }
            if ((x > 0 && depth[i - 1] == next_to) || (x < G - 1 && depth[i + 1] == next_to)
                    || (z > 0 && depth[i - G] == next_to) || (z < G - 1 && depth[i + G] == next_to)
                    || (y > 0 && depth[i - G * G] == next_to) || (y < G - 1 && depth[i + G * G] == next_to)) depth[i] = (byte) level;
        }
    }
    static int depth_at(int x, int y, int z) {
        x -= gx; y -= gy; z -= gz;
        if (x < 0 || y < 0 || z < 0 || x >= G || y >= G || z >= G) return 0;
        return depth[(y * G + z) * G + x];
    }

    public static boolean deep_face(TilePosc p, Direction d) {
        return depth_at(p.x(), p.y(), p.z()) >= CAP && depth_at(p.x() + d.offsetX(), p.y() + d.offsetY(), p.z() + d.offsetZ()) >= CAP;
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    public static void upload(TerrainRendererMultiDraw tr, Object vertex_config, Chunk c, boolean section_visible) {
        if (!started) return;
        started = false;
        TilePos sp = c.openhouse$lodPos();
        RenderList[] lists = ((Region) tr.getRenderRegionAtBlockPos(sp.x, sp.z)).openhouse$lists();
        boolean[] vis = c.openhouse$lodVis();
        VertexBuffer.Entry[] e = c.openhouse$lod();
        OUTER.drawing = false;
        DEEP.drawing = false;
        if (lists[OUTER_I] == null) lists[OUTER_I] = new RenderList(tr.vertexBuffer, (net.minecraft.client.render.terrain.VertexConfig) vertex_config, 8192);
        vis[OUTER_I] = section_visible;
        e[OUTER_I] = lists[OUTER_I].add(OUTER.data, vis[OUTER_I]);
        if (culled_any) {
            if (lists[DEEP_I] == null) lists[DEEP_I] = new RenderList(tr.vertexBuffer, (net.minecraft.client.render.terrain.VertexConfig) vertex_config, 8192);
            vis[DEEP_I] = section_visible && want_deep(sp);
            e[DEEP_I] = lists[DEEP_I].add(DEEP.data, vis[DEEP_I]);
        }
        OUTER.setTranslation(0, 0, 0);
        DEEP.setTranslation(0, 0, 0);
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    public static void delete(TerrainRendererMultiDraw tr, Chunk c) {
        VertexBuffer.Entry[] e = c.openhouse$lod();
        if (e[0] == null && e[1] == null) return;
        TilePos sp = c.openhouse$lodPos();
        RenderList[] lists = ((Region) tr.getRenderRegionAtBlockPos(sp.x, sp.z)).openhouse$lists();
        for (int i = 0; i < 2; i++) {
            if (e[i] != null && lists[i] != null) lists[i].remove(e[i]);
            e[i] = null;
        }
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    public static void cull(TerrainRendererMultiDraw tr, Chunk c, boolean section_visible) {
        VertexBuffer.Entry[] e = c.openhouse$lod();
        if (e[0] == null && e[1] == null) return;
        TilePos sp = c.openhouse$lodPos();
        boolean[] vis = c.openhouse$lodVis();
        boolean a = e[DEEP_I] != null && section_visible && want_deep(sp), b = e[OUTER_I] != null && section_visible;
        if (a == vis[DEEP_I] && b == vis[OUTER_I]) return;
        RenderList[] lists = ((Region) tr.getRenderRegionAtBlockPos(sp.x, sp.z)).openhouse$lists();
        if (e[DEEP_I] != null && a != vis[DEEP_I] && lists[DEEP_I] != null) lists[DEEP_I].setVisible(e[DEEP_I], a);
        if (e[OUTER_I] != null && b != vis[OUTER_I] && lists[OUTER_I] != null) lists[OUTER_I].setVisible(e[OUTER_I], b);
        vis[DEEP_I] = a; vis[OUTER_I] = b;
    }

    static boolean want_deep(TilePos sp) {
        if (!Lod.in_use) return true;
        if (Lod.SHOW.equals("near")) return true;
        if (Lod.SHOW.equals("far")) return false;
        return Lod.dmin(sp.x, sp.y, sp.z) < Lod.far;
    }
}
