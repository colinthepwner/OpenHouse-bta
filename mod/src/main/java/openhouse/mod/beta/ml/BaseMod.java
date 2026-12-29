package openhouse.mod.beta.ml;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.world.World;
import net.minecraft.core.world.WorldSource;
import openhouse.mod.beta.game.Block;
import openhouse.mod.beta.game.Minecraft;

import java.util.Map;
import java.util.Random;

public abstract class BaseMod {
    public BaseMod() { }

    public String Version() { return ""; }

    public void ModsLoaded() { }
    public boolean OnTickInGame(Minecraft mc) { return false; }
    public boolean OnTickInGUI(Minecraft mc, openhouse.mod.beta.game.GuiScreen screen) { return false; }
    public void KeyboardEvent(openhouse.mod.beta.game.KeyBinding key) { }
    @SuppressWarnings("rawtypes") public void AddRenderer(Map map) { }
    public void RegisterAnimation(Minecraft mc) { }
    public void GenerateSurface(World w, Random r, int x, int z) { }
    public void GenerateNether(World w, Random r, int x, int z) { }
    public int AddFuel(int id) { return 0; }
    public void TakenFromCrafting(Player p, ItemStack s) { }
    public void TakenFromFurnace(Player p, ItemStack s) { }
    public void OnItemPickup(Player p, ItemStack s) { }
    public boolean DispenseEntity(World w, double x, double y, double z, int dx, int dz, ItemStack s) { return false; }
    public boolean RenderWorldBlock(openhouse.mod.beta.game.RenderBlocks rb, WorldSource w, int x, int y, int z, Block b, int model) { return false; }
    public void RenderInvBlock(openhouse.mod.beta.game.RenderBlocks rb, Block b, int meta, int model) { }

    public String toString() { return (getClass().getName() + " " + Version()).trim(); }
}
