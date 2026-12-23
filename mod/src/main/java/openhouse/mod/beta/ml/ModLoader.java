package openhouse.mod.beta.ml;

import net.minecraft.core.block.Blocks;
import net.minecraft.core.data.registry.Registries;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.world.World;
import openhouse.mod.beta.Beta;
import openhouse.mod.beta.Recipes;
import openhouse.mod.beta.SItem;
import openhouse.mod.beta.SItemStack;
import openhouse.vt.BetaTex;
import openhouse.mod.beta.Keys;
import openhouse.mod.beta.game.Block;
import openhouse.mod.beta.game.GuiScreen;
import openhouse.mod.beta.game.KeyBinding;
import openhouse.mod.beta.game.Minecraft;

import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Random;
import java.util.logging.Logger;

public class ModLoader {
    static final Logger log = Logger.getLogger("ModLoader");
    static List<BaseMod> mods() { synchronized (mods) { return new ArrayList<>(mods); } }
    static final List<BaseMod> mods = Collections.synchronizedList(new ArrayList<>());
    static final Map<BaseMod, Boolean> game_hooks = Collections.synchronizedMap(new LinkedHashMap<>());
    static final Map<BaseMod, Boolean> gui_hooks = Collections.synchronizedMap(new LinkedHashMap<>());
    static final Map<Integer, BaseMod> block_models = new HashMap<>();
    static final Map<Integer, Boolean> model_3d = new HashMap<>();

    public static final Map<Integer, String> TERRAIN = Collections.synchronizedMap(new HashMap<>()), ITEMS = Collections.synchronizedMap(new HashMap<>());
    static final Map<String, String> lang = Collections.synchronizedMap(new LinkedHashMap<>());
    static int next_entity = 300, next_model = 1000, terrain_slot = 256, item_slot = 256;

    public static volatile int tex_ver;

    static final java.util.Set<BaseMod> told = Collections.synchronizedSet(new java.util.HashSet<>());
    public static void loaded_all() {
        if (told.size() == mods.size()) return;
        String was = Beta.mod;
        for (BaseMod m : new ArrayList<>(mods)) {
            if (!told.add(m)) continue;
            Beta.mod = owner.getOrDefault(m, was);
            try { m.ModsLoaded(); } catch (Throwable t) { Beta.log(m + " ModsLoaded: " + t); }
        }
        openhouse.mod.beta.Mobs.rest();
        openhouse.mod.beta.Dims.name_all();
        Beta.mod = was;
        Block.sync_all();
    }

    public static void tick_game(Object bta_mc, World w, Player p, boolean screen_open) {
        Boot.ready();
        flush_recipes();
        loaded_all();
        Minecraft mc = Minecraft.theMinecraft;
        mc.field_2773 = openhouse.mod.beta.client.AchPage.counter(bta_mc);
        openhouse.mod.beta.client.MpClient.tick();
        openhouse.mod.beta.client.ClientGuis.tick();
        hooks(mc, true, w != null, screen_open);
        if (mc.field_2806 != null && mc.field_2806.world != null && !mc.field_2806.world.isClientSide) openhouse.mod.beta.Dims.lift(mc.field_2806);
        if (w != null) keys_down();
        openhouse.mod.beta.client.ClientGuis.taken();
        if (++lang_tick % 200 == 1) Lang.put_all(lang);
    }
    static int lang_tick;

    public static boolean frames() { return game_hooks.containsValue(false) || gui_hooks.containsValue(false); }
    public static void frame(boolean in_world, boolean screen_open) { hooks(Minecraft.theMinecraft, false, in_world, screen_open); }

