package openhouse.mod;

import net.minecraft.client.gui.ButtonElement;
import net.minecraft.client.gui.Screen;
import net.minecraft.client.gui.TextFieldElement;
import net.minecraft.client.gui.ScreenConnecting;
import net.minecraft.core.lang.I18n;
import openhouse.Rtc;
import org.jetbrains.annotations.NotNull;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;
import java.util.List;

public final class ScreenRoomCode extends Screen {
    static final int ROW = 24;
    private final boolean direct;
    private TextFieldElement field;
    private ButtonElement go, back;
    private List<LanRooms.Room> shown = java.util.Collections.emptyList();
    private String error = "";
    private int box_y, top, scroll;

    public ScreenRoomCode(Screen parent) { this(parent, false); }
    public ScreenRoomCode(Screen parent, boolean direct) { super(parent); this.direct = direct; }

    @Override public void init() {
        I18n t = I18n.getInstance();
        buttons.clear();
        box_y = Math.max(64, height / 4 + 12);
        top = box_y + 46;
        String had = field == null ? (OpenHouseMod.typed == null ? "" : OpenHouseMod.typed) : field.getText();
        field = new TextFieldElement(this, fontRenderer, width / 2 - 100, box_y, 200, 20, had, "");
        field.setMaxStringLength(128);
        field.setFocused(true);
        go = add(new ButtonElement(1, width / 2 - 100, height - 28, 98, 20, t.translateKey(direct ? "gui.openhouse.button.connect" : "gui.openhouse.button.join")));
        back = add(new ButtonElement(0, width / 2 + 2, height - 28, 98, 20, t.translateKey("gui.select_server.button.cancel")));
        LanRooms.start();
        PublicRooms.look(20000);
    }

    @Override public void tick() {
        field.updateCursorCounter();
        go.enabled = !field.getText().trim().isEmpty();
        shown = with_public(with_clip(LanRooms.now()));
    }

    private void go(String typed) {
        String s = typed == null ? "" : typed.trim();
        if (s.isEmpty()) return;
        if (BetaHooks.is_code(s)) {
            String code = Rtc.normalizeCode(s);
            OpenHouseMod.typed = code;
            LanRooms.stop();
            mc.displayScreen(new ScreenRoomJoin(this, code));
            return;
        }
        if (!direct && !s.contains(".") && !s.contains(":") && !s.equalsIgnoreCase("localhost")) {
            error = I18n.getInstance().translateKey("gui.openhouse.error.invalid");
            return;
        }
        String host = s;
        int port = 25565, c = s.lastIndexOf(':');
        if (c > 0 && s.indexOf(':') == c) {
            try { port = Integer.parseInt(s.substring(c + 1).trim()); host = s.substring(0, c); } catch (NumberFormatException e) { error = I18n.getInstance().translateKey("gui.openhouse.error.address"); return; }
        }
        OpenHouseMod.typed = s;
        LanRooms.stop();
        mc.displayScreen(new ScreenConnecting(mc, host, port));
    }

    @Override protected void buttonClicked(@NotNull ButtonElement b) {
        if (b == go) go(field.getText());
        else if (b == back) { LanRooms.stop(); mc.displayScreen(getParentScreen()); }
    }

