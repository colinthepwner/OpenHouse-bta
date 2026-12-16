package openhouse.mod.mixin;

import net.minecraft.client.render.RenderGlobal;
import net.minecraft.core.item.Item;
import net.minecraft.core.world.pos.TilePos;
import openhouse.mod.beta.game.ItemRecord;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = RenderGlobal.class, remap = false)
public abstract class BetaRecordMixin {
    @Inject(method = "levelEvent", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$beta_disc(net.minecraft.core.entity.player.Player p, int type, int x, int y, int z, int data, CallbackInfo ci) {
        if (type != 1005 || data < 0 || data >= Item.itemsList.length || !(Item.itemsList[data] instanceof ItemRecord)) return;
        net.minecraft.client.Minecraft.getMinecraft().currentWorld.playRecord(openhouse.mod.beta.Beta.sound(((ItemRecord) Item.itemsList[data]).recordName), null, new TilePos(x, y, z));
        ci.cancel();
    }
}