    static void hooks(Minecraft mc, boolean clock, boolean in_world, boolean screen_open) {
        if (in_world && !game_hooks.isEmpty()) for (Map.Entry<BaseMod, Boolean> e : new ArrayList<>(game_hooks.entrySet())) {
            BaseMod m = e.getKey();
            if (e.getValue() != clock) continue;
            try { if (!m.OnTickInGame(mc)) game_hooks.remove(m); fails.remove(m); }
            catch (Throwable t) {

                if (fails.merge(m, 1, Integer::sum) == 1) broke(m, "OnTickInGame", t);
                if (fails.get(m) > 20) { Beta.log(m + " OnTickInGame keeps failing, off"); game_hooks.remove(m); }
            }
        }
        if (screen_open && !gui_hooks.isEmpty()) for (Map.Entry<BaseMod, Boolean> e : new ArrayList<>(gui_hooks.entrySet())) {
            BaseMod m = e.getKey();
            if (e.getValue() != clock) continue;
            boolean was = openhouse.mod.beta.client.ClientGuis.alone;
            openhouse.mod.beta.client.ClientGuis.alone = Keys.in_gui = true;
            try { if (!m.OnTickInGUI(mc, mc.field_2816)) gui_hooks.remove(m); } catch (Throwable t) { broke(m, "OnTickInGUI", t); gui_hooks.remove(m); }
            openhouse.mod.beta.client.ClientGuis.alone = was;
            Keys.in_gui = false;
        }
    }
    public static boolean over_screens() { return !gui_hooks.isEmpty(); }
    static void broke(BaseMod m, String what, Throwable t) { Beta.log(m + " " + what + ": " + t); t.printStackTrace(); }

    public static final class Key {
        public final BaseMod mod; public final KeyBinding key; public final int n; final boolean repeat; boolean down;
        Key(BaseMod m, KeyBinding k, int n, boolean r) { mod = m; key = k; this.n = n; repeat = r; }
    }
    public static final List<Key> KEYS = new java.util.concurrent.CopyOnWriteArrayList<>();
    public static void RegisterKey(BaseMod m, KeyBinding k, boolean repeat) {
        int n = 0;
        for (Key o : KEYS) if (o.mod == m) { if (o.key == k) return; n++; }
        KEYS.add(new Key(m, k, n, repeat));
    }
    static void keys_down() {
        for (Key k : KEYS) {
            boolean was = k.down;
            k.down = k.key.keyCode != 0 && Keys.isKeyDown(k.key.keyCode);
            if (!k.down || was && !k.repeat) continue;
            openhouse.mod.beta.client.ClientGuis.key_event(k.mod.getClass().getName(), k.n);
            try { k.mod.KeyboardEvent(k.key); } catch (Throwable t) { broke(k.mod, "KeyboardEvent", t); }
        }
    }

    public static void key_from(String mod, int n) { for (Key k : KEYS) if (k.n == n && k.mod.getClass().getName().equals(mod)) k.mod.KeyboardEvent(k.key); }

    public static void tick_server(List<Player> who) {
        if (stats_owed) flush_recipes();
        openhouse.mod.beta.mp.SoundSync.tick(who);
        openhouse.mod.beta.server.ServerGuis.low();
        openhouse.mod.beta.Ties.tick(who);
        if (who.isEmpty() || game_hooks.isEmpty()) return;
        Minecraft mc = Minecraft.theMinecraft;
        World was = mc.field_2804;
        openhouse.mod.beta.server.MpServer.now = true;
        try {
            for (Player p : who) {
                openhouse.mod.beta.server.ServerGuis.turn(p);
                openhouse.mod.beta.Guis.quiet = true;
                tick_for(mc, p);
            }
        } finally { mc.field_2806 = null; mc.field_2804 = was; openhouse.mod.beta.Guis.quiet = false; openhouse.mod.beta.server.MpServer.now = false; }
    }
    private static void tick_for(Minecraft mc, Player p) {
        for (BaseMod m : new ArrayList<>(game_hooks.keySet())) {
            Runnable r = () -> { if (!m.OnTickInGame(mc)) game_hooks.remove(m); };

            try { if (openhouse.mod.beta.Turns.mp(m)) openhouse.mod.beta.server.Feel.around(p, r); else r.run(); fails.remove(m); }
            catch (Throwable t) {
                if (fails.merge(m, 1, Integer::sum) == 1) broke(m, "OnTickInGame for " + p.username, t);
                if (fails.get(m) > 20) { Beta.log(m + " OnTickInGame keeps failing, it only runs on the players' games now"); game_hooks.remove(m); }
            }
        }
    }
    private static final Map<BaseMod, Integer> fails = new HashMap<>();

