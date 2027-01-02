package openhouse.vt;

import openhouse.vt.BetaTex;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

public final class BetaIn {

    static final String RT = "openhouse/mod/beta/", GAME = RT + "game/", ML = RT + "ml/";
    static final String[] API = { "ModLoader", "BaseMod", "MLProp", "BaseModMp", "ModLoaderMp", "Packet230ModLoader", "ISpawnable", "NetClientHandlerEntity", "ModTextureStatic", "ModTextureAnimation",
            "DimensionBase", "DimensionOverworld", "DimensionNether", "Loc", "ToolBase", "Tool", "BlockHarvestPower", "IInterceptBlockSet", "IInterceptHarvest",
            "IReach", "IReachBlock", "IReachEntity", "INBT", "DungeonLoot", "ACPage", "SAPI", "PlayerAPI", "PlayerBase", "PlayerBaseSAPI" };

    static String api(String n) {
        if (n == null) return null;
        if (n.startsWith("forge/")) return res(RT + n) != null ? RT + n : null;
        for (String a : API) if (a.equals(n)) return ML + a;
        return null;
    }

    static final Map<String, String> REAL = new HashMap<>(), STAND = new HashMap<>(), ALIAS = new HashMap<>();
    static {
        real("World", "net/minecraft/core/world/World", "SWorld");
        real("WorldClient", "net/minecraft/core/world/World", "SWorldClient");
        real("IBlockAccess", "net/minecraft/core/world/WorldSource", "SWorld");
        real("ItemStack", "net/minecraft/core/item/ItemStack", "SItemStack");
        real("Item", "net/minecraft/core/item/Item", "SItem");
        real("Entity", "net/minecraft/core/entity/Entity", "SEntity");
        real("EntityLiving", "net/minecraft/core/entity/Mob", "SEntity");
        real("EntityPlayer", "net/minecraft/core/entity/player/Player", "SEntity");
        real("EntityPlayerSP", "net/minecraft/core/entity/player/Player", "SPlayerSP");
        real("EntityOtherPlayerMP", "net/minecraft/client/entity/player/PlayerRemote", "SEntity");
        real("EntityClientPlayerMP", "net/minecraft/client/entity/player/PlayerLocalMultiplayer", "SEntity");
        real("MovementInput", "net/minecraft/client/input/PlayerInput", "client/SMove");
        real("MovementInputFromOptions", "net/minecraft/client/input/PlayerInput", "client/SMove");
        real("EntityPlayerMP", "net/minecraft/server/entity/player/PlayerServer", "SEntity");
        real("MinecraftServer", "net/minecraft/server/MinecraftServer", "SServer");
        real("EntityTracker", "net/minecraft/server/entity/EntityTrackerImpl", "SServer");
        real("EntityItem", "net/minecraft/core/entity/EntityItem", "SEntity");
        real("EntityCreature", "net/minecraft/core/entity/MobPathfinder", "SEntity");
        real("EntityAnimal", "net/minecraft/core/entity/animal/MobAnimal", "SEntity");
        real("EntityMob", "net/minecraft/core/entity/monster/MobMonster", "SEntity");
        real("EntityFlying", "net/minecraft/core/entity/MobFlying", "SEntity");
        real("EntityWaterMob", "net/minecraft/core/entity/animal/MobWaterAnimal", "SEntity");
        real("EntityPig", "net/minecraft/core/entity/animal/MobPig", "SEntity");
        real("EntityCow", "net/minecraft/core/entity/animal/MobCow", "SEntity");
        real("EntitySheep", "net/minecraft/core/entity/animal/MobSheep", "SEntity");
        real("EntityChicken", "net/minecraft/core/entity/animal/MobChicken", "SEntity");
        real("EntitySquid", "net/minecraft/core/entity/animal/MobSquid", "SEntity");
        real("EntityWolf", "net/minecraft/core/entity/animal/MobWolf", "SEntity");
        real("EntityZombie", "net/minecraft/core/entity/monster/MobZombie", "SEntity");
        real("EntitySkeleton", "net/minecraft/core/entity/monster/MobSkeleton", "SEntity");
        real("EntitySpider", "net/minecraft/core/entity/monster/MobSpider", "SEntity");
        real("EntityCreeper", "net/minecraft/core/entity/monster/MobCreeper", "SEntity");
        real("EntityGhast", "net/minecraft/core/entity/monster/MobGhast", "SEntity");
        real("EntityPigZombie", "net/minecraft/core/entity/monster/MobZombiePig", "SEntity");
        real("EntityGiantZombie", "net/minecraft/core/entity/monster/MobGiant", "SEntity");
        real("EntitySlime", "net/minecraft/core/entity/monster/MobSlime", "SEntity");
        real("EntityArrow", "net/minecraft/core/entity/projectile/ProjectileArrow", "SEntity");
        real("EntitySnowball", "net/minecraft/core/entity/projectile/ProjectileSnowball", "SEntity");
        real("EntityEgg", "net/minecraft/core/entity/projectile/ProjectileEgg", "SEntity");
        real("EntityFireball", "net/minecraft/core/entity/projectile/ProjectileFireball", "SEntity");
        real("EntityTNTPrimed", "net/minecraft/core/entity/EntityPrimedTNT", "SEntity");
        real("EntityFallingSand", "net/minecraft/core/entity/EntityFallingBlock", "SEntity");
        real("EntityMinecart", "net/minecraft/core/entity/vehicle/EntityMinecart", "SEntity");
        real("EntityBoat", "net/minecraft/core/entity/vehicle/EntityBoat", "SEntity");
        real("EntityPainting", "net/minecraft/core/entity/EntityPainting", "SEntity");
        real("EntityLightningBolt", "net/minecraft/core/entity/EntityLightning", "SEntity");
        real("EntityFish", "net/minecraft/core/entity/EntityFishingBobber", "SEntity");
        real("IMob", "net/minecraft/core/entity/monster/Enemy", "SEntity");
        real("BiomeGenBase", "net/minecraft/core/world/biome/Biome", "SBiome");
        real("SpawnListEntry", "net/minecraft/core/entity/SpawnListEntry", "SEntity");
        real("PathPoint", "net/minecraft/core/world/pathfinder/Node", "SEntity");
        real("EnumCreatureType", "net/minecraft/core/enums/MobCategory", "SBiome$Cat");
        real("PathEntity", "net/minecraft/core/world/pathfinder/Path", "SEntity$Path_");
        real("AxisAlignedBB", "net/minecraft/core/util/phys/AABB", "SAABB");
        real("Vec3D", "net/minecraft/core/util/phys/Vec3", "SVec3");
        real("DataWatcher", "net/minecraft/core/world/data/SynchedEntityData", "SDataWatcher");
        real("InventoryCrafting", "net/minecraft/core/player/inventory/container/ContainerCrafting", "SInv");
        real("StatBase", "net/minecraft/core/achievement/stat/Stat", "SStat");
        real("StatBasic", "net/minecraft/core/achievement/stat/StatBasic", "SStat");
        real("Achievement", "net/minecraft/core/achievement/Achievement", "SStat");
        real("StatFileWriter", "net/minecraft/core/achievement/stat/StatsCounter", "SStat");
        real("IStatType", "net/minecraft/core/achievement/stat/StatValueFormatter", "SStat");
        real("InventoryPlayer", "net/minecraft/core/player/inventory/container/ContainerInventory", "SInventory");
        real("TileEntity", "net/minecraft/core/block/entity/TileEntity", "STileEntity");
        real("TileEntityChest", "net/minecraft/core/block/entity/TileEntityChest", "STileEntity");
        real("TileEntityFurnace", "net/minecraft/core/block/entity/TileEntityFurnace", "STileEntity");
        real("TileEntityDispenser", "net/minecraft/core/block/entity/TileEntityDispenser", "STileEntity");
        real("TileEntitySign", "net/minecraft/core/block/entity/TileEntitySign", "STileEntity");
        real("TileEntityMobSpawner", "net/minecraft/core/block/entity/TileEntityMobSpawner", "STileEntity");
        real("TileEntityNote", "net/minecraft/core/block/entity/TileEntityNoteblock", "STileEntity");
        real("TileEntityPiston", "net/minecraft/core/block/piston/TileEntityMovingPistonBlock", "STileEntity");
        real("TileEntityRecordPlayer", "net/minecraft/core/block/entity/TileEntityJukebox", "STileEntity");
        real("NBTBase", "com/mojang/nbt/tags/Tag", "SNbt");
        real("NBTTagCompound", "com/mojang/nbt/tags/CompoundTag", "SNbt");
        real("NBTTagList", "com/mojang/nbt/tags/ListTag", "SNbt$List_");
        real("NBTTagByte", "com/mojang/nbt/tags/ByteTag", "SNbt$Byte_");
        real("NBTTagShort", "com/mojang/nbt/tags/ShortTag", "SNbt$Short_");
        real("NBTTagInt", "com/mojang/nbt/tags/IntTag", "SNbt$Int_");
        real("NBTTagLong", "com/mojang/nbt/tags/LongTag", "SNbt$Long_");
        real("NBTTagFloat", "com/mojang/nbt/tags/FloatTag", "SNbt$Float_");
        real("NBTTagDouble", "com/mojang/nbt/tags/DoubleTag", "SNbt$Double_");
        real("NBTTagString", "com/mojang/nbt/tags/StringTag", "SNbt$String_");
        real("NBTTagByteArray", "com/mojang/nbt/tags/ByteArrayTag", "SNbt$Bytes_");
        real("NBTTagEnd", "com/mojang/nbt/tags/EndTag", "SNbt$End_");
        real("Container", "net/minecraft/core/player/inventory/menu/MenuAbstract", "SMenu");
        real("ContainerPlayer", "net/minecraft/core/player/inventory/menu/MenuInventory", "SMenu");
        real("ICrafting", "net/minecraft/core/crafting/ContainerListener", "SMenu");
        real("Slot", "net/minecraft/core/player/inventory/slot/Slot", "SSlot");
        real("SlotCrafting", "net/minecraft/core/player/inventory/slot/SlotResult", "SSlot");
        real("SlotFurnace", "net/minecraft/core/player/inventory/slot/SlotFurnace", "SSlot");
        real("SlotArmor", "net/minecraft/core/player/inventory/slot/SlotArmor", "SSlot");
        real("InventoryCrafting", "net/minecraft/core/player/inventory/container/ContainerCrafting", "SInv");
        real("MapData", "net/minecraft/core/world/saveddata/maps/ItemMapSavedData", "SMap");
        real("MapDataBase", "net/minecraft/core/world/saveddata/SavedData", "SMap");
        real("ISaveFormat", "net/minecraft/core/world/save/ISaveFormat", "SSave");
        real("EnumArt", "net/minecraft/core/enums/ArtType", "SArt");
        real("SaveFormatComparator", "net/minecraft/core/world/save/SaveFile", "SSave");
        ALIAS.put("World", "BetaWorld");
        ALIAS.put("MaterialLiquid", "Material$Liquid");
        ALIAS.put("MaterialLogic", "Material$Logic");
        ALIAS.put("MaterialTransparent", "Material$Transparent");
        ALIAS.put("MaterialPortal", "Material$Portal");
    }

    static final Map<String, String> API_UP = new HashMap<>();
    static { API_UP.put("Packet230ModLoader", "ki"); API_UP.put("ModTextureStatic", "aw"); API_UP.put("ModTextureAnimation", "aw"); }
    static void real(String mcp, String bta, String s) { REAL.put(mcp, bta); STAND.put(mcp, RT + s); }

    static Map<String, String> C, P_SUPER;
    static Map<String, List<String>> P_IFS;
    static Map<String, String> M, F, F_DESC;

    static Set<String> IFACES;

    static final Set<String> M_ALL = new HashSet<>(), F_ALL = new HashSet<>();

