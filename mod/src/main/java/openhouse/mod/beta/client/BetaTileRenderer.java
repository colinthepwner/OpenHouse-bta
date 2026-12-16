package openhouse.mod.beta.client;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.render.TileEntityRenderDispatcher;
import net.minecraft.client.render.tessellator.TessellatorGeneral;
import net.minecraft.client.render.tileentity.TileEntityRenderer;
import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.world.World;
import openhouse.mod.beta.Beta;
import openhouse.mod.beta.game.TileEntitySpecialRenderer;
import openhouse.mod.beta.ml.ModLoader;

public final class BetaTileRenderer extends TileEntityRenderer<TileEntity> {
    static final Map<TileEntitySpecialRenderer, BetaTileRenderer> OF = new WeakHashMap<>();
    final TileEntitySpecialRenderer r;
    BetaTileRenderer(TileEntitySpecialRenderer r) { this.r = r; synchronized (OF) { OF.put(r, this); } }

    @Override public void doRender(TessellatorGeneral t, TileEntity te, double x, double y, double z, float pt) {
        Brush.renderer("tile renderer ", r, () -> r.renderTileEntityAt(te, x, y, z, pt));
    }
    @Override public void onWorldChanged(World w) { super.onWorldChanged(w); try { r.method_1062(w); } catch (Throwable ignored) { } }

    public static TileEntitySpecialRenderer wrap(TileEntityRenderer<TileEntity> b) {
        if (b == null) return null;
        if (b instanceof BetaTileRenderer) return ((BetaTileRenderer) b).r;
        return new TileEntitySpecialRenderer() {
            @Override public void renderTileEntityAt(TileEntity t, double x, double y, double z, float pt) { b.doRender(net.minecraft.client.render.renderer.GLRenderer.getTessellator(), t, x, y, z, pt); }
        };
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void add(TileEntityRenderDispatcher d) {
        for (Map.Entry<Class<?>, TileEntitySpecialRenderer> e : ModLoader.TILE_RENDERERS.entrySet()) {
            try {
                BetaTileRenderer b;
                synchronized (OF) { b = OF.get(e.getValue()); }
                if (b == null) b = new BetaTileRenderer(e.getValue());
                d.assignRenderer((Class) e.getKey(), b);
                e.getValue().setTileEntityRenderer(openhouse.mod.beta.game.TileEntityRenderer.instance);
            } catch (Throwable t) { Beta.log("tile renderer for " + e.getKey() + ": " + t); }
        }
    }
}