    public static void gen_chunk(World w, int cx, int cz) {
        loaded_all();
        if (mods.isEmpty() && !openhouse.mod.beta.Pops.any(true) && !openhouse.mod.beta.Pops.any(false) || openhouse.mod.beta.Dims.mine(w.dimension)) return;
        Random r = new Random(w.getRandomSeed());
        long a = r.nextLong() / 2L * 2L + 1L, b = r.nextLong() / 2L * 2L + 1L;
        r.setSeed((long) cx * a + (long) cz * b ^ w.getRandomSeed());
        boolean nether = openhouse.mod.beta.game.WorldProvider.of(w).isHellWorld;
        World low = openhouse.mod.beta.LowWorld.of(w, nether);
        GEN.set(GEN.get() + 1);
        try {
            for (BaseMod m : new ArrayList<>(mods)) {
                try { if (nether) m.GenerateNether(low, r, cx << 4, cz << 4); else m.GenerateSurface(low, r, cx << 4, cz << 4); }
                catch (Throwable t) { Beta.log_once(m + " chunk gen: " + t); }
            }
            if (openhouse.mod.beta.Pops.any(nether)) openhouse.mod.beta.Pops.run(low, r.nextLong(), nether, cx, cz);
        } finally { GEN.set(GEN.get() - 1); openhouse.mod.beta.LowWorld.done(low); }
    }

    public static final ThreadLocal<Integer> GEN = ThreadLocal.withInitial(() -> 0);

    public static boolean any() { return !mods.isEmpty(); }

    public static void took_craft(Player p, ItemStack s) { for (BaseMod m : new ArrayList<>(mods)) m.TakenFromCrafting(p, s); }
    public static void took_smelt(Player p, ItemStack s) { for (BaseMod m : new ArrayList<>(mods)) m.TakenFromFurnace(p, s); }
    public static void picked_up(Player p, ItemStack s) { for (BaseMod m : new ArrayList<>(mods)) m.OnItemPickup(p, s); }

    static final Map<BaseMod, String> owner = Collections.synchronizedMap(new HashMap<>());
    static void add(BaseMod m, String id) { mods.add(m); owner.put(m, id); }
    public static java.util.Set<String> mod_ids() { synchronized (owner) { return new java.util.TreeSet<>(owner.values()); } }

    public static void animations() {
        String was = Beta.mod;
        for (BaseMod m : new ArrayList<>(mods)) {
            Beta.mod = owner.getOrDefault(m, was);
            try { m.RegisterAnimation(Minecraft.theMinecraft); } catch (Throwable t) { Beta.log(m + " RegisterAnimation: " + t); }
        }
        Beta.mod = was;
    }

    public static Minecraft getMinecraftInstance() { return Minecraft.theMinecraft; }
    public static Logger getLogger() { return log; }
    public static List<BaseMod> getLoadedMods() { return Collections.unmodifiableList(mods); }
    public static boolean isModLoaded(String name) {
        String n = name.substring(name.lastIndexOf('.') + 1);
        synchronized (mods) { for (BaseMod m : mods) if (m.getClass().getSimpleName().equals(n) || m.getClass().getName().equals(name)) return true; }

        return n.equals("mod_ItemNBT");
    }
    public static void ThrowException(String msg, Throwable t) { Beta.log("mod error: " + msg + ": " + t); throw new RuntimeException(msg, t); }
    public static void SetInGameHook(BaseMod m, boolean on, boolean clock) { if (on) game_hooks.put(m, clock); else game_hooks.remove(m); }
    public static void SetInGUIHook(BaseMod m, boolean on, boolean clock) { if (on) gui_hooks.put(m, clock); else gui_hooks.remove(m); }

    public static void AddLocalization(String key, String value) { lang.put(key, value); Lang.put(key, value); }
    public static void AddName(Object o, String name) {
        List<String> keys = new ArrayList<>();
        if (o instanceof Block) {
            Block b = (Block) o;
            if (b.getBlockName() != null) keys.add(b.getBlockName() + ".name");
            keys.add(b.block.getKey() + ".name");
        } else if (o instanceof Item) {
            Item it = (Item) o;
            if (it instanceof openhouse.mod.beta.game.Item && ((openhouse.mod.beta.game.Item) it).getItemName() != null) keys.add(((openhouse.mod.beta.game.Item) it).getItemName() + ".name");
            keys.add(it.getKey() + ".name");
        } else if (o instanceof ItemStack) {
            ItemStack s = (ItemStack) o;
            String k = s.getItem() == null ? null : openhouse.mod.beta.SItem.getItemNameIS(s.getItem(), s);

            if (k == null || k.equals("null")) { Beta.log("AddName " + name + ": that one has no name tag"); return; }
            keys.add(k + ".name"); keys.add(s.getItem().getKey() + ".name");
        }
        for (String k : keys) AddLocalization(k, name);
    }
    public static void named(Object o, String key) { }
    public static boolean has_name(String key) { return lang.containsKey(key + ".name"); }
    public static void names_back(net.minecraft.core.lang.I18n i) { Lang.put_all(lang, Lang.table(i)); }
    public static String translate(String key) { String v = lang.get(key); return v != null ? v : Lang.get(key); }

