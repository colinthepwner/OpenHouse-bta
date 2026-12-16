package openhouse.mod.beta.forge;

import openhouse.mod.beta.game.Block;
import openhouse.mod.beta.game.RenderBlocks;

public class MinecraftForgeClient {
    public static void registerHighlightHandler(IHighlightHandler h) { ForgeHooksClient.highlighters.add(h); }
    public static void bindTexture(String sheet, int sub) { ForgeHooksClient.bind(sheet); }
    public static void bindTexture(String sheet) { ForgeHooksClient.bind(sheet); }
    public static void unbindTexture() { ForgeHooksClient.bind(null); }

    public static void preloadTexture(String sheet) { }
    public static void renderBlock(RenderBlocks rb, Block b, int x, int y, int z) { ForgeHooksClient.block(rb, b, x, y, z); }
    public static int getRenderPass() { return ForgeHooksClient.pass; }
    public static void registerCustomItemRenderer(int id, ICustomItemRenderer r) {
        ForgeHooksClient.item_renderers.put(id, r);
        if (!openhouse.mod.beta.Beta.server()) openhouse.mod.beta.client.BetaItemModels.theirs(id);
    }
    public static ICustomItemRenderer getCustomItemRenderer(int id) { return ForgeHooksClient.item_renderers.get(id); }
}
