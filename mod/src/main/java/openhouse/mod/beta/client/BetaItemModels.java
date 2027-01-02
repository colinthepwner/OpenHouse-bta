package openhouse.mod.beta.client;

import net.minecraft.client.render.block.model.BlockModel;
import net.minecraft.client.render.block.model.BlockModelDispatcher;
import net.minecraft.client.render.item.model.ItemModel;
import net.minecraft.client.render.item.model.ItemModelDispatcher;
import net.minecraft.client.render.item.model.ItemModelStandard;
import net.minecraft.client.render.texture.stitcher.IconCoordinate;
import net.minecraft.client.render.texture.stitcher.TextureRegistry;
import net.minecraft.client.render.renderer.BlendFactor;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.client.render.renderer.Shaders;
import net.minecraft.client.render.renderer.State;
import net.minecraft.client.render.tessellator.TessellatorGeneral;
import net.minecraft.core.block.Block;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.item.ItemStack;
import openhouse.mod.beta.Beta;
import openhouse.mod.beta.SItem;

import openhouse.mod.beta.forge.ForgeHooksClient;
import openhouse.mod.beta.forge.ICustomItemRenderer;
import openhouse.mod.beta.game.Item;
import openhouse.mod.beta.game.ItemBlock;
import org.joml.Matrix4f;
import org.useless.dragonfly.DisplayPos;
import openhouse.mod.beta.ml.ModLoader;

public final class BetaItemModels {
    private BetaItemModels() { }

    public static void add(ItemModelDispatcher d) {
        for (Item it : Item.own()) {
            try { d.addDispatch(posed(new Model(it))); } catch (Throwable t) { Beta.log("no item model for " + it + ": " + t); }
        }
        made = d;
        for (int id : ForgeHooksClient.rendered()) theirs(id);
    }
    static ItemModelDispatcher made;

    public static void theirs(int id) {
        if (made == null || SItem.get_itemsList()[id] instanceof Item) return;
        for (net.minecraft.core.item.Item i : net.minecraft.core.item.Item.itemsList) {
            if (i == null || i instanceof Item || Beta.item_to_beta(i.id) != id) continue;
            ItemModel was = made.getDispatch(i);
            if (!(was instanceof Model)) made.addDispatch(new Model(i, id, was));
        }
    }

    static ItemModelStandard posed(Model m) throws Exception {
        if (m.cube == null || !openhouse.gate.Gate.v7()) return m;
        java.util.function.ToIntFunction<ItemStack> meta = s -> Beta.to_bta_meta(m.it.id, m.it.getPlacedBlockMetadata(openhouse.mod.beta.SItemStack.get_itemDamage(s)));
        return (ItemModelStandard) Class.forName("openhouse.v" + openhouse.gate.Gate.copy() + ".CubeItem").getConstructors()[0].newInstance(m.it, m.cube, m, meta);
    }

    public static IconCoordinate icon(int slot) {
        String k = ModLoader.ITEMS.get(slot);
        if (k == null) k = Vanilla.items(slot);
        IconCoordinate c = k == null ? null : TextureRegistry.getTexture(k);
        return c != null ? c : ItemModelStandard.ITEM_TEXTURE_UNASSIGNED;
    }

    static final class Model extends ItemModelStandard {

        final Item it;
        final int num;
        final ItemModel was;

        final BlockModel<?> cube;
        Model(Item it) {
            super(it);
            this.it = it;
            num = it.shiftedIndex;
            was = null;
            Block<?> b = it instanceof ItemBlock && it.id < Blocks.blocksList.length ? Blocks.blocksList[it.id] : null;
            cube = b == null ? null : BlockModelDispatcher.getInstance().getDispatch(b);

            if (it.isFull3D()) { if (openhouse.gate.Gate.v7()) Pose7.tool(this); else Pose.tool(this); }
        }
        Model(net.minecraft.core.item.Item van, int num, ItemModel was) { super(van, false); it = null; cube = null; this.num = num; this.was = was; }
        @Override public IconCoordinate getIcon(Entity e, ItemStack s) {
            if (it == null) return was.getIcon(e, s);

            try {
                int slot = it.getIconIndex(s);
                if (it instanceof openhouse.mod.beta.game.ItemBlock) return BetaModels.icon(openhouse.mod.beta.game.Block.blocksList[((openhouse.mod.beta.game.ItemBlock) it).getBlockID()], slot);
                IconCoordinate own = ModSheets.icon(it, slot);
                return own != null ? own : icon(slot);
            } catch (Throwable t) { return ItemModelStandard.ITEM_TEXTURE_MISSING; }
        }

