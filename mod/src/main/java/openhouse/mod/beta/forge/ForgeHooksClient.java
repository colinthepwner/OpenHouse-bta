package openhouse.mod.beta.forge;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import openhouse.mod.beta.Beta;
import openhouse.mod.beta.client.Pages;
import openhouse.mod.beta.game.Block;
import openhouse.mod.beta.game.MovingObjectPosition;
import openhouse.mod.beta.game.RenderGlobal;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ForgeHooksClient {
    static final List<IHighlightHandler> highlighters = new ArrayList<>();
    static final Map<Integer, ICustomItemRenderer> item_renderers = new HashMap<>();
    static { ForgeHooks.on_renum.add((old, now) -> { ICustomItemRenderer r = item_renderers.remove(old); if (r != null) item_renderers.put(now, r); }); }
    static int pass = -1;

    public static String bound;

    static void bind(String sheet) {
        openhouse.mod.beta.game.Tessellator t = openhouse.mod.beta.game.Tessellator.instance;
        if (t.isDrawing) { int m = t.drawMode; t.draw(); t.startDrawing(m); }
        bound = sheet;
        Pages.bind(Pages.texture(sheet == null ? "/terrain.png" : sheet));
    }

    public static boolean highlights() { return !highlighters.isEmpty(); }
    public static boolean highlight(openhouse.mod.beta.game.RenderGlobal rg, net.minecraft.core.entity.player.Player p, openhouse.mod.beta.game.MovingObjectPosition hit, net.minecraft.core.item.ItemStack s, float pt) {
        for (IHighlightHandler h : highlighters) if (h.onBlockHighlight(rg, p, hit, 0, s, pt)) return true;
        return false;
    }

    static void block(openhouse.mod.beta.game.RenderBlocks rb, Block b, int x, int y, int z) {
        if (b == null) return;
        String was = bound;
        if (b instanceof ITextureProvider) bind(((ITextureProvider) b).getTextureFile());
        rb.renderBlockByRenderType(b, x, y, z);
        if (b instanceof ITextureProvider) bind(was);
    }
    public static boolean canRenderInPass(Block b, int pass) { return b instanceof IMultipassRender ? ((IMultipassRender) b).canRenderInPass(pass) : pass == b.getRenderBlockPass(); }
    public static void pass(int p) { pass = p; }
    public static Iterable<Integer> rendered() { return new ArrayList<>(item_renderers.keySet()); }
    public static ICustomItemRenderer item_renderer(int id) { return item_renderers.isEmpty() ? null : item_renderers.get(id); }
}
