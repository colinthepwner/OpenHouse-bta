package openhouse.mod.mixin;

import com.mojang.brigadier.Message;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.net.command.CommandSource;
import net.minecraft.core.net.command.helpers.EntitySelector;
import net.minecraft.core.world.World;
import openhouse.mod.cmds.fuzz.Who;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = EntitySelector.class, remap = false)
public abstract class NameSelectMixin {
    @Shadow @Final private String playerName;

    @Inject(method = "get", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$who(CommandSource src, CallbackInfoReturnable<List<? extends Entity>> cir) throws CommandSyntaxException {
        if (playerName == null || src == null) return;
        Map<String, Player> by = new LinkedHashMap<>();
        for (Player p : everyone(src)) {
            if (p.username != null) by.putIfAbsent(p.username, p);
            if (p.nickname != null && !p.nickname.isEmpty()) by.putIfAbsent(p.nickname, p);
        }
        Who.Pick w = Who.pick(by.keySet(), playerName);
        if (w.name != null) { cir.setReturnValue(Collections.singletonList(by.get(w.name))); return; }

        if (w.unclear()) {
            Player one = by.get(w.close.get(0));
            boolean same = true;
            for (String n : w.close) same &= by.get(n) == one;
            if (same) { cir.setReturnValue(Collections.singletonList(one)); return; }
            String msg = "Who's " + playerName + "? Could be " + w.which() + ".";
            throw new SimpleCommandExceptionType((Message) () -> msg).create();
        }
    }

    private static List<Player> everyone(CommandSource src) {
        List<Player> out = new ArrayList<>();
        List<World> seen = new ArrayList<>();
        try { World w = src.getWorld(); if (w != null) seen.add(w); } catch (Throwable ignored) { }
        try {
            for (int id : net.minecraft.core.world.Dimension.getDimensionList().keySet()) {
                try { World w = src.getWorld(id); if (w != null && !seen.contains(w)) seen.add(w); } catch (Throwable ignored) { }
            }
        } catch (Throwable ignored) { }
        for (World w : seen) for (Player p : new ArrayList<>(w.players)) if (p != null && !out.contains(p)) out.add(p);
        return out;
    }
}
