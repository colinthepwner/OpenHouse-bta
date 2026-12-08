package openhouse.mod.mixin;

import openhouse.mod.NearbyRooms;
import openhouse.mod.PublicRoomsPage;
import openhouse.mod.RoomCodePage;
import openhouse.mod.ScreenRoomJoin;
import net.minecraft.client.gui.ButtonElement;
import net.minecraft.client.gui.server.ServerEntry;
import net.minecraft.client.gui.server.ScreenSelectServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ScreenSelectServer.class, remap = false)
public abstract class ScreenSelectServerMixin {

    @Inject(method = "refreshPages", at = @At("TAIL"))
    private void openhouse$refreshPages(CallbackInfo ci) {
        RoomCodePage.refresh((ScreenSelectServer) (Object) this);
        try { PublicRoomsPage.refresh((ScreenSelectServer) (Object) this); } catch (Throwable t) { openhouse.mod.OpenHouseMod.LOG.info("public rooms page: {}", t.toString()); }
    }

    @Inject(method = "setupButtons", at = @At("TAIL"))
    private void openhouse$setupButtons(CallbackInfo ci) {
        ScreenSelectServer s = (ScreenSelectServer) (Object) this;

        if (PublicRoomsPage.page_now() != null && ((ScreenPagedAccessor) s).openhouse$getSelectedPage() == PublicRoomsPage.page_now()) {
            s.rightOffset = 0;
            s.buttonAddServer.enabled = s.buttonAddServer.visible = false;
            s.buttonRefresh.enabled = s.buttonRefresh.visible = true;
            s.buttonRefresh.xPosition = (s.width - s.buttonRefresh.width - 4 - s.buttonCancel.width) / 2;
            s.buttonRefresh.yPosition = s.buttonCancel.yPosition;
            s.buttonCancel.xPosition = s.buttonRefresh.xPosition + s.buttonRefresh.width + 4;
            return;
        }
        if (((ScreenPagedAccessor) s).openhouse$getSelectedPage() != RoomCodePage.page()) return;
        s.rightOffset = 0;
        s.buttonAddServer.enabled = s.buttonAddServer.visible = false;
        s.buttonRefresh.enabled = s.buttonRefresh.visible = false;
        s.buttonCancel.xPosition = (s.width - 100) / 2;
    }

    @Inject(method = "buttonClicked", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$public_again(ButtonElement b, CallbackInfo ci) {
        ScreenSelectServer s = (ScreenSelectServer) (Object) this;
        if (b != s.buttonRefresh || PublicRoomsPage.page_now() == null || ((ScreenPagedAccessor) s).openhouse$getSelectedPage() != PublicRoomsPage.page_now()) return;
        ci.cancel();
        PublicRoomsPage.again();
    }

    @Inject(method = "joinEntry", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$join_room(ServerEntry e, CallbackInfo ci) {
        String code = NearbyRooms.code(e);
        if (code == null) return;
        ci.cancel();
        ScreenSelectServer s = (ScreenSelectServer) (Object) this;
        s.mc.displayScreen(new ScreenRoomJoin(s, code));
    }
}
