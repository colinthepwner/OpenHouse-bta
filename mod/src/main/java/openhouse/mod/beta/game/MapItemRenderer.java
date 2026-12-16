package openhouse.mod.beta.game;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.world.saveddata.maps.ItemMapSavedData;

public class MapItemRenderer {
    public net.minecraft.client.render.MapItemRenderer van;
    public MapItemRenderer(FontRenderer f, GameSettings s, RenderEngine e) { }
    public void method_1046(Player p, RenderEngine e, ItemMapSavedData d) {
        if (d == null) return;
        if (van == null) van = new net.minecraft.client.render.MapItemRenderer();
        van.renderMap(net.minecraft.client.render.renderer.GLRenderer.getTessellator(), d);
    }
}
