package openhouse.mod.beta.game;

import openhouse.mod.beta.client.GL11;

public class GuiSlider extends GuiButton {
    public float sliderValue = 1.0F;
    public boolean dragging = false;
    public EnumOptions idFloat = null;

    public GuiSlider(int id, int x, int y, EnumOptions o, String s, float v) { super(id, x, y, 150, 20, s); idFloat = o; sliderValue = v; }
    @Override public int getHoverState(boolean over) { return 0; }
    private void slide(Minecraft mc, int x) {
        sliderValue = Math.max(0F, Math.min(1F, (float) (x - (xPosition + 4)) / (float) (width - 8)));
        mc.field_2824.setOptionFloatValue(idFloat, sliderValue);
        displayString = mc.field_2824.getKeyBinding(idFloat);
    }
    @Override public void mouseDragged(Minecraft mc, int x, int y) {
        if (!enabled2) return;
        if (dragging) slide(mc, x);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        drawTexturedModalRect(xPosition + (int) (sliderValue * (float) (width - 8)), yPosition, 0, 66, 4, 20);
        drawTexturedModalRect(xPosition + (int) (sliderValue * (float) (width - 8)) + 4, yPosition, 196, 66, 4, 20);
    }
    @Override public boolean mousePressed(Minecraft mc, int x, int y) {
        if (!super.mousePressed(mc, x, y)) return false;
        slide(mc, x);
        return dragging = true;
    }
    @Override public void mouseReleased(int x, int y) { dragging = false; }
}
