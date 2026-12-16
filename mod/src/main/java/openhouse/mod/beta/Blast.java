package openhouse.mod.beta;

import net.minecraft.core.data.gamerule.GameRules;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.world.World;
import openhouse.mod.beta.game.Block;

public final class Blast {
    private Blast() { }
    private static boolean may(World w, Entity e) {
        World r = LowWorld.real(w);
        return r.getGameRuleValue(e == null ? GameRules.DO_EXPLOSION_GRIEFING : GameRules.DO_MOB_GRIEFING) || e instanceof Player;
    }
    public static boolean setBlockWithNotify(World w, int x, int y, int z, int id, Entity e) { return (id != 0 || may(w, e)) && SWorld.setBlockWithNotify(w, x, y, z, id); }
    public static boolean setBlockAndMetadataWithNotify(World w, int x, int y, int z, int id, int meta, Entity e) { return (id != 0 || may(w, e)) && SWorld.setBlockAndMetadataWithNotify(w, x, y, z, id, meta); }
    public static void onBlockDestroyedByExplosion(Block b, World w, int x, int y, int z, Entity e) { if (may(w, e)) b.onBlockDestroyedByExplosion(w, x, y, z); }
    public static void dropBlockAsItemWithChance(Block b, World w, int x, int y, int z, int meta, float chance, Entity e) { if (may(w, e)) b.dropBlockAsItemWithChance(w, x, y, z, meta, chance); }
}
