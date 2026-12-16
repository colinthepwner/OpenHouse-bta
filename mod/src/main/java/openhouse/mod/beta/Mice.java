package openhouse.mod.beta;

import org.lwjgl.input.Mouse;

public final class Mice {
    private Mice() { }
    static final boolean SRV = Beta.server();
    static int ev_x, ev_y, ev_btn, ev_wheel, held;
    static boolean ev_down;

    public static void event(int x, int y, int btn, boolean down, int wheel) {
        ev_x = x; ev_y = y; ev_btn = btn; ev_down = down; ev_wheel = wheel;
        if (btn >= 0 && btn < 31) held = down ? held | 1 << btn : held & ~(1 << btn);
    }

    public static boolean next() {
        if (SRV || !Mouse.next()) return false;
        openhouse.mod.beta.client.ClientGuis.mouse_read();
        return true;
    }
    public static int getEventX() { return SRV ? ev_x : Mouse.getEventX(); }
    public static int getEventY() { return SRV ? ev_y : Mouse.getEventY(); }
    public static int getEventDX() { return SRV ? 0 : Mouse.getEventDX(); }
    public static int getEventDY() { return SRV ? 0 : Mouse.getEventDY(); }
    public static int getEventButton() { return SRV ? ev_btn : Mouse.getEventButton(); }
    public static boolean getEventButtonState() { return SRV ? ev_down : Mouse.getEventButtonState(); }
    public static int getEventDWheel() { return SRV ? ev_wheel : Mouse.getEventDWheel(); }
    public static int getX() { return SRV ? ev_x : Mouse.getX(); }
    public static int getY() { return SRV ? ev_y : Mouse.getY(); }
    public static int getDX() { return SRV ? 0 : Mouse.getDX(); }
    public static int getDY() { return SRV ? 0 : Mouse.getDY(); }
    public static int getDWheel() { return SRV ? 0 : Mouse.getDWheel(); }
    public static boolean isButtonDown(int b) { return SRV ? (held & 1 << b) != 0 : Mouse.isButtonDown(b); }
    public static boolean isGrabbed() { return !SRV && Mouse.isGrabbed(); }
    public static boolean isCreated() { return SRV || Mouse.isCreated(); }
    public static void setGrabbed(boolean on) { if (!SRV) Mouse.setGrabbed(on); }
    public static void setCursorPosition(int x, int y) { if (!SRV) Mouse.setCursorPosition(x, y); }
    public static boolean isInsideWindow() { return SRV || Mouse.isInsideWindow(); }
    public static Cursor setNativeCursor(Cursor c) { return SRV ? null : openhouse.mod.beta.client.Cursors.show(c); }
    public static boolean hasWheel() { return true; }
    public static int getButtonCount() { return 3; }
}
