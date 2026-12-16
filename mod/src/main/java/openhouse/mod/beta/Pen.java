package openhouse.mod.beta;

import net.minecraft.core.item.ItemStack;
import net.minecraft.core.player.inventory.slot.Slot;

public class Pen {
    public static final Pen P = pick();
    static Pen pick() {
        if (!Beta.server()) try { return (Pen) Class.forName(Beta.HERE + ".client.Draw").getDeclaredConstructor().newInstance(); }
        catch (Throwable t) { Beta.log("no drawing for beta screens: " + t); }
        return new Pen();
    }

    public void rect(int x0, int y0, int x1, int y1, int top, int bottom) { }
    public void modal(int x, int y, float z, int u, int v, int w, int h) { }

    public void dirt(int x0, int y0, int x1, int y1, int scroll, int tint) { }
    public void text(String s, int x, int y, int color, boolean shadow) { }
    public int width(String s) { return s.length() * 6; }
    public void slot(Slot s) { }

    public void flat() { }
    public void deep() { }
    public void sound(String s, float vol, float pitch) { }
    public void sound_at(String s, float x, float y, float z, float vol, float pitch) { }

    public void me(int x, int y, int scale, float dx, float dy) { }
    public void record(String s, float x, float y, float z) { }
    public String clipboard() { return null; }
}