    @Override public void keyPressed(char c, int key, int mx, int my) {
        if (key == Keyboard.KEY_ESCAPE) { buttonClicked(back); return; }
        if (key == Keyboard.KEY_RETURN || key == Keyboard.KEY_NUMPADENTER) { go(field.getText()); return; }

        if (key == Keyboard.KEY_V && (Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL))) {
            String pt = BetaHooks.paste_text();
            if (!pt.isEmpty()) {
                String now = BetaHooks.is_code(pt) ? pt : field.getText() + pt;
                field.setText(now.length() > 128 ? now.substring(0, 128) : now);
            }
        } else field.textboxKeyTyped(c, key);
        OpenHouseMod.typed = field.getText();
        error = "";
    }

    int rows() { return Math.max(1, Math.min(shown.size(), Math.max(1, (height - 40 - top) / ROW))); }

    int first() { return Math.max(0, Math.min(scroll, shown.size() - rows())); }
    int row_at(int mx, int my) {
        int l = width / 2 - 110, r = width / 2 + 110;
        if (mx < l || mx >= r || my < top + 2) return -1;
        int i = (my - top - 2) / ROW;
        return i < Math.min(shown.size(), rows()) ? first() + i : -1;
    }

    @Override public void mouseClicked(int mx, int my, int button) {
        super.mouseClicked(mx, my, button);
        field.mouseClicked(mx, my, button);
        field.setFocused(true);
        int r = row_at(mx, my);
        if (button == 0 && r >= 0) go(shown.get(r).code);
    }

    @Override public void render(int mx, int my, float pt) {
        renderBackground();
        I18n t = I18n.getInstance();
        int cx = width / 2;

        String title = t.translateKey(direct ? "gui.openhouse.direct.title" : "gui.openhouse.page.title");
        int hs = 20, gx = cx - (hs + 6 + Txt.width(title)) / 2;
        drawStringShadow(fontRenderer, title, gx + hs + 6, 20, 0xFFFFFF);
        house(gx, 24 - hs / 2, hs);
        drawStringCenteredShadow(fontRenderer, t.translateKey("gui.openhouse.beta.info1"), cx, box_y - 38, 0xA0A0A0);
        drawStringCenteredShadow(fontRenderer, t.translateKey("gui.openhouse.beta.info2"), cx, box_y - 28, 0xA0A0A0);
        drawStringShadow(fontRenderer, t.translateKey("gui.openhouse.beta.ipinfo"), cx - 100, box_y - 12, 0xA0A0A0);
        field.drawTextBox();
        if (!error.isEmpty()) drawStringCenteredShadow(fontRenderer, error, cx, box_y + 25, 0xFF6060);

        boolean pubs = false;
        for (LanRooms.Room x : shown) if (x.pub != null) pubs = true;
        drawStringShadow(fontRenderer, t.translateKey(pubs ? "gui.openhouse.nearby.title.public" : "gui.openhouse.nearby.title"), cx - 110, top - 11, 0xFFFFFF);
        int n = rows(), l = cx - 110, r = cx + 110, b = top + 4 + n * ROW;
        if (shown.size() > n) {
            try { int w = org.lwjgl.input.Mouse.getDWheel(); if (w != 0) scroll = Math.max(0, Math.min(shown.size() - n, first() + (w < 0 ? 1 : -1))); } catch (Throwable ignored) { }
            String more = t.translateKeyAndFormat("gui.openhouse.nearby.more", shown.size() - n);
            drawStringShadow(fontRenderer, more, r - Txt.width(more), top - 11, 0x808080);
        }
        drawRect(l, top, r, b, 0xC0101010);
        if (shown.isEmpty()) drawStringCenteredShadow(fontRenderer, t.translateKey("gui.openhouse.nearby.none"), cx, top + 2 + ROW / 2 - 4, 0x808080);
        int over = row_at(mx, my);
        for (int i = 0; i < Math.min(shown.size(), n); i++) {
            LanRooms.Room room = shown.get(first() + i);
            int y = top + 2 + i * ROW;
            if (first() + i == over) { drawRect(l + 2, y, r - 2, y + ROW - 2, 0xFF808080); drawRect(l + 3, y + 1, r - 3, y + ROW - 3, 0xFF000000); }

            int tw = 200;
            if (room.pub != null) {
                String ms = PublicRooms.ping(room.pub);
                tw = 200 - Math.max(20, Txt.width(ms) + 6);
                PublicRooms.bars(this, r - 19, y + 2, room.pub.bars());
                if (!ms.isEmpty()) drawStringShadow(fontRenderer, ms, r - 7 - Txt.width(ms), y + 13, 0x808080);
            }
            drawStringShadow(fontRenderer, fit(room.world == null || room.world.isEmpty() ? room.code : room.world, tw), l + 6, y + 3, 0xFFFFFF);

            String sub = room.pub != null ? room.code + (room.pw ? ", " + t.translateKey("gui.openhouse.public.password") : "")
                    : t.translateKeyAndFormat(room.pw ? "gui.openhouse.nearby.room.password" : "gui.openhouse.nearby.room", room.code);
            drawStringShadow(fontRenderer, fit(sub, tw), l + 6, y + 13, 0x808080);
        }
        super.render(mx, my, pt);
    }

    private static final java.util.Map<String, Integer> TEX = new java.util.HashMap<>();

    static final boolean CORE = !openhouse.gate.Gate.v7();
    static void house8(int x, int y, int s) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
        if (mc == null || mc.currentScreen == null) return;
        net.minecraft.client.render.TextureManager tm = mc.textureManager;
        String small = small(s);
        if (small != null) { x += (s - Holiday.SMALL) / 2; y += (s - Holiday.SMALL) / 2; s = Holiday.SMALL; }
        tm.bindTexture(tm.loadTexture(small != null ? small : Holiday.roomcode()));
        mc.currentScreen.drawTexturedModalRect(x, y, 0, 0, s, s, 1.0 / s, 1.0 / s);
    }

    static String small(int s) { return s <= 24 ? Holiday.small() : null; }
    static void house(int x, int y, int s) {
        if (CORE) { try { house8(x, y, s); } catch (Throwable ignored) { } return; }
        String small = small(s);
        if (small != null) { x += (s - Holiday.SMALL) / 2; y += (s - Holiday.SMALL) / 2; s = Holiday.SMALL; }
        int id = tex(small != null ? small : Holiday.roomcode());
        if (id <= 0) return;
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, id);
        quad(x + 1, y + 1, s, 0f, 0f, 0f, 0.45f);
        quad(x, y, s, 1f, 1f, 1f, 1f);
        GL11.glColor4f(1f, 1f, 1f, 1f);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
    }

    static void head(String title, int cx, int y, int color, int h, CharSequence... lines) {
        int tw = Txt.width(title), pw = tw + 26;
        for (CharSequence l : lines) if (l != null) pw = Math.max(pw, Txt.width(l));
        pw += 24;
        int gx = cx - (26 + tw) / 2;
        if (CORE) {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
            if (mc != null && mc.currentScreen != null) mc.currentScreen.drawRect(cx - pw / 2, y - 10, cx + pw / 2, y + h, 0xC0101010);
            house(gx, y - 6, 20);
            Txt.draw(title, gx + 26, y, 0xFF000000 | color, true);
            return;
        }
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(0x10 / 255f, 0x10 / 255f, 0x10 / 255f, 0xC0 / 255f);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(cx - pw / 2, y + h); GL11.glVertex2f(cx + pw / 2, y + h);
        GL11.glVertex2f(cx + pw / 2, y - 10); GL11.glVertex2f(cx - pw / 2, y - 10);
        GL11.glEnd();
        GL11.glColor4f(1f, 1f, 1f, 1f);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        house(gx, y - 6, 20);
        Txt.draw(title, gx + 26, y, 0xFF000000 | color, true);
    }

    static void quad(int x, int y, int s, float r, float g, float b, float a) {
        GL11.glColor4f(r, g, b, a);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glTexCoord2f(0, 1); GL11.glVertex2f(x, y + s);
        GL11.glTexCoord2f(1, 1); GL11.glVertex2f(x + s, y + s);
        GL11.glTexCoord2f(1, 0); GL11.glVertex2f(x + s, y);
        GL11.glTexCoord2f(0, 0); GL11.glVertex2f(x, y);
        GL11.glEnd();
    }

    static int tex(String path) {
        Integer have = TEX.get(path);
        if (have != null) return have;
        int id = -1;
        try (java.io.InputStream in = ScreenRoomCode.class.getResourceAsStream(path)) {
            java.awt.image.BufferedImage img = in == null ? null : javax.imageio.ImageIO.read(in);
            if (img != null) {
                int w = img.getWidth(), h = img.getHeight();
                int[] px = img.getRGB(0, 0, w, h, null, 0, w);
                java.nio.ByteBuffer buf = org.lwjgl.BufferUtils.createByteBuffer(w * h * 4);
                for (int c : px) buf.put((byte) (c >> 16)).put((byte) (c >> 8)).put((byte) c).put((byte) (c >>> 24));
                buf.flip();
                id = GL11.glGenTextures();
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, id);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
                GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, w, h, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, buf);
            }
        } catch (Throwable ignored) { id = -1; }
        TEX.put(path, id);
        return id;
    }

    static List<LanRooms.Room> with_clip(List<LanRooms.Room> near) {
        String clip = BetaHooks.clip_code();
        if (clip == null) return near;
        for (LanRooms.Room r : near) if (clip.equals(r.code)) return near;
        List<LanRooms.Room> l = new java.util.ArrayList<>(near.size() + 1);
        l.add(new LanRooms.Room("clip", clip, I18n.getInstance().translateKey("gui.openhouse.nearby.clip"), false));
        l.addAll(near);
        return l;
    }

    static List<LanRooms.Room> with_public(List<LanRooms.Room> near) {
        List<openhouse.Lobby.Room> pub = PublicRooms.now();
        if (pub.isEmpty()) return near;
        List<LanRooms.Room> l = new java.util.ArrayList<>(near);
        I18n t = I18n.getInstance();
        for (openhouse.Lobby.Room p : pub) {
            boolean have = false;
            for (LanRooms.Room r : near) if (p.code.equals(r.code)) have = true;
            if (have) continue;
            LanRooms.Room r = new LanRooms.Room("pub" + p.code, p.code, t.translateKeyAndFormat("gui.openhouse.public.row", PublicRooms.what(p)), p.pw);
            r.pub = p;
            l.add(r);
        }
        return l;
    }

    public static String[] wrap(String s, int w) {
        java.util.List<String> out = new java.util.ArrayList<>();
        String cur = "";
        for (String word : s.split(" ")) {
            String t = cur.isEmpty() ? word : cur + " " + word;
            if (!cur.isEmpty() && Txt.width(t) > w && out.size() < 2) { out.add(cur); cur = word; } else cur = t;
        }
        if (!cur.isEmpty()) out.add(cur);
        for (int i = 0; i < out.size(); i++) out.set(i, fit(out.get(i), w));
        return out.toArray(new String[0]);
    }

    static String fit(String s, int w) {
        if (Txt.width(s) <= w) return s;
        while (s.length() > 1 && Txt.width(s + "...") > w) s = s.substring(0, s.length() - 1);
        return s + "...";
    }
}
