package openhouse.mod.beta.ml;

import net.minecraft.core.block.Block;
import net.minecraft.core.entity.EntityItem;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.world.World;
import openhouse.mod.beta.Beta;

import java.util.ArrayList;
import java.util.List;

@SuppressWarnings({"rawtypes", "unchecked"})
public class SAPI {
    private static final List<IInterceptBlockSet> sets = new ArrayList<>();
    private static final List<IInterceptHarvest> harvests = new ArrayList<>();
    static final ArrayList pages = new ArrayList();
    public static java.util.List pages() { return pages; }
    static { PlayerAPI.RegisterPlayerBase(PlayerBaseSAPI.class); }

    public static void interceptAdd(IInterceptHarvest i) { harvests.add(i); }
    public static void interceptAdd(IInterceptBlockSet i) { sets.add(i); }
    public static boolean interceptHarvest(World w, Player p, Loc at, int id, int meta) {
        for (IInterceptHarvest i : harvests) if (i.canIntercept(w, p, at, id, meta)) { i.intercept(w, p, at, id, meta); return true; }
        return false;
    }
    public static int interceptBlockSet(World w, Loc at, int id) {
        for (IInterceptBlockSet i : sets) if (i.canIntercept(w, at, id)) return i.intercept(w, at, id);
        return id;
    }

    public static boolean watched() { return !sets.isEmpty(); }
    public static Block<?> set(World w, int x, int y, int z, Block<?> b) {
        int id = b == null ? 0 : Beta.to_beta(b.id());
        if (id == 0) return b;
        try {
            int to = interceptBlockSet(w, new Loc(x, y, z), id);
            if (to == id) return b;
            return to == 0 ? net.minecraft.core.block.Blocks.AIR : net.minecraft.core.block.Blocks.getBlock(Beta.to_bta(to, 0));
        } catch (Throwable t) { Beta.log_once("a block set intercept: " + t); return b; }
    }

    public static void drop(World w, Loc at, ItemStack s) {
        if (w.isClientSide) return;
        double a = w.rand.nextFloat() * 0.7 + 0.15, b = w.rand.nextFloat() * 0.7 + 0.15, c = w.rand.nextFloat() * 0.7 + 0.15;
        EntityItem e = new EntityItem(w, at.x() + a, at.y() + b, at.z() + c, s);
        e.pickupDelay = 10;
        w.entityJoinedWorld(e);
    }

    private static final List<Object> reaches = new ArrayList<>();
    public static void reachAdd(IReach r) { reaches.add(r); }
    public static void reachAdd(IReachBlock r) { reaches.add(r); }
    public static void reachAdd(IReachEntity r) { reaches.add(r); }

    public static float reach(Player p, boolean block, float was) {
        if (reaches.isEmpty() || p == null) return was;
        ItemStack s = p.inventory.getCurrentItem();
        for (Object o : reaches) try {
            if (o instanceof IReach && ((IReach) o).reachItemMatches(s)) return ((IReach) o).getReach(s);
            if (block && o instanceof IReachBlock && ((IReachBlock) o).reachBlockItemMatches(s)) return ((IReachBlock) o).getReachBlock(s);
            if (!block && o instanceof IReachEntity && ((IReachEntity) o).reachEntityItemMatches(s)) return ((IReachEntity) o).getReachEntity(s);
        } catch (RuntimeException | LinkageError ignored) { }
        return was;
    }
    public static void acPageAdd(ACPage p) { pages.add(p); }
    public static void PAPIregisterPlayerBase(Class c) { PlayerAPI.RegisterPlayerBase(c); }
    public static PlayerBase PAPIgetPlayerBase(Player p, Class c) { return PlayerAPI.getPlayerBase(p, c); }
}