    static synchronized void names() {
        if (C != null) return;
        C = new HashMap<>(); P_SUPER = new HashMap<>(); P_IFS = new HashMap<>(); M = new HashMap<>(); F = new HashMap<>(); F_DESC = new HashMap<>(); IFACES = new HashSet<>();
        try (InputStream in = BetaIn.class.getResourceAsStream("/openhouse/beta/names.txt")) {
            if (in == null) throw new IllegalStateException("no openhouse/beta/names.txt in this OpenHouse");
            for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                String[] t = l.trim().split(" ");
                if (t.length < 3) continue;
                switch (t[0]) {
                    case "C": C.put(t[1], t[2]); if (t.length > 3 && !t[3].equals("-")) BTA_C.put(t[1], t[3]); break;
                    case "P": { P_SUPER.put(t[1], t[2]); List<String> is = new ArrayList<>(); for (int i = 3; i < t.length; i++) { is.add(t[i]); IFACES.add(t[i]); } P_IFS.put(t[1], is); break; }
                    case "M": M_ALL.add(t[1] + " " + t[2] + " " + t[3]); if (t.length >= 5 && !t[4].equals("-")) M.put(t[1] + " " + t[2] + " " + t[3], t[4]); if (t.length >= 8 && !t[6].equals("-")) TAB.put("M " + t[1] + " " + t[2] + " " + t[3], t[6]); break;
                    case "F": F_ALL.add(t[1] + " " + t[2]); if (t.length >= 5 && !t[4].equals("-")) { F.put(t[1] + " " + t[2], t[4]); F_DESC.put(t[1] + " " + t[2], t[3]); } if (t.length >= 8 && !t[6].equals("-")) TAB.put("F " + t[1] + " " + t[2], t[6]); break;
                }
            }
        } catch (IOException e) { throw new IllegalStateException(e); }
        try (InputStream in = BetaIn.class.getResourceAsStream("/openhouse/beta/real-names.txt")) {
            if (in != null) for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                String[] t = l.trim().split(" ");
                if (t.length < 4 || t[0].startsWith("#")) continue;
                (t[0].equals("F") ? FREN : MREN).put(t[1] + " " + t[2], t[3]);
            }
        } catch (IOException e) { throw new IllegalStateException(e); }
        BetaHalf.names(C, M, F, F_DESC, P_SUPER, P_IFS);
        BetaSet.forge_names(M, F, F_DESC);
    }

    static final Map<String, String> FREN = new HashMap<>(), MREN = new HashMap<>();

    public static List<String[]> called(String c, String n, boolean method) {
        names();
        Set<String> who = new HashSet<>();
        for (Map.Entry<String, String> e : C.entrySet()) if (c.equals(REAL.get(e.getValue())) || c.equals(GAME + e.getValue()) || c.equals(BTA_C.get(e.getKey()))) who.add(e.getKey());
        List<String[]> r = new ArrayList<>();
        for (Map.Entry<String, String> e : (method ? M : F).entrySet()) {
            String[] k = e.getKey().split(" ");
            if (!who.contains(k[0]) || !k[1].equals(n) && !e.getValue().equals(n)) continue;
            String mcp = C.get(k[0]), t = TAB.get((method ? "M " : "F ") + e.getKey()), w = (method ? MREN : FREN).get(mcp + " " + e.getValue());
            for (String x : new String[]{ w, e.getValue(), t }) if (x != null) r.add(new String[]{ BTA_C.get(k[0]), x });
        }
        return r;
    }

    public static List<String[]> stand_ins(String c, String n) {
        names();
        List<String[]> r = new ArrayList<>();
        for (Map.Entry<String, String> e : C.entrySet()) {
            String s = STAND.get(e.getValue());
            if (s == null || !c.equals(REAL.get(e.getValue()))) continue;
            r.add(new String[]{ s, n });
            for (Map.Entry<String, String> m : M.entrySet()) if (m.getKey().startsWith(e.getKey() + " " + n + " ")) r.add(new String[]{ s, m.getValue() });
        }
        return r;
    }
    static final Map<String, String> BTA_C = new HashMap<>();

    static final Map<String, String> TAB = new HashMap<>();

    static final Map<String, String> HOOK = new HashMap<>();
    static {
        HOOK.put("TileEntity readFromNBT", "beta_readFromNBT");
        HOOK.put("TileEntity writeToNBT", "beta_writeToNBT");
    }

    static String hook(String mcp, String name) { if (mcp.equals("World")) return "beta_" + name; String h = HOOK.get(mcp + " " + name); return h != null || !mcp.startsWith("TileEntity") ? h : HOOK.get("TileEntity " + name); }

    static final Map<String, ClassNode> RES = new HashMap<>();

    static final ThreadLocal<Map<String, ClassNode>> GONE = new ThreadLocal<>();
    static ClassNode res(String n) {
        Map<String, ClassNode> g = GONE.get();
        if (g != null && n != null && g.containsKey(n)) return g.get(n);
        return res_cp(n);
    }

    private static final List<java.util.zip.ZipFile> JARS = new ArrayList<>();
    static synchronized void jars(List<java.io.File> l) {
        for (java.io.File f : l) try { JARS.add(new java.util.zip.ZipFile(f)); } catch (IOException e) { System.out.println("[RUBE beta] can't read " + f.getName() + ": " + e.getMessage()); }
        RES.clear();
    }

    private static java.util.zip.ZipFile game8;
    public static synchronized void game8(java.io.File f) throws IOException {
        if (game8 != null) game8.close();
        game8 = new java.util.zip.ZipFile(f);
        RES.clear();
        BetaJar.CODE.clear();
    }
    static InputStream open(String n) throws IOException {
        if (game8 != null) {
            java.util.zip.ZipEntry e = game8.getEntry(n + ".class");
            if (e != null) return game8.getInputStream(e);
            if (n.startsWith("net/minecraft/")) return null;
        }
        InputStream in = BetaIn.class.getResourceAsStream("/" + n + ".class");
        if (in != null) return in;
        for (java.util.zip.ZipFile z : JARS) { java.util.zip.ZipEntry e = z.getEntry(n + ".class"); if (e != null) return z.getInputStream(e); }
        return null;
    }
    static synchronized ClassNode res_cp(String n) {
        if (RES.containsKey(n)) return RES.get(n);
        ClassNode c = null;
        try (InputStream in = open(n)) {
            if (in != null) { c = new ClassNode(); new ClassReader(in.readAllBytes()).accept(c, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES); }
        } catch (IOException ignored) { c = null; }
        RES.put(n, c);
        return c;
    }
    static MethodNode method(String owner, String name, String desc) {
        for (String k = owner; k != null; ) {
            ClassNode c = res(k);
            if (c == null) return null;
            for (MethodNode m : c.methods) if (m.name.equals(name) && m.desc.equals(desc)) return m;
            if (name.equals("<init>")) return null;
            for (String i : c.interfaces) { MethodNode m = method(i, name, desc); if (m != null) return m; }
            k = c.superName;
        }
        return null;
    }

    static boolean ours(String cls, MethodNode m) {
        for (String k = cls; k != null && k.startsWith(RT); k = res(k) == null ? null : res(k).superName) if (res(k) != null && res(k).methods.contains(m)) return true;
        return false;
    }
    static MethodNode method_cov(String owner, String name, String desc) {
        MethodNode m = method(owner, name, desc);
        if (m != null) return m;
        String args = desc.substring(0, desc.indexOf(')') + 1);
        Type want = Type.getReturnType(desc);
        for (String k = owner; k != null; ) {
            ClassNode c = res(k);
            if (c == null) return null;
            for (MethodNode x : c.methods) {
                if (!x.name.equals(name) || !x.desc.startsWith(args)) continue;
                Type got = Type.getReturnType(x.desc);
                if (got.getSort() == Type.OBJECT && want.getSort() == Type.OBJECT && sub(got.getInternalName(), want.getInternalName())) return x;
            }
            k = c.superName;
        }
        return null;
    }
    static FieldNode field(String owner, String name) {
        for (String k = owner; k != null; ) {
            ClassNode c = res(k);
            if (c == null) return null;
            for (FieldNode f : c.fields) if (f.name.equals(name)) return f;
            k = c.superName;
        }
        return null;
    }
    static boolean sub(String a, String b) {
        if (a.equals(b) || b.equals("java/lang/Object")) return true;
        ClassNode c = res(a);
        if (c == null) return false;
        if (c.superName != null && sub(c.superName, b)) return true;
        for (String i : c.interfaces) if (sub(i, b)) return true;
        return false;
    }

    public static boolean is_beta(byte[] jar) { return unwrap(jar) != null; }

    static byte[] unwrap(byte[] zip) {
        try {
            Map<String, byte[]> all = new LinkedHashMap<>();
            try (ZipInputStream z = new ZipInputStream(new ByteArrayInputStream(zip))) {
                for (ZipEntry e; (e = z.getNextEntry()) != null; ) {
                    String n = e.getName();
                    if (n.equals("fabric.mod.json") || n.equals("quilt.mod.json")) return null;
                    all.put(n.replace('\\', '/'), e.isDirectory() ? new byte[0] : z.readAllBytes());
                }
            }

            List<String> dirs = dirs(all, BetaIn::base_mod);

            List<String> was = new ArrayList<>(dirs);
            dirs.removeIf(d -> { for (Map.Entry<String, byte[]> e : all.entrySet()) if (e.getKey().startsWith(d) && e.getKey().endsWith(".class") && server(e.getValue())) return true; return false; });

            if (dirs.isEmpty()) dirs = BetaJar.dirs(all);
            if (dirs.contains("")) return BetaHalf.alone(zip);
            if (!dirs.isEmpty()) {
                Map<String, Map<String, byte[]>> each = new LinkedHashMap<>();
                for (String x : dirs) each.put(x, under(all, x));
                String d = pick(each);
                Map<String, byte[]> out = each.get(d);
                for (String o : was) if (!o.equals(d)) {
                    Map<String, byte[]> h = new HashMap<>();
                    for (Map.Entry<String, byte[]> e : all.entrySet()) if (e.getKey().startsWith(o) && e.getKey().endsWith(".class")) h.put(e.getKey().substring(o.length()), e.getValue());
                    if (BetaHalf.is(o, h)) BetaHalf.join(out, h);
                }
                resources(all, d, out);
                return jar(out);
            }

            List<String> inner = new ArrayList<>();
            for (String n : all.keySet()) { String l = n.toLowerCase(Locale.ROOT); if (l.endsWith(".zip") || l.endsWith(".jar")) inner.add(n); }
            Map<String, Map<String, byte[]>> ok = new LinkedHashMap<>();
            for (String n : inner) { byte[] f = all.get(n).length < 64 << 20 ? unwrap(all.get(n)) : null; if (f != null) ok.put(n, files(f)); }

            if (ok.isEmpty()) {
                dirs = dirs(all, c -> BetaSet.lib_of(c) != null);
                if (dirs.isEmpty()) return null;
                Map<String, Map<String, byte[]>> each = new LinkedHashMap<>();
                for (String x : dirs) each.put(x, under(all, x));
                String d = pick(each);
                resources(all, d, each.get(d));
                return jar(each.get(d));
            }
            String won = pick(ok);
            Map<String, byte[]> out = new LinkedHashMap<>();
            for (Map.Entry<String, byte[]> e : all.entrySet()) if (!inner.contains(e.getKey()) && !e.getKey().endsWith(".class")) out.put(e.getKey(), e.getValue());
            out.putAll(ok.get(won));
            for (String n : inner) if (!n.equals(won)) { Map<String, byte[]> h = BetaHalf.classes(all.get(n)); if (BetaHalf.is(n, h)) BetaHalf.join(out, h); }
            return jar(out);
        } catch (Exception e) { return null; }
    }

    static void resources(Map<String, byte[]> all, String jar_dir, Map<String, byte[]> out) {
        for (Map.Entry<String, byte[]> e : all.entrySet()) {
            java.util.regex.Matcher m = BESIDE.matcher(e.getKey());
            if (!e.getKey().startsWith(jar_dir) && m.matches()) out.putIfAbsent("resources/" + m.group(1), e.getValue());
        }

        String up = jar_dir.substring(0, jar_dir.lastIndexOf('/', jar_dir.length() - 2) + 1);
        for (Map.Entry<String, byte[]> e : all.entrySet())
            if (e.getKey().startsWith(up) && !e.getKey().startsWith(jar_dir) && e.getKey().substring(up.length()).matches("(?i)(.*\\.?minecraft.*/.+|[^/]+\\.(properties|cfg|conf|ini|txt|xml|dat))")) out.putIfAbsent(e.getKey().substring(up.length()), e.getValue());
    }
    static final java.util.regex.Pattern BESIDE = java.util.regex.Pattern.compile("(?i)^(?:.*?/)?[^/]*\\bresources?\\b[^/]*/((?:[^/]+/)?(?:sound|newsound|streaming|music|newmusic)/.+\\.(?:ogg|wav|mus))$");
    static List<String> dirs(Map<String, byte[]> all, java.util.function.Predicate<byte[]> is) {
        List<String> dirs = new ArrayList<>();
        for (Map.Entry<String, byte[]> e : all.entrySet()) {
            String n = e.getKey();
            if (!n.endsWith(".class") || !is.test(e.getValue())) continue;
            String cn = new ClassReader(e.getValue()).getClassName();
            if (!n.endsWith(cn + ".class")) continue;
            String d = n.substring(0, n.length() - cn.length() - 6);
            if (!dirs.contains(d)) dirs.add(d);
        }
        return dirs;
    }
    static final byte[] SRV = "net/minecraft/server/".getBytes(StandardCharsets.ISO_8859_1);
    static boolean server(byte[] c) {
        outer: for (int i = 0; i + SRV.length <= c.length; i++) { for (int j = 0; j < SRV.length; j++) if (c[i + j] != SRV[j]) continue outer; return true; }
        return false;
    }
    static boolean base_mod(byte[] c) {
        try { String s = new ClassReader(c).getSuperName(); return "BaseMod".equals(s) || "BaseModMp".equals(s); } catch (Exception e) { return false; }
    }

    static String pick(Map<String, Map<String, byte[]>> l) {
        names();
        String best = null; int[] top = null;
        for (Map.Entry<String, Map<String, byte[]>> e : l.entrySet()) {
            int mods = 0, mp = 0, swaps = 0;
            for (Map.Entry<String, byte[]> c : e.getValue().entrySet()) {
                if (!c.getKey().endsWith(".class")) continue;
                if (base_mod(c.getValue())) { mods = 1; if ("BaseModMp".equals(new ClassReader(c.getValue()).getSuperName())) mp = 1; }
                else { String k = c.getKey().substring(0, c.getKey().length() - 6); if (C.containsKey(k) || k.equals("net/minecraft/client/Minecraft")) swaps++; }
            }
            String n = e.getKey().toLowerCase(Locale.ROOT);
            int[] v = { mods, -swaps, mp, n.contains("client") ? 2 : n.contains("server") || n.contains("bukkit") ? 0 : 1 };
            if (top == null || Arrays.compare(v, top) > 0) { top = v; best = e.getKey(); }
        }
        return best;
    }
    static Map<String, byte[]> files(byte[] zip) throws IOException {
        Map<String, byte[]> r = new LinkedHashMap<>();
        try (ZipInputStream z = new ZipInputStream(new ByteArrayInputStream(zip))) { for (ZipEntry e; (e = z.getNextEntry()) != null; ) if (!e.isDirectory()) r.put(e.getName(), z.readAllBytes()); }
        return r;
    }
    static Map<String, byte[]> under(Map<String, byte[]> all, String d) {
        Map<String, byte[]> r = new LinkedHashMap<>();
        for (Map.Entry<String, byte[]> e : all.entrySet()) if (e.getKey().startsWith(d)) r.put(e.getKey().substring(d.length()), e.getValue());
        return r;
    }
    static byte[] jar(Map<String, byte[]> files) throws IOException {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        try (ZipOutputStream zo = new ZipOutputStream(bo)) {

            Set<String> dirs = new TreeSet<>();
            for (String n : files.keySet()) for (int i = n.indexOf('/'); i > 0; i = n.indexOf('/', i + 1)) dirs.add(n.substring(0, i + 1));
            for (String d : dirs) { zo.putNextEntry(new ZipEntry(d)); zo.closeEntry(); }
            for (Map.Entry<String, byte[]> e : files.entrySet()) { if (e.getKey().isEmpty() || e.getKey().endsWith("/")) continue; zo.putNextEntry(new ZipEntry(e.getKey())); zo.write(e.getValue()); zo.closeEntry(); }
        }
        return bo.toByteArray();
    }

    public static String id_of(byte[] jar) throws IOException {
        names();
        byte[] flat = unwrap(jar);
        if (flat != null) jar = flat;
        TreeSet<String> mods = new TreeSet<>(), top = new TreeSet<>();
        try (ZipInputStream z = new ZipInputStream(new ByteArrayInputStream(jar))) {
            for (ZipEntry e; (e = z.getNextEntry()) != null; ) {
                String n = e.getName();
                if (!n.endsWith(".class")) continue;
                byte[] c = z.readAllBytes();
                ClassReader r = new ClassReader(c);
                if ("BaseMod".equals(r.getSuperName()) || "BaseModMp".equals(r.getSuperName())) mods.add(r.getClassName());
                else if (n.indexOf('/') < 0 && !C.containsKey(r.getClassName())) top.add(r.getClassName());
            }
        }

        String n = !mods.isEmpty() ? mods.first() : top.isEmpty() ? BetaJar.id_of(jar) : top.first();
        n = n.substring(n.lastIndexOf('/') + 1);
        if (n.startsWith("mod_")) n = n.substring(4);
        n = n.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "_");
        return n.isEmpty() ? "mod" : n.length() > 40 ? n.substring(0, 40) : n;
    }

    public static final String STATUS = "openhouse-status.txt";
    String status() {
        StringBuilder s = new StringBuilder();
        if (jar != null) for (String[] t : jar.tally) s.append(t[0]).append('\t').append(t[1]).append('\t').append(t[2]).append('\n');
        return s.toString();
    }
    final String id, pkg;
    final Consumer<String> log;
    final Map<String, ClassNode> mine = new LinkedHashMap<>();
    final Map<String, byte[]> files = new LinkedHashMap<>();
    final Map<String, String> renamed = new HashMap<>();
    Map<String, ClassNode> gone = new LinkedHashMap<>();
    String gone_pkg;

    final Map<String, BetaIn> libs = new HashMap<>();
    boolean has(String n) { return mine.containsKey(n) || libs.containsKey(n); }
    BetaIn of(String n) { return mine.containsKey(n) ? this : libs.getOrDefault(n, this); }
    ClassNode node(String n) { return of(n).mine.get(n); }

    final Set<String> absent = new TreeSet<>();

    final Map<String, String> up = new HashMap<>();
    String sup(ClassNode c) { Map<String, String> u = of(c.name).up; return u.containsKey(c.name) ? u.get(c.name) : c.superName; }
    final ClassNode gaps;
    final Set<String> gap_names = new HashSet<>();
    final List<String> said = new ArrayList<>(), pops = new ArrayList<>(), drops = new ArrayList<>();
    int n_gap;

    BetaIn(String id, Consumer<String> log) {
        this.id = id; this.log = log; this.pkg = "rubeb/" + id + "/"; gone_pkg = pkg;
        gaps = new ClassNode();
        gaps.version = Opcodes.V1_8; gaps.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL | Opcodes.ACC_SUPER; gaps.name = pkg + "Gaps"; gaps.superName = "java/lang/Object";
    }

    public static byte[] run(byte[] jar, Consumer<String> log) throws IOException {
        names();
        byte[] done = BetaSet.done(jar, log);
        if (done != null) return done;
        byte[] flat = unwrap(jar);
        if (flat == null) throw new IOException("not a beta modloader mod");
        jar = flat;
        BetaIn b = new BetaIn(id_of(jar), log);
        GONE.set(b.gone);
        try { return b.go(jar); } finally { GONE.remove(); }
    }

    byte[] go(byte[] jar) throws IOException { load(jar); prep(); return jar(make()); }

    void load(byte[] jar) throws IOException {
        try (ZipInputStream z = new ZipInputStream(new ByteArrayInputStream(jar))) {
            for (ZipEntry e; (e = z.getNextEntry()) != null; ) {
                if (e.isDirectory()) { files.put(e.getName(), new byte[0]); continue; }
                byte[] d = z.readAllBytes();
                String n = e.getName();
                if (n.startsWith("META-INF/") && (n.endsWith(".SF") || n.endsWith(".RSA") || n.endsWith(".DSA") || n.endsWith("MANIFEST.MF"))) continue;

                if (n.equals("module-info.class") || n.startsWith("org/objectweb/asm/") || n.startsWith("org/spongepowered/asm/")) continue;
                if (n.endsWith(".class")) {
                    ClassNode c = new ClassNode();
                    new ClassReader(d).accept(c, 0);
                    mine.put(c.name, c);
                } else files.put(n, d);
            }
        }

        Map<String, ClassNode> fit = BetaOlder.fit(mine, this::say);
        if (fit != mine) { mine.clear(); mine.putAll(fit); }
        for (String n : new ArrayList<>(mine.keySet())) { patched_screen(n); own_feature(n); }
        List<ClassNode> own = new ArrayList<>();
        for (java.util.Iterator<String> it = mine.keySet().iterator(); it.hasNext(); ) {
            String n = it.next();
            if (api(n) == null && (C.containsKey(n) || n.equals("net/minecraft/client/Minecraft"))) { own.add(mine.get(n)); it.remove(); }
            else if (api(n) != null) { say("ships its own " + n + ": left out, ours is used"); if (!n.contains("ModLoader") && !n.startsWith("BaseMod")) left.add(n); it.remove(); }
        }

        for (ClassNode c : own) if (!left.isEmpty() && calls(c, left)) say("its " + C.getOrDefault(c.name, c.name) + " is what ours does already"); else BetaJar.take(this, c);
        for (ClassNode c : mine.values()) up.put(c.name, c.superName);
    }

    void patched_screen(String n) {
        String k = C.get(n);
        if (k == null || !k.startsWith("Gui") || !"GuiScreen".equals(C.get(mine.get(n).superName))) return;
        ClassNode c = new ClassNode();
        mine.remove(n).accept(new ClassRemapper(c, new org.objectweb.asm.commons.SimpleRemapper(n, "Beta" + k)));
        mine.put(c.name, c);
        byte[] was = files.getOrDefault(pkg + "screens.txt", new byte[0]), add = (k + " " + cls(c.name).replace('/', '.') + "\n").getBytes(StandardCharsets.UTF_8), all = Arrays.copyOf(was, was.length + add.length);
        System.arraycopy(add, 0, all, was.length, add.length);
        files.put(pkg + "screens.txt", all);
        say("ships its own " + k + " (" + n + "): the buttons it added go on the game's");
    }

    void own_feature(String n) {
        String k = C.get(n);
        if (k == null || !mine.containsKey(n) || !"WorldGenerator".equals(C.get(mine.get(n).superName)) || mine.get(n).methods.stream().allMatch(m -> !m.name.equals("<init>") || M_ALL.contains(n + " <init> " + m.desc))) return;
        Remapper r = new org.objectweb.asm.commons.SimpleRemapper(n, "Beta" + k);
        for (String x : new ArrayList<>(mine.keySet())) {
            ClassNode c = new ClassNode();
            mine.get(x).accept(new ClassRemapper(c, r));
            if (!c.name.equals(x)) mine.remove(x);
            mine.put(c.name, c);
        }
        say("has its own " + k);
    }
    BetaJar jar;
    boolean papi;
    final Set<String> left = new HashSet<>();

    void prep() {
        BetaJar.prep(this);
        low();

        for (ClassNode c : mine.values()) for (MethodNode m : c.methods) {
            if (m.name.startsWith("<") || (m.access & Opcodes.ACC_STATIC) != 0) continue;
            String[] r = beta_member(c.superName, m.name, m.desc, false);
            if (r == null) for (String i : c.interfaces) if ((r = beta_member(i, m.name, m.desc, false)) != null) break;
            String nn = r != null ? r[1] : m.name;

            if (r != null && hook(mcp(r[0]), nn) != null) nn = hook(mcp(r[0]), nn);

            String po = parent_own(c.name);
            MethodNode fin = po == null ? null : method_cov(po, nn, map_desc(m.desc));
            if (fin != null && (fin.access & Opcodes.ACC_FINAL) != 0) { say(c.name + "." + nn + " would override bta's final one: kept as beta_" + nn); nn = "beta_" + nn; }

            else if (r == null && bta_has(cls(base_of(c.name)), nn, map_desc(m.desc)) && !own_itf(c, m)) { say(c.name + "." + nn + " isn't bta's: kept as beta_" + nn); nn = "beta_" + nn; }

            if (r != null && po != null && REAL.containsKey(mcp(r[0])) && method_cov(po, nn, map_desc(m.desc)) == null) say("dead override: " + mcp(r[0]) + "." + nn + m.desc + " (" + c.name + ")");

            if (m.name.equals("hashCode") && m.desc.equals("()I") && po != null && sub(po, "net/minecraft/core/entity/Entity") && !own_equals(c)) nn = "beta_hashCode";
            if (r != null || !nn.equals(m.name)) renamed.put(c.name + " " + m.name + " " + m.desc, nn);
        }
    }

    boolean own_equals(ClassNode c) {
        for (; c != null && has(c.name); c = node(sup(c))) for (MethodNode m : c.methods) if (m.name.equals("equals") && m.desc.equals("(Ljava/lang/Object;)Z")) return true;
        return false;
    }
    static boolean bta_has(String k, String name, String desc) {
        if (method("java/lang/Object", name, desc) != null) return false;
        for (ClassNode c; k != null && (c = res(k)) != null; k = c.superName) {
            if (!k.startsWith("net/minecraft/")) continue;
            for (MethodNode m : c.methods) if (m.name.equals(name) && m.desc.equals(desc) && (m.access & (Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC)) == 0) return true;
        }
        return false;
    }

    boolean own_itf(ClassNode c, MethodNode m) {
        Deque<String> todo = new ArrayDeque<>();
        for (String k = c.name; k != null && has(k); k = sup(node(k))) todo.addAll(node(k).interfaces);
        while (!todo.isEmpty()) {
            String k = todo.poll();
            ClassNode i = has(k) ? node(k) : api(k) != null ? res(api(k)) : beta(k) ? null : res(k);
            if (i == null) continue;
            for (MethodNode x : i.methods) if (x.name.equals(m.name) && x.desc.equals(i.name.startsWith("openhouse/") ? map_desc(m.desc) : m.desc)) return true;
            todo.addAll(i.interfaces);
        }
        return false;
    }

    String over(String cls, String name) {
        for (String k = cls; k != null && has(k); k = sup(node(k))) for (FieldNode f : node(k).fields) if (f.name.equals(name)) return cls(base_of(cls));
        return cls(cls);
    }

    static boolean calls(ClassNode c, Set<String> who) { for (MethodNode m : c.methods) for (AbstractInsnNode i : m.instructions) if (i instanceof MethodInsnNode && who.contains(((MethodInsnNode) i).owner)) return true; return false; }
    boolean is_mod(String n) { String b = base_of(n); return (node(n).access & Opcodes.ACC_ABSTRACT) == 0 && ("BaseMod".equals(b) || "BaseModMp".equals(b)); }
    Map<String, byte[]> make() {
        Map<String, byte[]> out = new LinkedHashMap<>();
        List<String> mods = new ArrayList<>();
        for (ClassNode c : mine.values()) {
            fix(c);
            if (is_mod(c.name)) mods.add(cls(c.name).replace('/', '.'));
        }

        if (mods.stream().anyMatch(n -> n.substring(n.lastIndexOf('.') + 1).startsWith("mod_"))) mods.removeIf(n -> !n.substring(n.lastIndexOf('.') + 1).startsWith("mod_"));

        mods.removeIf(n -> {
            String s = n.substring(n.lastIndexOf('.') + 1);
            if (!s.startsWith("mod_") || !left.contains(s.substring(4))) return false;
            say("its " + s + " is what ours does already");
            return true;
        });
        Remapper rm = new Remapper() { @Override public String map(String n) { return cls(n); } };
        List<ClassNode> os = new ArrayList<>();
        for (ClassNode c : mine.values()) { ClassNode o = new ClassNode(); c.accept(new ClassRemapper(o, rm)); os.add(o); }
        BetaSide.casts(os);
        BetaHalf.twice(os);
        BetaDraw.mark(os);
        ClassNode faces = BetaHalf.faces(os, pkg + "Faces");
        if (faces != null) os.add(faces);
        BetaBlast.look(os);
        BetaTurn.look(pkg, os, out);
        BetaSeen.look(pkg, os, out);
        if (!drops.isEmpty()) {
            StringBuilder p = new StringBuilder();
            for (String s : drops) { String[] t = s.split(" "); p.append(t[0]).append(' ').append(cls(t[1]).replace('/', '.')).append(' ').append(t[2]).append(' ').append(t[3].replace('/', '.')).append('\n'); }
            out.put(pkg + "drops.txt", p.toString().getBytes(StandardCharsets.UTF_8));
        }
        if (!pops.isEmpty()) {
            StringBuilder p = new StringBuilder();
            for (String s : pops) p.append(s, 0, s.indexOf(' ') + 1).append(cls(s.substring(s.indexOf(' ') + 1)).replace('/', '.')).append('\n');
            out.put(pkg + "pops.txt", p.toString().getBytes(StandardCharsets.UTF_8));
        }

        StringBuilder mobs = new StringBuilder();
        for (ClassNode o : os) if ((o.access & Opcodes.ACC_ABSTRACT) == 0 && o.methods.stream().anyMatch(m -> m.name.equals("<init>") && m.desc.startsWith("(Lnet/minecraft/core/world/World;"))) mobs.append(o.name.replace('/', '.')).append('\n');
        if (mobs.length() > 0) out.put(pkg + "mobs.txt", mobs.toString().getBytes(StandardCharsets.UTF_8));
        for (ClassNode o : os) out.put(o.name + ".class", write(o));
        if (gone_pkg.equals(pkg)) for (ClassNode g : gone.values()) { its_one(g); out.put(g.name + ".class", write(g)); }
        if (!gaps.methods.isEmpty()) out.put(gaps.name + ".class", write(gaps));
        if (jar != null) mods.addAll(0, jar.starts());
        out.put(pkg + "Entry.class", entry(mods));

        Set<String> sheets = BetaSet.sheets(this);
        if (jar != null) sheets.addAll(Arrays.asList("/terrain.png", "/gui/items.png"));
        for (Map.Entry<String, byte[]> e : files.entrySet()) {
            out.put(e.getKey(), e.getValue());
            if (sheets.contains("/" + e.getKey()) && BetaSet.cut(e.getKey(), e.getValue(), "assets/" + BetaTex.ns(id) + "/textures/block/", out)) continue;
            if (e.getKey().toLowerCase(Locale.ROOT).endsWith(".png")) {
                String t = BetaTex.name(e.getKey());
                out.put("assets/" + BetaTex.ns(id) + "/textures/block/" + t + ".png", e.getValue());
                out.put("assets/" + BetaTex.ns(id) + "/textures/item/" + t + ".png", e.getValue());

                String a = e.getKey().replace('\\', '/');
                if (a.toLowerCase(Locale.ROOT).matches("(.*/)?armor/.+_[12]\\.png")) out.put("assets/" + BetaTex.ns(id) + "/textures/armor/" + a.substring(a.toLowerCase(Locale.ROOT).indexOf("armor/") + 6), e.getValue());
            }
        }
        sounds(out);
        if (papi && jar == null) jar = new BetaJar(this);
        if (jar != null) jar.out(out);
        out.put("fabric.mod.json", mod_json(mods).getBytes(StandardCharsets.UTF_8));
        BetaSet.needs(this);
        out.put(STATUS, status().getBytes(StandardCharsets.UTF_8));
        log.accept("beta mod " + id + ": " + mine.size() + " classes, " + mods.size() + " mod" + (mods.size() == 1 ? "" : "s") + ", "
            + n_gap + " gaps" + (gone.isEmpty() ? "" : ", " + gone.size() + " classes beta had and this hasn't (" + String.join(" ", gone.keySet()) + ")"));
        for (String s : said) log.accept("  " + s);
        return out;
    }

    static final java.util.regex.Pattern SND = java.util.regex.Pattern.compile("(?i)^(?:.*?/)?(?:resources/)?(?:mod/sound|newsound|sound|(?<=resources/)([^/]+)/sound|(?:mod/)?streaming|((?:mod/)?(?:new)?music))/(.+)\\.(ogg|wav|mus)$");
    void sounds(Map<String, byte[]> out) {
        Map<String, List<String>> keys = new java.util.TreeMap<>();
        for (Map.Entry<String, byte[]> e : files.entrySet()) {
            java.util.regex.Matcher m = SND.matcher(e.getKey());
            if (!m.matches()) continue;
            boolean tune = m.group(2) != null;
            String rel = (tune ? "music/" : m.group(1) != null ? m.group(1).toLowerCase(Locale.ROOT) + "/" : "") + m.group(3).toLowerCase(Locale.ROOT).replace('\\', '/');

            String key = tune ? "beta_music" : rel.replaceAll("[0-9]+$", "").replace('/', '.');
            String at = "beta/" + rel + "." + m.group(4).toLowerCase(Locale.ROOT);
            out.put("assets/" + BetaTex.ns(id) + "/sounds/" + at, e.getValue());
            keys.computeIfAbsent(key, k -> new ArrayList<>()).add(at);
        }
        if (keys.isEmpty()) return;
        StringBuilder j = new StringBuilder("{\n");
        int n = 0;
        for (Map.Entry<String, List<String>> e : keys.entrySet()) {
            j.append(n++ == 0 ? "" : ",\n").append("  \"").append(e.getKey()).append("\": { \"sounds\": [");
            for (int i = 0; i < e.getValue().size(); i++) {
                String at = e.getValue().get(i);
                j.append(i == 0 ? "" : ", ").append(at.startsWith("beta/music/") || at.contains("/music/") ? "{ \"name\": \"" + at + "\", \"stream\": true }" : "\"" + at + "\"");
            }
            j.append("] }");
        }
        out.put("assets/" + BetaTex.ns(id) + "/sounds/sounds.json", j.append("\n}\n").toString().getBytes(StandardCharsets.UTF_8));
        say(keys.size() + " sound" + (keys.size() == 1 ? "" : "s") + " (" + String.join(" ", keys.keySet()) + ")");
    }

    static byte[] write(ClassNode c) {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        c.accept(w);
        return w.toByteArray();
    }

    String cls(String n) {
        if (n == null) return null;
        if (n.startsWith("[")) return Type.getType(map_desc(n)).getDescriptor();
        if (n.equals(BetaJar.MC_BTA)) return BetaJar.MC;

        if (has(n)) return n.indexOf('/') < 0 ? of(n).pkg + n : n.startsWith(BetaJar.MC + "$") ? of(n).pkg + n.substring(n.lastIndexOf('/') + 1) : n;
        if (api(n) != null) { papi |= n.equals("PlayerBase") || n.equals("PlayerBaseSAPI"); return api(n); }

        if (n.equals("org/lwjgl/LWJGLException")) return "java/lang/Exception";
        if (n.equals("org/lwjgl/util/Point") || n.equals("org/lwjgl/util/Dimension") || n.equals("org/lwjgl/util/Rectangle")) return RT + n.substring(15);
        if (n.equals("org/lwjgl/input/Cursor")) return RT + "Cursor";
        String mcp = n.equals("net/minecraft/client/Minecraft") ? "Minecraft" : C.get(n);
        if (mcp == null) { if (BetaSet.foreign(n)) absent.add(n); return n; }
        if (REAL.containsKey(mcp)) return REAL.get(mcp);
        String own = own(mcp);
        if (own != null) return own;
        return gone_class(n, mcp).name;
    }

    static boolean item_kind(String n) { return n != null && n.startsWith(GAME + "Item") && !n.equals(GAME + "Item") && res(n) != null && sub(n, GAME + "Item"); }
    static String own(String mcp) {
        String a = ALIAS.get(mcp);
        String n = GAME + (a != null ? a : mcp);
        return res(n) != null ? n : null;
    }
    String mcp(String n) { return n.equals("net/minecraft/client/Minecraft") ? "Minecraft" : C.get(n); }
    boolean beta(String n) { return n != null && (C.containsKey(n) || n.equals("net/minecraft/client/Minecraft")); }

    String map_desc(String d) {
        Type t = Type.getType(d);
        if (t.getSort() == Type.METHOD) {
            Type[] a = t.getArgumentTypes();
            for (int i = 0; i < a.length; i++) a[i] = Type.getType(map_desc(a[i].getDescriptor()));
            return Type.getMethodDescriptor(Type.getType(map_desc(t.getReturnType().getDescriptor())), a);
        }
        if (t.getSort() == Type.ARRAY) {
            StringBuilder s = new StringBuilder();
            for (int i = 0; i < t.getDimensions(); i++) s.append('[');
            return s + map_desc(t.getElementType().getDescriptor());
        }
        if (t.getSort() == Type.OBJECT) return "L" + cls(t.getInternalName()) + ";";
        return d;
    }

    String[] beta_member(String cls, String name, String desc, boolean is_field) {
        Deque<String> todo = new ArrayDeque<>();
        Set<String> seen = new HashSet<>();
        todo.add(cls);
        while (!todo.isEmpty()) {
            String k = todo.poll();
            if (k == null || !seen.add(k)) continue;
            if (has(k)) {
                ClassNode c = node(k);
                if (sup(c) != null) todo.add(sup(c));
                todo.addAll(c.interfaces);
                continue;
            }

            if (k.startsWith("ModTexture")) k = "aw";
            if (!beta(k)) continue;
            String r = is_field ? F.get(k + " " + name) : M.get(k + " " + name + " " + desc);
            if (r != null && (!is_field || desc == null || desc.equals(F_DESC.get(k + " " + name)))) return new String[]{ k, r };
            if (P_SUPER.get(k) != null) todo.add(P_SUPER.get(k));
            List<String> is = P_IFS.get(k);
            if (is != null) for (String x : is) if (x != null) todo.add(x);
        }
        return null;
    }

    String mod_member(String cls, String name, String desc, boolean is_field) {
        for (String k = cls; k != null && has(k); ) {
            ClassNode c = node(k);
            if (is_field) { for (FieldNode f : c.fields) if (f.name.equals(name) && (desc == null || f.desc.equals(desc))) return k; }

            else if (of(k).renamed.containsKey(k + " " + name + " " + desc)) return k;
            else for (MethodNode m : c.methods) if (m.name.equals(name) && m.desc.equals(desc)) return k;
            k = sup(c);
        }
        return null;
    }

    String parent_own(String cls) {
        String b = base_of(cls);
        if (!beta(b)) return null;
        String mcp = mcp(b);

        if (REAL.containsKey(mcp) || mcp.endsWith("FX") && !mcp.equals("TextureFX")) return own(mcp);

        String o = own(mcp);
        if (o != null) for (String k = P_SUPER.get(b); k != null && beta(k); k = P_SUPER.get(k)) if (REAL.containsKey(mcp(k))) return o;
        return null;
    }

    String base_of(String cls) {
        String k = cls;
        while (k != null && has(k)) k = sup(node(k));
        return k;
    }

    boolean own_y(FieldInsnNode f) { return f.name.equals("y") && mod_member(f.owner, "y", f.desc, true) != null && mod_member(f.owner, "x", f.desc, true) != null && mod_member(f.owner, "z", f.desc, true) != null; }
    BetaSky sky;
    BetaSky sky() {
        if (sky == null) sky = new BetaSky(n -> "World".equals(mcp(n)) || "IBlockAccess".equals(mcp(n)), f -> { String[] r = beta_member(f.owner, f.name, f.desc, true); return r == null ? own_y(f) : r[1].equals("yCoord") && mcp(r[0]).equals("TileEntity") || r[1].equals("posY") && mcp(r[0]).equals("Entity")
            || (r[1].equals("minY") || r[1].equals("maxY")) && mcp(r[0]).equals("AxisAlignedBB"); });
        if (sky.mine.isEmpty()) sky.settings(mine);
        return sky;
    }

    String low;
    void low() {
        BetaLow b = new BetaLow(n -> { String k = mcp(n); return "World".equals(k) || "IBlockAccess".equals(k) || "Chunk".equals(k); }, sky());
        for (ClassNode c : mine.values()) b.arrays(c);
        for (ClassNode c : mine.values()) for (MethodNode m : c.methods) { String w = b.why(c.name, m); if (w == null) continue; say("low: " + c.name + "." + m.name + " has " + w); if (low == null) low = w; }
    }
    void fix(ClassNode c) {

        if (beta(c.superName)) {
            String mcp = mcp(c.superName);
            if (REAL.containsKey(mcp)) {
                String own = own(mcp);
                if (own != null) c.superName = GAME + (ALIAS.containsKey(mcp) ? ALIAS.get(mcp) : mcp);
                else say("class " + c.name + " extends beta's " + mcp + ", no beta-shaped parent for that yet (it stays bta's " + REAL.get(mcp) + ")");
            }
        }

        String b = base_of(c.name);
        while (beta(b) && !mcp(b).equals("Entity") && !mcp(b).equals("TileEntity")) b = P_SUPER.get(b);
        sky();
        for (MethodNode m : c.methods) sky.fix(c.name, m, beta(b));

        c.access = c.access & ~Opcodes.ACC_PRIVATE | Opcodes.ACC_PUBLIC;
        for (MethodNode m : c.methods) {
            if (m.name.equals("<init>") && (m.access & Opcodes.ACC_PRIVATE) == 0) m.access = m.access & ~Opcodes.ACC_PROTECTED | Opcodes.ACC_PUBLIC;
            String r = renamed.get(c.name + " " + m.name + " " + m.desc);
            if (r != null) {
                m.name = r;
                if ((m.access & Opcodes.ACC_PROTECTED) != 0) m.access = (m.access & ~Opcodes.ACC_PROTECTED) | Opcodes.ACC_PUBLIC;
            }
            if (m.instructions != null) code(c, m);
        }
        c.methods.addAll(extra);
        extra.clear();
    }

    final List<MethodNode> extra = new ArrayList<>();

    static final Set<String> MENUS = new HashSet<>(Arrays.asList("ContainerChest", "ContainerWorkbench", "ContainerFurnace", "ContainerDispenser"));
    static final java.util.regex.Pattern GL_CALL = java.util.regex.Pattern.compile("org/lwjgl/opengl/(GL\\d\\d|(ARB|EXT|NV|ATI|AMD)\\w+)");

    static final Map<String, String> ARB = Map.of("glCreateProgramObject", "glCreateProgram", "glCreateShaderObject", "glCreateShader", "glAttachObject", "glAttachShader", "glDetachObject", "glDetachShader", "glUseProgramObject", "glUseProgram");

    static String[] core_gl(MethodInsnNode i) {
        String n = i.name.replaceFirst("(ARB|EXT|NV|ATI|AMD)$", "");
        n = ARB.getOrDefault(n, n);
        int own = i.owner.startsWith("org/lwjgl/opengl/GL") ? Integer.parseInt(i.owner.substring(19)) : 0;
        for (int v : own != 0 ? new int[] { own } : new int[] { 13, 14, 15, 20, 30, 31, 32, 33 })
            for (String end : new String[] { "", "v", "iv", "fv" }) {
                MethodNode m = method("org/lwjgl/opengl/GL" + v + "C", n + end, i.desc);
                if (m != null && (m.access & Opcodes.ACC_PUBLIC) != 0) return new String[] { "org/lwjgl/opengl/GL" + v, n + end };
            }
        return null;
    }

    static final Map<String, String> INPUT = Map.of("org/lwjgl/input/Keyboard", RT + "Keys", "org/lwjgl/input/Mouse", RT + "Mice");

    void code(ClassNode c, MethodNode m) {
        InsnList l = m.instructions;

        Deque<TypeInsnNode> news = new ArrayDeque<>();

        boolean worn = false;
        for (AbstractInsnNode i : l) if (i.getOpcode() == Opcodes.GETFIELD && "InventoryPlayer".equals(mcp(base_of(((FieldInsnNode) i).owner)))) {
            String[] bm = beta_member(((FieldInsnNode) i).owner, ((FieldInsnNode) i).name, ((FieldInsnNode) i).desc, true);
            worn |= bm != null && bm[1].equals("armorInventory");
        }
        if (worn) for (AbstractInsnNode i : l.toArray()) if (i.getOpcode() == Opcodes.AASTORE) l.set(i, new MethodInsnNode(Opcodes.INVOKESTATIC, RT + "SInventory", "store", "([Ljava/lang/Object;ILjava/lang/Object;)V", false));
        for (AbstractInsnNode i = l.getFirst(); i != null; ) {
            AbstractInsnNode next = i.getNext();
            if (i instanceof TypeInsnNode && i.getOpcode() == Opcodes.NEW) news.push((TypeInsnNode) i);
            else if (i instanceof TypeInsnNode && (i.getOpcode() == Opcodes.CHECKCAST || i.getOpcode() == Opcodes.INSTANCEOF) && "IInventory".equals(mcp(((TypeInsnNode) i).desc))) {

                boolean cast = i.getOpcode() == Opcodes.CHECKCAST;
                l.set(i, new MethodInsnNode(Opcodes.INVOKESTATIC, RT + "STileEntity", cast ? "as_inv" : "is_inv", cast ? "(Ljava/lang/Object;)L" + GAME + "IInventory;" : "(Ljava/lang/Object;)Z", false));
            }

            else if (i.getOpcode() == Opcodes.CHECKCAST && ((TypeInsnNode) i).desc.startsWith("[L") && i.getPrevious() instanceof MethodInsnNode && ((MethodInsnNode) i.getPrevious()).name.equals("toArray") && ((MethodInsnNode) i.getPrevious()).desc.equals("()[Ljava/lang/Object;")) {
                l.insertBefore(i, new LdcInsnNode(Type.getType(map_desc(((TypeInsnNode) i).desc))));
                l.insertBefore(i, new MethodInsnNode(Opcodes.INVOKESTATIC, RT + "Beta", "array", "([Ljava/lang/Object;Ljava/lang/Class;)[Ljava/lang/Object;", false));
            }
            else if (i instanceof TypeInsnNode && i.getOpcode() == Opcodes.INSTANCEOF && "WorldClient".equals(mcp(((TypeInsnNode) i).desc)))
                l.set(i, new MethodInsnNode(Opcodes.INVOKESTATIC, RT + "SWorldClient", "is", "(Ljava/lang/Object;)Z", false));
            else if (i instanceof TypeInsnNode && (i.getOpcode() == Opcodes.CHECKCAST || i.getOpcode() == Opcodes.INSTANCEOF) && beta(((TypeInsnNode) i).desc) && item_kind(cls(((TypeInsnNode) i).desc))) {
                String k = cls(((TypeInsnNode) i).desc);
                if (i.getOpcode() == Opcodes.CHECKCAST) kind_as(l, i, k);
                else { l.insertBefore(i, new LdcInsnNode(k.substring(GAME.length()))); l.set(i, new MethodInsnNode(Opcodes.INVOKESTATIC, RT + "SItem", "is", "(Ljava/lang/Object;Ljava/lang/String;)Z", false)); }
            }

            else if (i.getOpcode() == Opcodes.INSTANCEOF && MENUS.contains(String.valueOf(mcp(((TypeInsnNode) i).desc)))) {
                l.insertBefore(i, new LdcInsnNode(mcp(((TypeInsnNode) i).desc)));
                l.set(i, new MethodInsnNode(Opcodes.INVOKESTATIC, RT + "SMenu", "is", "(Ljava/lang/Object;Ljava/lang/String;)Z", false));
            }
            else if (i instanceof MethodInsnNode) call(c, m, l, (MethodInsnNode) i, news);
            else if (i instanceof FieldInsnNode) field(c, l, (FieldInsnNode) i);
            else if (i instanceof LdcInsnNode && ((LdcInsnNode) i).cst instanceof Type) {
                Type t = (Type) ((LdcInsnNode) i).cst;
                if (t.getSort() == Type.OBJECT || t.getSort() == Type.ARRAY) ((LdcInsnNode) i).cst = Type.getType(map_desc(t.getDescriptor()));
            } else if (i instanceof InvokeDynamicInsnNode) indy((InvokeDynamicInsnNode) i);
            i = next;
        }
    }

    static final Set<String> FILES = Set.of("File", "FileInputStream", "FileOutputStream", "FileReader", "FileWriter", "PrintWriter", "PrintStream", "RandomAccessFile");
    static void file_name(InsnList l, MethodInsnNode i) {
        String s = "Ljava/lang/String;", f = "Ljava/io/File;";
        if (!FILES.contains(i.owner.substring(8))) return;
        boolean two = i.owner.equals("java/io/File") && (i.desc.equals("(" + f + s + ")V") || i.desc.equals("(" + s + s + ")V"));
        boolean mode = !two && (i.desc.equals("(" + s + "Z)V") || i.desc.equals("(" + s + s + ")V"));
        if (!two && !mode && !i.desc.equals("(" + s + ")V")) return;
        if (mode) l.insertBefore(i, new InsnNode(Opcodes.SWAP));
        l.insertBefore(i, new MethodInsnNode(Opcodes.INVOKESTATIC, RT + "Where", "at", two ? i.desc.replace(")V", ")" + s) : "(" + s + ")" + s, false));
        if (mode) l.insertBefore(i, new InsnNode(Opcodes.SWAP));
        if (two) i.desc = "(" + s + ")V";
    }

    static final Set<String> OBJ = Set.of("equals(Ljava/lang/Object;)Z", "hashCode()I", "toString()Ljava/lang/String;", "getClass()Ljava/lang/Class;", "notify()V", "notifyAll()V", "wait()V", "wait(J)V");
    void call(ClassNode c, MethodNode m, InsnList l, MethodInsnNode i, Deque<TypeInsnNode> news) {
        boolean init = i.name.equals("<init>");

        TypeInsnNode nw = null;
        if (init && i.getOpcode() == Opcodes.INVOKESPECIAL) for (TypeInsnNode t : news) if (t.desc.equals(i.owner)) { nw = t; break; }
        if (nw != null) news.remove(nw);
        if (nw != null && client_only(i.owner) && server_null(c, l, nw, i)) return;
        if (init && i.owner.startsWith("java/io/")) { file_name(l, i); return; }

        if (i.owner.equals("org/apache/logging/log4j/LogManager") && i.name.equals("getLogger") && i.desc.startsWith("()")) { l.insertBefore(i, new LdcInsnNode(c.name)); i.desc = "(Ljava/lang/String;)" + i.desc.substring(2); return; }
        if (nw != null && screen(i.owner) && made(c, l, nw, i)) return;
        String desc = map_desc(i.desc);

        if (i.owner.equals("java/lang/Class") && i.name.equals("forName") && i.desc.equals("(Ljava/lang/String;)Ljava/lang/Class;")) { i.owner = ML + "Boot"; i.name = "find"; return; }

        if (i.getOpcode() == Opcodes.INVOKEVIRTUAL && (i.owner.equals("java/lang/Class") || i.owner.equals("java/lang/ClassLoader")) && (i.name.equals("getResource") || i.name.equals("getResourceAsStream"))) {
            l.set(i, new MethodInsnNode(Opcodes.INVOKESTATIC, RT + "Res", i.name.equals("getResource") ? "res" : "in", "(L" + i.owner + ";" + i.desc.substring(1), false));
            return;
        }
        if (i.owner.equals("java/util/Arrays") && i.name.equals("asList")) { i.owner = RT + "Loose"; i.name = "list"; return; }
        if (nw != null && i.owner.equals("java/net/URL") && i.desc.equals("(Ljava/net/URL;Ljava/lang/String;)V")) {
            drop_new(l, nw);
            l.set(i, new MethodInsnNode(Opcodes.INVOKESTATIC, RT + "Res", "url", "(Ljava/net/URL;Ljava/lang/String;)Ljava/net/URL;", false));
            return;
        }
        if (i.owner.equals("java/lang/reflect/Field") && (i.name.equals("get") || i.name.equals("set"))) { i.setOpcode(Opcodes.INVOKESTATIC); i.owner = RT + "Look"; i.desc = "(Ljava/lang/reflect/Field;" + i.desc.substring(1); return; }
        if (i.owner.equals("java/lang/reflect/Method") && i.name.equals("invoke")) { i.setOpcode(Opcodes.INVOKESTATIC); i.owner = RT + "Look"; i.desc = "(Ljava/lang/reflect/Method;" + i.desc.substring(1); return; }
        if (i.owner.equals("java/lang/Class") && (i.name.equals("getDeclaredField") || i.name.equals("getDeclaredFields") || i.name.equals("getProtectionDomain") || i.name.equals("getField") || i.name.equals("getDeclaredMethod") || i.name.equals("getMethod"))) { i.setOpcode(Opcodes.INVOKESTATIC); i.owner = RT + "Look"; i.desc = "(Ljava/lang/Class;" + i.desc.substring(1); i.itf = false; return; }

        if (nw != null && has(i.owner) && beta(base_of(i.owner)) && "World".equals(mcp(base_of(i.owner)))) {
            String s = stand(base_of(i.owner), "make", "(" + desc.substring(1, desc.indexOf(')')) + ")", "L" + REAL.get("World") + ";", true);
            if (s != null) { drop_new(l, nw); l.set(i, new MethodInsnNode(Opcodes.INVOKESTATIC, s.substring(0, s.indexOf(' ')), "make", s.substring(s.indexOf(' ') + 1), false)); return; }
        }

        String mm = mod_member(i.owner, i.name, i.desc, false);
        if (mm != null) {
            String r = of(mm).renamed.get(mm + " " + i.name + " " + i.desc);
            if (r != null) i.name = r;
            i.owner = cls(i.owner); i.desc = desc;
            return;
        }
        String base = base_of(i.owner);

        if (i.getOpcode() == Opcodes.INVOKESTATIC && GL_CALL.matcher(i.owner).matches()) for (String g : new String[] { RT + "GL", RT + "client/GL11" }) if (method(g, i.name, i.desc) != null) { i.owner = g; return; }
        if (INPUT.containsKey(i.owner) && method(INPUT.get(i.owner), i.name, desc) != null) { i.desc = desc; i.owner = INPUT.get(i.owner); return; }
        if (i.owner.equals("org/lwjgl/openal/AL") && res("org/lwjgl/openal/ALC10") != null && method(RT + "client/AL", i.name, i.desc) != null) { i.owner = RT + "client/AL"; return; }
        if (i.owner.equals("org/lwjgl/util/glu/GLU")) { if (method(RT + "GL", i.name, i.desc) != null) i.owner = RT + "GL"; else trap_call(l, i, desc, "GLU." + i.name + i.desc); return; }

        if (GL_CALL.matcher(i.owner).matches() && i.getOpcode() == Opcodes.INVOKESTATIC && res("org/lwjgl/opengl/GL11C") != null) {
            String[] gl = core_gl(i);
            if (gl == null) trap_call(l, i, desc, i.owner.substring(17) + "." + i.name + i.desc); else { i.owner = gl[0]; i.name = gl[1]; }
            return;
        }

        if (i.owner.startsWith("org/lwjgl/") && i.getOpcode() == Opcodes.INVOKESTATIC) { MethodNode lw = method(i.owner, i.name, i.desc); if (lw == null || (lw.access & Opcodes.ACC_PUBLIC) == 0) trap_call(l, i, desc, i.owner.substring(i.owner.lastIndexOf('/') + 1) + "." + i.name + i.desc); return; }
        if (api(base) != null) {

            String[] pm = API_UP.containsKey(base) && !init ? beta_member(API_UP.get(base), i.name, i.desc, false) : null;
            if (pm != null && method(api(base), pm[1], desc) != null) i.name = pm[1];
            else if (method(api(base), i.name, desc) == null) { trap_call(l, i, desc, base + "." + i.name + i.desc); return; }
            i.owner = cls(i.owner); i.desc = desc;
            return;
        }
        if (!beta(base)) { i.owner = cls(i.owner); i.desc = desc; return; }
        String bmcp = mcp(base);

        if (init) {
            if (REAL.containsKey(bmcp) && nw != null) {
                String s = stand(base, "make", "(" + desc.substring(1, desc.indexOf(')')) + ")", "L" + REAL.get(bmcp) + ";", true);

                MethodNode rc = s == null ? method(REAL.get(bmcp), "<init>", desc) : null;
                if (rc != null && (rc.access & Opcodes.ACC_PUBLIC) != 0 && (res(REAL.get(bmcp)).access & Opcodes.ACC_ABSTRACT) == 0) { nw.desc = REAL.get(bmcp); i.owner = REAL.get(bmcp); i.desc = desc; return; }
                if (s == null) { trap_new(l, nw, i, desc, "new " + bmcp + desc); return; }
                drop_new(l, nw);
                l.set(i, new MethodInsnNode(Opcodes.INVOKESTATIC, s.substring(0, s.indexOf(' ')), "make", s.substring(s.indexOf(' ') + 1), false));
                return;
            }
            String owner = has(i.owner) ? cls(i.owner) : (nw == null && REAL.containsKey(bmcp) && own(bmcp) != null ? own(bmcp) : cls(i.owner));

            if (gone.containsKey(owner)) { gone_method(gone.get(owner), "<init>", desc, false); i.owner = owner; i.desc = desc; return; }
            String chk = has(i.owner) ? null : owner;
            if (chk != null && method(chk, "<init>", desc) == null) {
                if (nw != null) { trap_new(l, nw, i, desc, "new " + bmcp + desc); return; }
                say("super constructor " + bmcp + desc + " not there (" + c.name + ")");
            }
            i.owner = owner; i.desc = desc;
            return;
        }
        String[] bm = beta_member(i.owner, i.name, i.desc, false);
        if (bm == null) {

            if (i.getOpcode() != Opcodes.INVOKESTATIC && OBJ.contains(i.name + desc)) { i.owner = "java/lang/Object"; i.itf = false; return; }
            String ow = cls(i.owner);
            if (!gone.containsKey(ow) && !ow.startsWith("[")) {
                MethodNode jm = method(ow, i.name, desc);
                if (jm == null) jm = method("java/lang/Object", i.name, desc);
                if (jm != null && (jm.access & Opcodes.ACC_PUBLIC) != 0) { i.owner = ow; i.desc = desc; if (res(ow) != null) i.itf = (res(ow).access & Opcodes.ACC_INTERFACE) != 0; return; }
            }

            String js = !REAL.containsKey(bmcp) ? null : stand(base, i.name, (i.getOpcode() == Opcodes.INVOKESTATIC ? "(" : "(L" + REAL.get(bmcp) + ";") + desc.substring(1, desc.indexOf(')')) + ")", desc.substring(desc.indexOf(')') + 1), false);
            if (js != null) { l.set(i, new MethodInsnNode(Opcodes.INVOKESTATIC, js.substring(0, js.indexOf(' ')), i.name, js.substring(js.indexOf(' ') + 1), false)); return; }
            if (patched(l, i, base, i.name, "(" + desc.substring(1, desc.indexOf(')')) + ")", desc.substring(desc.indexOf(')') + 1), i.getOpcode() == Opcodes.INVOKEVIRTUAL)) return;
            trap_call(l, i, desc, bmcp + "." + i.name + i.desc);
            return;
        }
        String dmcp = mcp(bm[0]), name = bm[1];
        boolean stat = i.getOpcode() == Opcodes.INVOKESTATIC;
        if (REAL.containsKey(dmcp)) {

            String own = has(i.owner) ? parent_own(i.owner) : null;
            if (own == null) own = own(dmcp);

            String up = i.getOpcode() == Opcodes.INVOKESPECIAL && has(i.owner) && !i.owner.equals(c.name) ? hook(dmcp, name) : null;
            if (up != null && own != null && method_cov(own, up, desc) != null) name = up;
            MethodNode om = stat || !has(i.owner) || own == null ? null : method_cov(own, name, desc);

            if (om != null && i.getOpcode() != Opcodes.INVOKESPECIAL && !ours(own, om)
                && stand(bm[0], name, "(L" + REAL.get(dmcp) + ";" + desc.substring(1, desc.indexOf(')')) + ")", desc.substring(desc.indexOf(')') + 1), false) != null) om = null;
            if (om != null && !reach(om.access, i.owner, c) && i.getOpcode() != Opcodes.INVOKESPECIAL) { priv_call(l, i, own, name, om.desc, false); return; }
            if (om != null) { i.owner = cls(i.owner); i.name = name; i.desc = om.desc; i.itf = false; return; }

            if (!stat && i.getOpcode() == Opcodes.INVOKESPECIAL && has(c.name)) {
                String sp = parent_own(c.name);
                String hn = hook(dmcp, name);
                if (hn != null && sp != null && method_cov(sp, hn, desc) != null) name = hn;
                MethodNode sm = sp == null ? null : method_cov(sp, name, desc);
                if (sm != null) { i.owner = sp; i.name = name; i.desc = sm.desc; i.itf = false; return; }
            }
            String self = stat ? "" : "L" + REAL.get(dmcp) + ";";
            String args = desc.substring(1, desc.indexOf(')')), ret = desc.substring(desc.indexOf(')') + 1);

            boolean glow_up = !stat && i.getOpcode() == Opcodes.INVOKESPECIAL && name.equals("getEntityBrightness");
            String s = glow_up ? null : stand(bm[0], name, "(" + self + args + ")", ret, false);
            if (s != null) {
                String sd = s.substring(s.indexOf(' ') + 1);
                MethodInsnNode n = new MethodInsnNode(Opcodes.INVOKESTATIC, s.substring(0, s.indexOf(' ')), name, sd, false);
                l.set(i, n);
                cast_after(l, n, Type.getReturnType(sd), Type.getType(ret));
                return;
            }

            String bta = REAL.get(dmcp);
            String rn = ren(MREN, bm[0], name);
            MethodNode rm = rn == null ? null : method(bta, rn, desc);
            if (rm == null) { rn = name; rm = method(bta, name, desc); }
            if (rm != null && ((rm.access & Opcodes.ACC_STATIC) != 0) == stat) {
                if (!stat && i.getOpcode() == Opcodes.INVOKESPECIAL && mine.containsKey(c.name) && parent_own(c.name) != null) { i.owner = parent_own(c.name); i.name = rn; i.desc = rm.desc; i.itf = false; return; }
                if (!reach(rm.access, i.owner, c)) { priv_call(l, i, bta, rn, rm.desc, stat); return; }
                i.owner = bta; i.name = rn; i.desc = desc; i.itf = res(bta) != null && (res(bta).access & Opcodes.ACC_INTERFACE) != 0;
                return;
            }
            String tn = TAB.get("M " + bm[0] + " " + i.name + " " + i.desc);
            MethodNode tm = tn == null ? null : method(bta, tn, desc);
            if (tm != null && ((tm.access & Opcodes.ACC_STATIC) != 0) == stat && (tm.access & Opcodes.ACC_PUBLIC) != 0) { i.owner = bta; i.name = tn; i.desc = desc; i.itf = res(bta) != null && (res(bta).access & Opcodes.ACC_INTERFACE) != 0; return; }
            trap_call(l, i, desc, dmcp + "." + name + i.desc);
            return;
        }
        String owner = cls(i.owner), want = own(dmcp) != null ? own(dmcp) : cls(bm[0]);
        if (gone.containsKey(owner) || gone.containsKey(want)) {
            ClassNode g = gone.containsKey(want) ? gone.get(want) : gone.get(owner);

            MethodNode have = g.superName.equals("java/lang/Object") ? null : method_cov(g.superName, name, desc);
            if (have == null) gone_method(g, name, desc, stat);

            i.owner = has(i.owner) ? owner : gone.containsKey(owner) ? owner : want; i.name = name; i.desc = have != null ? have.desc : desc;
            ClassNode oc = gone.get(i.owner);
            boolean itf = oc != null && (oc.access & Opcodes.ACC_INTERFACE) != 0;
            i.itf = itf;
            if (!stat) i.setOpcode(itf ? Opcodes.INVOKEINTERFACE : i.getOpcode() == Opcodes.INVOKESPECIAL ? Opcodes.INVOKESPECIAL : Opcodes.INVOKEVIRTUAL);
            return;
        }
        if (method(want, name, desc) == null) { trap_call(l, i, desc, dmcp + "." + name + i.desc); return; }

        ClassNode k = has(i.owner) ? node(i.owner) : res(owner);
        i.owner = owner; i.name = name; i.desc = desc; i.itf = k != null && (k.access & Opcodes.ACC_INTERFACE) != 0;
    }

    void field(ClassNode c, InsnList l, FieldInsnNode i) {
        String desc = map_desc(i.desc);
        boolean stat = i.getOpcode() == Opcodes.GETSTATIC || i.getOpcode() == Opcodes.PUTSTATIC, get = i.getOpcode() == Opcodes.GETSTATIC || i.getOpcode() == Opcodes.GETFIELD;
        if (API_UP.containsKey(base_of(i.owner)) && field(api(base_of(i.owner)), i.name) == null) {
            String[] pm = beta_member(API_UP.get(base_of(i.owner)), i.name, i.desc, true);
            if (pm != null) { i.owner = cls(i.owner); i.name = pm[1]; i.desc = desc; return; }
        }
        if (mod_member(i.owner, i.name, i.desc, true) != null || !beta(base_of(i.owner))) { i.owner = cls(i.owner); i.desc = desc; return; }
        String[] bm = beta_member(i.owner, i.name, i.desc, true);
        String bmcp = mcp(base_of(i.owner));
        if (bm == null) {
            if (patched(l, i, base_of(i.owner), (get ? "get_" : "set_") + i.name, get ? "()" : "(" + desc + ")", get ? desc : "V", !stat)) return;
            trap_field(l, i, desc, stat, get, bmcp + "." + i.name);
            return;
        }
        String dmcp = mcp(bm[0]), name = bm[1];
        if (REAL.containsKey(dmcp)) {

            String po = !stat && has(i.owner) ? parent_own(i.owner) : null;
            FieldNode pf = po == null ? null : field(po, name);

            if (pf != null && (get || (pf.access & Opcodes.ACC_FINAL) == 0) && (pf.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE)) == 0 && pf.desc.equals(desc) && reach(pf.access, i.owner, c)) { i.owner = over(i.owner, name); i.name = name; i.desc = desc; return; }
            String self = stat ? "" : "L" + REAL.get(dmcp) + ";";
            String s = get ? stand(bm[0], "get_" + name, "(" + self + ")", desc, false) : stand(bm[0], "set_" + name, "(" + self + desc + ")", "V", false);
            if (s != null) {
                String sd = s.substring(s.indexOf(' ') + 1);
                MethodInsnNode n = new MethodInsnNode(Opcodes.INVOKESTATIC, s.substring(0, s.indexOf(' ')), (get ? "get_" : "set_") + name, sd, false);
                l.set(i, n);
                if (get) cast_after(l, n, Type.getReturnType(sd), Type.getType(desc));
                return;
            }
            String fn = ren(FREN, bm[0], name);
            if (fn == null) fn = name;
            FieldNode f = field(REAL.get(dmcp), fn);
            if (f == null && TAB.containsKey("F " + bm[0] + " " + i.name)) { fn = TAB.get("F " + bm[0] + " " + i.name); f = field(REAL.get(dmcp), fn); }

            boolean ok = f != null && reach(f.access, i.owner, c) && (get || (f.access & Opcodes.ACC_FINAL) == 0);
            if (f != null && !ok && !stat && f.desc.equals(desc) && (get || (f.access & Opcodes.ACC_FINAL) == 0)) {
                String td = get ? "(L" + REAL.get(dmcp) + ";)" + desc : "(L" + REAL.get(dmcp) + ";" + desc + ")V";
                l.set(i, new MethodInsnNode(Opcodes.INVOKESTATIC, gaps.name, priv(REAL.get(dmcp), fn, td, get ? 0 : 1), td, false));
                return;
            }
            if (ok && f.desc.equals(desc)) { i.owner = has(i.owner) ? over(i.owner, fn) : REAL.get(dmcp); i.name = fn; i.desc = desc; return; }
            if (ok && get && Type.getType(f.desc).getSort() == Type.OBJECT && Type.getType(desc).getSort() == Type.OBJECT) {
                i.owner = has(i.owner) ? over(i.owner, fn) : REAL.get(dmcp); i.name = fn; i.desc = f.desc;
                cast_after(l, i, Type.getType(f.desc), Type.getType(desc));
                return;
            }

            if (stat && !get && dmcp.equals("Item") && i.desc.startsWith("[")) { l.set(i, new InsnNode(Opcodes.POP)); return; }
            if (stat && !get && dmcp.equals("Item")) { l.set(i, new MethodInsnNode(Opcodes.INVOKESTATIC, RT + "SItem", "set_static", "(L" + REAL.get(dmcp) + ";)V", false)); return; }
            trap_field(l, i, desc, stat, get, dmcp + "." + name);
            return;
        }
        String own = own(dmcp) != null ? own(dmcp) : cls(bm[0]);
        if (gone.containsKey(own)) {
            ClassNode g = gone.get(own);
            FieldNode have = g.superName.equals("java/lang/Object") ? null : field(g.superName, name);
            if (have == null) gone_field(g, name, desc, stat);
            i.owner = has(i.owner) ? cls(i.owner) : own; i.name = name; i.desc = have != null ? have.desc : desc;
            if (have != null && !have.desc.equals(desc) && get) cast_after(l, i, Type.getType(have.desc), Type.getType(desc));
            return;
        }
        FieldNode f = field(own, name);
        if (f == null || !get && (f.access & Opcodes.ACC_FINAL) != 0) { trap_field(l, i, desc, stat, get, dmcp + "." + name); return; }

        i.owner = has(i.owner) ? cls(i.owner) : own; i.name = name;
        if (!f.desc.equals(desc)) {
            i.desc = f.desc;
            if (get) cast_after(l, i, Type.getType(f.desc), Type.getType(desc));
            else if (!(Type.getType(desc).getSort() == Type.OBJECT && Type.getType(f.desc).getSort() == Type.OBJECT)) say("field " + dmcp + "." + name + " is " + f.desc + " here, the mod writes " + desc);
        } else i.desc = desc;
    }

    String ren(Map<String, String> t, String obf, String name) {
        for (String k = obf; k != null; k = P_SUPER.get(k)) { String m = mcp(k), r = m == null ? null : t.get(m + " " + name); if (r != null) return r; }
        return null;
    }

    boolean reach(int access, String owner, ClassNode c) {
        if ((access & Opcodes.ACC_PUBLIC) != 0) return true;
        if ((access & Opcodes.ACC_PROTECTED) == 0) return false;
        for (String k = owner; k != null && has(k); k = sup(node(k))) if (k.equals(c.name)) return true;
        return false;
    }
    void priv_call(InsnList l, MethodInsnNode i, String owner, String name, String desc, boolean stat) {
        String td = stat ? desc : "(L" + owner + ";" + desc.substring(1);
        l.set(i, new MethodInsnNode(Opcodes.INVOKESTATIC, gaps.name, priv(owner, name, td, 2), td, false));
    }

    String priv(String owner, String name, String td, int kind) {
        String n = "priv" + Integer.toHexString((owner + " " + name + td + kind).hashCode() & 0x7fffffff);
        if (gap_names.add(n + td)) {
            MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, n, td, null, null);
            int at = 0;
            for (Type a : Type.getArgumentTypes(td)) { m.instructions.add(new org.objectweb.asm.tree.VarInsnNode(a.getOpcode(Opcodes.ILOAD), at)); at += a.getSize(); }
            m.instructions.add(new InvokeDynamicInsnNode(name, td, new Handle(Opcodes.H_INVOKESTATIC, RT + "Priv", "bsm",
                "(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;Ljava/lang/String;I)Ljava/lang/invoke/CallSite;", false), owner.replace('/', '.'), kind));
            m.instructions.add(new InsnNode(Type.getReturnType(td).getOpcode(Opcodes.IRETURN)));
            gaps.methods.add(m);
        }
        return n;
    }

    void indy(InvokeDynamicInsnNode i) {
        i.desc = map_desc(i.desc);
        for (int k = 0; k < i.bsmArgs.length; k++) {
            Object a = i.bsmArgs[k];
            if (a instanceof Type) i.bsmArgs[k] = Type.getType(map_desc(((Type) a).getDescriptor()));
            else if (a instanceof Handle) { Handle h = (Handle) a; i.bsmArgs[k] = new Handle(h.getTag(), cls(h.getOwner()), h.getName(), map_desc(h.getDesc()), h.isInterface()); }
        }
    }

    boolean patched(InsnList l, AbstractInsnNode i, String base, String name, String args, String ret, boolean ok) {
        String m = mcp(base), bta = m == null ? null : REAL.get(m);
        if (!ok || bta == null || name.length() < 4) return false;
        String s = stand(base, name, "(L" + bta + ";" + args.substring(1), ret, false);
        if (s == null) return false;
        String sd = s.substring(s.indexOf(' ') + 1);
        MethodInsnNode n = new MethodInsnNode(Opcodes.INVOKESTATIC, s.substring(0, s.indexOf(' ')), name, sd, false);
        l.set(i, n);
        cast_after(l, n, Type.getReturnType(sd), Type.getType(ret));
        return true;
    }
    String stand(String beta_cls, String name, String args, String ret, boolean make) {
        Deque<String> todo = new ArrayDeque<>();
        Set<String> seen = new HashSet<>();
        todo.add(beta_cls);
        Type[] want = Type.getArgumentTypes(args + "V");
        while (!todo.isEmpty()) {
            String k = todo.poll();
            if (k == null || !seen.add(k)) continue;
            String mcp = mcp(k);
            String s = mcp == null ? null : STAND.get(mcp);
            ClassNode sc = s == null ? null : res(s);
            if (sc != null) for (MethodNode m : sc.methods) {
                if (!m.name.equals(name) || (m.access & Opcodes.ACC_STATIC) == 0) continue;
                Type[] got = Type.getArgumentTypes(m.desc);
                if (got.length != want.length) continue;
                boolean ok = true;
                for (int j = 0; j < got.length && ok; j++) ok = fits(want[j], got[j]);
                Type gr = Type.getReturnType(m.desc), wr = Type.getType(ret);
                if (ok && (gr.equals(wr) || gr.getSort() >= Type.ARRAY && wr.getSort() >= Type.ARRAY && (!make || fits(gr, wr)))) return s + " " + m.desc;
            }
            if (make) break;
            if (P_SUPER.get(k) != null) todo.add(P_SUPER.get(k));
            List<String> is = P_IFS.get(k);
            if (is != null) for (String x : is) if (x != null) todo.add(x);
        }
        return null;
    }
    static boolean fits(Type have, Type param) {
        if (have.equals(param)) return true;
        if (param.getSort() == Type.OBJECT && param.getInternalName().equals("java/lang/Object")) return have.getSort() >= Type.ARRAY;
        if (have.getSort() != Type.OBJECT || param.getSort() != Type.OBJECT) return false;
        return sub(have.getInternalName(), param.getInternalName());
    }
    static void cast_after(InsnList l, AbstractInsnNode at, Type got, Type want) {
        if (got.equals(want) || want.getSort() < Type.ARRAY || got.getSort() < Type.ARRAY) return;
        if (want.getSort() == Type.OBJECT && want.getInternalName().equals("java/lang/Object")) return;
        if (want.getSort() == Type.OBJECT && got.getSort() == Type.OBJECT && sub(got.getInternalName(), want.getInternalName())) return;
        l.insert(at, new TypeInsnNode(Opcodes.CHECKCAST, want.getSort() == Type.ARRAY ? want.getDescriptor() : want.getInternalName()));
        if (want.getSort() == Type.OBJECT && item_kind(want.getInternalName())) kind_as(l, at.getNext(), want.getInternalName());
    }

    static void kind_as(InsnList l, AbstractInsnNode cast, String kind) {
        l.insertBefore(cast, new LdcInsnNode(kind.substring(GAME.length())));
        l.insertBefore(cast, new MethodInsnNode(Opcodes.INVOKESTATIC, RT + "SItem", "as", "(Ljava/lang/Object;Ljava/lang/String;)Ljava/lang/Object;", false));
    }

    boolean client_only(String n) {

        if (!has(n)) return beta(n) && mcp(n).startsWith("Render") && !mcp(n).equals("RenderBlocks");
        String b = base_of(n);
        if (b != null && b.startsWith("ModTexture")) return true;
        if (!beta(b)) return false;
        String k = mcp(b);
        return k.startsWith("Model") || k.startsWith("Render") || k.startsWith("Texture") || k.equals("TileEntitySpecialRenderer") || k.endsWith("FX");
    }

    boolean server_null(ClassNode c, InsnList l, TypeInsnNode nw, MethodInsnNode i) {
        if ((c.access & Opcodes.ACC_INTERFACE) != 0 || nw.getNext() == null || nw.getNext().getOpcode() != Opcodes.DUP) return false;
        int v = c.version & 0xFFFF;

        if (v >= Opcodes.V1_6) for (AbstractInsnNode k = nw; k != null && k != i; k = k.getNext()) if (k instanceof org.objectweb.asm.tree.FrameNode) return false;
        String own = cls(i.owner), desc = map_desc(i.desc), td = desc.substring(0, desc.indexOf(')') + 1) + "L" + own + ";";
        String n = "beta_new" + Integer.toHexString((own + desc).hashCode() & 0x7fffffff);
        boolean have = false;
        for (MethodNode m : extra) have |= m.name.equals(n) && m.desc.equals(td);
        if (!have) {
            MethodNode m = new MethodNode(Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC, n, td, null, null);
            org.objectweb.asm.tree.LabelNode go = new org.objectweb.asm.tree.LabelNode();
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, RT + "Beta", "server", "()Z", false));
            m.instructions.add(new org.objectweb.asm.tree.JumpInsnNode(Opcodes.IFEQ, go));
            m.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
            m.instructions.add(new InsnNode(Opcodes.ARETURN));
            m.instructions.add(go);
            if (v >= Opcodes.V1_6) m.instructions.add(new org.objectweb.asm.tree.FrameNode(Opcodes.F_SAME, 0, null, 0, null));
            m.instructions.add(new TypeInsnNode(Opcodes.NEW, own));
            m.instructions.add(new InsnNode(Opcodes.DUP));
            int at = 0;
            for (Type a : Type.getArgumentTypes(desc)) { m.instructions.add(new org.objectweb.asm.tree.VarInsnNode(a.getOpcode(Opcodes.ILOAD), at)); at += a.getSize(); }
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, own, "<init>", desc, false));
            m.instructions.add(new InsnNode(Opcodes.ARETURN));
            extra.add(m);
        }
        drop_new(l, nw);
        l.set(i, new MethodInsnNode(Opcodes.INVOKESTATIC, cls(c.name), n, td, false));
        return true;
    }

    boolean screen(String n) {
        for (String k = n; k != null; k = mine.containsKey(k) ? sup(mine.get(k)) : P_SUPER.get(k)) {
            String m = mine.containsKey(k) ? null : mcp(k);
            if ("GuiScreen".equals(m) || "Container".equals(m)) return !REAL.containsKey(String.valueOf(mcp(n))) && (mine.containsKey(n) || own(mcp(n)) != null);
        }
        return false;
    }
    boolean made(ClassNode c, InsnList l, TypeInsnNode nw, MethodInsnNode i) {
        if ((c.access & Opcodes.ACC_INTERFACE) != 0 || nw.getNext() == null || nw.getNext().getOpcode() != Opcodes.DUP) return false;
        String own = cls(i.owner), desc = map_desc(i.desc), td = desc.substring(0, desc.indexOf(')') + 1) + "L" + own + ";";
        String n = "beta_made" + Integer.toHexString((own + desc).hashCode() & 0x7fffffff);
        boolean have = false;
        for (MethodNode m : extra) have |= m.name.equals(n) && m.desc.equals(td);
        if (!have) {
            MethodNode m = new MethodNode(Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC, n, td, null, null);
            InsnList o = m.instructions;
            Type[] as = Type.getArgumentTypes(desc);
            o.add(new LdcInsnNode(own)); o.add(new LdcInsnNode(desc)); o.add(new LdcInsnNode(as.length));
            o.add(new TypeInsnNode(Opcodes.ANEWARRAY, "java/lang/Object"));
            for (int j = 0, at = 0; j < as.length; at += as[j++].getSize()) {
                o.add(new InsnNode(Opcodes.DUP)); o.add(new LdcInsnNode(j));
                o.add(new org.objectweb.asm.tree.VarInsnNode(as[j].getOpcode(Opcodes.ILOAD), at));
                String box = BOX.get(as[j].getSort());
                if (box != null) o.add(new MethodInsnNode(Opcodes.INVOKESTATIC, box, "valueOf", "(" + as[j].getDescriptor() + ")L" + box + ";", false));
                o.add(new InsnNode(Opcodes.AASTORE));
            }
            o.add(new MethodInsnNode(Opcodes.INVOKESTATIC, RT + "Guis", "make", "(Ljava/lang/String;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/Object;", false));
            o.add(new TypeInsnNode(Opcodes.CHECKCAST, own));
            o.add(new InsnNode(Opcodes.ARETURN));
            extra.add(m);
        }
        drop_new(l, nw);
        l.set(i, new MethodInsnNode(Opcodes.INVOKESTATIC, cls(c.name), n, td, false));
        return true;
    }
    static final Map<Integer, String> BOX = Map.of(Type.BOOLEAN, "java/lang/Boolean", Type.CHAR, "java/lang/Character", Type.BYTE, "java/lang/Byte", Type.SHORT, "java/lang/Short", Type.INT, "java/lang/Integer", Type.FLOAT, "java/lang/Float", Type.LONG, "java/lang/Long", Type.DOUBLE, "java/lang/Double");

    static void drop_new(InsnList l, TypeInsnNode nw) {
        AbstractInsnNode d = nw.getNext();

        for (AbstractInsnNode k = nw.getPrevious(); k != null && k.getOpcode() < 0; k = k.getPrevious()) if (k instanceof org.objectweb.asm.tree.LabelNode) {
            AbstractInsnNode at = k;
            for (AbstractInsnNode f = nw; f != null; f = f.getNext()) if (f instanceof org.objectweb.asm.tree.FrameNode && ((org.objectweb.asm.tree.FrameNode) f).stack != null) ((org.objectweb.asm.tree.FrameNode) f).stack.removeIf(o -> o == at);
        }
        if (d != null && d.getOpcode() == Opcodes.DUP) l.remove(d);
        l.remove(nw);
    }

    void trap_call(InsnList l, MethodInsnNode i, String desc, String what) {
        boolean stat = i.getOpcode() == Opcodes.INVOKESTATIC;
        String self = stat ? "" : (i.owner.startsWith("[") ? map_desc(i.owner) : "L" + cls(i.owner) + ";");
        String td = "(" + self + desc.substring(1);
        l.set(i, new MethodInsnNode(Opcodes.INVOKESTATIC, gaps.name, trap(what, td), td, false));
    }
    void trap_new(InsnList l, TypeInsnNode nw, MethodInsnNode i, String desc, String what) {
        drop_new(l, nw);
        String td = desc.substring(0, desc.indexOf(')') + 1) + "L" + cls(nw.desc) + ";", mk = BetaJar.maker(this, i.owner, i.desc);
        if (mk != null) { l.set(i, new MethodInsnNode(Opcodes.INVOKESTATIC, cls(mk), "new$", td, false)); return; }
        l.set(i, new MethodInsnNode(Opcodes.INVOKESTATIC, gaps.name, trap(what, td), td, false));
    }
    void trap_field(InsnList l, FieldInsnNode i, String desc, boolean stat, boolean get, String what) {
        String self = stat ? "" : "L" + cls(i.owner) + ";";
        String td = get ? "(" + self + ")" + desc : "(" + self + desc + ")V";
        l.set(i, new MethodInsnNode(Opcodes.INVOKESTATIC, gaps.name, trap((get ? "read " : "write ") + what, td), td, false));
    }
    String trap(String what, String td) {
        String n = "gap" + Integer.toHexString((what + td).hashCode() & 0x7fffffff);
        if (gap_names.add(n + td)) {
            n_gap++;
            say("gap: " + what);
            MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, n, td, null, null);
            m.instructions.add(new LdcInsnNode(what));
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, RT + "Beta", "gap", "(Ljava/lang/String;)V", false));
            def_return(m.instructions, Type.getReturnType(td));
            gaps.methods.add(m);
        }
        return n;
    }
    static void def_return(InsnList l, Type r) {
        switch (r.getSort()) {
            case Type.VOID: l.add(new InsnNode(Opcodes.RETURN)); break;
            case Type.LONG: l.add(new InsnNode(Opcodes.LCONST_0)); l.add(new InsnNode(Opcodes.LRETURN)); break;
            case Type.FLOAT: l.add(new InsnNode(Opcodes.FCONST_0)); l.add(new InsnNode(Opcodes.FRETURN)); break;
            case Type.DOUBLE: l.add(new InsnNode(Opcodes.DCONST_0)); l.add(new InsnNode(Opcodes.DRETURN)); break;
            case Type.ARRAY: case Type.OBJECT: l.add(new InsnNode(Opcodes.ACONST_NULL)); l.add(new InsnNode(Opcodes.ARETURN)); break;
            default: l.add(new InsnNode(Opcodes.ICONST_0)); l.add(new InsnNode(Opcodes.IRETURN));
        }
    }

    ClassNode gone_class(String obf, String mcp) {
        String n = gone_pkg + "gone/" + mcp;
        ClassNode g = gone.get(n);
        if (g != null) return g;
        g = new ClassNode();
        g.version = Opcodes.V1_8; g.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_SUPER; g.name = n; g.superName = "java/lang/Object";
        boolean itf = IFACES.contains(obf);

        if (itf) g.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT;

        else for (String k = P_SUPER.get(obf); k != null; k = P_SUPER.get(k)) {

            if (!beta(k)) { if (k.startsWith("java/")) g.superName = k; break; }
            String m = mcp(k), o = m == null ? null : own(m);
            if (o == null && m != null && REAL.containsKey(m)) {
                ClassNode r = res(REAL.get(m));
                if (r == null || (r.access & Opcodes.ACC_INTERFACE) != 0) continue;
                o = REAL.get(m);
            }
            if (o == null && m != null && !REAL.containsKey(m) && !IFACES.contains(k)) o = gone_class(k, m).name;
            if (o != null) { g.superName = o; break; }
        }

        if (!itf && g.superName.equals("java/lang/Object")) {
            String k = P_SUPER.get(obf);
            while (k != null && beta(k)) k = P_SUPER.get(k);
            if (k != null && k.startsWith("java/")) g.superName = k;
        }
        if (!itf && (method(g.superName, "<init>", "()V") != null || g.superName.equals("java/lang/Object"))) {
            MethodNode ctor = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
            ctor.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
            ctor.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, g.superName, "<init>", "()V", false));
            ctor.instructions.add(new InsnNode(Opcodes.RETURN));
            g.methods.add(ctor);
        }
        gone.put(n, g);

        Set<String> done = new HashSet<>();
        if (!itf) for (String k = g.superName; k != null && res(k) != null; k = res(k).superName) for (MethodNode m : res(k).methods)
            if (done.add(m.name + m.desc) && (m.access & Opcodes.ACC_ABSTRACT) != 0) gone_method(g, m.name, m.desc, false);
        say("beta's " + mcp + " (" + obf + ") isn't here yet: its uses log and give nothing");
        return g;
    }
    void gone_method(ClassNode g, String name, String desc, boolean stat) {
        for (MethodNode m : g.methods) if (m.name.equals(name) && m.desc.equals(desc)) return;
        if ((g.access & Opcodes.ACC_INTERFACE) != 0 && name.equals("<init>")) return;
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | (stat ? Opcodes.ACC_STATIC : 0), name, desc, null, null);
        if (name.equals("<init>")) {
            m.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));

            if (gone.containsKey(g.superName)) gone_method(gone.get(g.superName), "<init>", desc, false);
            if (!g.superName.equals("java/lang/Object") && (gone.containsKey(g.superName) || callable(method(g.superName, "<init>", desc)))) {

                int at = 1;
                for (Type t : Type.getArgumentTypes(desc)) { m.instructions.add(new org.objectweb.asm.tree.VarInsnNode(t.getOpcode(Opcodes.ILOAD), at)); at += t.getSize(); }
                m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, g.superName, "<init>", desc, false));
                m.instructions.add(new InsnNode(Opcodes.RETURN));
                g.methods.add(m);
                return;
            }
            if (!g.superName.equals("java/lang/Object") && super_fit(g, m, desc)) return;
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, callable(method(g.superName, "<init>", "()V")) ? g.superName : "java/lang/Object", "<init>", "()V", false));
        }
        m.instructions.add(new LdcInsnNode(g.name.substring(g.name.lastIndexOf('/') + 1) + "." + name));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, RT + "Beta", "gap", "(Ljava/lang/String;)V", false));
        def_return(m.instructions, Type.getReturnType(desc));
        g.methods.add(m);
    }
    static boolean callable(MethodNode m) { return m != null && (m.access & (Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED)) != 0; }

    boolean super_fit(ClassNode g, MethodNode m, String desc) {
        ClassNode sc = res(g.superName);
        if (sc == null) return false;
        Type[] have = Type.getArgumentTypes(desc);
        MethodNode best = null; int best_score = Integer.MIN_VALUE;
        for (MethodNode c : sc.methods) {
            if (!c.name.equals("<init>") || (c.access & (Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED)) == 0) continue;
            Type[] want = Type.getArgumentTypes(c.desc);
            boolean[] used = new boolean[have.length];
            int score = 0;
            for (Type w : want) for (int j = 0; j < have.length; j++) if (!used[j] && fits(have[j], w)) { used[j] = true; score++; break; }
            score = score * 16 - want.length;
            if (score > best_score) { best = c; best_score = score; }
        }
        if (best == null) return false;
        int[] slot = new int[have.length];
        for (int j = 0, at = 1; j < have.length; j++) { slot[j] = at; at += have[j].getSize(); }
        boolean[] used = new boolean[have.length];
        for (Type w : Type.getArgumentTypes(best.desc)) {
            int pick = -1;
            for (int j = 0; j < have.length; j++) if (!used[j] && fits(have[j], w)) { pick = j; break; }
            if (pick >= 0) { used[pick] = true; m.instructions.add(new org.objectweb.asm.tree.VarInsnNode(have[pick].getOpcode(Opcodes.ILOAD), slot[pick])); }
            else def_value(m.instructions, w);
        }
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, g.superName, "<init>", best.desc, false));
        m.instructions.add(new LdcInsnNode(g.name.substring(g.name.lastIndexOf('/') + 1) + ".<init>"));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, RT + "Beta", "gap", "(Ljava/lang/String;)V", false));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        g.methods.add(m);
        return true;
    }
    static void def_value(InsnList l, Type t) {
        switch (t.getSort()) {
            case Type.LONG: l.add(new InsnNode(Opcodes.LCONST_0)); break;
            case Type.FLOAT: l.add(new InsnNode(Opcodes.FCONST_0)); break;
            case Type.DOUBLE: l.add(new InsnNode(Opcodes.DCONST_0)); break;
            case Type.ARRAY: case Type.OBJECT: l.add(new InsnNode(Opcodes.ACONST_NULL)); break;
            default: l.add(new InsnNode(Opcodes.ICONST_0));
        }
    }
    void gone_field(ClassNode g, String name, String desc, boolean stat) {
        for (FieldNode f : g.fields) if (f.name.equals(name)) return;

        if ((g.access & Opcodes.ACC_INTERFACE) != 0) { stat = true; say("beta's " + g.name.substring(g.name.lastIndexOf('/') + 1) + "." + name + " is a constant here"); }
        g.fields.add(new FieldNode(Opcodes.ACC_PUBLIC | (stat ? Opcodes.ACC_STATIC : 0) | ((g.access & Opcodes.ACC_INTERFACE) != 0 ? Opcodes.ACC_FINAL : 0), name, desc, null, null));
    }

    void its_one(ClassNode g) {
        if (method(g.name, "<clinit>", "()V") != null || method(g.name, "<init>", "()V") == null) return;
        MethodNode m = new MethodNode(Opcodes.ACC_STATIC, "<clinit>", "()V", null, null);
        for (FieldNode f : g.fields) if ((f.access & Opcodes.ACC_STATIC) != 0 && f.desc.equals("L" + g.name + ";")) {
            m.instructions.add(new TypeInsnNode(Opcodes.NEW, g.name));
            m.instructions.add(new InsnNode(Opcodes.DUP));
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, g.name, "<init>", "()V", false));
            m.instructions.add(new FieldInsnNode(Opcodes.PUTSTATIC, g.name, f.name, f.desc));
        }
        if (m.instructions.size() == 0) return;
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        g.methods.add(m);
    }

    void say(String s) { if (!said.contains(s)) said.add(s); }

    byte[] entry(List<String> mods) {
        ClassNode e = new ClassNode();
        e.version = Opcodes.V1_8; e.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_SUPER; e.name = pkg + "Entry"; e.superName = "java/lang/Object";
        e.interfaces.add("net/fabricmc/api/ModInitializer");
        MethodNode c = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        c.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
        c.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false));
        c.instructions.add(new InsnNode(Opcodes.RETURN));
        e.methods.add(c);
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "onInitialize", "()V", null, null);
        InsnList l = m.instructions;
        l.add(new LdcInsnNode(id));
        l.add(new org.objectweb.asm.tree.IntInsnNode(Opcodes.SIPUSH, mods.size()));
        l.add(new TypeInsnNode(Opcodes.ANEWARRAY, "java/lang/String"));
        for (int k = 0; k < mods.size(); k++) {
            l.add(new InsnNode(Opcodes.DUP));
            l.add(new org.objectweb.asm.tree.IntInsnNode(Opcodes.SIPUSH, k));
            l.add(new LdcInsnNode(mods.get(k)));
            l.add(new InsnNode(Opcodes.AASTORE));
        }
        l.add(new LdcInsnNode(Type.getObjectType(e.name)));
        l.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "java/lang/Class", "getClassLoader", "()Ljava/lang/ClassLoader;", false));
        l.add(new MethodInsnNode(Opcodes.INVOKESTATIC, ML + "Boot", "mod", "(Ljava/lang/String;[Ljava/lang/String;Ljava/lang/ClassLoader;)V", false));
        for (String o : lib_ids()) {
            l.add(new LdcInsnNode(id));
            l.add(new LdcInsnNode(o));
            l.add(new MethodInsnNode(Opcodes.INVOKESTATIC, ML + "Boot", "after", "(Ljava/lang/String;Ljava/lang/String;)V", false));
        }
        l.add(new InsnNode(Opcodes.RETURN));
        e.methods.add(m);
        return write(e);
    }

    Set<String> lib_ids() { Set<String> s = new TreeSet<>(); for (BetaIn b : libs.values()) s.add(b.id); return s; }

    String mod_json(List<String> mods) {
        StringBuilder names = new StringBuilder();
        for (String m : mods) { if (names.length() > 0) names.append(", "); String s = m.substring(m.lastIndexOf('.') + 1); names.append(s.startsWith("mod_") ? s.substring(4) : s); }
        StringBuilder ms = new StringBuilder();
        for (String m : mods) { if (ms.length() > 0) ms.append(", "); ms.append('"').append(m).append('"'); }
        return "{\n  \"schemaVersion\": 1,\n  \"id\": \"" + BetaTex.ns(id) + "\",\n  \"version\": \"1.0.0\",\n  \"name\": \"" + esc(names.length() > 0 ? names.toString() : id)
            + " (beta 1.7.3)\",\n  \"description\": \"A Beta 1.7.3 mod, running through RUBE (Beta).\",\n  \"environment\": \"*\",\n"
            + "  \"entrypoints\": { \"main\": [\"" + (pkg + "Entry").replace('/', '.') + "\"] },\n"
            + (jar == null || jar.edits.isEmpty() ? "" : "  \"mixins\": [\"" + jar.json() + "\"],\n")
            + "  \"depends\": { \"openhouse\": \"*\" },\n  \"custom\": { \"rubeb\": { \"mods\": [" + ms + "]" + (low == null ? "" : ", \"low\": true") + " } }\n}\n";
    }
    static String esc(String s) { return s.replace("\\", "\\\\").replace("\"", "\\\""); }

    public static void main(String[] a) throws Exception {
        List<byte[]> in = new ArrayList<>();
        for (int k = 0; k + 1 < a.length; k += 2) {
            in.add(Files.readAllBytes(Paths.get(a[k])));
        }
        if (in.size() > 1) BetaSet.begin_bytes(in);
        for (int k = 0; k < in.size(); k++) if (!is_beta(in.get(k)) && !BetaSet.has(in.get(k))) { System.out.println("not a beta modloader mod: " + a[k * 2]); System.exit(2); }
        for (int k = 0; k < in.size(); k++) Files.write(Paths.get(a[k * 2 + 1]), run(in.get(k), System.out::println));
    }
}
