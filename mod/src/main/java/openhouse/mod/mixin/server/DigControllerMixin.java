package openhouse.mod.mixin.server;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.block.Block;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.util.helper.Side;
import net.minecraft.server.world.ServerPlayerController;
import net.minecraft.server.world.WorldServer;
import openhouse.mod.server.DigShare;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ServerPlayerController.class, remap = false)
public abstract class DigControllerMixin implements openhouse.mod.server.DigMining.Access {
    @Shadow private WorldServer thisWorld;
    @Shadow private int currentlyMiningX;
    @Shadow private int currentlyMiningY;
    @Shadow private int currentlyMiningZ;
    @Shadow public abstract boolean mineBlock(int x, int y, int z, Side side);

    @Unique private boolean openhouse$no_drop;

    @Override
    public int[] openhouse$mining() { return new int[] { currentlyMiningX, currentlyMiningY, currentlyMiningZ }; }

    @Inject(method = "startMining", at = @At("HEAD"), require = 0)
    private void openhouse$started(int x, int y, int z, Side side, CallbackInfo ci) {
        DigShare.dbg("BTA startMining " + x + " " + y + " " + z + " for " + ((ServerPlayerController) (Object) this).player.username);
        openhouse$started_ms = System.currentTimeMillis();
        openhouse$started_at = new int[] { x, y, z };
    }

    @Unique private long openhouse$started_ms;
    @Unique private int[] openhouse$started_at;

    @Unique private boolean openhouse$by_clock(int x, int y, int z, Side side) {
        int[] s = openhouse$started_at;
        if (s == null || s[0] != x || s[1] != y || s[2] != z || openhouse$started_ms == 0) return false;
        net.minecraft.core.world.pos.TilePos at = new net.minecraft.core.world.pos.TilePos(x, y, z);
        Block<?> b = thisWorld.getBlockType(at);
        if (b == null) return false;
        float f = b.getStrength(thisWorld, at, side, ((ServerPlayerController) (Object) this).player);
        long ticks = (System.currentTimeMillis() - openhouse$started_ms) / 50L;
        return f > 0 && f * (ticks + 1) >= 0.7f;
    }

    @Inject(method = "destroyBlock", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$shared(int x, int y, int z, Side side, CallbackInfoReturnable<Boolean> cir) {
        try {
            if (x != currentlyMiningX || y != currentlyMiningY || z != currentlyMiningZ) return;
            if (DigShare.progress(thisWorld, x, y, z) >= 0.7f) cir.setReturnValue(mineBlock(x, y, z, side));
            else if (openhouse$by_clock(x, y, z, side)) cir.setReturnValue(mineBlock(x, y, z, side));
        } catch (Throwable ignored) { }
    }

    @Inject(method = "mineBlock", at = @At("HEAD"), require = 0)
    private void openhouse$before(int x, int y, int z, Side side, CallbackInfoReturnable<Boolean> cir) {
        try { openhouse$no_drop = DigShare.mostly_wrong_tool(thisWorld, x, y, z); } catch (Throwable t) { openhouse$no_drop = false; }
    }

    @WrapOperation(method = "mineBlock", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/entity/player/Player;canHarvestBlock(Lnet/minecraft/core/block/Block;)Z"), require = 0)
    private boolean openhouse$harvest(Player p, Block<?> b, Operation<Boolean> op) {
        return op.call(p, b) && !openhouse$no_drop;
    }

    @Inject(method = "mineBlock", at = @At("RETURN"), require = 0)
    private void openhouse$after(int x, int y, int z, Side side, CallbackInfoReturnable<Boolean> cir) {
        openhouse$no_drop = false;
        try { if (Boolean.TRUE.equals(cir.getReturnValue())) DigShare.broke(thisWorld, x, y, z); } catch (Throwable ignored) { }
    }
}
