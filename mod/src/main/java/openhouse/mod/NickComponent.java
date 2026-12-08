package openhouse.mod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.TextFieldElement;
import net.minecraft.client.gui.options.ScreenOptions;
import net.minecraft.client.gui.options.components.OptionsComponent;
import net.minecraft.core.lang.I18n;
import org.jetbrains.annotations.NotNull;
import org.lwjgl.input.Keyboard;

public class NickComponent implements OptionsComponent {
    static final int BOX_W = 100;
    private TextFieldElement box;
    private boolean hovered;

    @Override
    public void init(Minecraft mc) {
        box = new TextFieldElement(mc.currentScreen, mc.font, 0, 0, BOX_W - 2, 16, Nick.mine(), mc.session == null ? "" : mc.session.username);
        box.setMaxStringLength(NickRules.MAX);
    }

    @Override public int getHeight() { return 24; }

    @Override public String getTooltipTranslationKey() { return hovered ? "gui.openhouse.nick.tip" : null; }

    @Override
    public void render(@NotNull ScreenOptions so, int x, int y, int width, int rmx, int rmy) {
        Minecraft mc = Minecraft.getMinecraft();
        if (box == null) init(mc);
        String label = I18n.getInstance().translateKey("gui.openhouse.nick");
        hovered = rmx >= 0 && rmx <= width - BOX_W && rmy >= 2 && rmy <= getHeight() - 2;
        openhouse.mod.Txt.draw(label, x, y + getHeight() / 2 - 4, hovered ? -96 : -1, true);
        box.xPosition = x + width - BOX_W + 1;
        box.yPosition = y + 4;
        box.drawTextBox();
        box.updateCursor(mc, x + rmx, y + rmy);
    }

    @Override public void tick() { if (box != null) box.updateCursorCounter(); }

    @Override
    public void onMouseClick(int mb, int x, int y, int width, int rmx, int rmy) {
        if (box == null) return;
        boolean was = box.isFocused;
        box.mouseClicked(x + rmx, y + rmy, mb);
        if (mb == 1 && box.isHovered(x + rmx, y + rmy)) Nick.set("");
        if (was && !box.isFocused) Nick.set(box.getText());
    }

    @Override public void onMouseMove(int x, int y, int width, int rmx, int rmy) { }
    @Override public void onMouseRelease(int mb, int x, int y, int width, int rmx, int rmy) { }

    @Override
    public void onKeyPress(int key, char c) {
        if (box == null || !box.isFocused) return;
        if (key == Keyboard.KEY_RETURN) { box.setFocused(false); Nick.set(box.getText()); return; }
        box.textboxKeyTyped(c, key);
        String t = Nick.clean(box.getText());
        if (!t.equals(box.getText())) box.setText(t);
        Nick.set(t);
    }

    @Override public void onClose() { if (box != null) Nick.set(box.getText()); }

    @Override
    public boolean matchesSearchTerm(String term) {
        String t = term.toLowerCase();
        return I18n.getInstance().translateKey("gui.openhouse.nick").toLowerCase().contains(t) || "nickname".contains(t);
    }
}
