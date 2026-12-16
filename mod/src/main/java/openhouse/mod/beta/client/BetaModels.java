package openhouse.mod.beta.client;

import net.minecraft.client.render.block.color.BlockColor;
import net.minecraft.client.render.block.color.BlockColorDispatcher;
import net.minecraft.client.render.block.model.BlockModel;
import net.minecraft.client.render.block.model.BlockModelDispatcher;
import net.minecraft.client.render.block.model.BlockModelStandard;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.client.render.tessellator.TessellatorGeneral;
import net.minecraft.client.render.texture.stitcher.IconCoordinate;
import net.minecraft.core.util.helper.Side;
import net.minecraft.core.world.WorldSource;
import net.minecraft.core.world.pos.TilePos;
import net.minecraft.core.world.pos.TilePosc;
import openhouse.mod.beta.Beta;
import openhouse.mod.beta.game.Block;
import openhouse.mod.beta.game.RenderBlocks;
import openhouse.mod.beta.game.Tessellator;
import openhouse.mod.beta.ml.ModLoader;
import org.joml.primitives.AABBd;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Map;

public final class BetaModels {
    private BetaModels() { }

    public static void add(Map<net.minecraft.core.block.Block<?>, BlockModel<?>> d) {
        table = d;
        for (Block b : new ArrayList<>(Block.own())) {
            try { d.put(b.block, of(b)); } catch (Throwable t) { Beta.log("no model for " + b + ": " + t); }
        }
    }

    static Map<net.minecraft.core.block.Block<?>, BlockModel<?>> table;
    static BlockColorDispatcher tints;
    public static void late() {
        if (table != null) add(table);
        if (tints != null) colors(tints);
    }

    public static void colors(BlockColorDispatcher d) {
        tints = d;
        for (Block b : new ArrayList<>(Block.own())) d.addDispatch(b.block, new BlockColor() {
            @Override public int getFallbackColor(int meta, int i) { try { return b.getRenderColor(Beta.to_beta_meta(b.block.id(), meta)); } catch (Throwable t) { return 0xFFFFFF; } }
            @Override public int getWorldColor(WorldSource w, TilePosc p, int i) { try { return b.colorMultiplier(w, p.x(), p.y(), p.z()); } catch (Throwable t) { return 0xFFFFFF; } }
        });
    }

    static final Map<Block, Model> models = new IdentityHashMap<>();
    static synchronized Model of(Block b) { return models.computeIfAbsent(b, Model::new); }

    static IconCoordinate icon(Object o, int slot) { IconCoordinate c = ModSheets.icon(o, slot); return c != null ? c : icon(slot); }
    static IconCoordinate icon(int slot) { return Pages.icon_or_pink(Pages.TERRAIN, Math.abs(slot)); }
    static IconCoordinate tex(Block b, WorldSource w, TilePosc p, Side s) {
        try { return icon(b, b.getBlockTexture(w, p.x(), p.y(), p.z(), s == null ? 0 : s.id)); } catch (Throwable t) { return BlockModelStandard.BLOCK_TEXTURE_MISSING; }
    }
    static IconCoordinate tex(Block b, Side s, int meta) {
        try { return icon(b, b.getBlockTextureFromSideAndMetadata(s == null ? 0 : s.id, Beta.to_beta_meta(b.block.id(), meta))); } catch (Throwable t) { return BlockModelStandard.BLOCK_TEXTURE_MISSING; }
    }

    static final RenderBlocks rb = new RenderBlocks();

    static final class Model extends BlockModelStandard<Block> {
        final Block b;
        @SuppressWarnings("unchecked") Model(Block b) { super((net.minecraft.core.block.Block<Block>) b.block); this.b = b; if (!openhouse.gate.Gate.v7()) Pose.slot(this); }
        @Override public IconCoordinate getBlockTexture(WorldSource w, TilePosc p, Side s) { return tex(b, w, p, s); }
        @Override public IconCoordinate getBlockTextureFromSideAndMetadata(Side s, int meta) { return tex(b, s, meta); }
        @Override public int renderLayer() { try { return b.getRenderBlockPass() > 0 ? 1 : 0; } catch (Throwable t) { return 0; } }
        @Override public boolean shouldSideBeColored(WorldSource w, TilePosc p, Side s, int meta) { return s == Side.TOP || b != Block.grass; }
        @Override public boolean shouldSideBeRendered(WorldSource w, org.joml.primitives.AABBdc box, TilePosc p, Side s) {
            try { return b.shouldSideBeRendered(w, p.x(), p.y(), p.z(), s.id); } catch (Throwable t) { return super.shouldSideBeRendered(w, box, p, s); }
        }
        @Override public boolean shouldItemRender3d() { try { return RenderBlocks.renderItemIn3d(b.getRenderType()); } catch (Throwable t) { return true; } }

