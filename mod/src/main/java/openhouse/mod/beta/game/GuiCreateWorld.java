package openhouse.mod.beta.game;

import net.minecraft.core.world.save.ISaveFormat;

public class GuiCreateWorld extends GuiScreen {
    public GuiScreen parentScreen;
    public GuiCreateWorld(GuiScreen g) { parentScreen = g; }
    public static String generateUnusedFolderName(ISaveFormat f, String n) { while (f.getLevelData(n) != null) n += "-"; return n; }
}
