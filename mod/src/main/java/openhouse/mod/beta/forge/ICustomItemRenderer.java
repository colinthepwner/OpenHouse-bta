package openhouse.mod.beta.forge;

import openhouse.mod.beta.game.RenderBlocks;

public interface ICustomItemRenderer {
    void renderInventory(RenderBlocks rb, int id, int meta);
}
