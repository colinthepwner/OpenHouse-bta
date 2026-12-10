package openhouse.mod;

import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.paged.Page;
import net.minecraft.client.gui.paged.PageComponent;
import net.minecraft.client.gui.paged.ScreenPaged;
import net.minecraft.client.gui.server.ScreenSelectServer;
import net.minecraft.core.item.Items;
import net.minecraft.core.lang.I18n;
import net.minecraft.core.sound.SoundCategory;
import openhouse.Lobby;
import org.jetbrains.annotations.NotNull;

public final class PublicRoomsPage {
    private static Page page;

    private PublicRoomsPage() { }

    public static Page page() {
        if (page == null)
            page = ScreenSelectServer.CREATE_WORLD_PAGES.register(new Page("gui.openhouse.public.title", Items.MAP.getDefaultStack()));
        return page;
    }

    public static Page page_now() { return page; }

    public static net.minecraft.core.item.ItemStack icon() { return page == null ? null : page.getIcon(); }

    public static void refresh(ScreenSelectServer screen) {
        Page p = page();
        p.clearComponents();
        p.withComponent(new Component(screen));
    }

    public static void again() { PublicRooms.look(5000); }

    private static long drawn_at;

    static final class Component implements PageComponent {
        static final int ROW = 26, HEAD = 16;
        final ScreenSelectServer screen;
        List<Lobby.Room> shown = Collections.emptyList();

        Component(ScreenSelectServer screen) { this.screen = screen; }

        @Override public void init(@NotNull Minecraft mc) { }

        @Override public int getHeight() { return HEAD + Math.max(1, shown.size()) * ROW + 4; }

        int row_at(int width, int rx, int ry) {
            if (rx < 4 || rx >= width - 4 || ry < HEAD) return -1;
            int i = (ry - HEAD) / ROW;
            return i < shown.size() && (ry - HEAD) % ROW < ROW - 2 ? i : -1;
        }

        @Override public void render(@NotNull ScreenPaged s, int x, int y, int width, int relativeMouseX, int relativeMouseY) {

            long now = System.currentTimeMillis();
            if (now - drawn_at > 1500) PublicRooms.look(20000);
            drawn_at = now;
            shown = PublicRooms.now();
            I18n t = I18n.getInstance();
            int l = x + 4, r = x + width - 4;
            String st = shown.isEmpty() && (PublicRooms.busy() || !PublicRooms.ever()) ? t.translateKey("gui.openhouse.public.looking")
                    : PublicRooms.down() ? t.translateKey("gui.openhouse.public.down")
                    : shown.isEmpty() ? t.translateKey("gui.openhouse.public.none")
                    : t.translateKeyAndFormat(shown.size() == 1 ? "gui.openhouse.public.found.one" : "gui.openhouse.public.found", shown.size());
            Txt.draw(ScreenRoomCode.fit(st, width - 12), l + 2, y + 3, 0xFFA0A0A0, true);
            if (shown.isEmpty() && !PublicRooms.busy() && PublicRooms.ever() && !PublicRooms.down())
                Txt.draw(ScreenRoomCode.fit(t.translateKey("gui.openhouse.public.how"), width - 12), l + 2, y + HEAD + 3, 0xFF707070, true);
            int over = row_at(width, relativeMouseX, relativeMouseY);
            for (int i = 0; i < shown.size(); i++) {
                Lobby.Room room = shown.get(i);
                int ry = y + HEAD + i * ROW, b = ry + ROW - 2;
                boolean full = room.full();
                if (i == over && !full) { screen.drawRect(l, ry, r, b, 0xFF808080); screen.drawRect(l + 1, ry + 1, r - 1, b - 1, 0xFF000000); }
                else screen.drawRect(l, ry, r, b, 0x80101010);
                PublicRooms.lock(screen, l + 6, ry + 7, room.pw);
                String ms = PublicRooms.ping(room);
                int right = Math.max(22, Txt.width(ms) + 8);
                Txt.draw(ScreenRoomCode.fit(room.code, r - l - 24 - right), l + 19, ry + 3, full ? 0xFF808080 : 0xFFFFFFFF, true);
                String sub = PublicRooms.count(room);
                if (full) sub += ", " + t.translateKey("gui.openhouse.public.full");
                if (!room.game.isEmpty()) sub += ", BTA " + room.game;
                if (room.pw) sub += ", " + t.translateKey("gui.openhouse.public.password");

                String mods = PublicRooms.mods(room);
                int mw = mods.isEmpty() ? 0 : Txt.width(", " + mods);
                sub = ScreenRoomCode.fit(sub, r - l - 24 - right - mw);
                Txt.draw(mw > 0 ? sub + "," : sub, l + 19, ry + 13, 0xFF808080, true);
                if (mw > 0) Txt.draw(mods, l + 19 + Txt.width(sub + ", "), ry + 13, 0xFFE0B040, true);
                PublicRooms.bars(screen, r - 17, ry + 3, room.bars());
                if (!ms.isEmpty()) Txt.draw(ms, r - 5 - Txt.width(ms), ry + 13, 0xFF808080, true);
            }
        }

        @Override public boolean onMouseClick(int mouseButton, int x, int y, int width, int relativeMouseX, int relativeMouseY) {
            int i = row_at(width, relativeMouseX, relativeMouseY);
            if (mouseButton != 0 || i < 0 || shown.get(i).full()) return false;
            screen.mc.sndManager.playSound("random.click", SoundCategory.GUI_SOUNDS, 1.0F, 1.0F);
            String code = shown.get(i).code;
            OpenHouseMod.typed = code;
            screen.mc.displayScreen(new ScreenRoomJoin(screen, code));
            return true;
        }

        @Override public boolean onMouseMove(int x, int y, int width, int relativeMouseX, int relativeMouseY) { return false; }
        @Override public boolean onMouseRelease(int mouseButton, int x, int y, int width, int relativeMouseX, int relativeMouseY) { return false; }
        @Override public void onKeyPress(int keyCode, char character) { }
        @Override public boolean matchesSearchTerm(String term) { return false; }
    }
}