        @Override public boolean render(TessellatorGeneral t, WorldSource w, TilePosc p) {
            synchronized (rb) {
                Object[] was = Brush.open(Brush.CHUNK, t, 0);
                Brush.home(b);
                Loose.start(b instanceof openhouse.mod.beta.forge.IMultipassRender ? openhouse.mod.beta.forge.MinecraftForgeClient.getRenderPass() == 1 : renderLayer() == 1);
                rb.blockAccess = w;
                rb.renderAllFaces = renderBlocks.renderAllFaces;
                try {

                    Tessellator.instance.startDrawingQuads();
                    return rb.renderBlockByRenderType(b, p.x(), p.y(), p.z());
                } catch (Throwable e) {
                    Beta.log_once("drawing " + b + ": " + e + at(e));
                    return false;
                } finally {
                    try { if (Tessellator.instance.isDrawing) Tessellator.instance.draw(); } catch (Throwable e) { Beta.log_once("drawing " + b + ": " + e + at(e)); }
                    Brush.close(was);
                    reset(rb);
                }
            }
        }
        @Override public void renderStandalone(TessellatorGeneral t, int meta, byte light) {
            int m = Beta.to_beta_meta(b.block.id(), meta), col = GLRenderer.getColor();
            int n = GL11.deep();
            synchronized (rb) {
                Object[] was = Brush.open(Brush.ITEM, t, light);
                try { Brush.home(b); rb.renderBlockOnInventory(b, m, 1f); }
                catch (Throwable e) { Beta.log_once("drawing " + b + " as an item: " + e + at(e)); }
                finally { Brush.close(was); GL11.back_to(n); reset(rb); GLRenderer.setColor1i(col); }
            }
        }

        static boolean box(TessellatorGeneral t, RenderBlocks rb, Block b, int x, int y, int z, float r, float g, float bl) {
            net.minecraft.client.render.block.model.RenderBlocks n = renderBlocks;
            IconCoordinate over = n.overrideBlockTexture;
            boolean all = n.renderAllFaces;
            if (over == null && rb.overrideBlockTexture >= 0) n.overrideBlockTexture = icon(rb.overrideBlockTexture);
            n.renderAllFaces = rb.renderAllFaces;
            n.flipTexture = rb.flipTexture;

            n.uvRotateEast = rb.field_86; n.uvRotateWest = rb.field_87; n.uvRotateSouth = rb.field_88; n.uvRotateNorth = rb.field_89; n.uvRotateTop = rb.field_90; n.uvRotateBottom = rb.field_91;
            try { return n.renderStandardBlock(t, rb.blockAccess, of(b), new AABBd(b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ), new TilePos(x, y, z), r, g, bl); }
            finally { n.resetRenderBlocks(); n.overrideBlockTexture = over; n.renderAllFaces = all; }
        }

        static IconCoordinate over() { return renderBlocks.overrideBlockTexture; }
    }

    public static boolean both_passes(Object m) { return m instanceof Model && ((Model) m).b instanceof openhouse.mod.beta.forge.IMultipassRender; }
    public static boolean in_pass(Object m, int pass) {
        openhouse.mod.beta.forge.ForgeHooksClient.pass(pass);
        try { return openhouse.mod.beta.forge.ForgeHooksClient.canRenderInPass(((Model) m).b, pass); } catch (Throwable t) { return pass == 0; }
    }
    static void reset(RenderBlocks rb) {
        rb.renderAllFaces = rb.flipTexture = rb.enableAO = false; rb.overrideBlockTexture = -1; rb.field_81 = true;
        rb.field_86 = rb.field_87 = rb.field_88 = rb.field_89 = rb.field_90 = rb.field_91 = 0;
    }
    static String at(Throwable e) { StackTraceElement[] s = e.getStackTrace(); return s.length > 0 ? " at " + s[0] + (s.length > 1 ? " < " + s[1] : "") : ""; }

    static final Map<Integer, Integer> slots = new java.util.concurrent.ConcurrentHashMap<>();
    public static int slot(Block v, int side, int meta) {
        if (side < 0 || side > 5) return v.blockIndexInTexture;
        int k = v.blockID << 8 | (meta & 15) << 4 | side;
        Integer got = slots.get(k);
        if (got != null) return got;
        try {
            BlockModel<?> m = BlockModelDispatcher.getInstance().getDispatch(Beta.bta_block(Beta.to_bta(v.blockID, meta & 15)));
            int bm = Beta.to_bta_meta(v.blockID, meta & 15);
            IconCoordinate c = m instanceof BlockModelStandard ? ((BlockModelStandard<?>) m).getBlockTextureFromSideAndMetadata(Side.fromId(side), bm)
                : m instanceof net.minecraft.client.render.block.model.generic.BlockModelGeneric ? m.getParticleTexture(Side.fromId(side), bm) : null;
            int s = c == null ? -1 : Vanilla.slot_of(c.namespaceId.toString());
            if (s < 0) s = v.blockIndexInTexture;
            slots.put(k, s);
            return s;
        } catch (Throwable t) { return v.blockIndexInTexture; }
    }
}