        boolean cube() { return cube != null && cube.shouldItemRender3d() || forge() != null; }
        int num() { return it != null ? it.shiftedIndex : num; }
        ICustomItemRenderer forge() { return ForgeHooksClient.item_renderer(num()); }
        @Override public DisplayPos getDisplayPos(String id) { return !cube() ? super.getDisplayPos(id) : cube == null && id.equals("gui") ? Pose.SLOT : (cube != null ? cube : BlockModelDispatcher.getInstance().getDispatch(Blocks.STONE)).getItemDisplayPos(id); }

        void solid(TessellatorGeneral t, ItemStack s, byte light) {
            ICustomItemRenderer r = forge();
            if (r == null) { cube.renderStandalone(t, s.getMetadata(), light); return; }
            int col = GLRenderer.getColor(), n = GL11.deep();
            Object[] was = Brush.open(Brush.ITEM, t, light);
            try { Brush.home(it); r.renderInventory(BetaModels.rb, num(), openhouse.mod.beta.SItemStack.get_itemDamage(s)); }
            catch (Throwable e) { Beta.log_once("drawing " + item + " as an item: " + e + BetaModels.at(e)); }
            finally { Brush.close(was); GL11.back_to(n); BetaModels.reset(BetaModels.rb); GLRenderer.setColor1i(col); }
        }
        @Override public void render(TessellatorGeneral t, Entity e, ItemStack s, String pos, boolean thick, int n, byte light, float pt, boolean left) {
            if (!cube()) { super.render(t, e, s, pos, thick, n, light, pt, left); return; }
            random.setSeed(187L);
            GLRenderer.setShader(Shaders.ITEM);
            DisplayPos d = getDisplayPos(pos);
            Matrix4f m = GLRenderer.modelM4f();
            float f = left ? -1f : 1f;
            m.translate(d.tx * f, d.ty, d.tz).rotateX((float) Math.toRadians(d.rx)).rotateY((float) Math.toRadians(d.ry * f)).rotateZ((float) Math.toRadians(d.rz * f)).scale(d.sx, d.sy, d.sz);
            for (int i = 0; i < n; i++) {
                float x = i == 0 ? 0f : (random.nextFloat() * 2f - 1f) * 0.2f / d.sx, y = i == 0 ? 0f : (random.nextFloat() * 2f - 1f) * 0.2f / d.sy, z = i == 0 ? 0f : (random.nextFloat() * 2f - 1f) * 0.2f / d.sz;
                m.translate(x, y, z);
                renderSingle(t, e, s, thick, light, getColor(s), pt, left);
                m.translate(-x, -y, -z);
            }
        }
        @Override protected void renderSingle(TessellatorGeneral t, Entity e, ItemStack s, boolean thick, byte light, int color, float pt, boolean left) {
            if (!cube()) { super.renderSingle(t, e, s, thick, light, color, pt, left); return; }
            TextureRegistry.worldAtlas.bind();
            solid(t, s, light);
        }
        @Override public void renderGui(TessellatorGeneral t, Entity e, ItemStack s, int x, int y, byte light, float pt) {
            if (!cube()) { super.renderGui(t, e, s, x, y, light, pt); return; }
            GLRenderer.pushFrame();
            GLRenderer.setShader(Shaders.ITEM);
            GLRenderer.enableState(State.BLEND);
            GLRenderer.setBlendFunc(BlendFactor.SRC_ALPHA, BlendFactor.ONE_MINUS_SRC_ALPHA);
            GLRenderer.enableState(State.CULL_FACE);
            GLRenderer.modelM4f().translate(x + 8, y + 8, 8f).scale(16f, -16f, 16f);
            render(t, e, s, "gui", false, 1, light, pt, false);
            GLRenderer.popFrame();
        }
        @Override public void renderItemEntity(TessellatorGeneral t, ItemStack s, boolean thick, int n, int ticks, float yaw, byte light, float pt) {
            if (!cube()) { super.renderItemEntity(t, s, thick, n, ticks, yaw, light, pt); return; }
            GLRenderer.enableState(State.BLEND);
            GLRenderer.modelM4f().rotateY((float) Math.toRadians(yaw));
            render(t, null, s, "ground", thick, n, light, pt, false);
            GLRenderer.disableState(State.BLEND);
        }
        @Override public int getColor(ItemStack s) {
            if (it == null) return was instanceof ItemModelStandard ? ((ItemModelStandard) was).getColor(s) : 0xFFFFFF;
            try { return it.getColorFromDamage(s == null ? 0 : openhouse.mod.beta.SItemStack.get_itemDamage(s)); } catch (Throwable t) { return 0xFFFFFF; }
        }
    }
}
