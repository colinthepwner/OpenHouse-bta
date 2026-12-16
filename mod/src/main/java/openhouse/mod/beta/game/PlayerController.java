package openhouse.mod.beta.game;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.world.World;
import openhouse.mod.beta.Beta;
import openhouse.mod.beta.client.ClientGuis;

public class PlayerController {
    public final Minecraft mc;
    public boolean field_2105 = false;

    public PlayerController(Minecraft mc) { this.mc = mc; }
    public void method_1710(World w) { }
    public void clickBlock(int x, int y, int z, int side) { if (!Beta.server()) ClientGuis.dig(x, y, z, side, true); }
    public boolean sendBlockRemoved(int x, int y, int z, int side) { return !Beta.server() && ClientGuis.destroy(x, y, z, side); }
    public void sendBlockRemoving(int x, int y, int z, int side) { if (!Beta.server()) ClientGuis.dig(x, y, z, side, false); }
    public void resetBlockRemoving() { if (!Beta.server()) ClientGuis.dig_stop(); }
    public void setPartialTime(float pt) { }
    public float getBlockReachDistance() { return 5.0F; }
    public boolean sendUseItem(Player p, World w, ItemStack s) { return !Beta.server() && ClientGuis.use(p, w, s); }
    public void flipPlayer(Player p) { }
    public void updateController() { }
    public boolean shouldDrawHUD() { return mc.field_2806 == null || mc.field_2806.getGamemode().hasBlockConsumption(); }
    public void method_1718(Player p) { }
    public boolean sendPlaceBlock(Player p, World w, ItemStack s, int x, int y, int z, int side) { return !Beta.server() && ClientGuis.place(p, w, s, x, y, z, side); }
    public Player createPlayer(World w) { return mc.field_2806; }
    public void interactWithEntity(Player p, Entity e) { if (!Beta.server()) ClientGuis.interact(p, e, true); }
    public void attackEntity(Player p, Entity e) { if (!Beta.server()) ClientGuis.interact(p, e, false); }

    public ItemStack method_1708(int win, int slot, int btn, boolean shift, Player p) { return Beta.server() ? null : ClientGuis.click(win, slot, btn, shift, p); }
    public void method_1709(int win, Player p) { if (!Beta.server()) ClientGuis.closed(win, p); }
}
