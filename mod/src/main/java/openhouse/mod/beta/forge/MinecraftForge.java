package openhouse.mod.beta.forge;

import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.world.World;
import openhouse.mod.beta.Beta;
import openhouse.mod.beta.SItem;
import openhouse.mod.beta.game.Block;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class MinecraftForge {
    static final List<IBucketHandler> buckets = new ArrayList<>();

    public static void registerCustomBucketHander(IBucketHandler h) { buckets.add(h); }
    public static void registerCustomBucketHandler(IBucketHandler h) { buckets.add(h); }
    public static void registerSleepHandler(ISleepHandler h) { ForgeHooks.sleepers.add(h); }
    public static void registerDestroyToolHandler(IDestroyToolHandler h) { ForgeHooks.tool_breaks.add(h); }
    public static void registerCraftingHandler(ICraftingHandler h) { ForgeHooks.crafters.add(h); }

    public static ItemStack fillCustomBucket(World w, int x, int y, int z) {
        for (IBucketHandler h : buckets) {
            try { ItemStack s = h.fillCustomBucket(w, x, y, z); if (s != null) return s; }
            catch (Throwable t) { Beta.log_once("bucket handler " + h.getClass().getName() + ": " + t); }
        }
        return null;
    }

    public static void setToolClass(Item tool, String cls, int level) {
        ForgeHooks.init_tools();
        if (tool != null) ForgeHooks.toolClasses.put(SItem.get_shiftedIndex(tool), Arrays.asList(cls, level));
    }
    static List<Object> key(Block b, int meta, String cls) { return Arrays.asList(b.blockID, meta, cls); }
    public static void setBlockHarvestLevel(Block b, int meta, String cls, int level) {
        ForgeHooks.init_tools();
        ForgeHooks.toolHarvestLevels.put(key(b, meta, cls), level);
        ForgeHooks.toolEffectiveness.add(key(b, meta, cls));
        if (!b.view) ForgeHooks.own.add(b.blockID);
    }
    public static void setBlockHarvestLevel(Block b, String cls, int level) { for (int m = 0; m < 16; m++) setBlockHarvestLevel(b, m, cls, level); }
    public static void removeBlockEffectiveness(Block b, int meta, String cls) { ForgeHooks.init_tools(); ForgeHooks.toolEffectiveness.remove(key(b, meta, cls)); }
    public static void removeBlockEffectiveness(Block b, String cls) { for (int m = 0; m < 16; m++) removeBlockEffectiveness(b, m, cls); }
    public static void addPickaxeBlockEffectiveAgainst(Block b) { setBlockHarvestLevel(b, "pickaxe", 0); }

    public static void killMinecraft(String mod, String msg) { throw new RuntimeException(mod + ": " + msg); }
    public static void versionDetect(String mod, int major, int minor, int rev) { version(mod, major, minor, rev, false); }
    public static void versionDetectStrict(String mod, int major, int minor, int rev) { version(mod, major, minor, rev, true); }
    static void version(String mod, int major, int minor, int rev, boolean strict) {
        if (major != ForgeHooks.majorVersion) killMinecraft(mod, "MinecraftForge Major Version Mismatch, expecting " + major + ".x.x");
        if (minor > ForgeHooks.minorVersion || minor == ForgeHooks.minorVersion && rev > ForgeHooks.revisionVersion) killMinecraft(mod, "MinecraftForge Too Old, need at least " + major + "." + minor + "." + rev);
        if (minor < ForgeHooks.minorVersion) {
            if (strict) killMinecraft(mod, "MinecraftForge minor version mismatch, expecting " + major + "." + minor + ".x");
            Beta.log(mod + ": made for forge " + major + "." + minor + ".x");
        }
    }
}
