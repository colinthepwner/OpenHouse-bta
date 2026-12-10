package openhouse.mod;

import net.minecraft.client.render.block.model.BlockModel;
import net.minecraft.client.render.tessellator.TessellatorGeneral;
import net.minecraft.client.render.texture.stitcher.IconCoordinate;
import net.minecraft.core.world.WorldSource;
import net.minecraft.core.world.pos.TilePosc;

public final class CrackGuard {
    private CrackGuard() { }

    private static final java.util.Set<String> SAID = java.util.concurrent.ConcurrentHashMap.newKeySet();

    public interface Draw { boolean go(); }

    public static boolean render(TessellatorGeneral t, BlockModel<?> m, Draw d) {
        try { return d.go(); }
        catch (RuntimeException e) {
            String who = m == null ? "?" : m.getClass().getName();
            if (SAID.add(who)) OpenHouseMod.LOG.warn("{} broke drawing the breaking cracks ({}), drawing them with normals on instead", who, e.toString());
            fresh(t);
            try { t.setNormal(0f, 1f, 0f); return d.go(); }
            catch (RuntimeException again) { fresh(t); return false; }
        }
    }

    static void fresh(TessellatorGeneral t) {
        try { t.startDrawingQuads(); }
        catch (IllegalStateException drawing) { try { t.draw(); } catch (RuntimeException ignored) { } t.startDrawingQuads(); }
        t.lockColor();
        t.setLightmapCoord2i(15, 0);
    }

    public static boolean render(BlockModel<?> m, TessellatorGeneral t, WorldSource w, TilePosc at, IconCoordinate icon) {
        return render(t, m, () -> m.renderWithOverrideTexture(t, w, at, icon));
    }
}
