package openhouse.mod;

import net.minecraft.core.data.registry.Registries;

public final class OwnRecipes {
    private OwnRecipes() { }

    public static void back() {
        try {
            if (Registries.RECIPES_LOCAL_COPY == null || Registries.RECIPES == Registries.RECIPES_LOCAL_COPY) return;
            Registries.RECIPES = Registries.RECIPES_LOCAL_COPY;
            OpenHouseMod.LOG.info("the last server's recipes were still in: back on this game's own");
        } catch (Throwable t) {
            OpenHouseMod.LOG.info("couldn't put this game's own recipes back: {}", t.toString());
            return;
        }

        try {
            net.minecraft.client.gui.guidebook.search.GuidebookPageSearch.searchField.setText("");
            net.minecraft.client.gui.guidebook.GuidebookPageManager.searchQuery = net.minecraft.core.data.registry.recipe.SearchQuery.resolve("");
            net.minecraft.client.gui.guidebook.ScreenGuidebook.getPageManager().updatePages();
        } catch (Throwable ignored) { }
    }
}
