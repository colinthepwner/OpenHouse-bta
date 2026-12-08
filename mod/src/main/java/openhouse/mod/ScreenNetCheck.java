package openhouse.mod;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.ButtonElement;
import net.minecraft.client.gui.Screen;
import net.minecraft.core.lang.I18n;
import openhouse.NetCheck;
import org.jetbrains.annotations.NotNull;
import org.lwjgl.input.Keyboard;

public final class ScreenNetCheck extends Screen {
    private final Screen back;
    private NetCheck.Result r;
    private boolean checking;
    private ButtonElement cont, again;

    public ScreenNetCheck(Screen back, NetCheck.Result r) { super(back); this.back = back; this.r = r; }

    @Override public void init() {
        I18n t = I18n.getInstance();
        buttons.clear();
        int y = Math.min(height - 28, bottom() + 14);
        again = add(new ButtonElement(1, width / 2 - 154, y, 150, 20, t.translateKey("gui.openhouse.netcheck.again")));
        cont = add(new ButtonElement(0, width / 2 + 4, y, 150, 20, t.translateKey("gui.openhouse.netcheck.continue")));
    }

    @Override protected void buttonClicked(@NotNull ButtonElement b) {
        if (b == cont) mc.displayScreen(back);
        else if (b == again && !checking) {
            checking = true;
            again.enabled = false;
            NetCheck.startInBackground();
        }
    }

    @Override public void tick() {
        super.tick();
        if (checking && NetCheck.result != null) {
            checking = false;
            r = NetCheck.result;
            again.enabled = !r.sig().isEmpty();
            NetCheck.shouldShow(OpenHouseMod.gameDir(), r);
            init();
            again.enabled = !r.sig().isEmpty();
        }
    }

    @Override public void keyPressed(char c, int key, int mx, int my) {
        if (key == Keyboard.KEY_ESCAPE || key == Keyboard.KEY_RETURN) buttonClicked(cont);
    }

    private List<Object[]> rows() {
        I18n t = I18n.getInstance();
        List<Object[]> out = new ArrayList<>();
        int w = Math.min(width - 40, 360);
        if (checking) { out.add(new Object[] { t.translateKey("gui.openhouse.netcheck.checking"), 0xC0C0C0, 0 }); return out; }
        List<String> codes = new ArrayList<>(r.codes);
        codes.remove("strict");
        if (codes.isEmpty()) { out.add(new Object[] { t.translateKey("gui.openhouse.netcheck.good"), 0x80FF80, 0 }); return out; }
        for (String c : codes) {
            String why = t.translateKey("gui.openhouse.netcheck." + c + ".why"), tip = t.translateKey("gui.openhouse.netcheck." + c + ".tip");
            if (why.startsWith("gui.")) continue;
            for (String l : wrap(why, w)) out.add(new Object[] { l, 0xFFFFFF, 0 });
            if (!tip.startsWith("gui.")) for (String l : wrap(tip, w)) out.add(new Object[] { l, 0xA0A0A0, 0 });
            out.get(out.size() - 1)[2] = 8;
        }
        return out;
    }

    private int top() { return Math.max(20, height / 2 - 20 - (rows().size() * 11) / 2 - 20); }
    private int bottom() { int y = top() + 26; for (Object[] row : rows()) y += 11 + (int) row[2]; return y; }

    private List<String> wrap(String s, int w) {
        List<String> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : s.split(" ")) {
            String next = line.length() == 0 ? word : line + " " + word;
            if (line.length() > 0 && openhouse.mod.Txt.width(next) > w) { out.add(line.toString()); line = new StringBuilder(word); }
            else { line.setLength(0); line.append(next); }
        }
        if (line.length() > 0) out.add(line.toString());

        int n = out.size();
        if (n >= 2 && !out.get(n - 1).contains(" ") && out.get(n - 2).contains(" ")) {
            String prev = out.get(n - 2);
            int cut = prev.lastIndexOf(' ');
            out.set(n - 2, prev.substring(0, cut));
            out.set(n - 1, prev.substring(cut + 1) + " " + out.get(n - 1));
        }
        return out;
    }

    @Override public void render(int mx, int my, float pt) {
        renderBackground();
        I18n t = I18n.getInstance();
        int cx = width / 2, y = top();
        boolean bad = r.bad() && !checking;
        String title = t.translateKey(checking || r.sig().isEmpty() ? "gui.openhouse.netcheck.title.check" : bad ? "gui.openhouse.netcheck.title.bad" : "gui.openhouse.netcheck.title.slow");
        List<Object[]> all = rows();
        int ph = 26 + 4;
        CharSequence[] ws = new CharSequence[all.size()];
        for (int i = 0; i < ws.length; i++) { ws[i] = (String) all.get(i)[0]; ph += 11 + (int) all.get(i)[2]; }
        ScreenRoomCode.head(title, cx, y, bad ? 0xFFFF55 : 0xFFFFFF, ph, ws);
        y += 26;
        for (Object[] row : all) {
            drawStringCenteredShadow(fontRenderer, (String) row[0], cx, y, (int) row[1]);
            y += 11 + (int) row[2];
        }
        super.render(mx, my, pt);
    }
}
