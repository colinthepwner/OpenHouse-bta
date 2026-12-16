package openhouse.mod.beta;

import net.minecraft.core.block.Blocks;
import net.minecraft.core.data.registry.Registries;
import net.minecraft.core.data.registry.recipe.RecipeEntryBase;
import net.minecraft.core.data.registry.recipe.RecipeGroup;
import net.minecraft.core.data.registry.recipe.RecipeNamespace;
import net.minecraft.core.data.registry.recipe.RecipeSymbol;
import net.minecraft.core.data.registry.recipe.SearchQuery;
import net.minecraft.core.data.registry.recipe.entry.RecipeEntryCrafting;
import net.minecraft.core.data.registry.recipe.entry.RecipeEntryCraftingDynamic;
import net.minecraft.core.data.registry.recipe.entry.RecipeEntryCraftingShaped;
import net.minecraft.core.data.registry.recipe.entry.RecipeEntryCraftingShapeless;
import net.minecraft.core.data.registry.recipe.entry.RecipeEntryFurnace;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.player.inventory.container.ContainerCrafting;
import openhouse.mod.beta.game.Block;
import openhouse.mod.beta.game.IRecipe;
import openhouse.mod.beta.game.ShapedRecipes;
import openhouse.mod.beta.game.ShapelessRecipes;
import openhouse.vt.BetaTex;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class Recipes {
    private Recipes() { }

    static final List<Object[]> all = new ArrayList<>();
    static Object filled;
    static int count;

    static synchronized void add(String group, RecipeEntryBase<?, ?, ?> e, Object from) {
        Object[] r = { BetaTex.ns(Beta.mod), group, Beta.mod + "_" + count++, e, from };
        all.add(r);
        if (Registries.RECIPES != null && filled == Registries.RECIPES && known(r)) put(r);
    }
    static int ticks;
    public static synchronized boolean flush() {
        if (Registries.RECIPES == null) return false;
        if (filled == Registries.RECIPES) {

            if (!Beta.server() && ++ticks % 40 == 0) for (Object[] r : all) if (!there(r) && known(r)) put(r);
            return false;
        }
        filled = Registries.RECIPES;
        int n = 0;
        for (Object[] r : all) if (known(r) && put(r)) n++;
        if (n > 0) Beta.log(n + " recipes in");
        return true;
    }
    @SuppressWarnings({"rawtypes", "unchecked"})
    static boolean put(Object[] r) {
        try {
            String ns = (String) r[0], key = (String) r[1], bad = itemless(((RecipeEntryBase<?, ?, ?>) r[3]).getInput());
            if (bad == null) bad = itemless(((RecipeEntryBase<?, ?, ?>) r[3]).getOutput());
            if (bad != null) { Beta.log_once("recipe " + r[2] + " stays out, " + bad + " is no item"); return false; }
            RecipeNamespace n = Registries.RECIPES.getItem(ns);
            if (n == null) { n = new RecipeNamespace(); Registries.RECIPES.register(ns, n); }
            RecipeGroup g = (RecipeGroup) n.getItem(key);
            if (g == null) {
                g = new RecipeGroup<>(new RecipeSymbol(key.equals("furnace") ? Blocks.FURNACE_STONE_ACTIVE.getDefaultStack() : Blocks.WORKBENCH.getDefaultStack()));
                n.register(key, g);
            }
            g.register((String) r[2], (RecipeEntryBase) r[3]);
            Registries.RECIPES.invalidateCaches();
            return true;
        } catch (Throwable t) { Beta.log("recipe " + r[2] + " didn't go in: " + t); return false; }
    }

    static boolean known(Object[] r) {
        return Registries.RECIPES_LOCAL_COPY == null || Registries.RECIPES == Registries.RECIPES_LOCAL_COPY || Registries.RECIPES.getItem((String) r[0]) != null;
    }

    static String itemless(Object o) {
        if (o instanceof ItemStack) { int id = ((ItemStack) o).itemID; return id > 0 && id < Item.itemsList.length && Item.itemsList[id] != null ? null : Beta.mod + " " + id + (id > 0 && id < Blocks.blocksList.length && Blocks.blocksList[id] != null ? " " + Blocks.blocksList[id].namespaceId() : ""); }
        if (o instanceof RecipeSymbol) { List<ItemStack> l = ((RecipeSymbol) o).resolve(); return l == null ? null : itemless(l); }
        if (o instanceof Object[]) o = Arrays.asList((Object[]) o);
        if (o instanceof Iterable) for (Object x : (Iterable<?>) o) { String s = itemless(x); if (s != null) return s; }
        return null;
    }
    static boolean there(Object[] r) {
        RecipeNamespace n = Registries.RECIPES.getItem((String) r[0]);
        RecipeGroup<?> g = n == null ? null : n.getItem((String) r[1]);
        return g != null && g.getItem((String) r[2]) == r[3];
    }
    static synchronized boolean drop(Object from) {
        for (Object[] r : all) if (r[4] == from) {
            all.remove(r);
            if (filled != null && filled == Registries.RECIPES) { Registries.RECIPES.getItem((String) r[0]).getItem((String) r[1]).unregister((String) r[2]); Registries.RECIPES.invalidateCaches(); }
            return true;
        }
        return false;
    }

    static java.lang.reflect.Field letter;

    static RecipeSymbol symbol(ItemStack s, char c) {
        RecipeSymbol r = symbol(s);
        if (r == null) return null;
        try {
            if (letter == null) { letter = RecipeSymbol.class.getDeclaredField("symbol"); letter.setAccessible(true); }
            letter.setChar(r, c);
        } catch (ReflectiveOperationException e) { Beta.log_once("recipe letters: " + e); }
        return r;
    }
    static RecipeSymbol symbol(ItemStack s) {
        if (s == null) return null;
        if (s.itemID >= Blocks.blocksList.length || Blocks.blocksList[s.itemID] == null) return new RecipeSymbol(s);
        int id = Beta.to_beta(s.itemID), meta = s.getMetadata() < 0 ? -1 : Beta.to_beta_meta(s.itemID, s.getMetadata());
        List<ItemStack> l = new ArrayList<>();
        l.add(s);
        for (int t = 1; t < Beta.t2b.length && t < Blocks.blocksList.length; t++) {
            if (t == s.itemID || Beta.t2b[t] != id || Blocks.blocksList[t] == null || Item.itemsList[t] == null) continue;
            int rule = Beta.t2b_rule[t];
            if (meta >= 0 && rule >= 0 && rule != meta) continue;
            ItemStack o = new ItemStack(t, 1, 0);
            o.setMetadata(meta < 0 || rule >= 0 ? -1 : meta);
            l.add(o);
        }
        return l.size() == 1 ? new RecipeSymbol(s) : new RecipeSymbol(l);
    }

    static ItemStack stack(Object o, int block_meta) {
        if (o instanceof ItemStack) return ((ItemStack) o).copy();
        if (o instanceof Block) { ItemStack s = SItemStack.make((Block) o, 1, 0); if (s != null && block_meta != 0) s.setMetadata(block_meta); return s; }
        return o instanceof Item ? SItemStack.make((Item) o, 1, 0) : null;
    }

    public static void shaped(ItemStack out, Object... in) {
        if (out == null) { Beta.gap("AddRecipe with no output"); return; }
        List<String> rows = new ArrayList<>();
        int i = 0, w = 0;
        if (in.length > 0 && in[0] instanceof String[]) { Collections.addAll(rows, (String[]) in[0]); i = 1; }
        else while (i < in.length && in[i] instanceof String) rows.add((String) in[i++]);
        Map<Object, ItemStack> keys = new HashMap<>();
        for (; i + 1 < in.length; i += 2) keys.put(in[i], stack(in[i + 1], -1));
        for (String r : rows) w = Math.max(w, r.length());
        if (w == 0) { Beta.gap("AddRecipe with no shape"); return; }
        ItemStack[] grid = new ItemStack[w * rows.size()];
        for (int k = 0; k < grid.length; k++) { String r = rows.get(k / w); grid[k] = k % w < r.length() ? keys.get(r.charAt(k % w)) : null; }
        add(new ShapedRecipes(w, rows.size(), grid, out));
    }
    public static void shapeless(ItemStack out, Object... in) {
        if (out == null) { Beta.gap("AddShapelessRecipe with no output"); return; }
        List<ItemStack> l = new ArrayList<>();
        for (Object o : in) { ItemStack s = stack(o, 0); if (s != null) l.add(s); }
        add(new ShapelessRecipes(out, l));
    }

    public static void add(Object o) {
        if (!(o instanceof IRecipe)) { if (o != null) Beta.gap("recipe of a kind nobody knows: " + o.getClass().getName()); return; }
        RecipeEntryBase<?, ?, ?> e;
        if (bucket(o)) e = new Own((IRecipe) o);
        else if (o.getClass() == ShapedRecipes.class) {
            ShapedRecipes s = (ShapedRecipes) o;
            RecipeSymbol[] g = new RecipeSymbol[s.recipeItems.length];
            for (int i = 0; i < g.length; i++) g[i] = symbol(s.recipeItems[i], (char) ('A' + Arrays.asList(s.recipeItems).indexOf(s.recipeItems[i])));
            e = new RecipeEntryCraftingShaped(s.recipeWidth, s.recipeHeight, g, s.recipeOutput);
        } else if (o.getClass() == ShapelessRecipes.class) {
            List<RecipeSymbol> l = new ArrayList<>();
            for (Object s : ((ShapelessRecipes) o).recipeItems) if (s instanceof ItemStack) l.add(symbol((ItemStack) s));
            e = new RecipeEntryCraftingShapeless(l, ((ShapelessRecipes) o).recipeOutput);
        } else e = new Own((IRecipe) o);
        add("workbench", e, o);
    }

    static boolean bucket(Object o) {
        for (Object s : o instanceof ShapedRecipes ? Arrays.asList(((ShapedRecipes) o).recipeItems) : o instanceof ShapelessRecipes ? ((ShapelessRecipes) o).recipeItems : new ArrayList<>())
            if (s instanceof ItemStack && ((ItemStack) s).itemID == SItemStack.BUCKET && SItemStack.get_itemID((ItemStack) s) != 325) return true;
        return false;
    }
    static final class Own extends RecipeEntryCraftingDynamic {
        final IRecipe r;
        Own(IRecipe r) { this.r = r; }
        @Override public boolean matches(ContainerCrafting c) {
            try { return r.matches(c); } catch (Throwable t) { Beta.log_once(r.getClass().getName() + " recipe: " + t); return false; }
        }
        @Override public ItemStack getCraftingResult(ContainerCrafting c) { return r.getCraftingResult(c); }
        @Override public int getRecipeSize() { return r.getRecipeSize(); }
        @Override public boolean matchesQuery(SearchQuery q) { return false; }
    }

    public static List<Object> book() { return new Book(); }
    static final class Book extends ArrayList<Object> {
        Book() {
            synchronized (Recipes.class) {
                java.util.Set<Object> mine = Collections.newSetFromMap(new java.util.IdentityHashMap<>());
                for (Object[] r : all) if (r[1].equals("workbench")) mine.add(r[3]);
                if (Registries.RECIPES != null) for (RecipeEntryCrafting<?, ?> e : Registries.RECIPES.getAllCraftingRecipes()) if (!mine.contains(e)) { IRecipe v = look(e); if (v != null) super.add(v); }
                for (Object[] r : all) if (r[1].equals("workbench")) super.add(r[4]);
            }
        }
        @Override public boolean add(Object o) { Recipes.add(o); return super.add(o); }
        @Override public void add(int i, Object o) { Recipes.add(o); super.add(i, o); }
        @Override public boolean remove(Object o) { drop(o); return super.remove(o); }
        @Override public Object remove(int i) { drop(get(i)); return super.remove(i); }
    }
    static IRecipe look(RecipeEntryCrafting<?, ?> e) {
        try {
            if (e instanceof RecipeEntryCraftingShaped) {
                RecipeEntryCraftingShaped s = (RecipeEntryCraftingShaped) e;
                ItemStack[] g = new ItemStack[s.getInput().length];
                for (int i = 0; i < g.length; i++) g[i] = first(s.getInput()[i]);
                return new ShapedRecipes(s.recipeWidth, s.recipeHeight, g, s.getOutput());
            }
            if (e instanceof RecipeEntryCraftingShapeless) {
                List<ItemStack> l = new ArrayList<>();
                for (RecipeSymbol s : ((RecipeEntryCraftingShapeless) e).getInput()) l.add(first(s));
                return new ShapelessRecipes(((RecipeEntryCraftingShapeless) e).getOutput(), l);
            }
        } catch (RuntimeException ignored) { }
        return null;
    }
    static ItemStack first(RecipeSymbol s) { List<ItemStack> l = s == null ? null : s.resolve(); return l == null || l.isEmpty() ? null : l.get(0); }

    public static void smelt(int id, ItemStack out) { smelt(id, -1, out); }
    static void smelt(int id, int meta, ItemStack out) {
        if (out == null) return;
        ItemStack in = SItemStack.make(id, 1, Math.max(meta, 0));
        if (in == null) return;
        if (meta < 0) in.setMetadata(-1);
        Object key = meta < 0 ? (Object) id : id + ":" + meta;
        synchronized (Recipes.class) {
            for (Object[] r : new ArrayList<>(all)) if (r[1].equals("furnace") && key.equals(r[4])) drop(r[4]);
            add("furnace", new RecipeEntryFurnace(symbol(in), out), key);
        }
    }
    static List<RecipeEntryFurnace> furnace() {
        if (Registries.RECIPES != null && filled == Registries.RECIPES) return Registries.RECIPES.getAllFurnaceRecipes();
        List<RecipeEntryFurnace> l = new ArrayList<>();
        synchronized (Recipes.class) { for (Object[] r : all) if (r[3] instanceof RecipeEntryFurnace) l.add((RecipeEntryFurnace) r[3]); }
        return l;
    }
    public static ItemStack smelted(int id) {
        if (id <= 0) return null;
        ItemStack in = SItemStack.make(id, 1, 0);
        for (RecipeEntryFurnace r : furnace()) if (r.matches(in)) return r.getOutput();
        return null;
    }
    public static Map<Object, Object> smelting() {
        Map<Object, Object> m = new Smelts();
        for (RecipeEntryFurnace r : furnace()) { List<ItemStack> l = r.getInput().resolve(); if (l != null) for (ItemStack s : l) ((Smelts) m).see(SItemStack.get_itemID(s), r.getOutput()); }
        return m;
    }
    public static Map<Object, Object> smelts() { return new Smelts(); }
    static final class Smelts extends HashMap<Object, Object> {

        @Override public Object get(Object k) { Object v = super.get(k); return v == null && k instanceof Integer ? smelted((Integer) k) : v; }
        void see(int id, ItemStack out) { if (!containsKey(id)) super.put(id, out); }
        @Override public Object put(Object k, Object v) {
            if (k instanceof Integer && v instanceof ItemStack) smelt((Integer) k, (ItemStack) v);

            String[] t = String.valueOf(k).replaceAll("[\\[\\] ]", "").split("[:,]");
            if (v instanceof ItemStack && t.length == 2 && t[0].matches("\\d+") && t[1].matches("-?\\d+")) smelt(Integer.parseInt(t[0]), Integer.parseInt(t[1]), (ItemStack) v);
            return super.put(k, v);
        }
    }

    public static int fuel(ItemStack s) {
        int id = SItemStack.get_itemID(s);
        Block b = id > 0 && id < Beta.NB ? Block.blocksList[id] : null;
        if (b != null && !b.view && b.blockMaterial == openhouse.mod.beta.game.Material.wood) return 300;
        return openhouse.mod.beta.ml.ModLoader.AddAllFuel(id);
    }
}
