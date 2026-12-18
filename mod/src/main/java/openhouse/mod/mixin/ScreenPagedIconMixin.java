package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.ItemElement;
import net.minecraft.client.gui.Screen;
import net.minecraft.client.gui.paged.ScreenPaged;
import net.minecraft.core.item.ItemStack;
import openhouse.mod.RoomCodePage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ScreenPaged.class, remap = false)
public abstract class ScreenPagedIconMixin {
    @WrapOperation(method = "drawPagesListItems", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/ItemElement;render(Lnet/minecraft/core/item/ItemStack;II)V"), require = 0)
    private void openhouse$roomIcon(ItemElement items, ItemStack stack, int x, int y, Operation<Void> op) {

        String png = stack == null ? null : stack == RoomCodePage.icon() ? "/assets/openhouse/gui/code16.png"
                : stack == openhouse.mod.PublicRoomsPage.icon() ? "/assets/openhouse/gui/publicrooms16.png" : null;
        if (png == null) { op.call(items, stack, x, y); return; }
        Screen s = (Screen) (Object) this;
        net.minecraft.client.render.TextureManager tm = s.mc.textureManager;
        tm.bindTexture(tm.loadTexture(png));
        s.drawTexturedModalRect(x, y, 0, 0, 16, 16, 1.0 / 16, 1.0 / 16);
    }
}
