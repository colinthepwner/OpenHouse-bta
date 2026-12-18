package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.world.WorldClientMP;
import net.minecraft.core.block.Block;
import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.world.World;
import net.minecraft.core.world.pos.TilePos;
import net.minecraft.core.world.pos.TilePosc;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.Map;
import java.util.Set;

@Mixin(value = WorldClientMP.class, remap = false)
public abstract class BetaGuessMixin {
    @Shadow @Final private LinkedList<?> positionTypesList;
    @Unique private final Map<TilePos, TileEntity> openhouse$had = new HashMap<>();

    @SuppressWarnings({ "unchecked", "rawtypes" })
    @WrapOperation(method = { "setBlockData", "setBlockTypeData", "setBlockType" }, at = @At(value = "INVOKE", target = "Ljava/util/LinkedList;add(Ljava/lang/Object;)Z"), require = 0)
    private boolean openhouse$beta_guess(LinkedList l, Object o, Operation<Boolean> op) {
        TilePosc at = ((BetaGuessAt) o).oh_at();
        for (Object e : l) if (((BetaGuessAt) e).oh_at().equals(at)) { ((BetaGuessAt) e).oh_wait(80); return false; }
        return op.call(l, o);
    }
    @Inject(method = "setBlockTypeData", at = @At("HEAD"), require = 0)
    private void openhouse$beta_had(TilePosc p, Block<?> b, int data, CallbackInfoReturnable<Boolean> ci) { openhouse$keep(p, b); }
    @Inject(method = "setBlockType", at = @At("HEAD"), require = 0)
    private void openhouse$beta_had(TilePosc p, Block<?> b, CallbackInfoReturnable<Boolean> ci) { openhouse$keep(p, b); }
    @Unique private void openhouse$keep(TilePosc p, Block<?> b) {
        World w = (World) (Object) this;
        Block<?> was = w.getBlockType(p);
        if (was == b || was == null || !was.isEntityTile) return;
        TileEntity t = w.getTileEntity(p);
        if (t != null) openhouse$had.putIfAbsent(new TilePos(p), t);
    }

    @Inject(method = "removePositionTypesInBounds", at = @At("HEAD"), require = 0)
    private void openhouse$beta_told(TilePosc a, TilePosc b, CallbackInfo ci) {
        if (!openhouse$had.isEmpty() && !a.equals(b)) openhouse$had.keySet().removeIf(p -> p.x >= a.x() && p.x <= b.x() && p.y >= a.y() && p.y <= b.y() && p.z >= a.z() && p.z <= b.z());
    }
    @Inject(method = "tick", at = @At("TAIL"), require = 0)
    private void openhouse$beta_back(CallbackInfo ci) {
        if (openhouse$had.isEmpty()) return;
        World w = (World) (Object) this;
        Set<TilePosc> open = new HashSet<>();
        for (Object e : positionTypesList) open.add(((BetaGuessAt) e).oh_at());
        for (Iterator<Map.Entry<TilePos, TileEntity>> i = openhouse$had.entrySet().iterator(); i.hasNext(); ) {
            Map.Entry<TilePos, TileEntity> e = i.next();
            if (open.contains(e.getKey())) continue;
            i.remove();
            TileEntity now = w.getTileEntity(e.getKey()), t = e.getValue();
            if (now == null || now == t || now.getClass() != t.getClass()) continue;
            t.validate();
            w.setTileEntity(e.getKey(), t);
        }
    }
}