    public static void AddRecipe(ItemStack out, Object... in) { Recipes.shaped(out, in); }
    public static void AddShapelessRecipe(ItemStack out, Object... in) { Recipes.shapeless(out, in); }
    public static void AddSmelting(int id, ItemStack out) { Recipes.smelt(id, out); }
    static boolean stats_owed;
    public static void flush_recipes() {
        if (Recipes.flush()) stats_owed = true;

        if (!stats_owed || net.minecraft.core.lang.I18n.getInstance() == null) return;
        stats_owed = false;
        openhouse.mod.beta.game.StatList.fill();
    }
    public static void AddAchievementDesc(net.minecraft.core.achievement.Achievement a, String name, String desc) { openhouse.mod.beta.SStat.describe(a, name, desc); }

    public static void RegisterBlock(Block b) { RegisterBlock(b, null); }
    @SuppressWarnings("rawtypes")
    public static void RegisterBlock(Block b, Class item) {
        if (b == null) return;
        SItem.put(b.blockID, SItem.item(b.blockID));
        if (item == null) return;

        try { item.getConstructor(int.class).newInstance(b.blockID - 256); }
        catch (Throwable t) { Beta.log("item class " + item.getName() + " for " + b + " didn't make: " + (t.getCause() != null ? t.getCause() : t)); }
    }

    public static int addOverride(String path, String image) {
        int i = getUniqueSpriteIndex(path);
        addOverride(path, image, i);
        return i;
    }
    public static void addOverride(String path, String image, int index) {
        String key = BetaTex.ns(Beta.mod) + ":" + BetaTex.sheet(path) + "/" + BetaTex.name(image);
        (BetaTex.sheet(path).equals("item") ? ITEMS : TERRAIN).put(index, key);
        tex_ver++;
    }

    static final String FREE_ITEMS = "1111111111111111111111111111111111111101111111011111111111111001111111111111111111111111111011111111100110000011111110000000001111111001100000110000000100000011000000010000001100000000000000110000000000000000000000000000000000000000000000001100000000000000";
    static final String FREE_TERRAIN = "1111111111111111111111111111110111111111111111111111110111111111111111111111000111111011111111111111001111111110111111111111100011111111000010001111011110000000111111000000000011111100000000001111000000000111111000000000001101000000000001111111111111000011";
    static int free_items, free_terrain;

    private static final boolean[] usedItemSprites = used(FREE_ITEMS), usedTerrainSprites = used(FREE_TERRAIN);
    private static boolean[] used(String s) { boolean[] b = new boolean[256]; for (int i = 0; i < b.length; i++) b[i] = s.charAt(i) != '0'; return b; }
    public static synchronized int getUniqueSpriteIndex(String path) {
        if (BetaTex.sheet(path).equals("item")) {
            while (free_items < 256) if (!usedItemSprites[free_items++] && !ITEMS.containsKey(free_items - 1)) return free_items - 1;
            return item_slot++;
        }
        while (free_terrain < 256) if (!usedTerrainSprites[free_terrain++] && !TERRAIN.containsKey(free_terrain - 1)) return free_terrain - 1;
        return terrain_slot++;
    }
    public static int AddArmor(String name) { return openhouse.mod.beta.game.ItemArmor.add_look(BetaTex.ns(Beta.mod), name); }
    public static void addAnimation(openhouse.mod.beta.game.TextureFX fx) { if (fx != null && !Beta.server()) openhouse.mod.beta.client.Anims.add(fx); }
    public static void RegisterAllTextureOverrides(openhouse.mod.beta.game.RenderEngine render_engine) { }
    public static java.awt.image.BufferedImage loadImage(openhouse.mod.beta.game.RenderEngine re, String path) throws Exception {
        java.awt.image.BufferedImage im = Beta.server() ? null : openhouse.mod.beta.client.Pages.image(path);
        if (im == null) throw new Exception("Image not found: " + path);
        return im;
    }

