package openhouse.mod;

import net.minecraft.core.block.Block;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.block.tag.BlockTags;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.item.tag.ItemTags;
import net.minecraft.core.player.inventory.CreativeMenuContents;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.*;

public final class OlderCreative {
    private OlderCreative() { }
    private static boolean done;

    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("OpenHouse");

    public static synchronized void fill(List<ItemStack> list) {
        if (done) return;
        done = true;
        try {
            Set<String> older = older7();
            Set<Long> have = new HashSet<>();
            for (ItemStack s : list) if (s != null) have.add(key(s.itemID, s.getMetadata()));
            Map<String, List<ItemStack>> by_mod = new LinkedHashMap<>();
            int nb = Blocks.blocksList.length;
            for (int i = 1; i < nb; i++) {
                Block<?> b = Blocks.blocksList[i];
                if (b == null || i >= Item.itemsList.length || Item.itemsList[i] == null) continue;
                String ns = b.namespaceId().namespace();
                boolean seven = older.contains(ns), beta = ns.startsWith("beta_");
                if (!seven && !beta) continue;
                if (b.hasTag(BlockTags.NOT_IN_CREATIVE_MENU) || beta && !beta_block_ok(b)) continue;
                if (have.add(key(i, 0))) by_mod.computeIfAbsent(ns, k -> new ArrayList<>()).add(new ItemStack(b));
            }
            for (int i = 1; i < Item.itemsList.length; i++) {
                Item it = Item.itemsList[i];
                if (it == null || i < nb && Blocks.blocksList[i] != null) continue;
                String ns = it.namespaceID.namespace();
                if (!older.contains(ns) && !ns.startsWith("beta_")) continue;
                if (it.hasTag(ItemTags.NOT_IN_CREATIVE_MENU)) continue;
                if (have.add(key(i, 0))) by_mod.computeIfAbsent(ns, k -> new ArrayList<>()).add(new ItemStack(it));
            }
            int n = 0;
            for (List<ItemStack> l : by_mod.values()) { CreativeMenuContents.newPage(list); list.addAll(l); n += l.size(); }
            if (n > 0) LOG.info("creative menu: {} things from {} older mod(s)", n, by_mod.size());
        } catch (Throwable t) { LOG.warn("couldn't put older mods' things in the creative menu: {}", t.toString()); }
    }

    private static long key(int id, int meta) { return (long) id << 32 | (meta & 0xffffffffL); }

    @SuppressWarnings("unchecked")
    private static Set<String> older7() {
        try { return (Set<String>) Class.forName("openhouse.v8.Mods7").getField("older").get(null); }
        catch (Throwable t) { return Collections.emptySet(); }
    }

    private static final Class<?>[] HIDE = {
        openhouse.mod.beta.game.BlockCrops.class, openhouse.mod.beta.game.BlockReed.class, openhouse.mod.beta.game.BlockCake.class,
        openhouse.mod.beta.game.BlockDoor.class, openhouse.mod.beta.game.BlockBed.class, openhouse.mod.beta.game.BlockRedstoneWire.class,
        openhouse.mod.beta.game.BlockSign.class, openhouse.mod.beta.game.BlockFire.class, openhouse.mod.beta.game.BlockPortal.class };
    private static Set<String> placed;
    private static boolean beta_block_ok(Block<?> b) {
        openhouse.mod.beta.game.Block bb = openhouse.mod.beta.game.Block.MINE.get(b);
        if (bb == null) { int t = openhouse.mod.beta.Beta.to_beta(b.id()); bb = t > 1 && t < 256 ? openhouse.mod.beta.game.Block.blocksList[t] : null; }
        if (bb == null) return true;
        if (bb.blockMaterial != null && bb.blockMaterial.getIsLiquid()) return false;
        for (Class<?> k : HIDE) if (k.isInstance(bb)) return false;
        if (bb instanceof openhouse.mod.beta.game.BlockStep && ((openhouse.mod.beta.game.BlockStep) bb).blockType) return false;

        boolean self = false, any_block = false, opaque = true, two_of = false;
        try { opaque = bb.isOpaqueCube(); } catch (Throwable ignored) { }
        for (int m = 0; m < 16; m++) try {
            int d = bb.idDropped(m, new Random(0));
            if (d == bb.blockID) self = true;
            else if (d > 0 && d < 256) { any_block = true; if (bb.quantityDropped(m, new Random(0)) == 2) two_of = true; }
        } catch (Throwable ignored) { }
        if (!opaque && !self && !any_block || two_of && !self) return false;
        if (placed == null) placed = placers();
        return !placed.contains(b.namespaceId().namespace() + " " + bb.blockID);
    }

    private static Set<String> placers() {
        Set<String> out = new HashSet<>();
        for (openhouse.mod.beta.game.Item it : openhouse.mod.beta.game.Item.own()) {
            if (it.shiftedIndex < 256) continue;
            String ns = it.namespaceID.namespace();
            for (Class<?> c = it.getClass(); c != null && c != openhouse.mod.beta.game.Item.class; c = c.getSuperclass())
                for (Field f : c.getDeclaredFields()) {
                    if (f.getType() != int.class || Modifier.isStatic(f.getModifiers())) continue;
                    int v;
                    try { f.setAccessible(true); v = f.getInt(it); } catch (Throwable t) { continue; }
                    if (v <= 0 || v >= 256) continue;
                    openhouse.mod.beta.game.Block bb = openhouse.mod.beta.game.Block.blocksList[v];
                    if (bb != null && !bb.view && bb.block != null && bb.block.namespaceId().namespace().equals(ns)) out.add(ns + " " + v);
                }
        }
        return out;
    }
}