    public static int getUniqueBlockModelID(BaseMod m, boolean full_3d) {
        int id = next_model++;
        block_models.put(id, m); model_3d.put(id, full_3d);
        return id;
    }
    public static boolean RenderBlockIsItemFull3D(int model) { return model_3d.getOrDefault(model, false); }
    public static BaseMod model_owner(int model) { return block_models.get(model); }

    public static synchronized int getUniqueEntityId() { return next_entity++; }

    public static final Map<Class<?>, openhouse.mod.beta.game.TileEntitySpecialRenderer> TILE_RENDERERS = Collections.synchronizedMap(new LinkedHashMap<>());
    @SuppressWarnings("rawtypes") public static void RegisterTileEntity(Class c, String name) { RegisterTileEntity(c, name, null); }
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void RegisterTileEntity(Class c, String name, openhouse.mod.beta.game.TileEntitySpecialRenderer r) {
        if (c == null || name == null) return;
        if (!net.minecraft.core.block.entity.TileEntity.class.isAssignableFrom(c)) { Beta.log("tile entity " + name + " isn't one here (" + c.getName() + ")"); return; }
        if (net.minecraft.core.block.entity.TileEntityDispatcher.getIDFromClass(c) == null) {
            String key = name.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9_.-]", "_");
            net.minecraft.core.util.collection.NamespaceID ns = net.minecraft.core.util.collection.NamespaceID.getPermanent("beta_" + Beta.mod, key);
            for (int n = 2; net.minecraft.core.block.entity.TileEntityDispatcher.getClassFromID(ns) != null; n++) ns = net.minecraft.core.util.collection.NamespaceID.getPermanent("beta_" + Beta.mod, key + "_" + n);
            try { net.minecraft.core.block.entity.TileEntityDispatcher.addMapping(c, ns); }
            catch (Throwable t) { Beta.log("tile entity " + name + ": " + t); return; }
        }
        if (r != null) TILE_RENDERERS.put(c, r);
    }

    public static void known_tile(Class<?> c) { if (net.minecraft.core.block.entity.TileEntityDispatcher.getIDFromClass(c.asSubclass(net.minecraft.core.block.entity.TileEntity.class)) == null) RegisterTileEntity(c, c.getSimpleName()); }

    public static final java.util.Set<String> mob_mods = new java.util.TreeSet<>();
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void RegisterEntityID(Class c, String name, int id) {
        if (c == null || name == null) return;
        if (!net.minecraft.core.entity.Entity.class.isAssignableFrom(c)) { Beta.log("mob " + name + " isn't an entity here (" + c.getName() + ")"); return; }
        net.minecraft.core.entity.EntityDispatcher d = net.minecraft.core.entity.EntityDispatcher.getInstance();
        if (d.entryForClass(c) != null) return;
        String key = name.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9_.-]", "_");
        net.minecraft.core.util.collection.NamespaceID ns = net.minecraft.core.util.collection.NamespaceID.getPermanent("beta_" + Beta.mod, key);
        if (d.entryForId(ns) != null) ns = net.minecraft.core.util.collection.NamespaceID.getPermanent("beta_" + Beta.mod, key + "_" + id);
        java.lang.reflect.Constructor<?> k;
        try { k = c.getConstructor(net.minecraft.core.world.World.class); k.setAccessible(true); }
        catch (NoSuchMethodException e) { Beta.log("mob " + name + " has no (World) constructor: summon / saves can't make it"); k = null; }
        final java.lang.reflect.Constructor<?> make = k;
        String lang = "entity.beta_" + Beta.mod + "." + key + ".name";
        lang_put(lang, name);
        lang_put("entity." + name + ".name", name);
        mob_mods.add(openhouse.mod.beta.mp.Numbers.mod(ns.toString()));
        d.addMapping(c, ns, w -> {

            if (make == null) return w.isClientSide ? openhouse.mod.beta.BetaNet.make(c, w, 0, 0, 0) : null;
            try { return (net.minecraft.core.entity.Entity) make.newInstance(w); }
            catch (Throwable t) { Beta.log_once("mob " + name + " didn't make: " + (t.getCause() != null ? t.getCause() : t)); return null; }
        }, lang);
        openhouse.mod.beta.game.EntityList.add(c, name, id);
    }
    static void lang_put(String k, String v) { lang.put(k, v); Lang.put(k, v); }

    @SuppressWarnings("rawtypes") public static void AddSpawn(Class c, int weight, net.minecraft.core.enums.MobCategory t) { AddSpawn(c, weight, t, (net.minecraft.core.world.biome.Biome[]) null); }
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void AddSpawn(Class c, int weight, net.minecraft.core.enums.MobCategory t, net.minecraft.core.world.biome.Biome[] bs) {
        if (c == null || t == null) return;
        if (bs == null || bs.length == 0) bs = openhouse.mod.beta.SBiome.overworld();
        java.util.Set<net.minecraft.core.world.biome.Biome> all = new java.util.LinkedHashSet<>();
        for (net.minecraft.core.world.biome.Biome b : bs) if (b != null) all.addAll(openhouse.mod.beta.SBiome.spread(b));
        Beta.log((weight > 0 ? "spawns " + c.getSimpleName() + " (" + weight + ", " + t + ")" : "no more " + c.getSimpleName() + " (" + t + ")") + " in " + all.size() + " biomes");
        for (net.minecraft.core.world.biome.Biome b : all) {
            List<net.minecraft.core.entity.SpawnListEntry> l = b.getSpawnableList(t);
            if (l == null) continue;
            int k = openhouse.mod.beta.SBiome.heft(b, t);
            l.removeIf(e -> e.entityClass == c);
            if (weight > 0) l.add(new net.minecraft.core.entity.SpawnListEntry(c, weight * k));
        }
    }
    public static void AddSpawn(String name, int weight, net.minecraft.core.enums.MobCategory t) { AddSpawn(name, weight, t, null); }
    public static void AddSpawn(String name, int weight, net.minecraft.core.enums.MobCategory t, net.minecraft.core.world.biome.Biome[] bs) { Class<?> c = by_name(name); if (c != null) AddSpawn(c, weight, t, bs); }
    @SuppressWarnings("rawtypes") public static void RemoveSpawn(Class c, net.minecraft.core.enums.MobCategory t) { AddSpawn(c, 0, t, null); }
    @SuppressWarnings("rawtypes") public static void RemoveSpawn(Class c, net.minecraft.core.enums.MobCategory t, net.minecraft.core.world.biome.Biome[] bs) { AddSpawn(c, 0, t, bs); }
    public static void RemoveSpawn(String name, net.minecraft.core.enums.MobCategory t) { RemoveSpawn(name, t, null); }
    public static void RemoveSpawn(String name, net.minecraft.core.enums.MobCategory t, net.minecraft.core.world.biome.Biome[] bs) { Class<?> c = by_name(name); if (c != null) AddSpawn(c, 0, t, bs); }
    static Class<?> by_name(String name) { return openhouse.mod.beta.game.EntityList.type(name); }
    @SuppressWarnings("rawtypes") public static boolean isGUIOpen(Class c) { GuiScreen g = Minecraft.theMinecraft.field_2816; return c == null ? g == null : g != null && c.isInstance(g); }
    public static void OpenGUI(Player p, GuiScreen g) { openhouse.mod.beta.Guis.open_mod(p, g); }

    public static void OpenGUI(Player p, int id, openhouse.mod.beta.game.IInventory inv, net.minecraft.core.player.inventory.menu.MenuAbstract c) { openhouse.mod.beta.Guis.open_id(p, c, "ModLoaderMP", id); }

    public static int AddAllFuel(int id) {
        synchronized (mods) { for (BaseMod m : mods) { int t = m.AddFuel(id); if (t != 0) return t; } }
        return 0;
    }

    static void props(Class<?> c) {
        File dir = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().toFile();
        File f = new File(dir, c.getSimpleName() + ".cfg");
        Properties p = new Properties();
        if (f.isFile()) try (InputStream in = Files.newInputStream(f.toPath())) { p.load(in); } catch (Exception e) { Beta.log("couldn't read " + f + ": " + e); }
        StringBuilder info = new StringBuilder();
        boolean any = false;
        for (Field fd : c.getDeclaredFields()) {
            MLProp a = fd.getAnnotation(MLProp.class);
            if (a == null || !Modifier.isStatic(fd.getModifiers())) continue;
            any = true;
            fd.setAccessible(true);
            String name = a.name().isEmpty() ? fd.getName() : a.name();
            try {
                Object def = fd.get(null);
                String v = p.getProperty(name);
                if (v != null) {
                    Object val = parse(fd.getType(), v.trim());
                    if (val instanceof Number) {
                        double d = ((Number) val).doubleValue();
                        if (d < a.min() || d > a.max()) val = null;
                    }
                    if (val != null) fd.set(null, val);
                } else if (def != null) p.setProperty(name, def.toString());
                if (!a.info().isEmpty()) info.append(name).append(": ").append(a.info()).append('\n');
            } catch (Exception e) { Beta.log("config " + c.getSimpleName() + "." + name + ": " + e); }
        }
        if (!any) return;
        dir.mkdirs();
        try (OutputStream o = Files.newOutputStream(f.toPath())) { p.store(o, info.length() > 0 ? info.toString().trim() : null); } catch (Exception e) { Beta.log("couldn't write " + f + ": " + e); }
    }
    static Object parse(Class<?> t, String v) {
        try {
            if (t == int.class || t == Integer.class) return Integer.parseInt(v);
            if (t == boolean.class || t == Boolean.class) return Boolean.parseBoolean(v);
            if (t == float.class || t == Float.class) return Float.parseFloat(v);
            if (t == double.class || t == Double.class) return Double.parseDouble(v);
            if (t == long.class || t == Long.class) return Long.parseLong(v);
            if (t == short.class || t == Short.class) return Short.parseShort(v);
            if (t == byte.class || t == Byte.class) return Byte.parseByte(v);
            if (t == String.class) return v;
        } catch (NumberFormatException ignored) { }
        return null;
    }

    public static final Properties props = new Properties();
    private static File own_cfg() { return new File(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().toFile(), "ModLoader.cfg"); }
    static { try { loadConfig(); } catch (java.io.IOException e) { Beta.log("couldn't read ModLoader.cfg: " + e); } }
    public static void loadConfig() throws java.io.IOException {
        if (own_cfg().isFile()) try (InputStream in = Files.newInputStream(own_cfg().toPath())) { props.load(in); }
    }
    public static void saveConfig() throws java.io.IOException {
        own_cfg().getParentFile().mkdirs();
        try (OutputStream o = Files.newOutputStream(own_cfg().toPath())) { props.store(o, "ModLoader Config"); }
    }

    @SuppressWarnings("rawtypes")
    public static Object getPrivateValue(Class c, Object o, String name) {
        try { return openhouse.mod.beta.Look.get(field(c, name), o); } catch (Exception e) { Beta.gap("getPrivateValue " + c.getName() + "." + name); return null; }
    }
    @SuppressWarnings("rawtypes")
    public static void setPrivateValue(Class c, Object o, String name, Object v) {
        try { openhouse.mod.beta.Look.set(field(c, name), o, v); } catch (Exception e) { Beta.gap("setPrivateValue " + c.getName() + "." + name); }
    }
    @SuppressWarnings("rawtypes")
    public static Object getPrivateValue(Class c, Object o, int idx) {
        try { return openhouse.mod.beta.Look.get(field(c, idx), o); } catch (Exception e) { Beta.gap("getPrivateValue " + c.getName() + "#" + idx); return null; }
    }
    @SuppressWarnings("rawtypes")
    public static void setPrivateValue(Class c, Object o, int idx, Object v) {
        try { openhouse.mod.beta.Look.set(field(c, idx), o, v); } catch (Exception e) { Beta.gap("setPrivateValue " + c.getName() + "#" + idx); }
    }
    static Field field(Class<?> c, String name) throws NoSuchFieldException {
        for (Class<?> k = c; k != null; k = k.getSuperclass()) {
            try { Field f = k.getDeclaredField(name); f.setAccessible(true); return f; } catch (NoSuchFieldException ignored) { }
            String mcp = openhouse.mod.beta.Names.field(k, name);
            if (mcp != null) try { Field f = k.getDeclaredField(mcp); f.setAccessible(true); return f; } catch (NoSuchFieldException ignored) { }
        }
        throw new NoSuchFieldException(name);
    }
    static Field field(Class<?> c, int idx) throws NoSuchFieldException {

        if (openhouse.mod.beta.Names.nth(c, 0) != null) try { Field f = openhouse.mod.beta.Look.beta(c, idx); f.setAccessible(true); return f; }
        catch (NoSuchFieldException e) { if (!c.getName().startsWith(Beta.GAME)) throw e; }
        Field[] fs = c.getDeclaredFields();
        if (idx < 0 || idx >= fs.length) throw new NoSuchFieldException("#" + idx);
        fs[idx].setAccessible(true);
        return fs[idx];
    }
}
