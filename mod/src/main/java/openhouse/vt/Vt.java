package openhouse.vt;

import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.*;

public class Vt {
    static final String POSC = "Lnet/minecraft/core/world/pos/TilePosc;", POS = "Lnet/minecraft/core/world/pos/TilePos;";
    static final String CPOSC = "Lnet/minecraft/core/world/pos/ChunkPosc;", CPOS = "Lnet/minecraft/core/world/pos/ChunkPos;";
    static final String GEN = "openhouse/v7/gen/";

    final Map<String, ClassNode> g7, shim;
    final Map<String, MethodNode> adapters = new LinkedHashMap<>();
    final String gen_class;
    final Map<String, Integer> unresolved = new TreeMap<>();
    int rewired, adapted;
    final List<Vt> nested = new ArrayList<>();
    final Map<String, ClassNode> own = new HashMap<>();

    String game_owner(String owner, String name, String desc, boolean method) {
        String o = owner;
        Set<String> seen = new HashSet<>();
        while (o != null && own.containsKey(o) && seen.add(o)) {
            ClassNode c = own.get(o);
            if (method) { for (MethodNode m : c.methods) if (m.name.equals(name) && same_desc(m.desc, desc)) return null; }

            else { for (FieldNode f : c.fields) if (f.name.equals(name)) return null; }

            if (own_itf_has(c, name, desc, method, seen)) return null;
            String sw = swap_parent(c);
            o = sw != null ? sw : c.superName;
        }

        while ((BACK || o != null && o.startsWith("openhouse/v7/")) && o != null && !game(o) && shim.containsKey(o) && seen.add(o)) {
            ClassNode c = shim.get(o);

            if (method) { for (MethodNode m : c.methods) if (m.name.equals(name) && m.desc.equals(desc) && (m.access & Opcodes.ACC_PRIVATE) == 0) return null; }
            else { for (FieldNode f : c.fields) if (f.name.equals(name) && (f.access & Opcodes.ACC_PRIVATE) == 0) return null; }
            o = c.superName;
        }
        return o != null && game(o) ? o : null;
    }

    static boolean same_desc(String a, String b) {
        if (a.equals(b)) return true;

        if (BACK && rdesc(a).equals(rdesc(b))) return true;
        if (OLD_C.isEmpty()) return false;
        return mdesc(a).equals(mdesc(b));
    }
    static String rdesc(String d) {
        StringBuilder o = new StringBuilder();
        for (int i = 0; i < d.length(); i++) {
            char ch = d.charAt(i);
            o.append(ch);
            if (ch != 'L') continue;
            int e = d.indexOf(';', i);
            String n = d.substring(i + 1, e);
            o.append(CLASS_RENAMES.getOrDefault(n, n)).append(';');
            i = e;
        }
        return o.toString();
    }
    static String mdesc(String d) {
        StringBuilder o = new StringBuilder();
        for (int i = 0; i < d.length(); i++) {
            char ch = d.charAt(i);
            o.append(ch);
            if (ch != 'L') continue;
            int e = d.indexOf(';', i);
            o.append(moved(d.substring(i + 1, e))).append(';');
            i = e;
        }
        return o.toString();
    }

    boolean own_itf_has(ClassNode c, String name, String desc, boolean method, Set<String> seen) {
        if (c.interfaces == null) return false;
        for (String i : c.interfaces) {
            ClassNode k = own.get(i);
            if (k == null || !seen.add(i)) continue;
            if (method) { for (MethodNode m : k.methods) if (m.name.equals(name) && same_desc(m.desc, desc)) return true; }
            else { for (FieldNode f : k.fields) if (f.name.equals(name) && f.desc.equals(desc)) return true; }
            if (own_itf_has(k, name, desc, method, seen)) return true;
        }
        return false;
    }

    static boolean BACK;
    static String TABLES = "/openhouse/v7/g8";
    static InputStream table(String name) { return Vt.class.getResourceAsStream(TABLES + name + ".txt"); }
    public static synchronized void back() {
        if (BACK) return;
        BACK = true;
        TABLES = "/openhouse/v8/g7";
        Map<String, String> inv = new HashMap<>();
        for (Map.Entry<String, String> e : CLASS_RENAMES.entrySet()) inv.put(e.getValue(), e.getKey());
        CLASS_RENAMES.clear();
        CLASS_RENAMES.putAll(inv);

        CLASS_RENAMES.put("net/minecraft/core/block/BlockLogicSand", "net/minecraft/core/block/BlockLogicFallingBlock");

        CLASS_RENAMES.put("net/minecraft/client/render/Font", "net/minecraft/client/render/font/FontRenderer");

        CLASS_RENAMES.put("net/minecraft/core/net/command/arguments/ArgumentTypeVec3", "net/minecraft/core/net/command/arguments/ArgumentTypeVector3d");
        CLASS_RENAMES.put("net/minecraft/core/block/BlockLogicButtonPlanks", "net/minecraft/core/block/BlockLogicButtonPlanksOak");
        CLASS_RENAMES.put("net/minecraft/client/gui/ScreenHudDesigner", "net/minecraft/client/gui/ScreenHudEditor");

        CLASS_RENAMES.put("net/minecraft/core/world/save/SaveHandlerServer", "net/minecraft/core/world/save/LevelStorageServer");
        CLASS_RENAMES.put("net/minecraft/core/world/save/SaveHandlerBase", "net/minecraft/core/world/save/LevelStorageBase");
        CLASS_RENAMES.put("net/minecraft/core/world/save/SaveHandlerCore", "net/minecraft/core/world/save/LevelStorageCore");

        CLASS_RENAMES.put("net/minecraft/client/render/shader/Shaders", "net/minecraft/client/render/shader/ShaderHelper");

        CLASS_RENAMES.put("net/minecraft/client/render/RenderBlockCache", "net/minecraft/client/render/LightingCache");

        CLASS_RENAMES.put("net/minecraft/core/block/BlockLogicSlippery", "net/minecraft/core/block/BlockLogicPermaIce");
        CLASS_RENAMES.put("net/minecraft/core/block/BlockLogicNetherrackIgneous", "net/minecraft/core/block/BlockLogicMagma");

        for (Map.Entry<String, String> e : RENAMES.entrySet()) if (!e.getKey().equals(e.getValue())) NAMES7.computeIfAbsent(e.getValue(), k -> new ArrayList<>()).add(e.getKey());

        for (String[] r : new String[][] { { "getBlockId", "getBlockType" }, { "getSaveHandler", "getLevelStorage" }, { "getCurrentItemIndex", "getCurrentSlot" }, { "getRandomWorldGenForTrees", "getTreeFeature" },

                { "loadRenderers", "allChanged()V" }, { "dropPlayerItemWithRandomChoice", "dropItem" }, { "getDeathMessage", "getDeathMessageKey" }, { "handleChat", "handleMessage" }, { "useItem", "useItemStackOnNothing" },

                { "updateRenderers", "updateDirtyChunks" }, { "drawStringCentered", "drawStringCenteredShadow" },

                { "checkInTile", "checkAndPushInTile" } })
            NAMES7.computeIfAbsent(r[0], k -> new ArrayList<>()).add(r[1]);
        RENAMES.clear(); FIELD_ALIAS.clear(); LIB_CALLS.clear(); JDK_CALLS.clear(); MIXIN_SELECTORS.clear();

        String ib = "turniplabs/halplibe/helper/ItemBuilder", it = "Lnet/minecraft/core/item/Item;";
        LIB_CALLS.put(ib + ".setIcon(Ljava/lang/String;)L" + ib + ";", new String[] { "openhouse/v7/Hl3", "setIcon", "L" + ib + ";" });
        LIB_CALLS.put(ib + ".build(" + it + ")" + it, new String[] { "openhouse/v7/Hl3", "build", "L" + ib + ";" });

        LIB_CALLS.put(ib + ".setItemModel(Ljava/util/function/Function;)L" + ib + ";", new String[] { "openhouse/v7/Hl3", "setItemModel", "L" + ib + ";" });
        G8.clear(); G8F = null; FOUND_RENAMES = null; KIND_SWAP = null; WRAP_SWAP = null; SIMPLE = null; SIMPLE_OLD = null;
        Print.reset();
        renames(BACK_F);
    }

    static Map<String, ClassNode> G8 = new HashMap<>();
    static Map<String, ClassNode> G7;
    static Map<String, List<String>> SIMPLE;
    static Map<String, List<String>> SIMPLE_OLD;

    static Map<String, ClassNode> SHIM;
    static final Map<String, String> CLASS_RENAMES = new HashMap<>();
    static {
        CLASS_RENAMES.put("net/minecraft/client/render/EntityRendererDispatcher", "net/minecraft/client/render/EntityRenderDispatcher");

        CLASS_RENAMES.put("net/minecraft/client/render/particle/ParticleEntry", "net/minecraft/client/entity/particle/ParticleLambda");

        CLASS_RENAMES.put("net/minecraft/core/net/packet/PacketHandshake", "net/minecraft/core/net/packet/PacketPreLogin");

        CLASS_RENAMES.put("net/minecraft/core/net/packet/PacketMessage", "net/minecraft/core/net/packet/PacketChat");
        CLASS_RENAMES.put("net/minecraft/core/net/packet/PacketPlaySoundDirect", "net/minecraft/core/net/packet/PacketPlaySoundEffectDirect");

        CLASS_RENAMES.put("net/minecraft/core/world/lighting/LightingEngineLegacy$LightUpdate", "net/minecraft/core/world/chunk/LightUpdate");

        CLASS_RENAMES.put("net/minecraft/core/world/chunk/provider/ChunkProvider", "net/minecraft/core/world/chunk/provider/IChunkProvider");
        CLASS_RENAMES.put("net/minecraft/core/world/chunk/ChunkLoader", "net/minecraft/core/world/chunk/IChunkLoader");
    }

    static Map<String, String> KIND_SWAP;
    static String kind_swap(String n) {
        if (KIND_SWAP == null) {
            if (G7 == null || SHIM == null) return null;
            if (G8.isEmpty()) load_g8_table();
            Map<String, String> m = new HashMap<>();
            for (ClassNode c8 : G8.values()) {
                ClassNode c7 = G7.get(c8.name);

                if (c7 == null && OLD_C.containsKey(c8.name)) c7 = G7.get(OLD_C.get(c8.name));
                if (c7 == null || ((c7.access ^ c8.access) & Opcodes.ACC_INTERFACE) == 0) continue;
                String sw = "openhouse/v7/" + c8.name.substring(c8.name.lastIndexOf('/') + 1) + "8";
                if (SHIM.containsKey(sw)) m.put(c8.name, sw);
            }
            KIND_SWAP = m;
        }
        return KIND_SWAP.get(n);
    }

    static Map<String, String> WRAP_SWAP;
    static String wrap_swap(String n) {
        if (WRAP_SWAP == null) {
            if (G7 == null) return null;
            if (G8.isEmpty()) load_g8_table();
            Map<String, String> m = new HashMap<>();
            for (ClassNode c8 : G8.values()) {
                if (G7.containsKey(c8.name) || (c8.access & (Opcodes.ACC_FINAL | Opcodes.ACC_INTERFACE)) != Opcodes.ACC_FINAL) continue;
                if (!"java/lang/Object".equals(c8.superName) || c8.interfaces.size() != 1 || game(c8.interfaces.get(0))) continue;
                m.put(c8.name, c8.interfaces.get(0));
            }
            WRAP_SWAP = m;
        }
        return WRAP_SWAP.get(n);
    }

    static final Map<String, String> OLD_C = new HashMap<>(), OLD_M = new HashMap<>(), OLD_F = new HashMap<>(), OLD_FORCE = new HashMap<>();
    static {
        String f = System.getProperty("vt.renames");
        if (f != null) try { renames(new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(f)), StandardCharsets.UTF_8)); }
        catch (IOException e) { throw new UncheckedIOException(e); }
    }

    public static synchronized void target(String copy, String ren) {
        if ("8".equals(copy)) back();
        else if (BACK) throw new IllegalStateException("this game translates older mods for 8.x, not 8.0 mods for " + copy);
        BETA = "173".equals(copy);
        OLD_C.clear(); OLD_M.clear(); OLD_F.clear(); OLD_FORCE.clear();
        KIND_SWAP = null;
        if (ren != null && !ren.isEmpty()) renames(ren);
        if (BACK) renames(BACK_F);
    }

    static final String BACK_F = "F net/minecraft/client/render/RenderGlobal renderChunksWide I xChunks\n"
        + "F net/minecraft/client/render/RenderGlobal renderChunksTall I yChunks\n"
        + "F net/minecraft/client/render/RenderGlobal renderChunksDeep I zChunks\n"

        + "F net/minecraft/core/world/biome/Biomes PARADISE_PARADISE Lnet/minecraft/core/world/biome/Biome; DRIFT_DRIFT\n"
        + "F net/minecraft/client/gui/options/data/OptionsPages TEXTURE_PACKS Lnet/minecraft/client/gui/options/data/OptionsPage; ASSET_PACKS\n";

    static void renames(String text) {
        {
            for (String l : text.split("\n")) {
                String[] t = l.trim().split(" ");
                if (t.length == 3 && t[0].equals("C")) OLD_C.put(t[1], t[2]);
                else if (t.length == 3 && t[0].equals("C!")) { OLD_C.put(t[1], t[2]); OLD_FORCE.put(t[1], t[2]); }
                else if (t.length == 5 && t[0].equals("M")) OLD_M.put(t[1] + " " + t[2] + " " + t[3], t[4]);
                else if (t.length == 5 && t[0].equals("F")) OLD_F.put(t[1] + " " + t[2] + " " + t[3], t[4]);
                else if (t.length == 6 && t[0].equals("F")) OLD_F.put(t[1] + " " + t[2] + " " + t[3], t[4] + " " + t[5]);
            }
        }
    }

    static Map<String, String> FOUND_RENAMES;
    static synchronized Map<String, String> found_renames() {
        if (FOUND_RENAMES != null) return FOUND_RENAMES;
        Map<String, String> m = new HashMap<>();
        try (InputStream in = table("renames")) {
            if (in != null) for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) { String[] t = l.trim().split(" "); if (t.length == 2) m.put(t[0], t[1]); }
        } catch (IOException ignored) { }
        return FOUND_RENAMES = m;
    }

    static final Set<String> THEIRS = new HashSet<>();
    static String moved(String n) {
        if (THEIRS.contains(n)) return n;
        String ks = game(n) ? kind_swap(n) : null;
        if (ks != null) return ks;
        String ws = game(n) ? wrap_swap(n) : null;
        if (ws != null) return ws;
        if (game(n) && OLD_FORCE.containsKey(n)) return OLD_FORCE.get(n);
        if (!game(n) || G7 == null || G7.containsKey(n)) return n;
        if (SHIM != null && SHIM.containsKey(n)) return n;
        String rn = CLASS_RENAMES.get(n);
        if (rn == null) rn = found_renames().get(n);
        if (rn != null && !G7.containsKey(rn) && OLD_C.containsKey(rn)) rn = OLD_C.get(rn);
        if (rn == null) rn = OLD_C.get(n);
        if (rn != null && G7.containsKey(rn)) return rn;
        if (SIMPLE == null) {
            SIMPLE = new HashMap<>();

            for (String k : G7.keySet()) if (game(k)) SIMPLE.computeIfAbsent(k.substring(k.lastIndexOf('/') + 1), x -> new ArrayList<>()).add(k);
        }
        List<String> c = SIMPLE.get(n.substring(n.lastIndexOf('/') + 1));

        if ((c == null || c.isEmpty()) && !OLD_C.isEmpty()) {
            if (SIMPLE_OLD == null) {
                SIMPLE_OLD = new HashMap<>();
                for (Map.Entry<String, String> e : OLD_C.entrySet()) if (game(e.getKey())) SIMPLE_OLD.computeIfAbsent(e.getKey().substring(e.getKey().lastIndexOf('/') + 1), x -> new ArrayList<>()).add(e.getValue());
            }
            List<String> o = SIMPLE_OLD.get(n.substring(n.lastIndexOf('/') + 1));
            if (o != null && o.size() == 1 && G7.containsKey(o.get(0))) c = o;
        }
        if (c == null || c.size() != 1 || n.contains("$") != c.get(0).contains("$")) return n;

        if (G8.isEmpty()) load_g8_table();
        ClassNode a = G8.get(n), b = G7.get(c.get(0));
        if (a != null && b != null && ((a.access ^ b.access) & Opcodes.ACC_INTERFACE) != 0) return n;
        return c.get(0);
    }

    Vt(Map<String, ClassNode> g7, Map<String, ClassNode> shim, String modid) {
        G7 = g7;
        SHIM = shim;
        this.g7 = g7;
        this.shim = shim;
        gen_class = GEN + "A_" + modid.replaceAll("[^A-Za-z0-9_]", "_");
        ours = modid.startsWith("openhouse");
        THEIRS.clear();
        own.putAll(PACK);
    }

    static final Map<String, ClassNode> PACK = new HashMap<>();

    static final Set<String> PACK_FLAT = new HashSet<>();

    static void scan(byte[] jar) throws IOException { scan(jar, false); }
    static void scan(byte[] jar, boolean nested) throws IOException {
        try (ZipInputStream z = new ZipInputStream(new ByteArrayInputStream(jar))) {
            for (ZipEntry e; (e = z.getNextEntry()) != null; ) {
                String n = e.getName();
                if (n.startsWith("META-INF/jars/") && n.endsWith(".jar")) { scan(z.readAllBytes(), true); continue; }
                if (!n.endsWith(".class") || n.startsWith("META-INF/")) continue;
                ClassNode c = new ClassNode();
                byte[] b = z.readAllBytes();
                new ClassReader(b).accept(c, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG);
                if (!game(c.name)) { PACK.put(c.name, c); supers(c, b); if (!nested) PACK_FLAT.add(c.name); }
            }
        }
    }

    static Map<String, ClassNode> load_all(String jars) throws IOException {
        Map<String, ClassNode> g = new HashMap<>();
        for (String j : jars.split(";")) for (Map.Entry<String, ClassNode> e : load(j).entrySet()) {
            ClassNode have = g.get(e.getKey()), c = e.getValue();
            if (have == null) { g.put(e.getKey(), c); continue; }
            Set<String> ms = new HashSet<>(), fs = new HashSet<>();
            for (MethodNode m : have.methods) ms.add(m.name + m.desc);
            for (FieldNode f : have.fields) fs.add(f.name + " " + f.desc);
            for (MethodNode m : c.methods) if (ms.add(m.name + m.desc)) have.methods.add(m);
            for (FieldNode f : c.fields) if (fs.add(f.name + " " + f.desc)) have.fields.add(f);
            if (c.interfaces != null) for (String i : c.interfaces) if (!have.interfaces.contains(i)) have.interfaces.add(i);
        }
        return g;
    }

    static Map<String, ClassNode> load(String jar) throws IOException {
        Map<String, ClassNode> m = new HashMap<>();
        if (jar.equals("-")) return m;
        try (ZipFile z = new ZipFile(jar)) {

            java.util.List<ZipEntry> es = new java.util.ArrayList<>();
            for (Enumeration<? extends ZipEntry> e = z.entries(); e.hasMoreElements(); ) {
                ZipEntry en = e.nextElement();
                if (en.getName().endsWith(".class")) es.add(en);
            }
            java.util.List<ClassNode> cs = es.parallelStream().map(en -> {
                ClassNode c = new ClassNode();
                try (java.io.InputStream in = z.getInputStream(en)) { new ClassReader(in.readAllBytes()).accept(c, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG); }
                catch (IOException x) { throw new java.io.UncheckedIOException(x); }
                return c;
            }).collect(java.util.stream.Collectors.toList());
            for (ClassNode c : cs) m.put(c.name, c);
        } catch (java.io.UncheckedIOException x) { throw x.getCause(); }
        return m;
    }

    static boolean game(String o) { return o.startsWith("net/minecraft/") || o.startsWith("com/mojang/") || LIBS.length > 0 && lib(o); }

    public static final String[] KNOWN_LIBS = { "turniplabs/halplibe/", "org/useless/dragonfly/" };

    public static final String[] LIB_IDS = { "halplibe" };

    public static final String[][] OWN_COPY = { { "org/useless/", "rube7/useless/", "dragonfly", "dragonfly" } };
    public static boolean own_copy(String n) { for (String[] o : OWN_COPY) if (n.startsWith(o[0])) return true; return false; }
    static String[] LIBS = new String[0];
    static boolean lib(String o) { for (String p : LIBS) if (o.startsWith(p)) return true; return false; }
    public static synchronized void libs(String[] l) { LIBS = l; }
    boolean known_class(String o) { return !game(o) || g7.containsKey(o) || shim.containsKey(o); }

    boolean same_desc(String have, String want, boolean shim_cls) {
        if (have.equals(want)) return true;
        return shim_cls && (BETA || !OLD_C.isEmpty()) && to_target(have).equals(want);
    }

    String found_in;
    MethodNode find(String owner, String name, String desc) {
        found_in = owner;
        if (name.equals("<init>")) {
            ClassNode c = g7.containsKey(owner) ? g7.get(owner) : shim.get(owner);
            if (c == null) return game(owner) ? null : OBJ_ANY;
            boolean sh = !g7.containsKey(owner);
            for (MethodNode m : c.methods) if (m.name.equals(name) && same_desc(m.desc, desc, sh)) return m;
            return null;
        }
        Deque<String> q = new ArrayDeque<>(Collections.singleton(owner));
        Set<String> seen = new HashSet<>();
        while (!q.isEmpty()) {
            String o = q.poll();
            if (!seen.add(o)) continue;
            ClassNode c = g7.containsKey(o) ? g7.get(o) : shim.get(o);
            if (c == null) {

                if (!game(o) && JDK_NAMES.contains(name) && !(game(owner) && !o.equals("java/lang/Enum") && ENUM_NAMES.contains(name))) return OBJ_ANY;
                if (jdk_has(o, name, desc)) return OBJ_ANY;
                continue;
            }
            boolean sh = !g7.containsKey(o);
            for (MethodNode m : c.methods) if (m.name.equals(name) && same_desc(m.desc, desc, sh)) { found_in = o; return m; }
            if (c.superName != null) q.add(c.superName);
            if (c.interfaces != null) q.addAll(c.interfaces);
        }
        return null;
    }
    static final MethodNode OBJ_ANY = new MethodNode();

    static boolean jdk_has(String owner, String name, String desc) {
        if (!owner.startsWith("java/")) return false;
        try {
            Class<?> k = Class.forName(owner.replace('/', '.'), false, null);
            for (Class<?> x = k; x != null; x = x.getSuperclass()) if (jdk_declares(x, name, desc)) return true;
            for (Class<?> i : k.getInterfaces()) if (jdk_declares(i, name, desc) || jdk_has(Type.getInternalName(i), name, desc)) return true;
        } catch (Throwable ignored) { }
        return false;
    }

    static boolean jdk_declares(Class<?> k, String name, String desc) {
        for (java.lang.reflect.Method m : k.getDeclaredMethods()) if (m.getName().equals(name) && Type.getMethodDescriptor(m).equals(desc)) return true;
        return false;
    }

    final Set<String> widen = new TreeSet<>();
    static String AW_NS = "official";

    boolean reach(int acc, String owner, boolean super_call) {
        if ((acc & Opcodes.ACC_PUBLIC) != 0) return true;
        if ((acc & Opcodes.ACC_PRIVATE) != 0) return cur_class != null && cur_class.equals(owner);
        if (cur_class != null && same_pkg(cur_class, owner)) return true;

        return (acc & Opcodes.ACC_PROTECTED) != 0 && super_call && caller_ancestors().contains(owner);
    }

    List<String> caller_ancestors() {
        String o = cur_class;
        Set<String> seen = new HashSet<>();
        while (o != null && own.containsKey(o) && seen.add(o)) o = own.get(o).superName;
        return o == null ? Collections.emptyList() : ancestors(o);
    }

    void open_method(MethodNode m, String owner, boolean super_call) {
        if (m == null || m == OBJ_ANY || !game(owner) || reach(m.access, owner, super_call)) return;
        widen.add("accessible method " + owner + " " + m.name + " " + m.desc);

        if ((m.access & (Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC)) == Opcodes.ACC_PRIVATE && !m.name.equals("<init>"))
            widen.add("extendable method " + owner + " " + m.name + " " + m.desc);
    }

    void open_field(FieldNode f, String owner, boolean put) {
        if (!game(owner)) return;
        if (!reach(f.access, owner, false)) widen.add("accessible field " + owner + " " + f.name + " " + f.desc);

        if (put && (f.access & Opcodes.ACC_FINAL) != 0 && (BACK || cur_class == null || !cur_class.equals(owner))) widen.add("mutable field " + owner + " " + f.name + " " + f.desc);
    }

    void write_widener(Map<String, byte[]> files) {
        if (!files.containsKey("fabric.mod.json")) return;
        String js = new String(files.get("fabric.mod.json"), StandardCharsets.UTF_8);
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"(accessWidener|classTweaker)\"\\s*:\\s*\"([^\"]+)\"").matcher(js);
        StringBuilder b;
        String path;
        if (m.find() && files.containsKey(m.group(2))) {
            path = m.group(2);
            String theirs = remap_widener(new String(files.get(path), StandardCharsets.UTF_8));

            theirs = theirs.replaceFirst("^(\\s*(?:accessWidener|classTweaker)\\s+v\\d+\\s+)\\S+", "$1" + java.util.regex.Matcher.quoteReplacement(AW_NS));
            b = new StringBuilder(theirs);
            if (b.length() > 0 && b.charAt(b.length() - 1) != '\n') b.append('\n');

            for (String l : theirs.split("\n")) {
                String[] t = l.trim().split("\\s+");
                if (t.length != 5 || !t[0].endsWith("accessible") || !t[1].equals("method")) continue;
                ClassNode k = g7.get(t[2]);
                if (k != null) for (MethodNode mm : k.methods)
                    if (mm.name.equals(t[3]) && mm.desc.equals(t[4]) && (mm.access & (Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC)) == Opcodes.ACC_PRIVATE)
                        widen.add("extendable method " + t[2] + " " + t[3] + " " + t[4]);
            }
        } else {
            if (widen.isEmpty()) return;
            path = "openhouse-v7.accesswidener";
            b = new StringBuilder("accessWidener v2 " + AW_NS + "\n");
            String key = "\"accessWidener\": \"" + path + "\"";

            java.util.regex.Matcher sv = java.util.regex.Pattern.compile("\"schemaVersion\"\\s*:\\s*\\d+\\s*,").matcher(js);
            js = m.find(0) ? js.substring(0, m.start()) + key + js.substring(m.end())
                    : sv.find() ? js.substring(0, sv.end()) + "\n  " + key + "," + js.substring(sv.end())
                    : js.replaceFirst("\\{", java.util.regex.Matcher.quoteReplacement("{\n  " + key + ","));
            files.put("fabric.mod.json", js.getBytes(StandardCharsets.UTF_8));
        }
        for (String l : widen) b.append(l).append('\n');
        files.put(path, b.toString().getBytes(StandardCharsets.UTF_8));
    }

    static String remap_widener(String s) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?:net/minecraft|com/mojang)/[A-Za-z0-9_/$]+").matcher(s);
        StringBuffer b = new StringBuffer();
        while (m.find()) m.appendReplacement(b, java.util.regex.Matcher.quoteReplacement(moved(m.group())));
        m.appendTail(b);
        return b.toString();
    }

    static final Map<String, String> RENAMES = new HashMap<>();

    static final Map<String, List<String>> NAMES7 = new HashMap<>();
    static Set<String> names7(String nm) {
        Set<String> out = new LinkedHashSet<>(Collections.singleton(nm));
        if (BACK) out.addAll(NAMES7.getOrDefault(nm, Collections.emptyList()));
        return out;
    }
    static {
        RENAMES.put("getBlockData", "getBlockMetadata");
        RENAMES.put("getBlockType", "getBlock");
        RENAMES.put("setBlockDataNotify", "setBlockMetadataWithNotify");
        RENAMES.put("setBlockData", "setBlockMetadata");
        RENAMES.put("getMovementPacketDelay", "getPacketDelay");

        String[][] bl = { { "onInteracted", "onBlockRightClicked" }, { "onRemoved", "onBlockRemoved" }, { "onPlacedByMob", "onBlockPlacedByMob" },
                { "onPlacedByWorld", "onBlockPlacedByWorld" }, { "onPlacedOnSide", "onBlockPlacedOnSide" }, { "onDestroyedByPlayer", "onBlockDestroyedByPlayer" },
                { "onDestroyedByExplosion", "onBlockDestroyedByExplosion" }, { "canPlaceOnSide", "canPlaceBlockOnSide" }, { "canPlaceAt", "canPlaceBlockAt" },
                { "onActivatorInteracted", "onActivatorInteract" }, { "onEntityWalkedOn", "onEntityWalking" }, { "onAttacked", "onBlockLeftClicked" },
                { "isEmittingSignal", "getSignal" }, { "isEmittingDirectSignal", "getDirectSignal" }, { "onEntityCollision", "onEntityCollidedWithBlock" },
                { "onHarvest", "harvestBlock" }, { "dropWithCause", "dropBlockWithCause" }, { "canStay", "canBlockStay" }, { "getPlacedData", "getPlacedBlockMetadata" },
                { "getStrength", "blockStrength" }, { "getBrightness", "getBlockBrightness" }, { "onNeighborChanged", "onNeighborBlockChange" },
                { "onUse", "onUseItem" }, { "onUseOnBlock", "onUseItemOnBlock" }, { "useOnEntity", "useItemOnEntity" }, { "beforeBlockDestroyed", "beforeDestroyBlock" } };
        for (String[] r : bl) RENAMES.put(r[0], r[1]);
        RENAMES.put("getBlockMaterial", "getBlockMaterial");

        RENAMES.put("handleMessage", "handleChat");

        RENAMES.put("getParticleTexture", "getBlockTextureFromSideAndMetadata");
        RENAMES.put("markBlockNeedsUpdate", "markBlockNeedsUpdate");
        RENAMES.put("getSavedLightValue", "getSavedLightValue");

        String[][] w = { { "setBlockType", "setBlock" }, { "setBlockTypeData", "setBlockAndMetadata" }, { "setBlockTypeDataNotify", "setBlockAndMetadataWithNotify" },
                { "setBlockTypeRaw", "setBlockRaw" }, { "setBlockTypeDataRaw", "setBlockAndMetadataRaw" }, { "canBlockIdBePlacedAt", "canBlockBePlacedAt" },
                { "canBlockSeeSky", "canBlockSeeTheSky" }, { "canLoadedBlockSeeSky", "canExistingBlockSeeTheSky" }, { "removeTileEntity", "removeBlockTileEntity" },
                { "hasSignal", "getSignal" }, { "isBlockBeingRainedOn", "canBlockBeRainedOn" } };
        for (String[] r : w) RENAMES.put(r[0], r[1]);
    }

    static String block_ids(String d) {
        int r = d.indexOf(')');
        String a = d.substring(0, r);
        return a.contains(BLOCK) ? a.replace(BLOCK, "I") + d.substring(r) : null;
    }
    static boolean wants_ids(String d8, String d7) {
        return d8.substring(0, d8.indexOf(')')).contains(BLOCK) && !d7.substring(0, d7.indexOf(')')).contains(BLOCK);
    }

    boolean has_jdk_iface(String cls, String iface) {
        Deque<String> q = new ArrayDeque<>(Collections.singleton(cls));
        Set<String> seen = new HashSet<>();
        while (!q.isEmpty()) {
            String c = q.poll();
            if (!seen.add(c)) continue;
            ClassNode n = g7.containsKey(c) ? g7.get(c) : shim.get(c);
            if (n == null) continue;
            if (n.interfaces != null) for (String i : n.interfaces) { if (i.equals(iface)) return true; if (game(i)) q.add(i); }
            if (n.superName != null && game(n.superName)) q.add(n.superName);
        }
        return false;
    }

    static final String CS = "java/lang/CharSequence";
    int text_fixed;
    boolean text_args(ClassNode c) {
        boolean any = false;
        for (MethodNode m : c.methods) {
            if (m.instructions == null || m.instructions.size() == 0) continue;
            boolean uses = false;
            for (AbstractInsnNode in : m.instructions) if (in instanceof MethodInsnNode && ((MethodInsnNode) in).desc.contains("L" + CS + ";") || in instanceof MethodInsnNode && ((MethodInsnNode) in).owner.equals(CS)) { uses = true; break; }
            if (!uses) continue;
            org.objectweb.asm.tree.analysis.Frame<org.objectweb.asm.tree.analysis.BasicValue>[] fr;
            try {
                fr = new org.objectweb.asm.tree.analysis.Analyzer<>(new Types(c)).analyze(c.name, m);
            } catch (Throwable e) { continue; }
            List<AbstractInsnNode> fix = new ArrayList<>();
            int idx = 0;
            for (AbstractInsnNode in : m.instructions.toArray()) {
                int at = idx++;
                if (!(in instanceof MethodInsnNode)) continue;
                MethodInsnNode x = (MethodInsnNode) in;
                org.objectweb.asm.tree.analysis.Frame<org.objectweb.asm.tree.analysis.BasicValue> f = fr[at];
                if (f == null || f.getStackSize() == 0) continue;
                Type[] args = Type.getArgumentTypes(x.desc);
                boolean last_text = args.length > 0 && args[args.length - 1].getSort() == Type.OBJECT && args[args.length - 1].getInternalName().equals(CS);
                boolean recv_text = args.length == 0 && x.owner.equals(CS) && x.getOpcode() == Opcodes.INVOKEINTERFACE;
                if (!last_text && !recv_text) continue;
                Type t = f.getStack(f.getStackSize() - 1).getType();
                if (t == null || t.getSort() != Type.OBJECT) continue;
                String have = t.getInternalName();
                if (!game(have) || has_jdk_iface(have, CS)) continue;
                fix.add(x);
            }
            for (AbstractInsnNode x : fix) {
                m.instructions.insertBefore(x, new MethodInsnNode(Opcodes.INVOKESTATIC, "java/lang/String", "valueOf", "(Ljava/lang/Object;)Ljava/lang/String;", false));
                text_fixed++;
                any = true;
            }
        }
        return any;
    }

    static String caught(List<String> have, Type[] h, int cb) {
        for (int q = cb + 1; q < h.length; q++) if (q - cb - 1 >= have.size() || !have.get(q - cb - 1).equals(h[q].getDescriptor())) return "captured #" + (q - cb - 1);
        return null;
    }

    List<String> made_too(ClassNode tc, MethodNode tm, int p, int first, TreeMap<Integer, String> at) {
        TreeMap<Integer, String> all = new TreeMap<>(at);
        try {
            org.objectweb.asm.tree.analysis.Frame<org.objectweb.asm.tree.analysis.BasicValue> f = new org.objectweb.asm.tree.analysis.Analyzer<>(new Types(tc)).analyze(tc.name, tm)[p];
            for (int i = first; f != null && i < f.getLocals(); i++) {
                Type t = f.getLocal(i).getType();
                if (all.containsKey(i) || t == null || t.getSort() == Type.VOID || t.getDescriptor().equals("Lnull;")) continue;
                all.put(i, t.getDescriptor());
            }
        } catch (Throwable e) { }
        return new ArrayList<>(all.values());
    }

    final class Types extends org.objectweb.asm.tree.analysis.SimpleVerifier {
        Types(ClassNode c) {
            super(Opcodes.ASM9, Type.getObjectType(c.name), c.superName == null ? null : Type.getObjectType(c.superName), ifaces(c), (c.access & Opcodes.ACC_INTERFACE) != 0);
        }
        ClassNode node(String n) { return g7.containsKey(n) ? g7.get(n) : shim.containsKey(n) ? shim.get(n) : G8.get(n); }
        @Override protected boolean isInterface(Type t) {
            ClassNode n = node(t.getInternalName());
            if (n != null) return (n.access & Opcodes.ACC_INTERFACE) != 0;
            try { return Class.forName(t.getClassName(), false, null).isInterface(); } catch (Throwable e) { return false; }
        }
        @Override protected Type getSuperClass(Type t) {
            ClassNode n = node(t.getInternalName());
            if (n != null) return n.superName == null ? null : Type.getObjectType(n.superName);
            try { Class<?> k = Class.forName(t.getClassName(), false, null).getSuperclass(); return k == null ? null : Type.getType(k); } catch (Throwable e) { return Type.getObjectType("java/lang/Object"); }
        }
        @Override protected boolean isAssignableFrom(Type t, Type u) {
            if (t.equals(u)) return true;
            if (t.getSort() != Type.OBJECT || u.getSort() != Type.OBJECT) return super.isAssignableFrom(t, u);
            String a = t.getInternalName(), b = u.getInternalName();
            if (a.equals("java/lang/Object")) return true;
            if (isInterface(t)) return true;
            for (Type k = u; k != null; k = getSuperClass(k)) if (k.getInternalName().equals(a)) return true;
            return false;
        }
    }
    static List<Type> ifaces(ClassNode c) { List<Type> l = new ArrayList<>(); if (c.interfaces != null) for (String i : c.interfaces) l.add(Type.getObjectType(i)); return l; }

    static boolean BETA = "173".equals(System.getProperty("copy"));
    static Map<String, List<String>> NEW_OF;
    static List<String> stand_in_names(String anc) {
        if (NEW_OF == null) {
            Map<String, List<String>> m = new HashMap<>();
            for (Map.Entry<String, String> e : OLD_C.entrySet()) m.computeIfAbsent(e.getValue(), k -> new ArrayList<>()).add(e.getKey());
            NEW_OF = m;
        }
        List<String> out = new ArrayList<>();
        out.add("openhouse/v7/S" + anc.substring(anc.lastIndexOf('/') + 1));
        for (String n : NEW_OF.getOrDefault(anc, Collections.emptyList())) {
            String s = "openhouse/v7/S" + n.substring(n.lastIndexOf('/') + 1);
            if (!out.contains(s)) out.add(s);
        }
        return out;
    }

    static String to_target(String d) {
        StringBuilder b = new StringBuilder();
        for (int k = 0; k < d.length(); ) {
            char ch = d.charAt(k);
            if (ch == 'L') { int e = d.indexOf(';', k); String n = d.substring(k + 1, e); b.append('L').append(game(n) ? moved(n) : n).append(';'); k = e + 1; }
            else { b.append(ch); k++; }
        }
        return b.toString();
    }

    List<String> ancestors(String o) {
        List<String> out = new ArrayList<>();
        Deque<String> q = new ArrayDeque<>(Collections.singleton(o));
        Set<String> seen = new HashSet<>();
        while (!q.isEmpty()) {
            String c = q.poll();
            if (!seen.add(c)) continue;
            out.add(c);
            ClassNode n = g7.containsKey(c) ? g7.get(c) : shim.get(c);
            if (n == null) continue;

            if (n.superName != null && (game(n.superName) || BACK && shim.containsKey(n.superName))) q.add(n.superName);
            if (n.interfaces != null) for (String i : n.interfaces) if (game(i)) q.add(i);
        }
        return out;
    }
    static final Set<String> ENUM_NAMES = new HashSet<>(Arrays.asList("ordinal", "name", "compareTo", "values", "valueOf", "getDeclaringClass", "describeConstable"));
    static final Set<String> JDK_NAMES = new HashSet<>(Arrays.asList("equals", "hashCode", "toString", "getClass", "clone", "notify",
            "notifyAll", "wait", "finalize", "ordinal", "name", "compareTo", "values", "valueOf", "getDeclaringClass", "<init>", "describeConstable"));

    MethodNode cur_m;
    String cur_class;
    ClassNode cur_node;
    static boolean same_pkg(String a, String b) { return a.substring(0, Math.max(0, a.lastIndexOf('/'))).equals(b.substring(0, Math.max(0, b.lastIndexOf('/')))); }

    FieldNode field_node(String owner, String name, String desc) {
        Deque<String> q = new ArrayDeque<>(Collections.singleton(owner));
        Set<String> seen = new HashSet<>();
        while (!q.isEmpty()) {
            String o = q.poll();
            if (!seen.add(o)) continue;
            ClassNode c = g7.containsKey(o) ? g7.get(o) : shim.get(o);
            if (c == null) continue;
            for (FieldNode f : c.fields) if (f.name.equals(name) && f.desc.equals(desc)) { field_in = o; return f; }
            if (c.superName != null) q.add(c.superName);
            if (c.interfaces != null) q.addAll(c.interfaces);
        }
        return null;
    }
    String field_in;

    boolean has_field(String owner, String name, String desc) {
        Deque<String> q = new ArrayDeque<>(Collections.singleton(owner));
        Set<String> seen = new HashSet<>();
        while (!q.isEmpty()) {
            String o = q.poll();
            if (!seen.add(o)) continue;
            ClassNode c = g7.containsKey(o) ? g7.get(o) : shim.get(o);
            if (c == null) continue;
            for (FieldNode f : c.fields) if (f.name.equals(name) && f.desc.equals(desc)) return true;
            if (c.superName != null) q.add(c.superName);
            if (c.interfaces != null) q.addAll(c.interfaces);
        }
        return false;
    }

    void translate(String in, String out) throws IOException {
        int dead0 = DEAD_HOOKS.size();
        Map<String, byte[]> files = new LinkedHashMap<>();
        try (ZipFile z = new ZipFile(in)) {
            for (Enumeration<? extends ZipEntry> e = z.entries(); e.hasMoreElements(); ) {
                ZipEntry en = e.nextElement();
                if (en.isDirectory()) continue;
                files.put(en.getName(), z.getInputStream(en).readAllBytes());
            }
        }
        Set<String> mixin_configs = new HashSet<>();
        if (files.containsKey("fabric.mod.json")) entrypoints(new String(files.get("fabric.mod.json"), StandardCharsets.UTF_8));
        if (files.containsKey("fabric.mod.json")) files.put("fabric.mod.json", mod_json(files.get("fabric.mod.json"), mixin_configs));
        for (String mc : mixin_configs) if (files.containsKey(mc)) files.put(mc, mixin_json(files.get(mc)));
        for (Map.Entry<String, byte[]> e : files.entrySet()) {
            if (!e.getKey().endsWith(".class")) continue;
            ClassNode c = new ClassNode();
            new ClassReader(e.getValue()).accept(c, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG);
            own.put(c.name, c);
            supers(c, e.getValue());
            if (game(c.name) && !G8.containsKey(c.name)) THEIRS.add(c.name);
        }
        if (BACK && !ours) { owed_owners(files); churn_scan(files); }
        for (Map.Entry<String, byte[]> e : files.entrySet()) {
            if (e.getKey().startsWith("META-INF/jars/") && e.getKey().endsWith(".jar")) {

                File ti = File.createTempFile("vtj", ".jar"), to = File.createTempFile("vtj", ".jar");
                java.nio.file.Files.write(ti.toPath(), e.getValue());

                Vt sub = new Vt(g7, shim, nested_id(ti, e.getKey()));
                sub.translate(ti.getPath(), to.getPath());
                nested.add(sub);
                e.setValue(java.nio.file.Files.readAllBytes(to.toPath()));
                ti.delete(); to.delete();
                continue;
            }
            if (!e.getKey().endsWith(".class")) continue;
            e.setValue(clazz(e.getValue()));
            if (!BACK && e.getKey().startsWith("turniplabs/halplibe/")) e.setValue(Hl5.old(e.getValue(), this));
        }
        if (!adapters.isEmpty() || !stubs.isEmpty() || !hold_fields.isEmpty()) files.put(gen_class + ".class", gen());
        for (Map.Entry<String, byte[]> e : op_classes.entrySet()) files.put(e.getKey() + ".class", e.getValue());
        for (Map.Entry<String, List<String>> e : born.entrySet()) for (String mc : mixin_configs) if (files.containsKey(mc)) files.put(mc, born_json(files.get(mc), e.getKey(), e.getValue()));
        write_widener(files);
        try { list_hooks(files, mixin_configs, dead0); } catch (RuntimeException ignored) { }
        try (ZipOutputStream z = new ZipOutputStream(new FileOutputStream(out))) {
            for (Map.Entry<String, byte[]> e : files.entrySet()) {
                if (e.getKey().startsWith("META-INF/") && (e.getKey().endsWith(".SF") || e.getKey().endsWith(".RSA") || e.getKey().endsWith(".DSA"))) continue;
                z.putNextEntry(new ZipEntry(e.getKey()));
                z.write(e.getValue());
                z.closeEntry();
            }
        }
    }

    public final List<String[]> hooks = new ArrayList<>();

    final Map<String, String> maybe = new HashMap<>();
    String cur_hook;

    void stubbed_hooks(ClassNode c) {
        Set<String> dud = new HashSet<>();
        for (MethodNode s : stubs.values()) dud.add(s.name);
        if (dud.isEmpty()) return;
        for (MethodNode m : c.methods) {
            if (m.instructions == null) continue;
            int n = 0;
            for (AbstractInsnNode in : m.instructions.toArray())
                if (in instanceof MethodInsnNode x && x.owner.equals(gen_class) && dud.contains(x.name)) n++;
            if (n > 0) maybe.putIfAbsent(c.name + "." + m.name, n == 1 ? "1 thing it uses isn't in this game" : n + " things it uses aren't in this game");
        }
    }
    static final String[] HOOK_ANNS = { "Lorg/spongepowered/asm/mixin/injection/", "Lcom/llamalad7/mixinextras/injector/",
            "Lorg/spongepowered/asm/mixin/Overwrite;", "Lorg/spongepowered/asm/mixin/gen/" };
    void list_hooks(Map<String, byte[]> files, Set<String> configs, int dead0) {
        List<String> dead = new ArrayList<>(DEAD_HOOKS.subList(Math.min(dead0, DEAD_HOOKS.size()), DEAD_HOOKS.size()));
        java.util.regex.Pattern arr = java.util.regex.Pattern.compile("\"(?:mixins|client|server)\"\\s*:\\s*\\[([^\\]]*)\\]"),
                str = java.util.regex.Pattern.compile("\"([^\"]+)\""), pk = java.util.regex.Pattern.compile("\"package\"\\s*:\\s*\"([^\"]+)\"");
        for (String cf : configs) {
            byte[] b = files.get(cf);
            if (b == null) continue;
            String js = new String(b, StandardCharsets.UTF_8);
            java.util.regex.Matcher pm = pk.matcher(js);
            String pkg = pm.find() ? pm.group(1).replace('.', '/') + "/" : "";
            java.util.regex.Matcher am = arr.matcher(js);
            while (am.find()) {
                java.util.regex.Matcher sm = str.matcher(am.group(1));
                while (sm.find()) {
                    String cn = pkg + sm.group(1).replace('.', '/');
                    byte[] cb = files.get(cn + ".class");
                    if (cb == null) continue;
                    ClassNode c = new ClassNode();
                    new ClassReader(cb).accept(c, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG);
                    String whole = null;
                    for (String d : dead) if (d.startsWith(cn + ": ")) { whole = d.substring(cn.length() + 2); break; }
                    String shown = cn.substring(cn.lastIndexOf('/') + 1), into = hooks_into(c);
                    for (MethodNode m : c.methods) {

                        if (!is_hook(m) && (whole != null || dead.stream().noneMatch(d -> d.startsWith(cn + "." + m.name + ": ") && !d.endsWith(": release does it itself"))
                                || c.methods.stream().anyMatch(q -> q.name.startsWith(m.name + "$") && q.name.length() == m.name.length() + 3 && is_hook(q)))) continue;
                        String why = whole;
                        if (why == null) for (String d : dead) if (d.startsWith(cn + "." + m.name + ": ")) { why = d.substring(cn.length() + m.name.length() + 3); break; }
                        hooks.add(new String[] { shown + "." + m.name, why, why == null ? maybe.get(cn + "." + m.name) : null, into });
                    }
                }
            }
        }
    }

    static String hooks_into(ClassNode c) {
        for (List<AnnotationNode> l : java.util.Arrays.asList(c.visibleAnnotations, c.invisibleAnnotations)) {
            if (l == null) continue;
            for (AnnotationNode a : l) {
                if (!a.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;") || a.values == null) continue;
                for (int i = 0; i + 1 < a.values.size(); i += 2)
                    if (a.values.get(i + 1) instanceof List<?> v && !v.isEmpty() && (a.values.get(i).equals("value") || a.values.get(i).equals("targets")))
                        return v.get(0) instanceof Type t ? t.getInternalName() : String.valueOf(v.get(0)).replace('.', '/');
            }
        }
        return "";
    }
    static boolean is_hook(MethodNode m) {
        for (List<AnnotationNode> l : java.util.Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) {
            if (l == null) continue;
            for (AnnotationNode a : l) for (String h : HOOK_ANNS) if (a.desc.startsWith(h)) return true;
        }
        return false;
    }

    final Set<String> entry = new HashSet<>();
    String real_id;
    void entrypoints(String js) {
        java.util.regex.Matcher idm = java.util.regex.Pattern.compile("\"id\"\s*:\s*\"([^\"]+)\"").matcher(js);
        if (idm.find()) real_id = idm.group(1);
        int at = js.indexOf("\"entrypoints\"");
        if (at < 0) return;
        int open = js.indexOf('{', at), depth = 0, end = -1;
        if (open < 0) return;
        for (int i = open; i < js.length(); i++) {
            if (js.charAt(i) == '{') depth++;
            else if (js.charAt(i) == '}' && --depth == 0) { end = i; break; }
        }
        if (end < 0) return;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"([A-Za-z_$][\\w$]*(?:\\.[A-Za-z_$][\\w$]*)+)(?:::[\\w$]+)?\"").matcher(js.substring(open, end));
        while (m.find()) entry.add(m.group(1).replace('.', '/'));

        String all = js.substring(open, end);
        java.util.regex.Matcher pm = java.util.regex.Pattern.compile("\"preLaunch\"\\s*:\\s*\\[([^\\]]*)\\]").matcher(all);
        if (!pm.find()) return;
        Set<String> rest = new HashSet<>();
        m = m.pattern().matcher(all.substring(0, pm.start()) + all.substring(pm.end()));
        while (m.find()) rest.add(m.group(1).replace('.', '/'));
        m = m.pattern().matcher(pm.group(1));
        while (m.find()) if (!rest.contains(m.group(1).replace('.', '/'))) too_early.add(m.group(1).replace('.', '/'));
    }
    final Set<String> too_early = new HashSet<>();

    static String nested_id(File jar, String path) {
        try (ZipFile z = new ZipFile(jar)) {
            ZipEntry e = z.getEntry("fabric.mod.json");
            if (e != null) {
                java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"id\"\\s*:\\s*\"([^\"]+)\"").matcher(new String(z.getInputStream(e).readAllBytes(), StandardCharsets.UTF_8));
                if (m.find()) return m.group(1);
            }
        } catch (IOException ignored) { }
        return path.replaceAll(".*/", "").replaceAll("\\.jar$", "");
    }

    byte[] mod_json(byte[] b, Set<String> configs) {
        String s = new String(b, StandardCharsets.UTF_8);
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"mixins\"\\s*:\\s*\\[([^\\]]*)\\]").matcher(s);
        if (m.find()) {
            java.util.regex.Matcher q = java.util.regex.Pattern.compile("\"([^\"]+\\.json)\"|\"config\"\\s*:\\s*\"([^\"]+)\"").matcher(m.group(1));
            while (q.find()) configs.add(q.group(1) != null ? q.group(1) : q.group(2));
        }

        s = s.replaceAll("(\"(?:minecraft|bta|fabricloader)\"\\s*:\\s*)(\"[^\"]*\"|\\[[^\\]]*\\])", "$1\"*\"");
        if (BACK) {
            for (String id : LIB_IDS) s = s.replaceAll("(\"" + id + "\"\\s*:\\s*)(\"[^\"]*\"|\\[[^\\]]*\\])", "$1\"*\"");
        }
        return s.getBytes(StandardCharsets.UTF_8);
    }

    byte[] mixin_json(byte[] b) {
        String s = new String(b, StandardCharsets.UTF_8);
        s = s.replaceAll("\"required\"\\s*:\\s*true", "\"required\": false");
        s = s.replaceAll("\"defaultRequire\"\\s*:\\s*\\d+", "\"defaultRequire\": 0");
        s = s.replaceAll("\"compatibilityLevel\"\\s*:\\s*\"JAVA_\\d+\"", "\"compatibilityLevel\": \"JAVA_17\"");
        return s.getBytes(StandardCharsets.UTF_8);
    }

    byte[] clazz(byte[] b) {
        ClassNode c = new ClassNode();
        Set<String> refs = new HashSet<>();

        new ClassReader(b).accept(new org.objectweb.asm.commons.ClassRemapper(c, new org.objectweb.asm.commons.Remapper() {
            @Override public String map(String n) {
                String r = shim.containsKey(n) ? n : moved(n);
                if (game(r)) refs.add(r);
                else if (r.indexOf('/') > 0) LIB_REFS.add(r.substring(0, r.lastIndexOf('/')));
                return r;
            }
        }), 0);
        boolean mixin = is_mixin(c);
        if (mixin && BACK) mixin_homes(c);
        boolean bucket_mx = mixin && BACK && bucket_mixin(c);
        if (mixin && BACK) mixin_drops(c);
        cur_class = c.name;
        cur_node = c;
        if (mixin) for (List<AnnotationNode> l : Arrays.asList(c.visibleAnnotations, c.invisibleAnnotations)) if (l != null) for (AnnotationNode a : l)
            if (a.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;") && a.values != null) for (int i = 0; i < a.values.size(); i += 2)
                if (a.values.get(i).equals("value") && a.values.get(i + 1) instanceof List && !((List<?>) a.values.get(i + 1)).isEmpty())
                    cur_class = ((Type) ((List<?>) a.values.get(i + 1)).get(0)).getInternalName();
        if (c.superName != null && game(c.superName) && !known_class(c.superName)) { stub(c.superName).methods.put("<init>()V", Opcodes.INVOKESPECIAL); unresolved.merge("class " + c.superName, 1, Integer::sum); }
        for (String it : c.interfaces) if (game(it) && !known_class(it)) { stub(it).itf = true; unresolved.merge("class " + it, 1, Integer::sum); }

        Set<String> listed = null;
        for (String r : refs) {
            if (!known_class(r)) {
                if (mixin) continue;
                if (listed == null) listed = only_listed(c);
                if (!listed.contains(r)) note_class(r, c.name);
                continue;
            }
            ClassNode k = g7.get(r);
            if (k != null && (k.access & Opcodes.ACC_PUBLIC) == 0 && !same_pkg(cur_class, r)) widen.add("accessible class " + r);
        }
        if (BACK && !ours) grown(c);
        if (!mixin) base_swap(c);
        if (!mixin && BACK) particle7(c);
        if (BACK) armour7(c);
        if (!mixin && BACK) worn_tick7(c);
        Map<MethodNode, Integer> base0 = new HashMap<>();
        for (MethodNode m : c.methods) base0.put(m, m.maxLocals);
        for (MethodNode m : c.methods) {
            if (m.instructions == null) continue;
            cur_hook = mixin ? c.name + "." + m.name : null;
            for (AbstractInsnNode in : m.instructions.toArray()) {
                if (in instanceof MethodInsnNode) call(m, (MethodInsnNode) in, c.name);
                else if (in instanceof FieldInsnNode) {
                    cast_after = null;
                    cur_m = m;
                    AbstractInsnNode r = field((FieldInsnNode) in, c.name);
                    if (r != null) m.instructions.set(in, r);
                    if (BACK && r instanceof MethodInsnNode g) same_as(m, g);
                    if (cast_after != null) m.instructions.insert(r != null ? r : in, new TypeInsnNode(Opcodes.CHECKCAST, cast_after));
                }
                else if (in instanceof TypeInsnNode) {
                    TypeInsnNode t = (TypeInsnNode) in;
                    if (BACK && bucket_is(m, t)) continue;
                    note_class(t.desc, c.name);

                    if (BACK && t.getOpcode() == Opcodes.CHECKCAST && shim.containsKey(t.desc)) {
                        boolean of7 = false;
                        for (MethodNode sm : shim.get(t.desc).methods) of7 |= sm.name.equals("of7") && (sm.access & Opcodes.ACC_STATIC) != 0 && Type.getArgumentTypes(sm.desc).length == 1;
                        if (of7) { m.instructions.set(t, new MethodInsnNode(Opcodes.INVOKESTATIC, t.desc, "of7", "(Ljava/lang/Object;)L" + t.desc + ";", false)); continue; }
                    }

                    if (t.getOpcode() == Opcodes.CHECKCAST && t.desc.startsWith("[L") && game(Type.getType(t.desc).getElementType().getInternalName())) {
                        InsnList il = new InsnList();
                        il.add(new LdcInsnNode(Type.getType(t.desc)));
                        il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Arr", "as", "(Ljava/lang/Object;Ljava/lang/Class;)Ljava/lang/Object;", false));
                        m.instructions.insertBefore(t, il);
                        m.maxStack += 1;
                    }
                }
                else if (in instanceof InvokeDynamicInsnNode) lambda((InvokeDynamicInsnNode) in);
            }
        }
        if (!BACK && shim.containsKey(GLR)) flush_first(c);
        cur_hook = null;
        if (mixin) stubbed_hooks(c);
        if (BACK) for (MethodNode m : c.methods) if (m.instructions != null && feature_wrap(m)) frames_needed = true;

        if (BACK) for (MethodNode m : c.methods) if (m.instructions != null && base0.containsKey(m)) Up.tidy(m, base0.get(m));
        c.methods.addAll(late);
        late.clear();
        if (bucket_mx) bucket_self(c);
        if (BACK && !mixin && real_id != null && entry.contains(c.name) && !too_early.contains(c.name)) namespace7(c);
        if (BACK && !fluent.isEmpty()) receiver_fix(c);
        if (BACK) fwd_bridges(c);
        bridges(c);
        if (!mixin) old_name_bridges(c);
        if (!mixin) { bridges2(c); if (!BACK) shaped_bridges(c); print_bridges(c); }
        if (!mixin && BACK) itf_bridges(c);
        if (!mixin) abstract_net(c);
        if (BACK) plain_new(c);
        boolean frames = frames_needed;
        frames_needed = false;
        frames |= text_args(c);
        if (BACK) frames |= take_turns(c, mixin);
        if (BACK && !ours) frames |= churn_turns(c);
        if (mixin) { soften(c); frames |= wrap(c); }
        else if (entry.contains(c.name)) frames |= wrap(c, true);
        ClassWriter w = frames ? new ClassWriter(ClassWriter.COMPUTE_FRAMES | ClassWriter.COMPUTE_MAXS) {

            @Override protected String getCommonSuperClass(String a, String b) { return common(a, b); }
        } : new ClassWriter(0);
        c.accept(w);
        return w.toByteArray();
    }

    void old_name_bridges(ClassNode c) {
        if (OLD_M.isEmpty()) return;
        String sup = c.superName;
        while (sup != null && own.containsKey(sup)) sup = own.get(sup).superName;
        if (sup == null || !game(sup) || !g7.containsKey(sup)) return;
        List<MethodNode> add = new ArrayList<>();
        for (MethodNode m : c.methods) {
            if ((m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE)) != 0 || m.name.startsWith("<") || hook_handler(m)) continue;
            if (find(sup, m.name, m.desc) != null) continue;
            String on = null;
            for (String anc : ancestors(sup)) { on = OLD_M.get(anc + " " + m.name + " " + m.desc); if (on != null) break; }
            if (on == null || find(sup, on, m.desc) == null) continue;
            boolean have = false;
            for (MethodNode e : c.methods) if (e.name.equals(on) && e.desc.equals(m.desc)) have = true;
            for (MethodNode e : add) if (e.name.equals(on) && e.desc.equals(m.desc)) have = true;
            if (have) continue;
            MethodNode b = new MethodNode(m.access & (Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED), on, m.desc, null, m.exceptions == null ? null : m.exceptions.toArray(new String[0]));
            b.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            int slot = 1;
            for (Type t : Type.getArgumentTypes(m.desc)) { b.instructions.add(new VarInsnNode(t.getOpcode(Opcodes.ILOAD), slot)); slot += t.getSize(); }
            b.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, c.name, m.name, m.desc, false));
            b.instructions.add(new InsnNode(Type.getReturnType(m.desc).getOpcode(Opcodes.IRETURN)));
            b.maxLocals = slot;
            b.maxStack = slot + 1;
            add.add(b);
            rewired++;
        }
        c.methods.addAll(add);
    }

    void bridges(ClassNode c) {
        String sup = c.superName;
        while (sup != null && own.containsKey(sup)) sup = own.get(sup).superName;
        if (sup == null || !game(sup) || !g7.containsKey(sup)) return;
        List<MethodNode> add = new ArrayList<>();
        for (MethodNode m : c.methods) {
            if ((m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE)) != 0 || m.name.startsWith("<")) continue;
            if (find(sup, m.name, m.desc) != null || hook_handler(m)) continue;
            Type[] mine = Type.getArgumentTypes(m.desc);
            for (String anc : ancestors(sup)) {
                ClassNode ac = g7.get(anc);
                if (ac == null) continue;
                for (MethodNode t : ac.methods) {
                    if (!t.name.equals(m.name) || (t.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE | Opcodes.ACC_FINAL)) != 0) continue;
                    if (!Type.getReturnType(t.desc).equals(Type.getReturnType(m.desc))) continue;
                    Type[] theirs = Type.getArgumentTypes(t.desc);
                    if (theirs.length == mine.length + 1) {
                        MethodNode b = fewer(c, m, t, mine, theirs, add);
                        if (b != null) { add.add(guarded(c, b)); rewired++; }
                        continue;
                    }
                    if (theirs.length != mine.length - 1) continue;
                    int drop = -1;
                    for (int d = 0; d < mine.length && drop < 0; d++) {
                        if (mine[d].getSort() != Type.OBJECT) continue;
                        boolean ok = true;
                        for (int i = 0, j = 0; i < mine.length && ok; i++) { if (i == d) continue; ok = mine[i].equals(theirs[j++]); }
                        if (ok) drop = d;
                    }
                    if (drop < 0) continue;
                    boolean have = false;
                    for (MethodNode e : c.methods) if (e.name.equals(t.name) && e.desc.equals(t.desc)) have = true;
                    for (MethodNode e : add) if (e.name.equals(t.name) && e.desc.equals(t.desc)) have = true;
                    if (have) continue;
                    MethodNode b = new MethodNode(Opcodes.ACC_PUBLIC, t.name, t.desc, null, null);
                    b.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    int slot = 1;
                    for (int i = 0, j = 0; i < mine.length; i++) {
                        if (i == drop) { own_field_or_null(b.instructions, c, sup, mine[i]); continue; }
                        b.instructions.add(new VarInsnNode(theirs[j].getOpcode(Opcodes.ILOAD), slot));
                        slot += theirs[j++].getSize();
                    }
                    b.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, c.name, m.name, m.desc, false));
                    b.instructions.add(new InsnNode(Type.getReturnType(t.desc).getOpcode(Opcodes.IRETURN)));
                    b.maxLocals = slot;
                    b.maxStack = slot + 2;
                    add.add(guarded(c, b));
                    rewired++;
                }
            }
        }
        c.methods.addAll(add);
    }

    void print_bridges(ClassNode c) {
        if (Print.g8().isEmpty() || GAME_JARS.isEmpty()) return;
        String sup = c.superName;
        while (sup != null && own.containsKey(sup)) sup = own.get(sup).superName;
        if (sup == null || !game(sup) || !g7.containsKey(sup)) return;
        List<MethodNode> add = new ArrayList<>();
        for (MethodNode m : new ArrayList<>(c.methods)) {
            if ((m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE | Opcodes.ACC_SYNTHETIC)) != 0 || m.name.startsWith("<") || hook_handler(m)) continue;
            if (find(sup, m.name, m.desc) != null) continue;
            Type[] mine = Type.getArgumentTypes(m.desc);
            Print p8 = print8(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, sup, m.name, m.desc, false), mine);
            if (p8 == null || p8.len < 6) continue;
            Object[] best = null;
            double b1 = 0, b2 = 0;
            Set<String> seen = new HashSet<>();
            for (String anc : ancestors(sup)) {
                if (!g7.containsKey(anc)) continue;
                ClassNode code = code7(anc);
                if (code == null) continue;
                for (MethodNode t : code.methods) {
                    if ((t.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE | Opcodes.ACC_FINAL | Opcodes.ACC_SYNTHETIC | Opcodes.ACC_BRIDGE)) != 0 || t.name.startsWith("<")) continue;
                    if (!t.desc.equals(m.desc) || t.name.equals(m.name) || !seen.add(t.name)) continue;
                    if (Fuzzy.opposites(m.name, t.name) || in_g8(anc, t.name, mine.length)) continue;
                    Print pt = Print.of(t);
                    double cs = Print.sim(p8, pt);
                    if (cs < 0.55) continue;
                    double ns = Fuzzy.name(m.name, t.name);
                    double s = 0.75 * cs + 0.25 * ns;
                    boolean weak = Math.min(p8.len, pt.len) < 12 && ns < 0.3;
                    if (s > b1) { b2 = b1; b1 = s; best = new Object[] { anc, t, cs, weak, ns }; } else if (s > b2) b2 = s;
                }
            }
            if (best == null || b1 < 0.62 || b1 - b2 < 0.10 || (Double) best[2] < 0.72 || (Boolean) best[3]) continue;
            MethodNode t = (MethodNode) best[1];
            boolean have = false;
            for (MethodNode e : c.methods) if (e.name.equals(t.name) && e.desc.equals(t.desc)) have = true;
            for (MethodNode e : add) if (e.name.equals(t.name) && e.desc.equals(t.desc)) have = true;
            if (have) continue;
            MethodNode b = new MethodNode(t.access & (Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED), t.name, t.desc, null, null);
            b.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            int slot = 1;
            for (Type a : mine) { b.instructions.add(new VarInsnNode(a.getOpcode(Opcodes.ILOAD), slot)); slot += a.getSize(); }
            b.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, c.name, m.name, m.desc, false));
            b.instructions.add(new InsnNode(Type.getReturnType(m.desc).getOpcode(Opcodes.IRETURN)));
            b.maxLocals = slot;
            b.maxStack = slot + 1;
            add.add(guarded(c, b));
            guess("override", c.name + "." + m.name + m.desc + String.format(Locale.ROOT, " [code %.2f, name %.2f]", (Double) best[2], (Double) best[4]), best[0] + "." + t.name + t.desc, b1);
            rewired++;
        }
        c.methods.addAll(add);
    }

    static final String GLR = "net/minecraft/client/render/renderer/GLRenderer";
    void own_field_or_null(InsnList il, ClassNode c, String sup, Type want) {

        String wn = want.getSort() == Type.OBJECT ? want.getInternalName() : "";
        if ((wn.equals("net/minecraft/client/render/tessellator/TessellatorGeneral") || wn.equals("net/minecraft/client/render/tessellator/TessellatorShader")) && shim.containsKey(GLR)) {
            il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, GLR, "getTessellator", "()Lnet/minecraft/client/render/tessellator/TessellatorShader;", false));
            return;
        }
        String from = is_mixin(c) && cur_class != null && g7.containsKey(cur_class) ? cur_class : sup;
        FieldNode one = null;
        String in = null;
        int n = 0;
        if (want.getSort() == Type.OBJECT)
            for (String o = from; o != null && g7.containsKey(o); o = g7.get(o).superName)
                for (FieldNode f : g7.get(o).fields)
                    if ((f.access & Opcodes.ACC_STATIC) == 0 && f.desc.startsWith("L") && sub_type(Type.getType(f.desc).getInternalName(), want.getInternalName())) { one = f; in = o; n++; }
        if (n != 1) {

            ClassNode k = BACK && want.getSort() == Type.OBJECT ? g7.get(wn) : null;
            MethodNode get = null;
            int gets = 0;
            if (k != null) for (MethodNode m : k.methods)
                if ((m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PUBLIC)) == (Opcodes.ACC_STATIC | Opcodes.ACC_PUBLIC) && m.name.startsWith("get") && m.desc.equals("()L" + wn + ";")) { get = m; gets++; }
            if (gets == 1) { il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, wn, get.name, get.desc, (k.access & Opcodes.ACC_INTERFACE) != 0)); return; }
            il.add(new InsnNode(Opcodes.ACONST_NULL));
            return;
        }
        open_field(one, in, false);
        il.add(new VarInsnNode(Opcodes.ALOAD, 0));
        il.add(new FieldInsnNode(Opcodes.GETFIELD, in, one.name, one.desc));
    }

    MethodNode guarded(ClassNode c, MethodNode b) {
        LabelNode s0 = new LabelNode(), s1 = new LabelNode(), h = new LabelNode();

        int was = Math.max(b.maxLocals, (Type.getArgumentsAndReturnSizes(b.desc) >> 2) + 1);
        b.maxLocals = was + 1;

        int cull = -1;
        if (BACK && b.name.equals("doRender") && c.superName != null && ancestors(c.superName).contains("net/minecraft/client/render/tileentity/TileEntityRenderer")) {
            cull = b.maxLocals++;
            for (AbstractInsnNode x : b.instructions.toArray()) if (x.getOpcode() >= Opcodes.IRETURN && x.getOpcode() <= Opcodes.RETURN) {
                b.instructions.insertBefore(x, new VarInsnNode(Opcodes.ILOAD, cull));
                b.instructions.insertBefore(x, new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Miss", "cull_back", "(Z)V", false));
            }
        }
        b.instructions.insert(s0);
        b.instructions.insert(new VarInsnNode(Opcodes.ISTORE, was));

        b.instructions.insert(BACK ? new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Miss", "enter", "()I", false) : new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Miss", "drawing", "()Z", false));
        if (cull >= 0) {
            b.instructions.insert(new VarInsnNode(Opcodes.ISTORE, cull));
            b.instructions.insert(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Miss", "cull_off", "()Z", false));
        }
        b.instructions.add(s1);
        b.instructions.add(h);
        b.instructions.add(new LdcInsnNode(c.name.substring(c.name.lastIndexOf('/') + 1) + "." + b.name + " (8.0 override)"));
        b.instructions.add(new VarInsnNode(Opcodes.ILOAD, was));
        b.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Miss", "caught", BACK ? "(Ljava/lang/Throwable;Ljava/lang/String;I)V" : "(Ljava/lang/Throwable;Ljava/lang/String;Z)V", false));
        if (cull >= 0) {
            b.instructions.add(new VarInsnNode(Opcodes.ILOAD, cull));
            b.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Miss", "cull_back", "(Z)V", false));
        }
        Type r = Type.getReturnType(b.desc);

        String so = super_with(c, b.name, b.desc);
        if (so != null && r.getSort() != Type.VOID) {
            b.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            int slot = 1;
            for (Type a : Type.getArgumentTypes(b.desc)) { b.instructions.add(new VarInsnNode(a.getOpcode(Opcodes.ILOAD), slot)); slot += a.getSize(); }
            b.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, so, b.name, b.desc, false));
        } else switch (r.getSort()) {
            case Type.VOID: break;
            case Type.LONG: b.instructions.add(new InsnNode(Opcodes.LCONST_0)); break;
            case Type.FLOAT: b.instructions.add(new InsnNode(Opcodes.FCONST_0)); break;
            case Type.DOUBLE: b.instructions.add(new InsnNode(Opcodes.DCONST_0)); break;
            case Type.OBJECT: case Type.ARRAY: b.instructions.add(new InsnNode(Opcodes.ACONST_NULL)); break;
            default: b.instructions.add(new InsnNode(Opcodes.ICONST_0));
        }
        b.instructions.add(new InsnNode(r.getOpcode(Opcodes.IRETURN)));
        b.tryCatchBlocks.add(new TryCatchBlockNode(s0, s1, h, "java/lang/Throwable"));
        b.maxStack = Math.max(b.maxStack, Type.getArgumentsAndReturnSizes(b.desc) + 4);
        frames_needed = true;
        return b;
    }

    String super_with(ClassNode c, String name, String desc) {
        String so = c.superName;
        if (is_mixin(c) && (so == null || !game(so)) && cur_class != null && g7.containsKey(cur_class)) so = g7.get(cur_class).superName;
        if (so == null) return null;
        String g = so;
        Set<String> seen = new HashSet<>();
        while (g != null && own.containsKey(g) && seen.add(g)) g = own.get(g).superName;
        if (g == null || !g7.containsKey(g)) return null;
        MethodNode m = find(g, name, desc);
        if (m == null || m == OBJ_ANY || (m.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE)) != 0) return null;
        ClassNode in = g7.get(found_in);
        if (in == null || (in.access & Opcodes.ACC_INTERFACE) != 0) return null;
        open_method(m, found_in, true);
        return so;
    }

    MethodNode fewer(ClassNode c, MethodNode m, MethodNode t, Type[] mine, Type[] theirs, List<MethodNode> add) {
        if (is_mixin(c)) return null;
        int drop = -1;
        for (int d = 0; d < theirs.length && drop < 0; d++) {
            if (theirs[d].getSort() != Type.OBJECT) continue;
            boolean ok = true;
            for (int i = 0, j = 0; i < theirs.length && ok; i++) { if (i == d) continue; ok = theirs[i].equals(mine[j++]); }
            if (ok) drop = d;
        }
        if (drop < 0) return null;
        for (MethodNode e : c.methods) if (e.name.equals(t.name) && e.desc.equals(t.desc)) return null;
        for (MethodNode e : add) if (e.name.equals(t.name) && e.desc.equals(t.desc)) return null;
        MethodNode b = new MethodNode(Opcodes.ACC_PUBLIC, t.name, t.desc, null, null);

        int at = 1;
        for (int i = 0; i < drop; i++) at += theirs[i].getSize();
        keep_dropped(b.instructions, c, theirs[drop], at);
        b.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        int slot = 1;
        for (int i = 0; i < theirs.length; i++) {
            if (i != drop) b.instructions.add(new VarInsnNode(theirs[i].getOpcode(Opcodes.ILOAD), slot));
            slot += theirs[i].getSize();
        }
        b.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, c.name, m.name, m.desc, false));
        b.instructions.add(new InsnNode(Type.getReturnType(t.desc).getOpcode(Opcodes.IRETURN)));
        b.maxLocals = slot;
        b.maxStack = slot + 2;
        return b;
    }

    void keep_dropped(InsnList il, ClassNode c, Type want, int slot) {
        if (want.getSort() != Type.OBJECT) return;
        if (want.getDescriptor().equals("Ljava/util/Random;")) {
            il.add(new VarInsnNode(Opcodes.ALOAD, slot));
            il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Miss", "rand_in", "(Ljava/util/Random;)V", false));
        }
        String sup = c.superName;
        while (sup != null && own.containsKey(sup)) sup = own.get(sup).superName;
        FieldNode one = null;
        String in = null;
        int n = 0;
        for (String o = sup; o != null && g7.containsKey(o); o = g7.get(o).superName)
            for (FieldNode f : g7.get(o).fields)
                if ((f.access & (Opcodes.ACC_STATIC | Opcodes.ACC_FINAL)) == 0 && f.desc.equals(want.getDescriptor())) { one = f; in = o; n++; }
        if (n != 1) return;
        open_field(one, in, true);
        il.add(new VarInsnNode(Opcodes.ALOAD, 0));
        il.add(new VarInsnNode(Opcodes.ALOAD, slot));
        il.add(new FieldInsnNode(Opcodes.PUTFIELD, in, one.name, one.desc));
    }

    static boolean hook_handler(MethodNode m) {
        for (List<AnnotationNode> l : Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) if (l != null)
            for (AnnotationNode a : l) if (a.desc.startsWith("Lorg/spongepowered/asm/mixin/injection/") || a.desc.startsWith("Lcom/llamalad7/mixinextras/injector/")) return true;

        if (shadow_of(m.visibleAnnotations, m.invisibleAnnotations) != null) return true;
        return m.desc.contains("Lorg/spongepowered/asm/mixin/injection/callback/");
    }

    static final String TESS8 = "Lnet/minecraft/client/render/tessellator/TessellatorGeneral;", TESS7 = "Lnet/minecraft/client/render/tessellator/Tessellator;",
            BLOCK = "Lnet/minecraft/core/block/Block;", NBT = "(Lcom/mojang/nbt/tags/CompoundTag;)V";

    static boolean shuffled(Type[] a, Type[] b) {
        if (a.length != b.length || Arrays.equals(a, b)) return false;
        List<Type> l = new ArrayList<>(Arrays.asList(a));
        for (Type t : b) if (!l.remove(t)) return false;
        return true;
    }
    void bridges2(ClassNode c) {
        String sup = c.superName;
        while (sup != null && own.containsKey(sup)) sup = own.get(sup).superName;
        if (sup == null || !game(sup) || !g7.containsKey(sup)) return;
        List<MethodNode> add = new ArrayList<>();
        for (MethodNode m : new ArrayList<>(c.methods)) {
            if ((m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE)) != 0 || m.name.startsWith("<")) continue;
            if (find(sup, m.name, m.desc) != null) continue;
            String n7 = RENAMES.getOrDefault(m.name, m.name);
            Type[] mine = Type.getArgumentTypes(m.desc);
            Type ret = Type.getReturnType(m.desc);
            for (String anc : ancestors(sup)) {
                ClassNode ac = g7.get(anc);
                if (ac == null) continue;
                for (MethodNode t : ac.methods) {
                    if (!t.name.equals(n7) || (t.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE | Opcodes.ACC_FINAL)) != 0) continue;

                    Type r7 = Type.getReturnType(t.desc);
                    boolean ret_ok = r7.equals(ret) || r7.getSort() == Type.OBJECT && ret.getSort() == Type.OBJECT && sub_type(ret.getInternalName(), r7.getInternalName());
                    if (!ret_ok && !(BACK && ret_fit(ret, r7) >= 0)) continue;
                    if (t.name.equals(m.name) && t.desc.equals(m.desc)) continue;
                    boolean have = false;
                    for (MethodNode e : c.methods) if (e.name.equals(t.name) && e.desc.equals(t.desc)) have = true;
                    for (MethodNode e : add) if (e.name.equals(t.name) && e.desc.equals(t.desc)) have = true;
                    if (have) continue;
                    MethodNode b = BACK ? unpack_bridge(c, sup, m, t, mine, Type.getArgumentTypes(t.desc)) : null;
                    if (b == null && !ret_ok) continue;

                    if (b == null) for (MethodNode e : c.methods) if (e.name.equals(m.name + "7") && e.desc.equals(t.desc)) b = convert_bridge(c, e, t, Type.getArgumentTypes(t.desc), Type.getArgumentTypes(t.desc));
                    if (b == null && !BACK && shuffled(mine, Type.getArgumentTypes(t.desc))) b = by_type(c, m, t, mine, Type.getArgumentTypes(t.desc));
                    if (b == null) b = convert_bridge(c, m, t, mine, Type.getArgumentTypes(t.desc));
                    if (b == null) b = by_type(c, m, t, mine, Type.getArgumentTypes(t.desc));
                    if (b != null) { add.add(guarded(c, b)); rewired++; }
                }
            }
        }

        if (!BACK && !own.containsKey(c.superName) && ancestors(sup).contains("net/minecraft/core/block/entity/TileEntity")) {
            for (String[] rw : new String[][] { { "readAdditionalData", "readFromNBT" }, { "writeAdditionalData", "writeToNBT" } }) {
                boolean mod_has = false, has7 = false;
                for (MethodNode e : c.methods) { if (e.name.equals(rw[0]) && e.desc.equals(NBT)) mod_has = true; if (e.name.equals(rw[1]) && e.desc.equals(NBT)) has7 = true; }
                if (!mod_has || has7) continue;
                MethodNode b = new MethodNode(Opcodes.ACC_PUBLIC, rw[1], NBT, null, null);
                b.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                b.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
                b.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, c.superName, rw[1], NBT, false));
                b.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                b.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
                b.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, c.name, rw[0], NBT, false));
                b.instructions.add(new InsnNode(Opcodes.RETURN));
                b.maxLocals = 2; b.maxStack = 2;
                add.add(b);
                rewired++;
            }
        }
        c.methods.addAll(add);
    }

    void back_swap(ClassNode c) {
        String sup = c.superName, b = swap_parent(c);
        if (b == null) return;
        for (MethodNode m : c.methods) if (m.instructions != null) for (AbstractInsnNode x : m.instructions)
            if (x instanceof MethodInsnNode mi && mi.getOpcode() == Opcodes.INVOKESPECIAL && mi.owner.equals(sup)) mi.owner = b;
        c.superName = b;
        rewired++;
    }

    static final String[][] WORLD_CTORS = { { "net/minecraft/core/world/biome/provider/BiomeProviderOverworld", "(JLnet/minecraft/core/world/type/WorldType;)V" } };
    boolean world_ctor(MethodNode in_m, MethodInsnNode x) {
        boolean hit = false;
        for (String[] r : WORLD_CTORS) hit |= r[0].equals(x.owner) && r[1].equals(x.desc);
        if (!hit || find(x.owner, "<init>", "(L" + WLD + ";)V") == null) return false;
        AbstractInsnNode wt = real_prev(x), w2 = real_prev(wt), seed = real_prev(w2), w1 = real_prev(seed);
        if (!(wt instanceof MethodInsnNode a && a.name.equals("getWorldType") && a.desc.equals("()Lnet/minecraft/core/world/type/WorldType;"))) return false;
        if (!(seed instanceof MethodInsnNode b && b.name.equals("getRandomSeed") && b.desc.equals("()J") && is_a(b.owner, WLD))) return false;

        if (!(w1 instanceof VarInsnNode v1 && w2 instanceof VarInsnNode v2 && v1.getOpcode() == Opcodes.ALOAD && v2.getOpcode() == Opcodes.ALOAD && v1.var == v2.var)) return false;
        in_m.instructions.remove(seed); in_m.instructions.remove(w2); in_m.instructions.remove(wt);
        x.desc = "(L" + WLD + ";)V";
        rewired++;
        return true;
    }

    boolean new_swap(MethodNode in_m, MethodInsnNode x) {
        ClassNode k = g7.get(x.owner);
        if (k == null || find(x.owner, "<init>", x.desc) != null && (k.access & Opcodes.ACC_ABSTRACT) == 0) return false;
        String b = "openhouse/v7/" + x.owner.substring(x.owner.lastIndexOf('/') + 1) + "7";
        ClassNode bc = shim.get(b);
        if (bc == null || (bc.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_INTERFACE)) != 0) return false;

        if (!x.owner.equals(bc.superName)) {
            AbstractInsnNode nx = x.getNext();
            while (nx != null && nx.getOpcode() < 0) nx = nx.getNext();
            Type rt = Type.getReturnType(in_m.desc);
            boolean ok = false;
            if (nx != null && nx.getOpcode() == Opcodes.ARETURN && rt.getSort() == Type.OBJECT) {
                String want = rt.getInternalName();
                ok = want.equals("java/lang/Object") || under_shim(b, want);
            }

            if (!ok && !names_it(in_m, x)) {
                ok = true;
                ClassNode up = g7.get(x.owner);
                for (String s = up == null ? null : up.superName; s != null && ok; ) {
                    ok = s.equals("java/lang/Object") || under_shim(b, s);
                    ClassNode kn = g7.get(s);
                    s = kn == null ? null : kn.superName;
                }
                if (up != null) for (String it : up.interfaces) ok &= under_shim(b, it);
            }
            if (!ok) return false;
        }
        boolean has = false;
        for (MethodNode m : bc.methods) has |= m.name.equals("<init>") && m.desc.equals(x.desc) && (m.access & Opcodes.ACC_PUBLIC) != 0;
        if (!has) return false;
        AbstractInsnNode[] nd = new_pair(in_m, x);
        if (nd == null || !(nd[0] instanceof TypeInsnNode)) return false;
        ((TypeInsnNode) nd[0]).desc = b;
        x.owner = b;
        rewired++;
        return true;
    }

    void plain_new(ClassNode c) {
        for (MethodNode m : c.methods) for (AbstractInsnNode in : m.instructions.toArray()) {
            if (!(in instanceof MethodInsnNode x) || x.getOpcode() != Opcodes.INVOKESPECIAL || !x.name.equals("<init>") || !left_empty(x.owner)) continue;
            AbstractInsnNode[] nd = new_pair(m, x);
            if (nd == null) continue;
            String k = plain_of(x.owner);
            ((TypeInsnNode) nd[0]).desc = k;
            x.owner = k;
            rewired++;
        }
    }

    boolean left_empty(String n) {
        ClassNode k = g7.get(n);
        if (k == null || !game(n) || (k.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_INTERFACE | Opcodes.ACC_PUBLIC)) != (Opcodes.ACC_ABSTRACT | Opcodes.ACC_PUBLIC)) return false;

        Map<String, Boolean> open = new HashMap<>();

        for (String a : ancestors(n)) if (g7.containsKey(a)) for (String i : g7.get(a).interfaces) if (!g7.containsKey(i) && !i.equals("java/io/Serializable") && !i.equals("java/lang/Cloneable")) return false;
        for (int pass = 0; pass < 3; pass++) for (String a : ancestors(n)) {
            ClassNode u = g7.get(a);
            if (u == null || ((u.access & Opcodes.ACC_INTERFACE) != 0) != (pass > 0)) continue;
            for (MethodNode m : u.methods) {
                boolean abs = (m.access & Opcodes.ACC_ABSTRACT) != 0;
                if ((m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE)) == 0 && (pass == 0 || abs == (pass == 2))) open.putIfAbsent(m.name + m.desc, abs);
            }
        }
        return !open.containsValue(true);
    }
    final Map<String, String> plain = new HashMap<>();
    String plain_of(String n) {
        String was = plain.get(n);
        if (was != null) return was;
        ClassNode k = new ClassNode();
        k.version = Opcodes.V17;
        k.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_SUPER;
        k.name = gen_class.replace(GEN + "A_", GEN + "P" + plain.size() + "_");
        k.superName = n;
        for (MethodNode t : g7.get(n).methods) {
            if (!t.name.equals("<init>") || (t.access & (Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED)) == 0) continue;
            MethodNode i = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", t.desc, null, null);
            i.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            int at = 1;
            for (Type a : Type.getArgumentTypes(t.desc)) { i.instructions.add(new VarInsnNode(a.getOpcode(Opcodes.ILOAD), at)); at += a.getSize(); }
            i.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, n, "<init>", t.desc, false));
            i.instructions.add(new InsnNode(Opcodes.RETURN));
            i.maxLocals = i.maxStack = at;
            k.methods.add(i);
        }
        ClassWriter w = new ClassWriter(0);
        k.accept(w);
        op_classes.put(k.name, w.toByteArray());
        own.put(k.name, k);
        plain.put(n, k.name);
        return k.name;
    }

    boolean under_shim(String b, String want) {
        for (String up = b; up != null; ) {
            if (up.equals(want)) return true;
            ClassNode kn = shim.containsKey(up) ? shim.get(up) : g7.get(up);
            if (kn == null) return false;
            for (String it : kn.interfaces) if (it.equals(want) || under_shim(it, want)) return true;
            up = kn.superName;
        }
        return false;
    }

    boolean names_it(MethodNode m, MethodInsnNode x) {
        String o = x.owner, d = "L" + o + ";";
        if (m.desc.contains(d)) return true;
        AbstractInsnNode[] nd = new_pair(m, x);
        for (AbstractInsnNode y : m.instructions) {
            if (y == x || nd != null && (y == nd[0])) continue;
            if (y instanceof MethodInsnNode mi && (mi.owner.equals(o) || mi.desc.contains(d))) return true;
            if (y instanceof FieldInsnNode fi && (fi.owner.equals(o) || fi.desc.contains(d))) return true;
            if (y instanceof TypeInsnNode ti && ti.desc.equals(o)) return true;
            if (y instanceof InvokeDynamicInsnNode di && di.desc.contains(d)) return true;
            if (y instanceof MultiANewArrayInsnNode ma && ma.desc.contains(d)) return true;
        }
        return false;
    }

    static final String WF = "net/minecraft/core/world/generate/feature/WorldFeature", WFI = "net/minecraft/core/world/generate/feature/WorldFeatureInterface";
    boolean not_a_feature(String x) {
        ClassNode k = g7.get(x);
        if (k == null || (k.access & (Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT)) != 0) return false;
        boolean itf = false;
        for (String o = x; o != null; ) {
            if (o.equals(WF)) return false;
            ClassNode n = g7.get(o);
            if (n == null) break;
            itf |= n.interfaces.contains(WFI);
            o = n.superName;
        }
        return itf;
    }
    boolean feature_wrap(MethodNode m) {
        boolean any = false;
        for (AbstractInsnNode x : m.instructions) if (x.getOpcode() == Opcodes.NEW && not_a_feature(((TypeInsnNode) x).desc)) { any = true; break; }
        if (!any) return false;

        int top_local = m.maxLocals;
        for (AbstractInsnNode x : m.instructions) {
            if (x instanceof VarInsnNode v) top_local = Math.max(top_local, v.var + (v.getOpcode() == Opcodes.LLOAD || v.getOpcode() == Opcodes.DLOAD || v.getOpcode() == Opcodes.LSTORE || v.getOpcode() == Opcodes.DSTORE ? 2 : 1));
            else if (x instanceof IincInsnNode v) top_local = Math.max(top_local, v.var + 1);
        }
        m.maxLocals = top_local;
        m.maxStack = Math.max(m.maxStack, 64);
        org.objectweb.asm.tree.analysis.Frame<org.objectweb.asm.tree.analysis.SourceValue>[] fr;
        try { fr = new org.objectweb.asm.tree.analysis.Analyzer<>(new org.objectweb.asm.tree.analysis.SourceInterpreter()).analyze("x", m); }
        catch (Exception e) { return false; }
        AbstractInsnNode[] xs = m.instructions.toArray();
        Set<AbstractInsnNode> want = new HashSet<>();
        String wfd = "L" + WF + ";";
        for (int i = 0; i < xs.length; i++) {
            org.objectweb.asm.tree.analysis.Frame<org.objectweb.asm.tree.analysis.SourceValue> f = fr[i];
            if (f == null) continue;
            AbstractInsnNode x = xs[i];
            int top = f.getStackSize() - 1;
            List<Integer> at = new ArrayList<>();
            if (x instanceof MethodInsnNode mi) {
                Type[] a = Type.getArgumentTypes(mi.desc);
                for (int k = 0; k < a.length; k++) if (a[k].getDescriptor().equals(wfd)) at.add(top - (a.length - 1 - k));
            } else if ((x.getOpcode() == Opcodes.PUTFIELD || x.getOpcode() == Opcodes.PUTSTATIC) && ((FieldInsnNode) x).desc.equals(wfd)) at.add(top);
            else if (x.getOpcode() == Opcodes.ARETURN && Type.getReturnType(m.desc).getDescriptor().equals(wfd)) at.add(top);

            for (int s : at) if (s >= 0) for (AbstractInsnNode src : f.getStack(s).insns) {
                if (src.getOpcode() == Opcodes.DUP) {
                    org.objectweb.asm.tree.analysis.Frame<org.objectweb.asm.tree.analysis.SourceValue> fd = fr[m.instructions.indexOf(src)];
                    if (fd == null || fd.getStackSize() == 0) continue;
                    Set<AbstractInsnNode> under = fd.getStack(fd.getStackSize() - 1).insns;
                    if (under.size() != 1) continue;
                    src = under.iterator().next();
                }
                if (src.getOpcode() == Opcodes.NEW && not_a_feature(((TypeInsnNode) src).desc)) want.add(src);
            }
        }
        if (want.isEmpty()) return false;
        boolean did = false;
        for (AbstractInsnNode x : xs) {
            if (!(x instanceof MethodInsnNode mi) || mi.getOpcode() != Opcodes.INVOKESPECIAL || !mi.name.equals("<init>") || !not_a_feature(mi.owner)) continue;
            AbstractInsnNode[] nd = new_dup(m, mi);
            if (nd == null || !want.contains(nd[0])) continue;
            m.instructions.insert(mi, new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Feature7", "wrap", "(L" + WFI + ";)" + wfd, false));
            rewired++;
            did = true;
        }
        return did;
    }

    static final Map<String, Set<String>> SUPERS = new java.util.concurrent.ConcurrentHashMap<>();
    static void supers(ClassNode c, byte[] b) {
        String sup = c.superName;
        if (sup == null || !game(sup)) { SUPERS.remove(c.name); return; }
        Set<String> ds = new LinkedHashSet<>();
        new ClassReader(b).accept(new org.objectweb.asm.ClassVisitor(Opcodes.ASM9) {
            @Override public org.objectweb.asm.MethodVisitor visitMethod(int acc, String n, String d, String s, String[] ex) {
                return !n.equals("<init>") ? null : new org.objectweb.asm.MethodVisitor(Opcodes.ASM9) {
                    @Override public void visitMethodInsn(int op, String o, String mn, String md, boolean itf) { if (op == Opcodes.INVOKESPECIAL && mn.equals(n) && o.equals(sup)) ds.add(md); }
                };
            }
        }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        SUPERS.put(c.name, ds);
    }

    String swap_parent(ClassNode c) {
        String sup = c.superName;
        if (!BACK || sup == null || !game(sup)) return null;
        if (!g7.containsKey(sup)) sup = moved(sup);
        if (!g7.containsKey(sup)) return null;
        String b = "openhouse/v7/" + sup.substring(sup.lastIndexOf('/') + 1) + "7";
        if (!shim.containsKey(b)) return null;

        for (FieldNode f : shim.get(b).fields) if (f.name.equals("ALWAYS")) return b;
        for (MethodNode m : c.methods) if (m.name.equals("<init>") && m.instructions != null) for (AbstractInsnNode x : m.instructions)
            if (x instanceof MethodInsnNode mi && mi.getOpcode() == Opcodes.INVOKESPECIAL && mi.name.equals("<init>") && mi.owner.equals(sup) && find(sup, "<init>", mi.desc) == null && find(b, "<init>", mi.desc) != null) return b;

        if (own.get(c.name) == c && !is_mixin(c)) for (String d : SUPERS.getOrDefault(c.name, Collections.emptySet())) if (find(sup, "<init>", to_target(d)) == null && find(b, "<init>", to_target(d)) != null) return b;
        return null;
    }

    static boolean draws8(ClassNode c) {
        if (!c.superName.equals("net/minecraft/client/render/block/model/BlockModelStandard")) return false;
        for (MethodNode m : c.methods) if (m.desc.startsWith("(Lnet/minecraft/client/render/tessellator/TessellatorGeneral;") && (m.name.equals("render") || m.name.equals("renderStandalone"))) return true;
        return false;
    }

    final Set<String> owed_owner = new HashSet<>();
    String grown_to(String owner, String desc) {
        if (game(owner) || owner.startsWith("turniplabs/") || !PACK.containsKey(owner) && !owed_file.contains(owner)) return null;
        ClassNode x = own.get(owner);
        if (x == null) return null;
        String pre = desc.substring(0, desc.lastIndexOf(')')), hit = null;
        for (MethodNode q : x.methods) {
            if (!q.name.equals("<init>")) continue;
            if (q.desc.equals(desc)) return null;
            if (!q.desc.startsWith(pre) || !q.desc.endsWith(")V")) continue;
            boolean objs = true;
            for (Type t : Type.getArgumentTypes("(" + q.desc.substring(pre.length()))) objs &= t.getSort() == Type.OBJECT;
            if (!objs) continue;
            if (hit != null) return null;
            hit = q.desc;
        }
        return hit;
    }
    final Set<String> owed_file = new HashSet<>();
    boolean kind_of(String n, String want) {
        Set<String> seen = new HashSet<>();
        Deque<String> q = new ArrayDeque<>(Collections.singleton(n));
        while (!q.isEmpty()) {
            String k = q.poll();
            if (k == null || !seen.add(k)) continue;
            if (k.equals(want)) return true;
            ClassNode c = own.containsKey(k) ? own.get(k) : g7.containsKey(k) ? g7.get(k) : shim.get(k);
            if (c == null) continue;
            q.add(c.superName);
            if (c.interfaces != null) q.addAll(c.interfaces);
        }
        return false;
    }

    void owed_owners(Map<String, byte[]> files) {
        owed_owner.clear(); owed_file.clear();
        for (String f : files.keySet()) if (f.endsWith(".class")) owed_file.add(f.substring(0, f.length() - 6));
        for (String n : owed_file) {
            ClassNode s = own.get(n);
            if (s == null || s.superName == null || owed_file.contains(s.superName) || !PACK.containsKey(s.superName) || game(s.superName)) continue;
            ClassNode full = new ClassNode();
            new ClassReader(files.get(n + ".class")).accept(full, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            for (MethodNode m : full.methods) {
                if (!m.name.equals("<init>")) continue;
                for (AbstractInsnNode in : m.instructions.toArray())
                    if (in instanceof MethodInsnNode mi && mi.name.equals("<init>") && mi.owner.equals(s.superName) && grown_to(mi.owner, mi.desc) != null) owed_owner.add(n);
            }
        }
        for (boolean more = !owed_owner.isEmpty(); more; ) {
            more = false;
            for (String n : owed_file) { ClassNode s = own.get(n); if (s != null && owed_owner.contains(s.superName)) more |= owed_owner.add(n); }
        }
    }
    void grown(ClassNode c) {
        for (MethodNode m : c.methods) {
            if (m.instructions == null) continue;
            boolean ctor = m.name.equals("<init>"), stat = (m.access & Opcodes.ACC_STATIC) != 0, made = !ctor;
            Map<String, Integer> news = new HashMap<>();
            for (AbstractInsnNode in : m.instructions.toArray()) {
                if (in.getOpcode() == Opcodes.NEW) { news.merge(((TypeInsnNode) in).desc, 1, Integer::sum); continue; }
                if (!(in instanceof MethodInsnNode mi) || in.getOpcode() != Opcodes.INVOKESPECIAL || !mi.name.equals("<init>")) continue;

                boolean up = news.getOrDefault(mi.owner, 0) == 0;
                if (up) { if (!ctor || made) continue; }
                else news.merge(mi.owner, -1, Integer::sum);
                String to = grown_to(mi.owner, mi.desc);
                if (to != null) {
                    Type[] all = Type.getArgumentTypes(to);
                    InsnList add = new InsnList();
                    for (int i = Type.getArgumentTypes(mi.desc).length; i < all.length; i++) {
                        String e = all[i].getInternalName();
                        if (!up && made && !stat && kind_of(c.name, e)) { add.add(new VarInsnNode(Opcodes.ALOAD, 0)); continue; }
                        add.add(new LdcInsnNode(all[i]));
                        add.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Miss", "owner", "(Ljava/lang/Class;)Ljava/lang/Object;", false));
                        add.add(new TypeInsnNode(Opcodes.CHECKCAST, e));
                    }
                    m.instructions.insertBefore(mi, add);
                    m.maxStack += all.length;
                    if (GROWN_SAID.add(mi.owner + mi.desc)) System.out.println("[vt] " + mi.owner + " is built with more these days: " + mi.desc + " -> " + to + " [from " + c.name + "]");
                    mi.desc = to;
                } else if (!up && made && !stat && owed_owner.contains(mi.owner)) {
                    m.instructions.insertBefore(mi, new VarInsnNode(Opcodes.ALOAD, 0));
                    m.instructions.insertBefore(mi, new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Miss", "owner_in", "(Ljava/lang/Object;)V", false));
                    InsnList after = new InsnList();
                    after.add(new InsnNode(Opcodes.ACONST_NULL));
                    after.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Miss", "owner_in", "(Ljava/lang/Object;)V", false));
                    m.instructions.insert(mi, after);
                    m.maxStack += 1;
                }
                if (up) made = true;
            }
        }
    }
    static final Set<String> GROWN_SAID = java.util.concurrent.ConcurrentHashMap.newKeySet();
    void base_swap(ClassNode c) {
        if (BACK) { back_swap(c); return; }

        if (c.superName == null || !game(c.superName) || !c.superName.contains("/world/type/") && !c.superName.endsWith("/dynamictexture/DynamicTexture") && !draws8(c)) return;
        String b = "openhouse/v7/" + c.superName.substring(c.superName.lastIndexOf('/') + 1) + "8";
        ClassNode bc = shim.get(b);
        if (bc == null || !c.superName.equals(bc.superName)) return;
        boolean hit = false;
        for (MethodNode m : c.methods) if (m.name.equals("<init>") && m.instructions != null) for (AbstractInsnNode x : m.instructions)
            if (x instanceof MethodInsnNode mi && mi.getOpcode() == Opcodes.INVOKESPECIAL && mi.name.equals("<init>") && mi.owner.equals(c.superName) && find(b, "<init>", mi.desc) != null) { mi.owner = b; hit = true; }

        if (hit) { c.superName = b; if (own.containsKey(c.name)) own.get(c.name).superName = b; rewired++; }
    }

    void flush_first(ClassNode c) {
        boolean gl = false;
        for (MethodNode m : c.methods) if (m.instructions != null) for (AbstractInsnNode x : m.instructions) gl |= x instanceof MethodInsnNode mi && mi.owner.equals(GLR);
        if (!gl) return;
        for (MethodNode m : c.methods) if (m.instructions != null) for (AbstractInsnNode x : m.instructions.toArray()) {
            if (!(x instanceof MethodInsnNode mi) || !mi.owner.startsWith("net/minecraft/client/") || !g7.containsKey(mi.owner) || !mi.name.startsWith("render") && !mi.name.startsWith("draw")) continue;
            if (x.getPrevious() instanceof MethodInsnNode was && was.owner.equals(GLR)) continue;
            m.instructions.insertBefore(x, new MethodInsnNode(Opcodes.INVOKESTATIC, GLR, "flush", "()V", false));
        }
    }

    void abstract_net(ClassNode c) {
        if ((c.access & Opcodes.ACC_INTERFACE) != 0 || c.superName == null) return;

        boolean deep = own.containsKey(c.superName);
        if (deep && !BACK) return;

        boolean game_itf = false;
        for (String i : c.interfaces) game_itf |= g7.containsKey(i);
        if (deep ? !game_itf : !g7.containsKey(c.superName) && !game_itf) return;
        Set<String> have = new HashSet<>();
        for (MethodNode m : c.methods) have.add(m.name + m.desc);
        String gsup = c.superName;

        Set<String> named = new HashSet<>();
        while (gsup != null && own.containsKey(gsup)) { for (MethodNode m : own.get(gsup).methods) named.add(m.name); gsup = own.get(gsup).superName; }
        List<String> chain = gsup == null ? new ArrayList<>() : ancestors(gsup);
        int game_n = deep ? chain.size() : 0;
        for (String i : c.interfaces) if (g7.containsKey(i)) chain.addAll(ancestors(i));
        for (String a : chain) {
            ClassNode k = g7.get(a);
            if (k == null || (k.access & Opcodes.ACC_INTERFACE) != 0) continue;
            for (MethodNode m : k.methods) if ((m.access & Opcodes.ACC_ABSTRACT) == 0 && (m.access & Opcodes.ACC_STATIC) == 0) have.add(m.name + m.desc);
        }
        for (int ci = game_n; ci < chain.size(); ci++) {
            String a = chain.get(ci);
            ClassNode k = g7.get(a);
            if (k == null) continue;
            for (MethodNode m : k.methods) {
                if ((m.access & Opcodes.ACC_ABSTRACT) == 0 || named.contains(m.name) || !have.add(m.name + m.desc)) continue;
                MethodNode d = new MethodNode(Opcodes.ACC_PUBLIC, m.name, m.desc, null, null);

                String[] im = impl_of(a, m);
                if (im != null) {
                    d.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    int slot = 1;
                    for (Type at : Type.getArgumentTypes(m.desc)) { d.instructions.add(new VarInsnNode(at.getOpcode(Opcodes.ILOAD), slot)); slot += at.getSize(); }
                    d.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, im[0], im[1], im[2], false));
                    Type r = Type.getReturnType(m.desc);
                    if (r.getSort() == Type.OBJECT && !Type.getReturnType(im[2]).equals(r)) d.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST, r.getInternalName()));
                    d.instructions.add(new InsnNode(r.getOpcode(Opcodes.IRETURN)));
                    d.maxStack = slot + 1;
                    d.maxLocals = slot;
                    c.methods.add(d);
                    rewired++;
                    continue;
                }

                String alt = null;
                for (Map.Entry<String, String> r : RENAMES.entrySet())
                    if (r.getValue().equals(m.name) && !r.getKey().equals(m.name)) for (MethodNode e : c.methods) if (e.name.equals(r.getKey()) && e.desc.equals(m.desc) && (e.access & Opcodes.ACC_STATIC) == 0) alt = e.name;
                if (alt != null) {
                    d.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    int slot = 1;
                    for (Type at : Type.getArgumentTypes(m.desc)) { d.instructions.add(new VarInsnNode(at.getOpcode(Opcodes.ILOAD), slot)); slot += at.getSize(); }
                    d.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, c.name, alt, m.desc, false));
                    d.instructions.add(new InsnNode(Type.getReturnType(m.desc).getOpcode(Opcodes.IRETURN)));
                    d.maxStack = slot + 1;
                    d.maxLocals = slot;
                    c.methods.add(d);
                    rewired++;
                    continue;
                }

                MethodNode more = BACK ? with_globals(c, m) : null;
                if (more != null) {
                    Type[] ma = Type.getArgumentTypes(m.desc), ea = Type.getArgumentTypes(more.desc);
                    d.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    int slot = 1, i = 0;
                    for (Type et : ea) {
                        if (i < ma.length && ma[i].equals(et)) { d.instructions.add(new VarInsnNode(et.getOpcode(Opcodes.ILOAD), slot)); slot += et.getSize(); i++; }
                        else global(d.instructions, et);
                    }
                    d.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, c.name, more.name, more.desc, false));
                    d.instructions.add(new InsnNode(Type.getReturnType(m.desc).getOpcode(Opcodes.IRETURN)));
                    d.maxStack = ea.length + 3;
                    d.maxLocals = slot;
                    c.methods.add(d);
                    rewired++;
                    continue;
                }
                miss(d, c.name + "." + m.name + " (7.3's, the mod has no such)");
                dflt(d, Type.getReturnType(m.desc));
                d.maxStack = 2;
                d.maxLocals = Type.getArgumentsAndReturnSizes(m.desc) >> 2;
                c.methods.add(d);
                stubbed++;
            }
        }
    }

    String[] impl_of(String owner, MethodNode m) {
        ClassNode sc = shim.get("openhouse/v7/S" + owner.substring(owner.lastIndexOf('/') + 1));
        if (sc == null) return null;
        String args = "(L" + owner + ";" + m.desc.substring(1, m.desc.indexOf(')') + 1);
        for (MethodNode s : sc.methods)
            if (s.name.equals("impl_" + m.name) && (s.access & Opcodes.ACC_STATIC) != 0 && s.desc.startsWith(args) && Type.getReturnType(s.desc).getSort() == Type.getReturnType(m.desc).getSort()) return new String[] { sc.name, s.name, s.desc };
        return null;
    }

    void itf_bridges(ClassNode c) {
        if ((c.access & Opcodes.ACC_INTERFACE) != 0) return;
        List<MethodNode> add = new ArrayList<>();
        for (String itf : c.interfaces) {
            if (!g7.containsKey(itf)) continue;
            for (String anc : ancestors(itf)) {
                ClassNode ac = g7.get(anc);
                if (ac == null) continue;
                for (MethodNode t : ac.methods) {
                    if ((t.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE | Opcodes.ACC_SYNTHETIC)) != 0 || t.name.startsWith("<")) continue;
                    boolean have = false;
                    for (MethodNode e : add) have |= e.name.equals(t.name) && e.desc.equals(t.desc);
                    for (ClassNode k = c; k != null && !have; k = k.superName == null ? null : own.get(k.superName))
                        for (MethodNode e : k.methods) have |= e.name.equals(t.name) && e.desc.equals(t.desc);
                    if (have) continue;
                    MethodNode b = null;
                    for (ClassNode k = c; k != null && b == null; k = k.superName == null ? null : own.get(k.superName))
                        for (MethodNode m : k.methods) {
                            if ((m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE)) != 0 || !m.name.equals(t.name)) continue;
                            b = unpack_bridge(c, itf, m, t, Type.getArgumentTypes(m.desc), Type.getArgumentTypes(t.desc));
                            if (b != null) break;
                        }
                    if (b != null) { add.add(guarded(c, b)); rewired++; }
                }
            }
        }
        c.methods.addAll(add);
    }

    final Set<MethodInsnNode> fluent = new HashSet<>();
    boolean was_a(String sub, String sup) {
        if (G8.isEmpty()) load_g8_table();
        Deque<String> q = new ArrayDeque<>(Collections.singleton(sub));
        Set<String> seen = new HashSet<>();
        while (!q.isEmpty()) {
            String o = q.poll();
            if (!seen.add(o)) continue;
            if (o.equals(sup)) return true;
            ClassNode k = G8.get(o);
            if (k == null) continue;
            if (k.superName != null) q.add(k.superName);
            if (k.interfaces != null) q.addAll(k.interfaces);
        }
        return false;
    }
    void receiver_fix(ClassNode c) {
        for (MethodNode m : c.methods) {
            if (m.instructions == null) continue;
            boolean any = false;
            for (AbstractInsnNode i : m.instructions) any |= fluent.contains(i);
            if (!any) continue;
            org.objectweb.asm.tree.analysis.Frame<org.objectweb.asm.tree.analysis.SourceValue>[] fr;
            try {
                m.maxStack += 4;
                fr = new org.objectweb.asm.tree.analysis.Analyzer<>(new org.objectweb.asm.tree.analysis.SourceInterpreter(Opcodes.ASM9) {

                    @Override public org.objectweb.asm.tree.analysis.SourceValue copyOperation(AbstractInsnNode insn, org.objectweb.asm.tree.analysis.SourceValue v) { return v; }
                }).analyze(c.name, m);
            } catch (Throwable e) { continue; }
            AbstractInsnNode[] code = m.instructions.toArray();
            for (int k = 0; k < code.length; k++) {
                if (!(code[k] instanceof MethodInsnNode) || fr[k] == null) continue;
                MethodInsnNode y = (MethodInsnNode) code[k];
                int op = y.getOpcode();
                if (op != Opcodes.INVOKEVIRTUAL && op != Opcodes.INVOKEINTERFACE) continue;
                int at = fr[k].getStackSize() - Type.getArgumentTypes(y.desc).length - 1;
                if (at < 0) continue;
                String now = null;
                boolean all = true;
                for (AbstractInsnNode src : fr[k].getStack(at).insns) {
                    if (!fluent.contains(src)) { all = false; break; }
                    String r = Type.getReturnType(((MethodInsnNode) src).desc).getInternalName();
                    if (now != null && !now.equals(r)) { all = false; break; }
                    now = r;
                }
                if (!all || now == null || is_a(now, y.owner)) continue;
                MethodNode t = find(now, y.name, y.desc);
                if (t != null && t != OBJ_ANY) {
                    open_method(t, found_in, false);
                    y.owner = now;
                } else {

                    String args = y.desc.substring(0, y.desc.indexOf(')') + 1);
                    MethodNode self = find(now, y.name, args + "L" + now + ";");
                    Type yr = Type.getReturnType(y.desc);
                    if (self == null || self == OBJ_ANY || yr.getSort() != Type.OBJECT || !was_a(now, yr.getInternalName())) {
                        unresolved.merge("method " + now + "." + y.name + y.desc + " (on what 8.x hands back there)", 1, Integer::sum);
                        continue;
                    }
                    open_method(self, found_in, false);
                    y.owner = now;
                    y.desc = args + "L" + now + ";";
                    fluent.add(y);
                }
                boolean itf = is_itf(now);
                y.setOpcode(itf ? Opcodes.INVOKEINTERFACE : Opcodes.INVOKEVIRTUAL);
                y.itf = itf;
                rewired++;
            }
        }
        fluent.clear();
    }

    boolean over_call(MethodInsnNode x) {
        if (x.name.startsWith("<") || x.getOpcode() == Opcodes.INVOKESPECIAL) return false;
        boolean stat = x.getOpcode() == Opcodes.INVOKESTATIC;
        for (String anc : stat ? Collections.singletonList(x.owner) : ancestors(x.owner)) {
            ClassNode sc = shim.get("openhouse/v7/S" + anc.substring(anc.lastIndexOf('/') + 1));
            if (sc == null) continue;
            String want = stat ? x.desc : "(L" + anc + ";" + x.desc.substring(1);
            for (MethodNode m : sc.methods) if (m.name.equals("over_" + x.name) && (m.desc.equals(want) || wider(m.desc, want)) && (m.access & Opcodes.ACC_STATIC) != 0) {
                x.setOpcode(Opcodes.INVOKESTATIC); x.owner = sc.name; x.name = m.name; x.desc = m.desc; x.itf = false;
                rewired++;
                return true;
            }
        }
        return false;
    }

    static boolean wider(String have, String want) {
        Type[] h = Type.getArgumentTypes(have), w = Type.getArgumentTypes(want);
        if (h.length != w.length || !Type.getReturnType(have).equals(Type.getReturnType(want))) return false;
        boolean any = false;
        for (int i = 0; i < h.length; i++) {
            if (h[i].equals(w[i])) continue;
            if (!h[i].getDescriptor().equals("Ljava/lang/Object;") || w[i].getSort() != Type.OBJECT) return false;
            any = true;
        }
        return any;
    }

    AbstractInsnNode over_field(FieldInsnNode x) {
        String go = x.owner;
        if (!game(go)) {
            go = own.containsKey(go) ? game_owner(go, x.name, x.desc, false) : null;
            if (go == null) return null;
        }
        int op = x.getOpcode();
        boolean stat = op == Opcodes.GETSTATIC || op == Opcodes.PUTSTATIC, put = op == Opcodes.PUTFIELD || op == Opcodes.PUTSTATIC;
        for (String anc : ancestors(go)) {
            ClassNode sc = shim.get("openhouse/v7/S" + anc.substring(anc.lastIndexOf('/') + 1));
            if (sc == null) continue;
            String name = (put ? "over_set_" : "over_get_") + x.name;
            String want = "(" + (stat ? "" : "L" + anc + ";") + (put ? x.desc + ")V" : ")" + x.desc);
            for (MethodNode m : sc.methods) if (m.name.equals(name) && m.desc.equals(want) && (m.access & Opcodes.ACC_STATIC) != 0) {
                rewired++;
                return new MethodInsnNode(Opcodes.INVOKESTATIC, sc.name, m.name, m.desc, false);
            }
        }
        return null;
    }

    void ctor_fallback(MethodNode in_m, MethodInsnNode x) {
        ClassNode k = g7.get(x.owner);
        if (k == null) return;
        Type[] want = Type.getArgumentTypes(x.desc);
        MethodNode best = null;
        int[] best_at = null;
        for (MethodNode t : k.methods) {
            if (!t.name.equals("<init>") || (t.access & Opcodes.ACC_PRIVATE) != 0) continue;
            Type[] have = Type.getArgumentTypes(t.desc);
            int[] at = new int[have.length];
            int i = 0, got = 0;
            for (int j = 0; j < have.length; j++) {
                at[j] = -1;
                for (int q = i; q < want.length; q++) if (arg_fit(want[q], have[j]) == 0) { at[j] = q; i = q + 1; got++; break; }
            }

            int miss = have.length - got, best_miss = best == null ? Integer.MAX_VALUE : Type.getArgumentTypes(best.desc).length - count(best_at);
            if (best == null || miss < best_miss || miss == best_miss && got > count(best_at)) { best = t; best_at = at; }
        }
        if (best == null) return;
        guess("constructor (nearest, parts of it made up)", x.owner + x.desc, best.desc, 0.0);
        ctor_emit(in_m, x, best, best_at, x.owner.substring(x.owner.lastIndexOf('/') + 1) + x.desc.replaceAll("L[^;]*/", "L") + " (a constructor this BTA hasn't got: its nearest one stood in)");
        stubbed++;
    }
    static int count(int[] at) { int n = 0; if (at != null) for (int v : at) if (v >= 0) n++; return n; }

    static final Set<String> NOW_GLOBAL = new HashSet<>(Arrays.asList("Lnet/minecraft/client/option/GameSettings;", "Lnet/minecraft/client/Minecraft;"));
    boolean ctor_subseq(MethodNode in_m, MethodInsnNode x) {
        ClassNode k = g7.get(x.owner);
        if (k == null || x.getOpcode() != Opcodes.INVOKESPECIAL) return false;
        Type[] want = Type.getArgumentTypes(x.desc);
        MethodNode best = null;
        int[] best_from = null;
        boolean tie = false;
        for (MethodNode t : k.methods) {
            if (!t.name.equals("<init>") || (t.access & Opcodes.ACC_PRIVATE) != 0) continue;
            Type[] have = Type.getArgumentTypes(t.desc);
            if (have.length == 0 || have.length >= want.length) continue;
            int[] lo = subseq(want, have, false), hi = subseq(want, have, true);
            if (lo == null || !Arrays.equals(lo, hi)) continue;

            boolean ok = true;
            for (int i = 0, j = 0; i < want.length && ok; i++) { if (j < lo.length && lo[j] == i) j++; else ok = NOW_GLOBAL.contains(want[i].getDescriptor()); }
            if (!ok) continue;
            int n = best == null ? -1 : Type.getArgumentTypes(best.desc).length;
            if (have.length > n) { best = t; best_from = lo; tie = false; }
            else if (have.length == n) tie = true;
        }
        if (best == null || tie) return false;
        guess("constructor (arguments it no longer takes left off)", x.owner + x.desc, best.desc, 1.0);
        ctor_emit(in_m, x, best, best_from, null);
        rewired++;
        return true;
    }

    int[] subseq(Type[] want, Type[] have, boolean from_end) {
        int[] from = new int[have.length];
        if (!from_end) {
            int i = 0;
            for (int j = 0; j < have.length; j++) {
                while (i < want.length && arg_fit(want[i], have[j]) < 0) i++;
                if (i >= want.length) return null;
                from[j] = i++;
            }
        } else {
            int i = want.length - 1;
            for (int j = have.length - 1; j >= 0; j--) {
                while (i >= 0 && arg_fit(want[i], have[j]) < 0) i--;
                if (i < 0) return null;
                from[j] = i--;
            }
        }
        return from;
    }

    void ctor_emit(MethodNode in_m, MethodInsnNode x, MethodNode to, int[] from, String say) {
        Type[] want = Type.getArgumentTypes(x.desc), have = Type.getArgumentTypes(to.desc);
        AbstractInsnNode[] nd = new_dup(in_m, x);
        int[] at = new int[want.length];
        if (nd != null) {
            open_method(to, x.owner, false);
            String key = "ctor:" + x.owner + x.desc + ">" + to.desc;
            MethodNode h = adapters.get(key);
            if (h == null) {
                h = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "c" + adapters.size() + "_new", x.desc.substring(0, x.desc.indexOf(')') + 1) + "L" + x.owner + ";", null, null);
                int slot = 0;
                for (int i = 0; i < want.length; i++) { at[i] = slot; slot += want[i].getSize(); }
                if (say != null) {
                    h.instructions.add(new LdcInsnNode(say));
                    h.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Miss", "once", "(Ljava/lang/String;)V", false));
                }
                h.instructions.add(new TypeInsnNode(Opcodes.NEW, x.owner));
                h.instructions.add(new InsnNode(Opcodes.DUP));
                for (int j = 0; j < have.length; j++) {
                    if (from[j] < 0) { if (!pick_fill(h.instructions, x.owner, "<init>", to.desc, j, from, at, want)) dflt_value(h.instructions, have[j]); continue; }
                    h.instructions.add(new VarInsnNode(want[from[j]].getOpcode(Opcodes.ILOAD), at[from[j]]));
                    convert(h.instructions, want[from[j]], have[j]);
                }
                h.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, x.owner, "<init>", to.desc, false));
                if (joins_options(x, to)) {
                    h.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/SGameSettings", "adopt", "(L" + OPTION + ";)L" + OPTION + ";", false));
                    h.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST, x.owner));
                }
                h.instructions.add(new InsnNode(Opcodes.ARETURN));
                h.maxLocals = slot;
                h.maxStack = slot * 2 + 8;
                adapters.put(key, h);
            }
            in_m.instructions.set(nd[0], new InsnNode(Opcodes.NOP));
            in_m.instructions.set(nd[1], new InsnNode(Opcodes.NOP));
            x.setOpcode(Opcodes.INVOKESTATIC); x.owner = gen_class; x.name = h.name; x.desc = h.desc; x.itf = false;
            return;
        }
        open_method(to, x.owner, true);
        int base = in_m.maxLocals, size = 0;
        for (int i = 0; i < want.length; i++) { at[i] = base + size; size += want[i].getSize(); }
        InsnList il = new InsnList();
        for (int i = want.length - 1; i >= 0; i--) il.add(new VarInsnNode(want[i].getOpcode(Opcodes.ISTORE), at[i]));
        if (say != null) {
            il.add(new LdcInsnNode(say));
            il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Miss", "once", "(Ljava/lang/String;)V", false));
        }
        for (int j = 0; j < have.length; j++) {
            if (from[j] < 0) { if (!pick_fill(il, x.owner, "<init>", to.desc, j, from, at, want)) dflt_value(il, have[j]); continue; }
            il.add(new VarInsnNode(want[from[j]].getOpcode(Opcodes.ILOAD), at[from[j]]));
            convert(il, want[from[j]], have[j]);
        }
        in_m.instructions.insertBefore(x, il);
        in_m.maxLocals += size;
        in_m.maxStack += 8;
        x.desc = to.desc;

        if (joins_options(x, to) && in_m.name.equals("<init>")) {
            InsnList after = new InsnList();
            after.add(new VarInsnNode(Opcodes.ALOAD, 0));
            after.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/SGameSettings", "adopt", "(L" + OPTION + ";)L" + OPTION + ";", false));
            after.add(new InsnNode(Opcodes.POP));
            in_m.instructions.insert(x, after);
        }
    }

    static final String OPTION = "net/minecraft/client/option/Option", GS = "Lnet/minecraft/client/option/GameSettings;";
    boolean joins_options(MethodInsnNode x, MethodNode to) {
        return BACK && x.desc.contains(GS) && !to.desc.contains(GS) && ancestors(x.owner).contains(OPTION);
    }

    static final class Fwd {
        MethodNode f;
        String g_name, g_desc;
        Object[][] src;
        boolean drops;
        boolean hook;
    }

    static final String F_ARG = "arg", F_PACK = "pack", F_CONST = "const", F_CONV = "conv";

    static final Map<String, String[]> INVERSE = new HashMap<>();
    static {
        INVERSE.put("net/minecraft/core/block/Blocks.getBlock(I)Lnet/minecraft/core/block/Block;", new String[] { "net/minecraft/core/block/Block", "id", "()I" });
    }
    static final Map<String, Map<String, Fwd>> FWD = new HashMap<>();
    static synchronized Map<String, Fwd> fwd_in(String cls) {
        Map<String, Fwd> got = FWD.get(cls);
        if (got != null) return got;
        got = new HashMap<>();
        ClassNode c = code7(cls);
        if (c != null) for (MethodNode m : c.methods) {
            if ((m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT | Opcodes.ACC_PRIVATE | Opcodes.ACC_SYNTHETIC | Opcodes.ACC_BRIDGE)) != 0 || m.name.startsWith("<")) continue;
            Fwd w = fwd_read(c, m);
            if (w == null && (m.access & Opcodes.ACC_FINAL) != 0) w = hook_read(c, m);
            if (w != null) got.put(m.name + m.desc, w);
        }
        FWD.put(cls, got);
        return got;
    }

    static Fwd fwd_read(ClassNode c, MethodNode m) {
        Type[] fa = Type.getArgumentTypes(m.desc);
        Map<Integer, Object[]> local = new HashMap<>();
        int slot = 1;
        for (int i = 0; i < fa.length; i++) { local.put(slot, new Object[] { F_ARG, i }); slot += fa[i].getSize(); }
        final Object[] THIS = { "this" }, RAW = { "new" };
        local.put(0, THIS);
        List<AbstractInsnNode> code = new ArrayList<>();
        for (AbstractInsnNode i : m.instructions) if (i.getOpcode() >= 0) code.add(i);
        Deque<Object[]> st = new ArrayDeque<>();
        MethodInsnNode g = null;
        Object[][] src = null;
        int k = 0;
        for (; k < code.size() && g == null; k++) {
            AbstractInsnNode i = code.get(k);
            int op = i.getOpcode();
            if (i instanceof VarInsnNode && op >= Opcodes.ILOAD && op <= Opcodes.ALOAD) {
                Object[] v = local.get(((VarInsnNode) i).var);
                if (v == null) return null;
                st.push(v);
            } else if (i instanceof VarInsnNode && op >= Opcodes.ISTORE && op <= Opcodes.ASTORE) {
                if (st.isEmpty()) return null;
                local.put(((VarInsnNode) i).var, st.pop());
            } else if (op == Opcodes.NEW) {

                if (k + 5 >= code.size() || code.get(k + 1).getOpcode() != Opcodes.DUP) return null;
                int first = -1;
                for (int q = 0; q < 3; q++) {
                    AbstractInsnNode l = code.get(k + 2 + q);
                    if (l.getOpcode() != Opcodes.ILOAD) return null;
                    Object[] a = local.get(((VarInsnNode) l).var);
                    if (a == null || a[0] != F_ARG || q > 0 && (Integer) a[1] != first + q) return null;
                    if (q == 0) first = (Integer) a[1];
                }
                AbstractInsnNode ini = code.get(k + 5);
                String t = ((TypeInsnNode) i).desc;
                if (!(ini instanceof MethodInsnNode) || !((MethodInsnNode) ini).owner.equals(t) || !((MethodInsnNode) ini).name.equals("<init>") || !((MethodInsnNode) ini).desc.equals("(III)V")) return null;
                st.push(new Object[] { F_PACK, first, t });
                k += 5;
            } else if (op >= Opcodes.ACONST_NULL && op <= Opcodes.LDC) {
                st.push(new Object[] { F_CONST, i });
            } else if (op == Opcodes.CHECKCAST) {
                if (st.isEmpty()) return null;
            } else if (op == Opcodes.GETSTATIC && ((FieldInsnNode) i).name.equals("$assertionsDisabled")) {
                while (k < code.size() && code.get(k).getOpcode() != Opcodes.ATHROW) k++;
                if (k == code.size()) return null;
            } else if (op == Opcodes.INVOKESTATIC) {
                MethodInsnNode x = (MethodInsnNode) i;
                if (Type.getArgumentTypes(x.desc).length != 1 || st.isEmpty()) return null;
                Object[] v = st.pop();

                if (x.owner.equals("java/util/Objects") && x.name.equals("requireNonNull")) { st.push(v); continue; }
                if (v[0] != F_ARG) return null;
                st.push(new Object[] { F_CONV, x, v });
            } else if (i instanceof MethodInsnNode && (op == Opcodes.INVOKEVIRTUAL || op == Opcodes.INVOKEINTERFACE)) {
                MethodInsnNode x = (MethodInsnNode) i;
                int n = Type.getArgumentTypes(x.desc).length;
                if (st.size() != n + 1 || !x.owner.equals(c.name)) return null;
                src = new Object[n][];
                for (int q = n - 1; q >= 0; q--) { src[q] = st.pop(); if (src[q] == THIS || src[q] == RAW) return null; }
                if (st.pop() != THIS) return null;
                g = x;
            } else return null;
        }
        if (g == null || g.name.equals(m.name) && g.desc.equals(m.desc)) return null;
        Type fr = Type.getReturnType(m.desc), gr = Type.getReturnType(g.desc);
        boolean drops = false;
        if (k < code.size() && (code.get(k).getOpcode() == Opcodes.POP || code.get(k).getOpcode() == Opcodes.POP2)) { drops = true; k++; }
        if (k != code.size() - 1 || code.get(k).getOpcode() != fr.getOpcode(Opcodes.IRETURN)) return null;
        if (drops ? fr.getSort() != Type.VOID : !fr.equals(gr)) return null;
        Fwd w = new Fwd();
        w.f = m; w.g_name = g.name; w.g_desc = g.desc; w.drops = drops; w.src = src;
        return w;
    }

    static Fwd hook_read(ClassNode c, MethodNode m) {
        if (Type.getReturnType(m.desc).getSort() != Type.VOID) return null;
        Type[] fa = Type.getArgumentTypes(m.desc);
        List<AbstractInsnNode> code = new ArrayList<>();
        for (AbstractInsnNode i : m.instructions) if (i.getOpcode() >= 0) code.add(i);
        int n = code.size(), at = n - 3 - fa.length;
        if (at < 1 || code.get(n - 1).getOpcode() != Opcodes.RETURN || !(code.get(n - 2) instanceof MethodInsnNode)) return null;
        MethodInsnNode h = (MethodInsnNode) code.get(n - 2);
        if (h.getOpcode() != Opcodes.INVOKEVIRTUAL || !h.owner.equals(c.name) || !h.desc.equals(m.desc) || h.name.equals(m.name)) return null;
        if (code.get(at).getOpcode() != Opcodes.ALOAD || ((VarInsnNode) code.get(at)).var != 0) return null;
        int slot = 1;
        Object[][] src = new Object[fa.length][];
        for (int i = 0; i < fa.length; i++) {
            AbstractInsnNode l = code.get(at + 1 + i);
            if (!(l instanceof VarInsnNode) || l.getOpcode() != fa[i].getOpcode(Opcodes.ILOAD) || ((VarInsnNode) l).var != slot) return null;
            src[i] = new Object[] { F_ARG, i };
            slot += fa[i].getSize();
        }
        Fwd w = new Fwd();
        w.f = m; w.g_name = h.name; w.g_desc = h.desc; w.src = src; w.hook = true;
        return w;
    }

    List<String> game_chain(ClassNode c) {
        String sup = c.superName;
        Set<String> seen = new HashSet<>();
        while (sup != null && own.containsKey(sup) && seen.add(sup)) sup = own.get(sup).superName;

        for (int q = 0; q < 20 && sup != null && game(sup) && !known_class(sup); q++) sup = parent(sup);
        List<String> chain = sup == null ? new ArrayList<>() : ancestors(sup);
        for (String i : c.interfaces) if (g7.containsKey(i)) for (String a : ancestors(i)) if (!chain.contains(a)) chain.add(a);

        String tg = is_mixin(c) ? mixin_target(c) : null;
        if (tg != null && g7.containsKey(tg)) for (String a : ancestors(tg)) if (!a.equals(tg) && !chain.contains(a)) chain.add(a);
        return chain;
    }
    Fwd fwd_of(List<String> chain, String name, String desc) {
        if (GAME_JARS.isEmpty()) return null;
        for (String a : chain) {
            ClassNode k = g7.get(a);
            if (k == null) continue;
            Fwd w = fwd_in(a).get(name + desc);
            if (w != null) return w;

            for (MethodNode e : k.methods) if (e.name.equals(name) && e.desc.equals(desc) && (e.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE | Opcodes.ACC_ABSTRACT)) == 0) return null;
        }
        return null;
    }
    boolean final_in(List<String> chain, String name, String desc) {
        for (String a : chain) {
            ClassNode k = g7.get(a);
            if (k != null) for (MethodNode e : k.methods) if (e.name.equals(name) && e.desc.equals(desc) && (e.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE)) == 0) return (e.access & Opcodes.ACC_FINAL) != 0;
        }
        return false;
    }

    static final String PARTICLE = "net/minecraft/client/render/particle/Particle", P7 = "openhouse/v7/Particle7",
            TESS = "Lnet/minecraft/client/render/tessellator/Tessellator;", TESSP = "Lnet/minecraft/client/render/tessellator/TessellatorParticle;",
            R7 = "(" + TESS + "FDDDFFFFF)V", R8 = "(" + TESSP + "F)V";

    void namespace7(ClassNode c) {
        MethodNode ci = null;
        for (MethodNode m : c.methods) if (m.name.equals("<clinit>")) ci = m;
        if (ci == null) {
            ci = new MethodNode(Opcodes.ACC_STATIC, "<clinit>", "()V", null, null);
            ci.instructions.add(new InsnNode(Opcodes.RETURN));
            ci.maxStack = 1;
            c.methods.add(ci);
        }
        InsnList il = new InsnList();
        il.add(new LdcInsnNode(real_id));
        il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Mods7", "namespace", "(Ljava/lang/String;)V", false));
        ci.instructions.insert(il);
        ci.maxStack = Math.max(ci.maxStack, 1);
        rewired++;

        for (MethodNode m : c.methods) {
            if (m.name.startsWith("<") || !m.desc.equals("()V") || (m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT)) != 0 || m.instructions == null || m.instructions.size() == 0) continue;
            m.instructions.insert(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Mods7", "aliases", "()V", false));
        }
    }

    static final String ITICK = "(Lnet/minecraft/core/item/ItemStack;Lnet/minecraft/core/world/World;Lnet/minecraft/core/entity/Entity;IZ)V";
    void worn_tick7(ClassNode c) {
        if (!is_a(c.name, "net/minecraft/core/item/Item")) return;
        for (MethodNode m : c.methods) {
            if (!m.name.equals("inventoryTick") || !m.desc.equals(ITICK) || (m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT)) != 0 || m.instructions == null || m.instructions.size() == 0) continue;
            InsnList il = new InsnList();
            LabelNode go = new LabelNode();
            il.add(new VarInsnNode(Opcodes.ILOAD, 4));
            il.add(new IntInsnNode(Opcodes.BIPUSH, 100));
            il.add(new JumpInsnNode(Opcodes.IF_ICMPLT, go));
            il.add(new InsnNode(Opcodes.RETURN));
            il.add(go);
            m.instructions.insert(il);
            for (AbstractInsnNode i : m.instructions.toArray()) if (i instanceof FrameNode) m.instructions.remove(i);
            m.maxStack = Math.max(m.maxStack, 2);
            frames_needed = true;
            rewired++;
        }
    }

    static final String CINV = "net/minecraft/core/player/inventory/container/ContainerInventory";
    void armour7(ClassNode c) {
        for (MethodNode m : c.methods) {
            if (m.instructions == null || m.instructions.size() == 0) continue;
            boolean any = false;
            for (AbstractInsnNode i : m.instructions)
                if (i.getOpcode() == Opcodes.GETFIELD && ((FieldInsnNode) i).owner.equals(CINV) && ((FieldInsnNode) i).name.equals("armorInventory")) { any = true; break; }
            if (!any) continue;
            org.objectweb.asm.tree.analysis.Frame<org.objectweb.asm.tree.analysis.SourceValue>[] fr;
            try {
                fr = new org.objectweb.asm.tree.analysis.Analyzer<>(new org.objectweb.asm.tree.analysis.SourceInterpreter(Opcodes.ASM9) {
                    @Override public org.objectweb.asm.tree.analysis.SourceValue copyOperation(AbstractInsnNode insn, org.objectweb.asm.tree.analysis.SourceValue v) { return v; }
                }).analyze(c.name, m);
            } catch (Throwable e) { continue; }

            MethodNode ov = c.superName != null && game(c.superName) ? find(c.superName, m.name, m.desc) : null;
            boolean games = hook_handler(m) || (ov != null && ov != OBJ_ANY);
            AbstractInsnNode[] code = m.instructions.toArray();
            int done = 0;
            for (int k = 0; k < code.length; k++) {
                int op = code[k].getOpcode();
                if ((op != Opcodes.AALOAD && op != Opcodes.AASTORE) || fr[k] == null) continue;
                int top = fr[k].getStackSize(), d = op == Opcodes.AALOAD ? 2 : 3;
                if (top < d) continue;
                org.objectweb.asm.tree.analysis.SourceValue arr = fr[k].getStack(top - d), idx = fr[k].getStack(top - d + 1);
                boolean armour = !arr.insns.isEmpty();
                for (AbstractInsnNode src : arr.insns)
                    armour &= src.getOpcode() == Opcodes.GETFIELD && ((FieldInsnNode) src).owner.equals(CINV) && ((FieldInsnNode) src).name.equals("armorInventory");
                if (!armour) continue;

                boolean ours = true;
                if (idx.insns.isEmpty()) ours = !games;
                for (AbstractInsnNode src : idx.insns) {
                    int so = src.getOpcode();
                    boolean konst = (so >= Opcodes.ICONST_M1 && so <= Opcodes.ICONST_5) || so == Opcodes.BIPUSH || so == Opcodes.SIPUSH;
                    if (!konst) { ours = false; break; }
                }
                if (!ours) continue;
                InsnList il = new InsnList();
                if (op == Opcodes.AALOAD) il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Armor7", "at", "(I)I", false));
                else {

                    int t = m.maxLocals++;
                    il.add(new VarInsnNode(Opcodes.ASTORE, t));
                    il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Armor7", "at", "(I)I", false));
                    il.add(new VarInsnNode(Opcodes.ALOAD, t));
                }
                m.instructions.insertBefore(code[k], il);
                done++;
            }
            if (done > 0) { m.maxStack += 1; rewired += done; }
        }
    }

    final List<MethodNode> late = new ArrayList<>();
    void particle7(ClassNode c) {
        if (!shim.containsKey(P7) || (c.access & Opcodes.ACC_INTERFACE) != 0) return;
        String sup = c.superName;
        Set<String> seen = new HashSet<>();
        while (sup != null && own.containsKey(sup) && seen.add(sup)) { String sw = swap_parent(own.get(sup)); sup = sw != null ? sw : own.get(sup).superName; }
        if (sup == null || sup.equals(PARTICLE) || !g7.containsKey(sup) || !ancestors(sup).contains(PARTICLE)) return;
        MethodNode tex = null, r7 = null;
        boolean r8 = false;
        for (MethodNode m : c.methods) {
            if ((m.access & Opcodes.ACC_STATIC) != 0) continue;
            if (m.name.equals("getParticleTexture") && m.desc.equals("()I")) tex = m;
            if (m.name.equals("render") && m.desc.equals(R7)) r7 = m;
            if (m.name.equals("render") && m.desc.equals(R8)) r8 = true;
        }
        if (tex != null) {
            tex.name = "getParticleTexture" + SEVEN;
            MethodNode g = new MethodNode(Opcodes.ACC_PUBLIC, "getParticleTexture", "()I", null, null);
            g.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            g.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, c.name, tex.name, "()I", false));
            g.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, P7, "pile", "(I)I", false));
            g.instructions.add(new InsnNode(Opcodes.IRETURN));
            g.maxLocals = 1; g.maxStack = 2;
            late.add(g);

            for (MethodNode m : c.methods) if (m.instructions != null) for (AbstractInsnNode in : m.instructions.toArray())
                if (in instanceof MethodInsnNode && in.getOpcode() != Opcodes.INVOKESPECIAL && ((MethodInsnNode) in).owner.equals(c.name) && ((MethodInsnNode) in).name.equals("getParticleTexture") && ((MethodInsnNode) in).desc.equals("()I") && m == tex) ((MethodInsnNode) in).name = tex.name;
            rewired++;
        }
        if (r7 != null && !r8) {
            MethodNode g = new MethodNode(Opcodes.ACC_PUBLIC, "render", R8, null, null);
            InsnList il = g.instructions;
            il.add(new VarInsnNode(Opcodes.ALOAD, 1));
            il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, P7, "begin", "(" + TESSP + ")" + TESS, false));
            il.add(new VarInsnNode(Opcodes.ASTORE, 3));
            il.add(new VarInsnNode(Opcodes.ALOAD, 0));
            il.add(new VarInsnNode(Opcodes.ALOAD, 3));
            il.add(new VarInsnNode(Opcodes.FLOAD, 2));
            for (int i = 0; i < 3; i++) il.add(new InsnNode(Opcodes.DCONST_0));
            il.add(new InsnNode(Opcodes.FCONST_1));
            il.add(new InsnNode(Opcodes.FCONST_1));
            for (int i = 0; i < 3; i++) il.add(new InsnNode(Opcodes.FCONST_0));
            il.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, c.name, "render", R7, false));
            il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, P7, "end", "()V", false));
            il.add(new InsnNode(Opcodes.RETURN));
            g.maxLocals = 4; g.maxStack = 16;
            late.add(g);
            rewired++;
        }
        for (MethodNode m : c.methods) if (m.instructions != null) for (AbstractInsnNode in : m.instructions.toArray()) {
            if (!(in instanceof MethodInsnNode) || in.getOpcode() != Opcodes.INVOKESPECIAL) continue;
            MethodInsnNode x = (MethodInsnNode) in;
            if (!x.name.equals("render") || !x.desc.equals(R7) || !g7.containsKey(x.owner) || !ancestors(x.owner).contains(PARTICLE)) continue;
            InsnList il = new InsnList();
            for (int i = 0; i < 5; i++) il.add(new InsnNode(Opcodes.POP));
            for (int i = 0; i < 3; i++) il.add(new InsnNode(Opcodes.POP2));
            il.add(new InsnNode(Opcodes.SWAP));
            il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, P7, "drawer", "(" + TESS + ")" + TESSP, false));
            il.add(new InsnNode(Opcodes.SWAP));
            m.instructions.insertBefore(x, il);
            x.desc = R8;
            rewired++;
        }
    }

    static final String SEVEN = "$7";

    boolean shim_takes(ClassNode k, String name, String desc) {
        Set<String> seen = new HashSet<>();
        for (ClassNode q = k; q != null && seen.add(q.name); q = q.superName == null ? null : own.get(q.superName)) {
            String sp = swap_parent(q);
            ClassNode sc = shim.get(sp != null ? sp : q.superName);
            if (sc == null) continue;
            for (MethodNode e : sc.methods) if (e.name.equals(name + SEVEN) && e.desc.equals(desc)) return true;
            return false;
        }
        return false;
    }

    String moved_name(ClassNode k, String name, String desc) {
        if (BACK && shim_takes(k, name, desc)) return name + SEVEN;
        List<String> chain = game_chain(k);
        if (!final_in(chain, name, desc)) return null;
        Fwd w = fwd_of(chain, name, desc);
        if (w != null && w.hook) {
            boolean has = false;
            for (MethodNode e : k.methods) has |= e.name.equals(w.g_name) && to_target(e.desc).equals(desc);
            if (!has) return w.g_name;
        }
        return name + SEVEN;
    }
    void fwd_bridges(ClassNode c) {
        if ((c.access & Opcodes.ACC_INTERFACE) != 0) return;
        List<String> chain = game_chain(c);
        List<MethodNode> add = new ArrayList<>();
        Map<MethodNode, String> to = new LinkedHashMap<>();
        for (MethodNode m : c.methods) {
            if ((m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE)) != 0 || m.name.startsWith("<") || hook_handler(m)) continue;
            String nn = moved_name(c, m.name, m.desc);
            if (nn != null) to.put(m, nn);
        }
        for (MethodNode m : new ArrayList<>(c.methods)) {
            if ((m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE)) != 0 || m.name.startsWith("<") || hook_handler(m)) continue;
            String old = m.name;
            Fwd w = fwd_of(chain, old, m.desc);
            if (to.containsKey(m)) { m.name = to.get(m); rewired++; }
            if (w == null) {

                if (to.containsKey(m) && !shim_takes(c, old, m.desc)) unresolved.merge("override " + c.name + "." + old + m.desc + " (final on this BTA)", 1, Integer::sum);
                continue;
            }
            if (w.hook) continue;
            boolean have = false;
            for (MethodNode e : c.methods) have |= e.name.equals(w.g_name) && e.desc.equals(w.g_desc);
            for (MethodNode e : add) have |= e.name.equals(w.g_name) && e.desc.equals(w.g_desc);
            if (have) continue;
            MethodNode b = fwd_back(c, m, w);
            if (b == null) { unresolved.merge("override " + c.name + "." + old + m.desc + " (8.x's " + w.g_name + " takes what it can't be handed back from)", 1, Integer::sum); continue; }
            add.add(is_mixin(c) ? b : guarded(c, b));
            rewired++;
        }
        c.methods.addAll(add);
    }

    MethodNode with_globals(ClassNode c, MethodNode m) {
        Type[] ma = Type.getArgumentTypes(m.desc);
        MethodNode hit = null;
        for (MethodNode e : c.methods) {
            if (!e.name.equals(m.name) || (e.access & Opcodes.ACC_STATIC) != 0 || e.desc.equals(m.desc) || !Type.getReturnType(e.desc).equals(Type.getReturnType(m.desc))) continue;
            Type[] ea = Type.getArgumentTypes(e.desc);
            int i = 0;
            boolean ok = ea.length > ma.length;
            for (Type et : ea) { if (i < ma.length && ma[i].equals(et)) i++; else ok &= NOW_GLOBAL.contains(et.getDescriptor()); }
            if (!ok || i != ma.length) continue;
            if (hit != null) return null;
            hit = e;
        }
        return hit;
    }

    static void global(InsnList il, Type t) {
        if (t.getDescriptor().equals("Lnet/minecraft/client/option/GameSettings;")) il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Settings7", "get", "()Lnet/minecraft/client/option/GameSettings;", false));
        else il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "net/minecraft/client/Minecraft", "getMinecraft", "()Lnet/minecraft/client/Minecraft;", false));
    }

    boolean fwd_args(InsnList il, Fwd w, Type[] fa, Type[] ga, int[] g_at) {
        for (int i = 0; i < fa.length; i++) {
            int from = -1, axis = -1;
            String[] inv = null;
            for (int j = 0; j < ga.length && from < 0; j++) {
                Object[] s = w.src[j];
                if (s[0] == F_ARG && (Integer) s[1] == i) from = j;
                else if (s[0] == F_PACK && i >= (Integer) s[1] && i < (Integer) s[1] + 3) { from = j; axis = i - (Integer) s[1]; }
                else if (s[0] == F_CONV && (Integer) ((Object[]) s[2])[1] == i) {
                    MethodInsnNode cv = (MethodInsnNode) s[1];
                    inv = INVERSE.get(cv.owner + "." + cv.name + cv.desc);
                    if (inv == null) return false;
                    from = j;
                }
            }
            if (from < 0) { if (NOW_GLOBAL.contains(fa[i].getDescriptor())) global(il, fa[i]); else dflt_value(il, fa[i]); continue; }
            il.add(new VarInsnNode(ga[from].getOpcode(Opcodes.ILOAD), g_at[from]));
            if (inv != null) {
                il.add(new MethodInsnNode(is_itf(inv[0]) ? Opcodes.INVOKEINTERFACE : Opcodes.INVOKEVIRTUAL, inv[0], inv[1], inv[2], is_itf(inv[0])));
            } else if (axis >= 0) {

                String t = ga[from].getInternalName(), n = axis == 0 ? "x" : axis == 1 ? "y" : "z";
                if (ga[from].getSort() != Type.OBJECT || find(t, n, "()I") == null) return false;
                il.add(new MethodInsnNode(is_itf(t) ? Opcodes.INVOKEINTERFACE : Opcodes.INVOKEVIRTUAL, t, n, "()I", is_itf(t)));
            } else if (!ga[from].equals(fa[i])) {

                if (arg_fit(ga[from], fa[i]) > 0) convert(il, ga[from], fa[i]);
                else if (fa[i].getSort() != Type.OBJECT && fa[i].getSort() != Type.ARRAY) return false;
                else il.add(new TypeInsnNode(Opcodes.CHECKCAST, fa[i].getInternalName()));
            }
        }
        return true;
    }

    Fwd align_fwd(Type[] mine, Type[] theirs) { return align_fwd(mine, theirs, null); }

    Fwd align_fwd(Type[] mine, Type[] theirs, MethodNode h) {
        Fwd w = align_fwd(mine, theirs, h, false);
        return w != null || h == null || !loose_ok ? w : align_fwd(mine, theirs, h, true);
    }

    boolean loose_ok = true;
    Fwd align_fwd(Type[] mine, Type[] theirs, MethodNode h, boolean loose) {
        Set<Integer> unused = h == null ? Collections.emptySet() : unused_args(h, mine.length);
        UNUSED.set(unused);
        LOOSE.set(loose);
        Object[][] l, r;
        try { l = align(mine, theirs, false); r = align(mine, theirs, true); } finally { UNUSED.remove(); LOOSE.remove(); }
        if (l == null || r == null || !Arrays.deepEquals(l, r)) return null;
        int used = 0;
        for (Object[] x : l) if (x[0] != F_CONST) used++;
        if (used == 0 && theirs.length > 0 && !loose) return null;
        Fwd w = new Fwd();
        w.src = l;
        return w;
    }

    Object[][] align(Type[] mine, Type[] theirs, boolean from_right) {
        Object[][] src = new Object[theirs.length][];
        for (int j = 0; j < theirs.length; j++) src[j] = new Object[] { F_CONST, null };
        if (!from_right) {
            int j = 0;
            for (int i = 0; i < mine.length; ) {
                int got = -1, n = 1;
                if (LOOSE.get() && UNUSED.get().contains(i)) { i++; continue; }
                for (int q = j; q < theirs.length && got < 0; q++) {
                    if (pos3(mine, i) && is_pos(theirs[q])) { got = q; n = 3; }
                    else if (arg_fit(theirs[q], mine[i]) >= 0) got = q;
                }
                if (got < 0) { if (NOW_GLOBAL.contains(mine[i].getDescriptor()) || UNUSED.get().contains(i)) { i++; continue; } return null; }
                src[got] = n == 3 ? new Object[] { F_PACK, i, theirs[got].getInternalName() } : new Object[] { F_ARG, i };
                j = got + 1;
                i += n;
            }
        } else {
            int j = theirs.length - 1;
            for (int i = mine.length - 1; i >= 0; ) {
                int got = -1, n = 1;
                if (LOOSE.get() && UNUSED.get().contains(i)) { i--; continue; }
                for (int q = j; q >= 0 && got < 0; q--) {
                    if (i >= 2 && pos3(mine, i - 2) && is_pos(theirs[q])) { got = q; n = 3; }
                    else if (arg_fit(theirs[q], mine[i]) >= 0) got = q;
                }
                if (got < 0) { if (NOW_GLOBAL.contains(mine[i].getDescriptor()) || UNUSED.get().contains(i)) { i--; continue; } return null; }
                src[got] = n == 3 ? new Object[] { F_PACK, i - 2, theirs[got].getInternalName() } : new Object[] { F_ARG, i };
                j = got - 1;
                i -= n;
            }
        }
        return src;
    }
    static final ThreadLocal<Set<Integer>> UNUSED = ThreadLocal.withInitial(Collections::emptySet);
    static final ThreadLocal<Boolean> LOOSE = ThreadLocal.withInitial(() -> false);

    static Set<Integer> unused_args(MethodNode h, int n) {
        Set<Integer> out = new HashSet<>();
        if (h.instructions == null) return out;
        Type[] a = Type.getArgumentTypes(h.desc);
        int slot = (h.access & Opcodes.ACC_STATIC) != 0 ? 0 : 1;
        Set<Integer> read = new HashSet<>();
        for (AbstractInsnNode x : h.instructions) if (x instanceof VarInsnNode v && v.getOpcode() >= Opcodes.ILOAD && v.getOpcode() <= Opcodes.ALOAD) read.add(v.var); else if (x instanceof IincInsnNode ii) read.add(ii.var);
        for (int i = 0; i < a.length && i < n; i++) { if (!read.contains(slot)) out.add(i); slot += a[i].getSize(); }
        return out;
    }
    static boolean pos3(Type[] a, int i) { return i + 2 < a.length && a[i].getSort() == Type.INT && a[i + 1].getSort() == Type.INT && a[i + 2].getSort() == Type.INT; }
    static boolean is_pos(Type t) { String d = t.getDescriptor(); return d.equals(POS) || d.equals(POSC); }

    Fwd fwd_to(String tgt, String nm, Type[] mine, Type[] theirs) {
        String a = Type.getMethodDescriptor(Type.VOID_TYPE, mine);
        a = nm + a.substring(0, a.indexOf(')') + 1);
        for (String anc : ancestors(tgt)) if (g7.containsKey(anc)) for (Map.Entry<String, Fwd> e : fwd_in(anc).entrySet()) {
            Fwd w = e.getValue();
            if (w.hook || !e.getKey().startsWith(a)) continue;
            if (theirs == null || Arrays.equals(Type.getArgumentTypes(w.g_desc), theirs)) return w;
        }
        return null;
    }
    static MethodInsnNode own_call(ClassNode c, MethodNode m) {
        boolean itf = (c.access & Opcodes.ACC_INTERFACE) != 0;
        return new MethodInsnNode(itf ? Opcodes.INVOKEINTERFACE : Opcodes.INVOKESPECIAL, c.name, m.name, m.desc, itf);
    }

    MethodNode fwd_back(ClassNode c, MethodNode m, Fwd w) {
        Type[] fa = Type.getArgumentTypes(m.desc), ga = Type.getArgumentTypes(w.g_desc);
        int[] g_at = new int[ga.length];
        int slot = 1;
        for (int j = 0; j < ga.length; j++) { g_at[j] = slot; slot += ga[j].getSize(); }
        InsnList il = new InsnList();
        il.add(new VarInsnNode(Opcodes.ALOAD, 0));
        if (!fwd_args(il, w, fa, ga, g_at)) return null;

        il.add(own_call(c, m));
        Type gr = Type.getReturnType(w.g_desc);

        if (w.drops) { if (gr.getSort() == Type.BOOLEAN) il.add(new InsnNode(Opcodes.ICONST_1)); else dflt_value(il, gr); }
        il.add(new InsnNode(gr.getOpcode(Opcodes.IRETURN)));
        MethodNode b = new MethodNode(Opcodes.ACC_PUBLIC, w.g_name, w.g_desc, null, null);
        b.instructions = il;
        b.maxLocals = slot;
        b.maxStack = slot + (Type.getArgumentsAndReturnSizes(m.desc) >> 2) + 4;
        return b;
    }
    static void dflt_value(InsnList il, Type t) {
        switch (t.getSort()) {
            case Type.VOID: break;
            case Type.LONG: il.add(new InsnNode(Opcodes.LCONST_0)); break;
            case Type.FLOAT: il.add(new InsnNode(Opcodes.FCONST_0)); break;
            case Type.DOUBLE: il.add(new InsnNode(Opcodes.DCONST_0)); break;
            case Type.OBJECT: case Type.ARRAY: il.add(new InsnNode(Opcodes.ACONST_NULL)); break;
            default: il.add(new InsnNode(Opcodes.ICONST_0));
        }
    }

    boolean own_moved(MethodInsnNode x) {
        if (GAME_JARS.isEmpty()) return false;
        String o = x.owner;
        Set<String> seen = new HashSet<>();
        while (o != null && own.containsKey(o) && seen.add(o)) {
            ClassNode k = own.get(o);
            for (MethodNode e : k.methods) {
                if (!e.name.equals(x.name) || !to_target(e.desc).equals(x.desc) || (e.access & Opcodes.ACC_STATIC) != 0) continue;
                String nn = moved_name(k, x.name, x.desc);
                if (nn == null || nn.equals(x.name)) return false;
                x.name = nn;
                rewired++;
                return true;
            }
            String sw = swap_parent(k);
            o = sw != null ? sw : k.superName;
        }
        return false;
    }

    boolean fwd_super(MethodNode in_m, MethodInsnNode x) {
        if (GAME_JARS.isEmpty()) return false;

        String o = x.owner;
        Set<String> seen = new HashSet<>();
        while (o != null && own.containsKey(o) && seen.add(o)) {
            ClassNode k = own.get(o);
            for (MethodNode e : k.methods) {
                if (!e.name.equals(x.name) || !to_target(e.desc).equals(x.desc) || (e.access & Opcodes.ACC_STATIC) != 0) continue;

                String nn = moved_name(k, x.name, x.desc);
                if (nn == null) return false;
                x.name = nn;
                rewired++;
                return true;
            }
            String sw = swap_parent(k);
            o = sw != null ? sw : k.superName;
        }

        if (o != null && shim.containsKey(o)) for (MethodNode e : shim.get(o).methods) if (e.name.equals(x.name + SEVEN) && e.desc.equals(x.desc)) { x.name = x.name + SEVEN; rewired++; return true; }

        while (BACK && o != null && Up.MADE.containsKey(o) && shim.containsKey(o) && !g7.containsKey(o)) {
            for (MethodNode e : shim.get(o).methods) if (e.name.equals(x.name) && e.desc.equals(x.desc)) return false;
            o = shim.get(o).superName;
        }

        String sh7 = BACK && o != null && shim.containsKey(o) && !g7.containsKey(o) && !Up.MADE.containsKey(o) ? o : null;
        for (int q = 0; q < 9 && sh7 != null && o != null && shim.containsKey(o) && !g7.containsKey(o); q++) o = shim.get(o).superName;
        if (o == null || !g7.containsKey(o)) return false;
        Fwd w = fwd_of(ancestors(o), x.name, x.desc);
        if (w == null) return false;
        if (sh7 != null) {
            boolean f = false, g = false;
            for (MethodNode e : shim.get(sh7).methods) { f |= e.name.equals(x.name) && e.desc.equals(x.desc); g |= e.name.equals(w.g_name) && e.desc.equals(w.g_desc); }

            if (f && (w.hook || !g)) return false;
        }
        Type[] fa = Type.getArgumentTypes(x.desc), ga = Type.getArgumentTypes(w.g_desc);
        if (w.hook) {

            InsnList il = new InsnList();
            for (int i = fa.length - 1; i >= 0; i--) il.add(new InsnNode(fa[i].getSize() == 2 ? Opcodes.POP2 : Opcodes.POP));
            il.add(new InsnNode(Opcodes.POP));
            in_m.instructions.insert(x, il);
            in_m.instructions.remove(x);
            rewired++;
            return true;
        }

        int base = in_m.maxLocals, size = 0;
        int[] at = new int[fa.length];
        for (int i = 0; i < fa.length; i++) { at[i] = base + size; size += fa[i].getSize(); }
        InsnList il = new InsnList();
        for (int i = fa.length - 1; i >= 0; i--) il.add(new VarInsnNode(fa[i].getOpcode(Opcodes.ISTORE), at[i]));
        for (int j = 0; j < ga.length; j++) {
            Object[] s = w.src[j];
            if (s[0] == F_ARG) il.add(new VarInsnNode(fa[(Integer) s[1]].getOpcode(Opcodes.ILOAD), at[(Integer) s[1]]));
            else if (s[0] == F_PACK) {
                il.add(new TypeInsnNode(Opcodes.NEW, (String) s[2]));
                il.add(new InsnNode(Opcodes.DUP));
                for (int q = 0; q < 3; q++) il.add(new VarInsnNode(Opcodes.ILOAD, at[(Integer) s[1] + q]));
                il.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, (String) s[2], "<init>", "(III)V", false));
            } else if (s[0] == F_CONV) {
                int a = (Integer) ((Object[]) s[2])[1];
                il.add(new VarInsnNode(fa[a].getOpcode(Opcodes.ILOAD), at[a]));
                il.add(((MethodInsnNode) s[1]).clone(new HashMap<>()));
            } else il.add(((AbstractInsnNode) s[1]).clone(new HashMap<>()));
        }
        in_m.instructions.insertBefore(x, il);
        if (w.drops) { Type gr = Type.getReturnType(w.g_desc); if (gr.getSort() != Type.VOID) in_m.instructions.insert(x, new InsnNode(gr.getSize() == 2 ? Opcodes.POP2 : Opcodes.POP)); }
        in_m.maxLocals += size;
        in_m.maxStack += 8;
        x.name = w.g_name;
        x.desc = w.g_desc;
        rewired++;
        return true;
    }

    int[] back_plan(Type[] mine, Type[] theirs, boolean into) {
        int[] plan = new int[theirs.length];
        int i = 0;
        for (int j = 0; j < theirs.length; j++) {
            String d = theirs[j].getDescriptor();
            if ((d.equals(POS) || d.equals(POSC)) && i + 2 < mine.length && mine[i].getSort() == Type.INT && mine[i + 1].getSort() == Type.INT && mine[i + 2].getSort() == Type.INT) { plan[j] = 3; i += 3; continue; }

            if ((d.equals(CPOS) || d.equals(CPOSC)) && i + 1 < mine.length && mine[i].getSort() == Type.INT && mine[i + 1].getSort() == Type.INT) { plan[j] = 2; i += 2; continue; }
            if (i >= mine.length || (into ? arg_fit(theirs[j], mine[i]) : arg_fit(mine[i], theirs[j])) < 0) return null;
            plan[j] = 1;
            i++;
        }
        return i == mine.length ? plan : null;
    }

    MethodNode unpack_bridge(ClassNode c, String sup, MethodNode m, MethodNode t, Type[] mine, Type[] theirs) {
        if (!t.name.equals(m.name) || !in_g8(sup, m.name, mine.length)) return null;
        int[] plan = back_plan(mine, theirs, true);

        if (plan == null) {
            boolean exact = false;
            for (String anc : ancestors(sup)) {
                ClassNode ac = g7.get(anc);
                if (ac != null) for (MethodNode o : ac.methods) exact |= o.name.equals(m.name) && o != t && back_plan(mine, Type.getArgumentTypes(o.desc), true) != null;
            }
            int keep = theirs.length;
            int[] head = null;
            while (!exact && head == null && --keep > 0) head = back_plan(mine, Arrays.copyOf(theirs, keep), true);

            if (head != null && in_g8(sup, m.name, mine.length + theirs.length - keep)) head = null;
            if (head != null) plan = Arrays.copyOf(head, theirs.length);
        }
        Type ret = Type.getReturnType(m.desc), r8 = Type.getReturnType(t.desc);
        if (plan == null || ret_fit(ret, r8) < 0) return null;
        InsnList il = new InsnList();
        il.add(new VarInsnNode(Opcodes.ALOAD, 0));
        int slot = 1, i = 0;

        InsnList pre = new InsnList(), post = new InsnList();
        int top = 1;
        for (Type a : theirs) top += a.getSize();
        for (int j = 0; j < theirs.length; j++) {
            if (plan[j] == 0 && theirs[j].getSort() < Type.ARRAY) {
                String hold = extra_hold(m.name, theirs.length - 1 - j, theirs[j]), d = theirs[j].getDescriptor();
                pre.add(new FieldInsnNode(Opcodes.GETSTATIC, gen_class, hold, d));
                pre.add(new VarInsnNode(theirs[j].getOpcode(Opcodes.ISTORE), top));
                pre.add(new VarInsnNode(theirs[j].getOpcode(Opcodes.ILOAD), slot));
                pre.add(new FieldInsnNode(Opcodes.PUTSTATIC, gen_class, hold, d));
                post.add(new VarInsnNode(theirs[j].getOpcode(Opcodes.ILOAD), top));
                post.add(new FieldInsnNode(Opcodes.PUTSTATIC, gen_class, hold, d));
                top += theirs[j].getSize();
            }
            if (plan[j] >= 2) {
                unpack_pos(il, slot, plan[j]);
                i += plan[j];
            } else if (plan[j] == 1) {
                il.add(new VarInsnNode(theirs[j].getOpcode(Opcodes.ILOAD), slot));
                convert(il, theirs[j], mine[i++]);
            }
            slot += theirs[j].getSize();
        }
        il.insert(pre);
        il.add(own_call(c, m));
        il.add(post);
        convert(il, ret, r8);
        il.add(new InsnNode(r8.getOpcode(Opcodes.IRETURN)));
        MethodNode b = new MethodNode(Opcodes.ACC_PUBLIC, t.name, t.desc, null, null);
        b.instructions = il;
        b.maxLocals = top;
        b.maxStack = slot + 8;
        return b;
    }

    static void unpack_pos(InsnList il, int slot, int n) {
        String itf = n == 3 ? "net/minecraft/core/world/pos/TilePosc" : "net/minecraft/core/world/pos/ChunkPosc";
        for (String axis : n == 3 ? new String[] { "x", "y", "z" } : new String[] { "x", "z" }) {
            il.add(new VarInsnNode(Opcodes.ALOAD, slot));
            il.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, itf, axis, "()I", true));
        }
    }

    int[] in_plan(Type[] mine, Type[] theirs, String owner, String name, MethodNode t) {
        int[] plan = back_plan(mine, theirs, true);
        if (plan != null || mine.length == 0) return plan;
        for (String anc : ancestors(owner)) {
            ClassNode ac = g7.get(anc);
            if (ac != null) for (MethodNode o : ac.methods) if (o.name.equals(name) && o != t && back_plan(mine, Type.getArgumentTypes(o.desc), true) != null) return null;
        }
        int keep = theirs.length;
        int[] head = null;
        while (head == null && --keep > 0) head = back_plan(mine, Arrays.copyOf(theirs, keep), true);
        if (head == null || in_g8(owner, name, mine.length + theirs.length - keep)) return null;
        return Arrays.copyOf(head, theirs.length);
    }

    String extra_hold(String name, int j, Type t) {
        String n = "x_" + name.replaceAll("[^A-Za-z0-9_]", "_") + "_" + j + "_" + t.getDescriptor();
        hold_fields.put(n, t.getDescriptor());
        return n;
    }

    void trail_fit(MethodInsnNode x, Type[] want, Type wr, boolean stat, Map<String, Object[]> fits) {
        if (!in_g8(x.owner, x.name, want.length)) return;
        Set<String> seen = new HashSet<>();
        for (String anc : ancestors(x.owner)) {
            ClassNode ac = g7.containsKey(anc) ? g7.get(anc) : shim.get(anc);
            if (ac == null) continue;
            for (MethodNode t : ac.methods) {
                if (!t.name.equals(x.name) || ((t.access & Opcodes.ACC_STATIC) != 0) != stat || (t.access & (Opcodes.ACC_SYNTHETIC | Opcodes.ACC_BRIDGE)) != 0 || !seen.add(t.desc)) continue;
                Type[] have = Type.getArgumentTypes(t.desc);
                if (ret_fit(Type.getReturnType(t.desc), wr) < 0) continue;
                int keep = have.length;
                int[] head = null;
                while (head == null && --keep > 0 && have[keep].getSort() < Type.ARRAY) head = back_plan(want, Arrays.copyOf(have, keep), false);

                if (head == null || in_g8(x.owner, x.name, want.length + have.length - keep)) continue;
                String key = t.desc.replace(POS, POSC);
                Object[] was = fits.get(key);
                if (was == null || t.desc.contains(POSC) && !((MethodNode) was[1]).desc.contains(POSC)) fits.put(key, new Object[] { anc, t, Arrays.copyOf(head, have.length) });
            }
        }

        if (fits.size() > 1 && !GAME_JARS.isEmpty()) {
            List<String> fw = new ArrayList<>();
            for (Map.Entry<String, Object[]> e : fits.entrySet()) { MethodNode t = (MethodNode) e.getValue()[1]; if (fwd_in((String) e.getValue()[0]).get(t.name + t.desc) != null) fw.add(e.getKey()); }
            if (fw.size() < fits.size()) for (String k : fw) fits.remove(k);
        }
        if (fits.size() > 1) {
            List<String> ints = new ArrayList<>();
            for (String k : fits.keySet()) for (String o : fits.keySet()) if (!o.equals(k) && o.contains(POSC) && o.replace(POSC, "III").equals(k)) ints.add(k);
            for (String k : ints) fits.remove(k);
        }
        if (fits.size() == 1) { Object[] w = fits.values().iterator().next(); guess("more arguments", x.owner + "." + x.name + x.desc, w[0] + "." + ((MethodNode) w[1]).name + ((MethodNode) w[1]).desc, 1.0); }
    }

    boolean pack_call(MethodNode in_m, MethodInsnNode x) {

        boolean init = x.name.equals("<init>");
        if (x.name.startsWith("<") && !init) return false;
        boolean stat = x.getOpcode() == Opcodes.INVOKESTATIC, special = x.getOpcode() == Opcodes.INVOKESPECIAL;
        Type[] want = Type.getArgumentTypes(x.desc);
        Type wr = Type.getReturnType(x.desc);
        Map<String, Object[]> fits = new LinkedHashMap<>();
        Set<String> seen = new HashSet<>();
        for (String anc : init ? Collections.singletonList(x.owner) : ancestors(x.owner)) {
            ClassNode ac = g7.containsKey(anc) ? g7.get(anc) : shim.get(anc);
            if (ac == null) continue;
            for (MethodNode t : ac.methods) {
                if (!t.name.equals(x.name) || ((t.access & Opcodes.ACC_STATIC) != 0) != stat || (t.access & (Opcodes.ACC_SYNTHETIC | Opcodes.ACC_BRIDGE)) != 0 || !seen.add(t.desc)) continue;
                Type[] have = Type.getArgumentTypes(t.desc);
                int[] plan = back_plan(want, have, false);
                if (plan == null || ret_fit(Type.getReturnType(t.desc), wr) < 0) continue;
                String key = t.desc.replace(POS, POSC);
                Object[] was = fits.get(key);
                if (was == null || t.desc.contains(POSC) && !((MethodNode) was[1]).desc.contains(POSC)) fits.put(key, new Object[] { anc, t, plan });
            }
        }
        boolean trail = fits.isEmpty() && !init;
        if (trail) trail_fit(x, want, wr, stat, fits);
        if (fits.size() != 1) return false;
        Object[] w = fits.values().iterator().next();
        String anc = (String) w[0];
        MethodNode t = (MethodNode) w[1];
        int[] plan = (int[]) w[2];
        Type[] have = Type.getArgumentTypes(t.desc);
        Type hr = Type.getReturnType(t.desc);

        String kept = trail && special && in_m.name.equals(x.name) ? x.name : null;
        open_method(t, anc, special);
        if (special) {

            int base = in_m.maxLocals, size = 0;
            int[] at = new int[want.length];
            for (int i = 0; i < want.length; i++) { at[i] = base + size; size += want[i].getSize(); }
            InsnList il = new InsnList();
            for (int i = want.length - 1; i >= 0; i--) il.add(new VarInsnNode(want[i].getOpcode(Opcodes.ISTORE), at[i]));
            pack_args(il, want, have, plan, at, kept);
            in_m.instructions.insertBefore(x, il);
            InsnList after = new InsnList();
            convert(after, hr, wr);
            in_m.instructions.insert(x, after);
            in_m.maxLocals += size;
            in_m.maxStack += 8;
            x.desc = t.desc;
            adapted++;
            return true;
        }
        String ad = stat ? x.desc : "(L" + x.owner + ";" + x.desc.substring(1);
        String key = "pack:" + x.owner + "." + x.name + x.desc + (stat ? "S" : "");
        MethodNode h = adapters.get(key);
        if (h == null) {
            h = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "p" + adapters.size() + "_" + x.name, ad, null, null);
            int slot = 0;
            if (!stat) { h.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0)); slot = 1; }
            int[] at = new int[want.length];
            for (int i = 0; i < want.length; i++) { at[i] = slot; slot += want[i].getSize(); }
            pack_args(h.instructions, want, have, plan, at, null);
            boolean itf = is_itf(anc);
            int op = stat ? Opcodes.INVOKESTATIC : itf ? Opcodes.INVOKEINTERFACE : Opcodes.INVOKEVIRTUAL;
            h.instructions.add(new MethodInsnNode(op, stat || itf ? anc : x.owner, t.name, t.desc, itf));
            convert(h.instructions, hr, wr);
            h.instructions.add(new InsnNode(wr.getOpcode(Opcodes.IRETURN)));
            h.maxLocals = slot;
            h.maxStack = slot * 2 + 8;
            adapters.put(key, h);
        }
        x.setOpcode(Opcodes.INVOKESTATIC); x.owner = gen_class; x.name = h.name; x.desc = h.desc; x.itf = false;
        adapted++;
        return true;
    }

    void pack_args(InsnList il, Type[] want, Type[] have, int[] plan, int[] at, String kept) {
        int i = 0;
        for (int j = 0; j < have.length; j++) {
            if (plan[j] == 0) {

                if (kept != null) il.add(new FieldInsnNode(Opcodes.GETSTATIC, gen_class, extra_hold(kept, have.length - 1 - j, have[j]), have[j].getDescriptor()));
                else dflt_value(il, have[j]);
            } else if (plan[j] >= 2) {
                String pc = plan[j] == 3 ? "net/minecraft/core/world/pos/TilePos" : "net/minecraft/core/world/pos/ChunkPos";
                il.add(new TypeInsnNode(Opcodes.NEW, pc));
                il.add(new InsnNode(Opcodes.DUP));
                for (int q = 0; q < plan[j]; q++) il.add(new VarInsnNode(Opcodes.ILOAD, at[i + q]));
                il.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, pc, "<init>", plan[j] == 3 ? "(III)V" : "(II)V", false));
                i += plan[j];
            } else {
                il.add(new VarInsnNode(want[i].getOpcode(Opcodes.ILOAD), at[i]));
                convert(il, want[i], have[j]);
                i++;
            }
        }
    }

    MethodNode convert_bridge(ClassNode c, MethodNode m, MethodNode t, Type[] mine, Type[] theirs) {
        int[] at = new int[theirs.length];
        int slot = 1;
        for (int j = 0; j < theirs.length; j++) { at[j] = slot; slot += theirs[j].getSize(); }
        InsnList il = new InsnList();
        il.add(new VarInsnNode(Opcodes.ALOAD, 0));
        int j = 0;
        boolean converted = false;
        for (Type a : mine) {
            String d = a.getDescriptor();
            if ((d.equals(POS) || d.equals(POSC)) && j + 2 < theirs.length && theirs[j].getSort() == Type.INT && theirs[j + 1].getSort() == Type.INT && theirs[j + 2].getSort() == Type.INT) {
                il.add(new TypeInsnNode(Opcodes.NEW, "net/minecraft/core/world/pos/TilePos"));
                il.add(new InsnNode(Opcodes.DUP));
                for (int q = 0; q < 3; q++) il.add(new VarInsnNode(Opcodes.ILOAD, at[j + q]));
                il.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "net/minecraft/core/world/pos/TilePos", "<init>", "(III)V", false));
                j += 3; converted = true;
            } else if (d.equals(TESS8) && j < theirs.length && theirs[j].getDescriptor().equals(TESS7)) {
                il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "net/minecraft/client/render/renderer/GLRenderer", "getTessellator", "()Lnet/minecraft/client/render/tessellator/TessellatorShader;", false));
                j++; converted = true;
            } else if (d.equals(BLOCK) && j < theirs.length && theirs[j].getSort() == Type.INT) {
                il.add(new FieldInsnNode(Opcodes.GETSTATIC, "net/minecraft/core/block/Blocks", "blocksList", "[Lnet/minecraft/core/block/Block;"));
                il.add(new VarInsnNode(Opcodes.ILOAD, at[j]));
                il.add(new InsnNode(Opcodes.AALOAD));
                j++; converted = true;
            } else if (a.getSort() == Type.BOOLEAN && j == theirs.length) {
                il.add(new InsnNode(Opcodes.ICONST_0));
                converted = true;
            } else if (a.getSort() == Type.INT && j == theirs.length) {

                int ws = -1, xs = -1;
                for (int q = 0; q < theirs.length; q++) {
                    String td = theirs[q].getDescriptor();
                    if (ws < 0 && (td.equals("Lnet/minecraft/core/world/WorldSource;") || td.equals("Lnet/minecraft/core/world/World;"))) ws = q;
                    if (ws >= 0 && xs < 0 && q + 2 < theirs.length && theirs[q].getSort() == Type.INT && theirs[q + 1].getSort() == Type.INT && theirs[q + 2].getSort() == Type.INT) xs = q;
                }
                if (ws >= 0 && xs >= 0) {
                    boolean w = theirs[ws].getDescriptor().equals("Lnet/minecraft/core/world/World;");
                    il.add(new VarInsnNode(Opcodes.ALOAD, at[ws]));
                    for (int q = 0; q < 3; q++) il.add(new VarInsnNode(Opcodes.ILOAD, at[xs + q]));
                    il.add(new MethodInsnNode(w ? Opcodes.INVOKEVIRTUAL : Opcodes.INVOKEINTERFACE, w ? "net/minecraft/core/world/World" : "net/minecraft/core/world/WorldSource", "getBlockMetadata", "(III)I", !w));
                } else il.add(new InsnNode(Opcodes.ICONST_0));
                converted = true;
            } else if (j < theirs.length && (theirs[j].equals(a) || a.getSort() == Type.OBJECT && theirs[j].getSort() == Type.OBJECT && assignable(theirs[j].getInternalName(), a.getInternalName()))) {
                il.add(new VarInsnNode(a.getOpcode(Opcodes.ILOAD), at[j]));
                if (!theirs[j].equals(a)) il.add(new TypeInsnNode(Opcodes.CHECKCAST, a.getInternalName()));
                j++;
            } else return null;
        }
        if (j != theirs.length || !converted && t.name.equals(m.name) && Type.getReturnType(t.desc).equals(Type.getReturnType(m.desc))) return null;
        il.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, c.name, m.name, m.desc, false));
        il.add(new InsnNode(Type.getReturnType(t.desc).getOpcode(Opcodes.IRETURN)));
        MethodNode b = new MethodNode(Opcodes.ACC_PUBLIC, t.name, t.desc, null, null);
        b.instructions = il;
        b.maxLocals = slot;
        b.maxStack = slot + 6;
        return b;
    }

    MethodNode by_type(ClassNode c, MethodNode m, MethodNode t, Type[] mine, Type[] theirs) {
        int[] at = new int[theirs.length];
        int slot = 1;
        for (int j = 0; j < theirs.length; j++) { at[j] = slot; slot += theirs[j].getSize(); }
        boolean[] used = new boolean[theirs.length];
        InsnList il = new InsnList();
        il.add(new VarInsnNode(Opcodes.ALOAD, 0));
        for (Type a : mine) {
            String d = a.getDescriptor();
            int pick = -1;
            if (d.equals(POS) || d.equals(POSC)) {
                for (int j = 0; j + 2 < theirs.length && pick < 0; j++)
                    if (!used[j] && !used[j + 1] && !used[j + 2] && theirs[j].getSort() == Type.INT && theirs[j + 1].getSort() == Type.INT && theirs[j + 2].getSort() == Type.INT) pick = j;
                if (pick < 0) return null;
                il.add(new TypeInsnNode(Opcodes.NEW, "net/minecraft/core/world/pos/TilePos"));
                il.add(new InsnNode(Opcodes.DUP));
                for (int q = 0; q < 3; q++) { il.add(new VarInsnNode(Opcodes.ILOAD, at[pick + q])); used[pick + q] = true; }
                il.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "net/minecraft/core/world/pos/TilePos", "<init>", "(III)V", false));
                continue;
            }
            if (a.getSort() == Type.OBJECT || a.getSort() == Type.ARRAY) {
                int n = 0;
                for (int j = 0; j < theirs.length; j++) if (!used[j] && theirs[j].equals(a)) { pick = j; n++; }
                boolean id = n == 0 && d.equals(BLOCK);
                for (int j = 0; j < theirs.length && id && n == 0; j++) if (!used[j] && theirs[j].getSort() == Type.INT) { pick = j; n = 1; }
                if (n == 0) for (int j = 0; j < theirs.length; j++)
                    if (!used[j] && (theirs[j].equals(a) || a.getSort() == Type.OBJECT && theirs[j].getSort() == Type.OBJECT && sub_type(theirs[j].getInternalName(), a.getInternalName()))) { if (pick < 0) pick = j; n++; }
                if (n != 1) return null;
            } else for (int j = 0; j < theirs.length && pick < 0; j++) if (!used[j] && theirs[j].equals(a)) pick = j;
            if (pick < 0) return null;
            used[pick] = true;
            boolean num = d.equals(BLOCK) && theirs[pick].getSort() == Type.INT;
            if (num) il.add(new FieldInsnNode(Opcodes.GETSTATIC, "net/minecraft/core/block/Blocks", "blocksList", "[Lnet/minecraft/core/block/Block;"));
            il.add(new VarInsnNode(theirs[pick].getOpcode(Opcodes.ILOAD), at[pick]));
            if (num) il.add(new InsnNode(Opcodes.AALOAD));
            else if (!theirs[pick].equals(a)) il.add(new TypeInsnNode(Opcodes.CHECKCAST, a.getInternalName()));
        }
        for (boolean u : used) if (!u) return null;
        il.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, c.name, m.name, m.desc, false));
        il.add(new InsnNode(Type.getReturnType(t.desc).getOpcode(Opcodes.IRETURN)));
        MethodNode b = new MethodNode(Opcodes.ACC_PUBLIC, t.name, t.desc, null, null);
        b.instructions = il;
        b.maxLocals = slot;
        b.maxStack = slot + 6;
        return b;
    }

    boolean assignable(String from, String to) {
        if (from.equals(to)) return true;
        if (ancestors(from).contains(to)) return true;
        return ancestors(to).contains(from);
    }

    void lambda(InvokeDynamicInsnNode x) {
        if (x.bsm == null || !x.bsm.getOwner().equals("java/lang/invoke/LambdaMetafactory") || x.bsmArgs.length < 1) return;
        if (x.bsmArgs.length >= 2 && x.bsmArgs[1] instanceof Handle) x.bsmArgs[1] = method_ref((Handle) x.bsmArgs[1]);
        String itf = Type.getReturnType(x.desc).getInternalName();
        if (!game(itf) || known_class(itf)) return;
        Stub st = stub(itf);
        st.itf = true;
        st.abstracts.add(x.name + ((Type) x.bsmArgs[0]).getDescriptor());
        unresolved.merge("class " + itf, 1, Integer::sum);
    }

    Handle method_ref(Handle h) {
        int k = h.getTag();
        if (k == Opcodes.H_NEWINVOKESPECIAL) return ctor_ref(h);
        if (k != Opcodes.H_INVOKESTATIC && k != Opcodes.H_INVOKEVIRTUAL && k != Opcodes.H_INVOKEINTERFACE) return h;
        if (!game(h.getOwner()) || known_class(h.getOwner()) && find(h.getOwner(), h.getName(), h.getDesc()) != null) return h;
        if (!known_class(h.getOwner())) { stand_in_ref(h); return h; }
        boolean stat = k == Opcodes.H_INVOKESTATIC;
        String d = stat ? h.getDesc() : "(L" + h.getOwner() + ";" + h.getDesc().substring(1);
        String key = "h " + h.getOwner() + "." + h.getName() + d;
        MethodNode g = stubs.get(key);
        if (g == null) {
            g = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "h" + stubs.size() + "_" + h.getName(), d, null, null);
            int slot = 0;
            for (Type a : Type.getArgumentTypes(d)) { g.instructions.add(new VarInsnNode(a.getOpcode(Opcodes.ILOAD), slot)); slot += a.getSize(); }
            MethodInsnNode c = new MethodInsnNode(stat ? Opcodes.INVOKESTATIC : k == Opcodes.H_INVOKEINTERFACE ? Opcodes.INVOKEINTERFACE : Opcodes.INVOKEVIRTUAL, h.getOwner(), h.getName(), h.getDesc(), h.isInterface());
            g.instructions.add(c);
            g.instructions.add(new InsnNode(Type.getReturnType(d).getOpcode(Opcodes.IRETURN)));
            g.maxLocals = slot;
            g.maxStack = slot + 8;
            stubs.put(key, g);
            call(g, c, gen_class);
            g.maxLocals = Math.max(g.maxLocals, slot);
        }
        rewired++;
        return new Handle(Opcodes.H_INVOKESTATIC, gen_class, g.name, g.desc, false);
    }

    Handle ctor_ref(Handle h) {
        if (game(h.getOwner()) && !known_class(h.getOwner())) { stand_in_ref(h); return h; }
        if (!game(h.getOwner()) || !known_class(h.getOwner())) return h;

        ClassNode k = g7.get(h.getOwner());
        if (find(h.getOwner(), "<init>", h.getDesc()) != null && !(BACK && k != null && (k.access & Opcodes.ACC_ABSTRACT) != 0)) return h;
        String d = h.getDesc().substring(0, h.getDesc().indexOf(')') + 1) + "L" + h.getOwner() + ";";
        String key = "n " + h.getOwner() + d;
        MethodNode g = stubs.get(key);
        if (g == null) {
            g = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "n" + stubs.size() + "_new", d, null, null);
            g.instructions.add(new TypeInsnNode(Opcodes.NEW, h.getOwner()));
            g.instructions.add(new InsnNode(Opcodes.DUP));
            int slot = 0;
            for (Type a : Type.getArgumentTypes(d)) { g.instructions.add(new VarInsnNode(a.getOpcode(Opcodes.ILOAD), slot)); slot += a.getSize(); }
            MethodInsnNode c = new MethodInsnNode(Opcodes.INVOKESPECIAL, h.getOwner(), "<init>", h.getDesc(), false);
            g.instructions.add(c);
            g.instructions.add(new InsnNode(Opcodes.ARETURN));
            g.maxLocals = slot;
            g.maxStack = slot + 8;
            stubs.put(key, g);
            call(g, c, gen_class);
            g.maxLocals = Math.max(g.maxLocals, slot);
        }
        rewired++;
        return new Handle(Opcodes.H_INVOKESTATIC, gen_class, g.name, g.desc, false);
    }

    void stand_in_ref(Handle h) {
        unresolved.merge("class " + h.getOwner(), 1, Integer::sum);
        Stub st = stub(h.getOwner());
        int op = switch (h.getTag()) {
            case Opcodes.H_NEWINVOKESPECIAL, Opcodes.H_INVOKESPECIAL -> Opcodes.INVOKESPECIAL;
            case Opcodes.H_INVOKESTATIC -> Opcodes.INVOKESTATIC;
            case Opcodes.H_INVOKEINTERFACE -> Opcodes.INVOKEINTERFACE;
            default -> Opcodes.INVOKEVIRTUAL;
        };
        if (op == Opcodes.INVOKEINTERFACE) st.itf = true;
        st.methods.merge(h.getName() + h.getDesc(), op, (a, b) -> a);
    }

    Set<String> only_listed(ClassNode c) {
        Set<String> in = new HashSet<>();
        if (c.innerClasses != null) for (org.objectweb.asm.tree.InnerClassNode ic : c.innerClasses) {
            if (ic.name != null && !known_class(ic.name)) in.add(ic.name);
            if (ic.outerName != null && !known_class(ic.outerName)) in.add(ic.outerName);
        }
        if (in.isEmpty()) return in;

        List<org.objectweb.asm.tree.InnerClassNode> keep = c.innerClasses;
        try {
            c.innerClasses = new ArrayList<>();
            ClassWriter w = new ClassWriter(0);
            c.accept(w);
            new ClassReader(w.toByteArray()).accept(new org.objectweb.asm.commons.ClassRemapper(new ClassNode(), new org.objectweb.asm.commons.Remapper() {
                @Override public String map(String n) { in.remove(n); return n; }
            }), ClassReader.SKIP_FRAMES);
        } catch (RuntimeException e) { in.clear(); }
        finally { c.innerClasses = keep; }
        return in;
    }

    void note_class(String o, String where) {
        if (o.startsWith("[")) return;
        if (!known_class(o)) { unresolved.merge("class " + o, 1, Integer::sum); stub(o); }
    }

    static String camel(String n) {
        StringBuilder b = new StringBuilder();
        boolean up = false;
        for (char ch : n.toLowerCase(Locale.ROOT).toCharArray()) {
            if (ch == '_') { up = true; continue; }
            b.append(up ? Character.toUpperCase(ch) : ch);
            up = false;
        }
        return b.toString();
    }

    static final Set<String> LIB_REFS = new TreeSet<>();
    static final class Stub { boolean itf; final Set<String> abstracts = new TreeSet<>(); final Map<String, Integer> methods = new TreeMap<>(); final Map<String, Boolean> fields = new TreeMap<>(); }
    static final Map<String, Stub> STUBS = new TreeMap<>();
    static Stub stub(String o) { return STUBS.computeIfAbsent(o, k -> new Stub()); }

    int stubbed;
    final Map<String, MethodNode> stubs = new LinkedHashMap<>();

    void unpack_inline(MethodNode in_m, MethodInsnNode x, String n7, String d7) {
        Type[] args = Type.getArgumentTypes(x.desc);
        int base = in_m.maxLocals, size = 0;
        int[] at = new int[args.length];
        for (int i = 0; i < args.length; i++) { at[i] = base + size; size += args[i].getSize(); }
        InsnList il = new InsnList();
        for (int i = args.length - 1; i >= 0; i--) il.add(new VarInsnNode(args[i].getOpcode(Opcodes.ISTORE), at[i]));
        boolean ids = wants_ids(x.desc, d7);
        for (int i = 0; i < args.length - (drops_last(x.desc, d7) ? 1 : 0); i++) {
            String d = args[i].getDescriptor();
            if (d.equals(POS) || d.equals(POSC)) {
                for (String c : new String[] { "x", "y", "z" }) {
                    il.add(new VarInsnNode(Opcodes.ALOAD, at[i]));
                    il.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, "net/minecraft/core/world/pos/TilePosc", c, "()I", true));
                }
            } else if (ids && d.equals(BLOCK)) {
                il.add(new VarInsnNode(Opcodes.ALOAD, at[i]));
                il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/SBlock", "id_of", "(Lnet/minecraft/core/block/Block;)I", false));
            } else il.add(new VarInsnNode(args[i].getOpcode(Opcodes.ILOAD), at[i]));
        }
        in_m.instructions.insertBefore(x, il);
        in_m.maxLocals += size;
        in_m.maxStack += 4;
        x.name = n7;
        x.desc = d7;
    }

    static final String AABB8 = "Lorg/joml/primitives/AABBdc;", AABB7 = "Lnet/minecraft/core/util/phys/AABB;";
    static final String VEC7 = "Lnet/minecraft/core/util/phys/Vec3;", VECC = "Lorg/joml/Vector3dc;", VEC8 = "Lorg/joml/Vector3d;", WSRC = "Lnet/minecraft/core/world/WorldSource;",
            WRLD = "Lnet/minecraft/core/world/World;", ENT = "Lnet/minecraft/core/entity/Entity;", HITR = "Lnet/minecraft/core/util/phys/HitResult;", LIST = "Ljava/util/List;", ALIST = "Ljava/util/ArrayList;";
    static final String[][] SHAPED;
    static {
        String b = "net/minecraft/core/block/BlockLogic", bb = "net/minecraft/core/block/Block", e = "net/minecraft/core/entity/Entity", m = "net/minecraft/core/entity/Mob", rnd = "Ljava/util/Random;";
        String[][] blk = {
            { "getBounds", "()" + AABB8, "getBounds", "()" + AABB7 },
            { "getBoundsFromState", "(" + WSRC + POSC + ")" + AABB8, "getBlockBoundsFromState", "(" + WSRC + "III)" + AABB7 },
            { "getCollisionAABB", "(" + WSRC + POSC + ")" + AABB8, "getCollisionBoundingBoxFromPool", "(" + WSRC + "III)" + AABB7 },
            { "getSelectionAABB", "(" + WSRC + POSC + ")" + AABB8, "getSelectedBoundingBoxFromPool", "(" + WSRC + "III)" + AABB7 },
            { "getCollisionAABBs", "(" + WRLD + POSC + AABB8 + LIST + ")V", "getCollidingBoundingBoxes", "(" + WRLD + "III" + AABB7 + ALIST + ")V" },
            { "collisionRayTrace", "(" + WRLD + POSC + VECC + VECC + "Z)" + HITR, "collisionRayTrace", "(" + WRLD + "III" + VEC7 + VEC7 + "Z)" + HITR },
            { "onEntityInside", "(" + WRLD + POSC + ENT + VEC8 + ")V", "handleEntityInside", "(" + WRLD + "III" + ENT + VEC7 + ")V" },
            { "updateTick", "(" + WRLD + POSC + rnd + "Z)V", "updateTick", "(" + WRLD + "III" + rnd + ")V" } };
        String[][] ent = {
            { e, "getCollisionAABB", "()" + AABB8, "getBb", "()" + AABB7 },
            { m, "getViewVector", "(F)" + VECC, "getViewVector", "(F)" + VEC7 },
            { e, "getViewVector", "(F)" + VECC, "getLookAngle", "()" + VEC7 },
            { "net/minecraft/core/item/IArmorItem", "getArmorShape", "()Lnet/minecraft/core/enums/IArmorShape;", "getArmorPiece", "()I" },
            { e, "shouldRender", "(" + VECC + "D)Z", "shouldRender", "(" + VEC7 + ")Z" },
            { e, "shouldRenderAtSqrDistance", "(DD)Z", "shouldRenderAtSqrDistance", "(D)Z" } };
        List<String[]> l = new ArrayList<>(Arrays.asList(ent));
        for (String o : new String[] { b, bb }) for (String[] r : blk) l.add(new String[] { o, r[0], r[1], r[2], r[3] });
        SHAPED = l.toArray(new String[0][]);
    }

    boolean shaped_super(MethodNode in_m, MethodInsnNode x) {
        for (String[] r : SHAPED) {
            if (!x.name.equals(r[1]) || !x.desc.equals(r[2]) || !(x.owner.equals(r[0]) || ancestors(x.owner).contains(r[0]))) continue;
            if (find(x.owner, x.name, x.desc) != null) return false;
            MethodNode t = find(x.owner, r[3], r[4]);
            if (t == null || t == OBJ_ANY) continue;
            shaped_body(in_m.instructions, x, r[2], r[4], true, in_m);
            open_method(t, found_in, true);
            x.name = r[3]; x.desc = r[4];
            adapted++;
            return true;
        }
        return false;
    }

    void shaped_bridges(ClassNode c) {
        String sup = c.superName;
        while (sup != null && own.containsKey(sup)) sup = own.get(sup).superName;
        if (sup == null || !game(sup) || !g7.containsKey(sup)) return;
        for (MethodNode m : new ArrayList<>(c.methods)) for (String[] r : SHAPED) {
            if (!m.name.equals(r[1]) || !m.desc.equals(r[2])) continue;
            String at = sup.equals(r[0]) || ancestors(sup).contains(r[0]) ? sup : c.interfaces != null && c.interfaces.contains(r[0]) ? r[0] : null;
            if (at == null || find(at, m.name, m.desc) != null) continue;
            MethodNode t = find(at, r[3], r[4]);
            if (t == null || t == OBJ_ANY || (t.access & Opcodes.ACC_FINAL) != 0) continue;
            boolean have = false;
            for (MethodNode e : c.methods) have |= e.name.equals(r[3]) && e.desc.equals(r[4]);
            if (have) continue;
            MethodNode b = new MethodNode(Opcodes.ACC_PUBLIC, r[3], r[4], null, null);
            MethodInsnNode x = new MethodInsnNode(Opcodes.INVOKEVIRTUAL, c.name, m.name, m.desc, false);
            b.instructions.add(x);
            shaped_body(b.instructions, x, r[2], r[4], false, b);
            c.methods.add(guarded(c, b));
            rewired++;
        }
    }

    void shaped_body(InsnList code, MethodInsnNode x, String d8, String d7, boolean down, MethodNode in_m) {
        Type[] a8 = Type.getArgumentTypes(d8), a7 = Type.getArgumentTypes(d7), from = down ? a8 : a7;
        int slot = down ? in_m.maxLocals : 1, j = 0;
        int[] at = new int[from.length];
        for (int i = 0; i < from.length; i++) { at[i] = slot; slot += from[i].getSize(); }
        InsnList pre = new InsnList(), load = new InsnList(), post = new InsnList();
        if (down) for (int i = from.length - 1; i >= 0; i--) pre.add(new VarInsnNode(from[i].getOpcode(Opcodes.ISTORE), at[i]));
        else load.add(new VarInsnNode(Opcodes.ALOAD, 0));
        for (int i = 0; i < a8.length; i++) {
            if (a8[i].getDescriptor().equals(POSC)) {
                if (!down) { load.add(new TypeInsnNode(Opcodes.NEW, "net/minecraft/core/world/pos/TilePos")); load.add(new InsnNode(Opcodes.DUP)); }
                for (String c : new String[] { "x", "y", "z" }) {
                    load.add(new VarInsnNode(down ? Opcodes.ALOAD : Opcodes.ILOAD, down ? at[i] : at[j]));
                    if (down) load.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, "net/minecraft/core/world/pos/TilePosc", c, "()I", true));
                    j++;
                }
                if (!down) load.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "net/minecraft/core/world/pos/TilePos", "<init>", "(III)V", false));
                continue;
            }
            if (j >= a7.length) { if (!down) load.add(new InsnNode(a8[i].getSort() == Type.DOUBLE ? Opcodes.DCONST_1 : a8[i].getSort() == Type.FLOAT ? Opcodes.FCONST_1 : Opcodes.ICONST_0)); continue; }
            Type h = down ? a8[i] : a7[j], w = down ? a7[j] : a8[i];
            int l = at[down ? i : j++];
            if (down) j++;
            String conv = "(" + h.getDescriptor() + ")" + w.getDescriptor();
            if (a8[i].getDescriptor().equals(LIST) || a8[i].getDescriptor().equals(VEC8)) {
                pre.add(new VarInsnNode(Opcodes.ALOAD, l));
                pre.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Box", "fresh", conv, false));
                pre.add(new VarInsnNode(Opcodes.ASTORE, slot));
                load.add(new VarInsnNode(Opcodes.ALOAD, slot));
                post.add(new VarInsnNode(Opcodes.ALOAD, l));
                post.add(new VarInsnNode(Opcodes.ALOAD, slot++));
                post.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Box", "out", "(" + h.getDescriptor() + w.getDescriptor() + ")V", false));
                continue;
            }
            load.add(new VarInsnNode(h.getOpcode(Opcodes.ILOAD), l));
            if (!h.equals(w)) load.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Box", "arg", conv, false));
        }
        Type got = Type.getReturnType(down ? d7 : d8), want = Type.getReturnType(down ? d8 : d7);
        if (!got.equals(want)) post.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Box", "arg", "(" + got.getDescriptor() + ")" + want.getDescriptor(), false));
        if (!down) post.add(new InsnNode(want.getOpcode(Opcodes.IRETURN)));
        pre.add(load);
        code.insertBefore(x, pre);
        code.insert(x, post);
        in_m.maxLocals = slot;
        in_m.maxStack += 12;
    }

    MethodNode stub_call(MethodInsnNode x) {
        boolean stat = x.getOpcode() == Opcodes.INVOKESTATIC;
        String sd = stat ? x.desc : "(L" + x.owner + ";" + x.desc.substring(1);

        if (!stat && !OLD_FORCE.isEmpty() && OLD_FORCE.containsKey(x.owner)) sd = "(L" + OLD_FORCE.get(x.owner) + ";" + x.desc.substring(1);
        String key = "m " + x.owner + "." + x.name + sd;
        MethodNode have = stubs.get(key);
        if (have != null) return have;
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "s" + stubs.size() + "_" + x.name, sd, null, null);
        miss(m, x.owner + "." + x.name);

        int it = -1, slot = 0;
        for (Type t : Type.getArgumentTypes(sd)) { if (it < 0 && t.getDescriptor().equals("Lnet/minecraft/core/item/Item;")) it = slot; slot += t.getSize(); }
        if (!stat && returns_self(x.owner, Type.getReturnType(sd))) {
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            m.instructions.add(new InsnNode(Opcodes.ARETURN));
        } else if (it >= 0 && Type.getReturnType(sd).getDescriptor().equals("Lnet/minecraft/core/item/ItemStack;")) {

            m.instructions.add(new TypeInsnNode(Opcodes.NEW, "net/minecraft/core/item/ItemStack"));
            m.instructions.add(new InsnNode(Opcodes.DUP));
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, it));
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "net/minecraft/core/item/ItemStack", "<init>", "(Lnet/minecraft/core/item/IItemConvertible;)V", false));
            m.instructions.add(new InsnNode(Opcodes.ARETURN));
        } else if (singleton(Type.getReturnType(sd).getDescriptor()) != null) {

            Type r = Type.getReturnType(sd);
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, r.getInternalName(), singleton(r.getDescriptor()), "()" + r.getDescriptor(), false));
            m.instructions.add(new InsnNode(Opcodes.ARETURN));
        } else dflt(m, Type.getReturnType(sd));
        stubs.put(key, m);
        return m;
    }

    boolean returns_self(String owner, Type r) {
        if (r.getSort() != Type.OBJECT) return false;
        for (String o = owner; o != null; o = g7.containsKey(o) ? g7.get(o).superName : null) if (o.equals(r.getInternalName())) return !o.equals("java/lang/Object");
        return false;
    }

    AbstractInsnNode stub_field(FieldInsnNode x) {

        if (x.getOpcode() == Opcodes.GETSTATIC && x.desc.equals("Lnet/minecraft/core/item/Item;")) {
            stubbed++;
            MethodNode g = stubs.get("i " + x.owner + "." + x.name);
            if (g == null) {
                g = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "i" + stubs.size() + "_" + x.name, "()Lnet/minecraft/core/item/Item;", null, null);
                g.instructions.add(new LdcInsnNode(x.owner.substring(x.owner.lastIndexOf('/') + 1) + "." + x.name));
                g.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Missing", "item", "(Ljava/lang/String;)Lnet/minecraft/core/item/Item;", false));
                g.instructions.add(new InsnNode(Opcodes.ARETURN));
                stubs.put("i " + x.owner + "." + x.name, g);
            }
            return new MethodInsnNode(Opcodes.INVOKESTATIC, gen_class, g.name, g.desc, false);
        }

        ClassNode k8 = shim.get("openhouse/v7/K8");
        if (k8 != null && x.getOpcode() == Opcodes.GETSTATIC) {
            String kn = x.owner.replace('/', '_') + "__" + x.name;
            for (MethodNode m : k8.methods) if (m.name.equals(kn) && m.desc.equals("()" + x.desc)) { rewired++; return new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/K8", kn, m.desc, false); }

            MethodNode one_k = null; int hits = 0;
            for (MethodNode m : k8.methods) if (m.name.endsWith("__" + x.name) && m.desc.equals("()" + x.desc)) { one_k = m; hits++; }
            if (hits == 1) { rewired++; return new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/K8", one_k.name, one_k.desc, false); }
        }

        if (x.getOpcode() == Opcodes.GETSTATIC && EMPTY_OF.containsKey(x.desc)) {
            stubbed++;
            String key = "c " + x.owner + "." + x.name;
            MethodNode g = stubs.get(key);
            if (g == null) {
                g = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "c" + stubs.size() + "_" + x.name, "()" + x.desc, null, null);
                g.instructions.add(new LdcInsnNode(x.owner + "." + x.name));
                g.instructions.add(new LdcInsnNode(EMPTY_OF.get(x.desc).replace('/', '.')));
                g.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Missing", "coll", "(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/Object;", false));
                g.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST, x.desc.substring(1, x.desc.length() - 1)));
                g.instructions.add(new InsnNode(Opcodes.ARETURN));
                stubs.put(key, g);
            }
            return new MethodInsnNode(Opcodes.INVOKESTATIC, gen_class, g.name, g.desc, false);
        }

        if (x.getOpcode() == Opcodes.GETSTATIC && x.owner.equals("net/minecraft/core/block/Blocks") && x.desc.equals("Lnet/minecraft/core/block/Block;")) {
            stubbed++;
            MethodNode g = stubs.get("b " + x.name);
            if (g == null) {
                g = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "b" + stubs.size() + "_" + x.name, "()Lnet/minecraft/core/block/Block;", null, null);
                g.instructions.add(new LdcInsnNode(x.name));
                g.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Fill8", "block", "(Ljava/lang/String;)Lnet/minecraft/core/block/Block;", false));
                g.instructions.add(new InsnNode(Opcodes.ARETURN));
                stubs.put("b " + x.name, g);
            }
            return new MethodInsnNode(Opcodes.INVOKESTATIC, gen_class, g.name, g.desc, false);
        }

        if (x.getOpcode() == Opcodes.GETSTATIC && x.desc.equals("Lnet/minecraft/core/data/tag/Tag;")) {
            stubbed++;
            MethodNode g = stubs.get("t " + x.owner + "." + x.name);
            if (g == null) {
                g = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "t" + stubs.size() + "_" + x.name, "()Lnet/minecraft/core/data/tag/Tag;", null, null);
                g.instructions.add(new LdcInsnNode(x.owner.substring(x.owner.lastIndexOf('/') + 1) + "." + x.name));
                g.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Missing", "tag", "(Ljava/lang/String;)Lnet/minecraft/core/data/tag/Tag;", false));
                g.instructions.add(new InsnNode(Opcodes.ARETURN));
                stubs.put("t " + x.owner + "." + x.name, g);
            }
            return new MethodInsnNode(Opcodes.INVOKESTATIC, gen_class, g.name, g.desc, false);
        }

        if (x.getOpcode() == Opcodes.GETFIELD && x.desc.startsWith("L" + LAYER) && (shim.containsKey("openhouse/layer/Adapter72") || shim.containsKey(LAYER + "net/minecraft/core/block/BlockLogic"))) {
            String gd = "L" + x.desc.substring(1 + LAYER.length());
            FieldNode gf = null; String go = null;

            for (String o = x.owner; o != null && gf == null; ) {
                ClassNode cn = g7.containsKey(o) ? g7.get(o) : shim.get(o);
                if (cn == null) break;
                for (FieldNode f : cn.fields) if (f.name.equals(x.name) && f.desc.equals(gd) && (f.access & Opcodes.ACC_STATIC) == 0) { gf = f; go = o; break; }
                o = cn.superName;
            }
            if (gf != null) {
                String d = "(L" + x.owner + ";)" + x.desc, key = "lf " + x.owner + "." + x.name;
                MethodNode g = stubs.get(key);
                if (g == null) {
                    g = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "lf" + stubs.size() + "_" + x.name, d, null, null);
                    g.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    g.instructions.add(new FieldInsnNode(Opcodes.GETFIELD, go, gf.name, gf.desc));
                    g.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/layer/Adapter72", "lay", "(Ljava/lang/Object;)Ljava/lang/Object;", false));
                    g.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST, Type.getType(x.desc).getInternalName()));
                    g.instructions.add(new InsnNode(Opcodes.ARETURN));
                    g.maxStack = 1; g.maxLocals = 1;
                    stubs.put(key, g);
                    open_field(gf, go, false);
                }
                rewired++;
                return new MethodInsnNode(Opcodes.INVOKESTATIC, gen_class, g.name, g.desc, false);
            }
        }

        if (x.getOpcode() == Opcodes.GETSTATIC && (x.desc.equals("Lnet/minecraft/client/option/OptionBoolean;") || x.desc.equals("Lnet/minecraft/client/option/BooleanOption;")) && shim.containsKey("openhouse/v7/Missing")) {
            stubbed++;
            MethodNode g = stubs.get("ob " + x.owner + "." + x.name);
            if (g == null) {
                g = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "ob" + stubs.size() + "_" + x.name, "()" + x.desc, null, null);
                g.instructions.add(new LdcInsnNode(x.name));
                g.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Missing", "opt_bool", "(Ljava/lang/String;)" + x.desc, false));
                g.instructions.add(new InsnNode(Opcodes.ARETURN));
                stubs.put("ob " + x.owner + "." + x.name, g);
            }
            return new MethodInsnNode(Opcodes.INVOKESTATIC, gen_class, g.name, g.desc, false);
        }

        String one = x.getOpcode() == Opcodes.GETSTATIC || x.getOpcode() == Opcodes.GETFIELD ? singleton(x.desc) : null;
        if (one != null) {
            boolean inst = x.getOpcode() == Opcodes.GETFIELD;
            String d = "(" + (inst ? "L" + x.owner + ";" : "") + ")" + x.desc, key = "1 " + x.owner + "." + x.name + d;
            MethodNode g = stubs.get(key);
            if (g == null) {
                g = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "o" + stubs.size() + "_" + x.name, d, null, null);
                String t = Type.getType(x.desc).getInternalName();
                g.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, t, one, "()" + x.desc, false));
                g.instructions.add(new InsnNode(Opcodes.ARETURN));
                g.maxStack = 1;
                g.maxLocals = inst ? 1 : 0;
                stubs.put(key, g);
            }
            rewired++;
            return new MethodInsnNode(Opcodes.INVOKESTATIC, gen_class, g.name, g.desc, false);
        }
        String hold = "F" + Integer.toHexString((x.owner + "." + x.name + x.desc).hashCode() & 0x7fffffff);
        hold_fields.put(hold, x.desc);
        boolean get = x.getOpcode() == Opcodes.GETSTATIC || x.getOpcode() == Opcodes.GETFIELD;
        boolean inst = x.getOpcode() == Opcodes.GETFIELD || x.getOpcode() == Opcodes.PUTFIELD;
        String d = get ? "(" + (inst ? "L" + x.owner + ";" : "") + ")" + x.desc : "(" + (inst ? "L" + x.owner + ";" : "") + x.desc + ")V";
        String key = "f " + hold + d;
        MethodNode m = stubs.get(key);
        if (m == null) {
            m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, (get ? "g" : "p") + stubs.size() + "_" + x.name, d, null, null);
            miss(m, x.owner + "." + x.name);
            Type t = Type.getType(x.desc);
            if (get) {
                m.instructions.add(new FieldInsnNode(Opcodes.GETSTATIC, gen_class, hold, x.desc));

                if (x.desc.equals("Ljava/util/Random;")) m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Miss", "rand_or", "(Ljava/util/Random;)Ljava/util/Random;", false));
                m.instructions.add(new InsnNode(t.getOpcode(Opcodes.IRETURN)));
            } else {
                m.instructions.add(new VarInsnNode(t.getOpcode(Opcodes.ILOAD), inst ? 1 : 0));
                m.instructions.add(new FieldInsnNode(Opcodes.PUTSTATIC, gen_class, hold, x.desc));
                m.instructions.add(new InsnNode(Opcodes.RETURN));
            }
            stubs.put(key, m);
        }
        stubbed++;
        return new MethodInsnNode(Opcodes.INVOKESTATIC, gen_class, m.name, m.desc, false);
    }
    final Map<String, String> hold_fields = new TreeMap<>();

    InsnList get_mc() {
        InsnList il = new InsnList();
        ClassNode mc = g7.get("net/minecraft/client/Minecraft");
        boolean plain = mc == null;
        if (mc != null) for (MethodNode m : mc.methods) if (m.name.equals("getMinecraft") && m.desc.equals("()Lnet/minecraft/client/Minecraft;")) plain = true;
        if (plain) { il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "net/minecraft/client/Minecraft", "getMinecraft", "()Lnet/minecraft/client/Minecraft;", false)); return il; }
        il.add(new LdcInsnNode(Type.getObjectType(cur_class != null ? cur_class : "java/lang/Object")));
        il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "net/minecraft/client/Minecraft", "getMinecraft", "(Ljava/lang/Class;)Lnet/minecraft/client/Minecraft;", false));
        frames_needed = true;
        return il;
    }

    static final Set<String> ONE_NAMES = new HashSet<>(Arrays.asList("getMinecraft", "getInstance", "instance", "getServer"));
    String singleton(String desc) {
        if (!desc.startsWith("L")) return null;
        ClassNode c = g7.get(desc.substring(1, desc.length() - 1));
        if (c == null) return null;
        for (MethodNode m : c.methods)
            if ((m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PUBLIC)) == (Opcodes.ACC_STATIC | Opcodes.ACC_PUBLIC) && m.desc.equals("()" + desc) && ONE_NAMES.contains(m.name)) return m.name;
        return null;
    }

    static void miss(MethodNode m, String what) {
        m.instructions.add(new LdcInsnNode(what));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Miss", "once", "(Ljava/lang/String;)V", false));
    }
    static void dflt(MethodNode m, Type r) {

        if (r.getSort() == Type.OBJECT && STUBS.containsKey(r.getInternalName()) && !STUBS.get(r.getInternalName()).itf) {

            m.instructions.add(new TypeInsnNode(Opcodes.NEW, r.getInternalName()));
            m.instructions.add(new InsnNode(Opcodes.DUP));
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, r.getInternalName(), "<init>", "()V", false));
            m.instructions.add(new InsnNode(Opcodes.ARETURN));
            return;
        }

        String coll = EMPTY_OF.get(r.getDescriptor());

        if (coll != null && coll.startsWith("it/unimi/")) {
            m.instructions.add(new LdcInsnNode(coll.replace('/', '.')));
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Missing", "fresh", "(Ljava/lang/String;)Ljava/lang/Object;", false));
            m.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST, r.getInternalName()));
            m.instructions.add(new InsnNode(Opcodes.ARETURN));
            return;
        }
        if (coll != null) {
            m.instructions.add(new TypeInsnNode(Opcodes.NEW, coll));
            m.instructions.add(new InsnNode(Opcodes.DUP));
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, coll, "<init>", "()V", false));
            m.instructions.add(new InsnNode(Opcodes.ARETURN));
            return;
        }
        switch (r.getSort()) {
            case Type.VOID: m.instructions.add(new InsnNode(Opcodes.RETURN)); return;
            case Type.LONG: m.instructions.add(new InsnNode(Opcodes.LCONST_0)); break;
            case Type.FLOAT: m.instructions.add(new InsnNode(Opcodes.FCONST_0)); break;
            case Type.DOUBLE: m.instructions.add(new InsnNode(Opcodes.DCONST_0)); break;

            case Type.ARRAY: empty_array(m.instructions, r); break;
            case Type.OBJECT: m.instructions.add(new InsnNode(Opcodes.ACONST_NULL)); break;
            default: m.instructions.add(new InsnNode(Opcodes.ICONST_0));
        }
        m.instructions.add(new InsnNode(r.getOpcode(Opcodes.IRETURN)));
    }

    static void empty_array(InsnList il, Type r) {
        il.add(new InsnNode(Opcodes.ICONST_0));
        String comp = r.getDescriptor().substring(1);
        if (r.getDimensions() == 1 && r.getElementType().getSort() < Type.ARRAY) {
            int t;
            switch (r.getElementType().getSort()) {
                case Type.BOOLEAN: t = Opcodes.T_BOOLEAN; break;
                case Type.CHAR: t = Opcodes.T_CHAR; break;
                case Type.BYTE: t = Opcodes.T_BYTE; break;
                case Type.SHORT: t = Opcodes.T_SHORT; break;
                case Type.INT: t = Opcodes.T_INT; break;
                case Type.FLOAT: t = Opcodes.T_FLOAT; break;
                case Type.LONG: t = Opcodes.T_LONG; break;
                default: t = Opcodes.T_DOUBLE;
            }
            il.add(new IntInsnNode(Opcodes.NEWARRAY, t));
        } else il.add(new TypeInsnNode(Opcodes.ANEWARRAY, comp.startsWith("L") ? comp.substring(1, comp.length() - 1) : comp));
    }

    static final Map<String, String> EMPTY_OF = new HashMap<>();
    static {
        for (String t : new String[] { "Ljava/util/List;", "Ljava/util/Collection;", "Ljava/lang/Iterable;", "Ljava/util/ArrayList;" }) EMPTY_OF.put(t, "java/util/ArrayList");
        for (String t : new String[] { "Ljava/util/Set;", "Ljava/util/HashSet;" }) EMPTY_OF.put(t, "java/util/HashSet");
        for (String t : new String[] { "Ljava/util/Map;", "Ljava/util/HashMap;" }) EMPTY_OF.put(t, "java/util/HashMap");

        EMPTY_OF.put("Lit/unimi/dsi/fastutil/ints/Int2ObjectMap;", "it/unimi/dsi/fastutil/ints/Int2ObjectOpenHashMap");
        EMPTY_OF.put("Lit/unimi/dsi/fastutil/objects/Object2IntMap;", "it/unimi/dsi/fastutil/objects/Object2IntOpenHashMap");
        EMPTY_OF.put("Lit/unimi/dsi/fastutil/objects/Object2ObjectMap;", "it/unimi/dsi/fastutil/objects/Object2ObjectOpenHashMap");
        EMPTY_OF.put("Lit/unimi/dsi/fastutil/ints/IntList;", "it/unimi/dsi/fastutil/ints/IntArrayList");
        EMPTY_OF.put("Lit/unimi/dsi/fastutil/objects/ObjectList;", "it/unimi/dsi/fastutil/objects/ObjectArrayList");
    }

    static final Map<String, String> JDK_CALLS = new HashMap<>();
    static {
        JDK_CALLS.put("java/nio/file/FileSystems.newFileSystem(Ljava/net/URI;Ljava/util/Map;)Ljava/nio/file/FileSystem;", "openhouse/v7/Jdk");

        JDK_CALLS.put("net/minecraft/core/lang/I18n.initialize(Ljava/lang/String;)V", "openhouse/v7/Lang");
        JDK_CALLS.put("net/minecraft/core/lang/I18n.getInstance()Lnet/minecraft/core/lang/I18n;", "openhouse/v7/Lang");
        JDK_CALLS.put("java/nio/file/FileSystems.newFileSystem(Ljava/net/URI;Ljava/util/Map;Ljava/lang/ClassLoader;)Ljava/nio/file/FileSystem;", "openhouse/v7/Jdk");
    }

    static final Map<String, String[]> LIB_CALLS = new HashMap<>();
    static {
        String sbm = "org/useless/dragonfly/models/block/StaticBlockModel", sbm_d = "L" + sbm + ";";
        String att = "renderAttached(Lnet/minecraft/client/render/block/model/generic/BlockModelGeneric;Lnet/minecraft/client/render/tessellator/TessellatorGeneral;"
                + "Lnet/minecraft/core/world/WorldSource;Lnet/minecraft/core/world/pos/TilePosc;IIIDDDZZLnet/minecraft/client/render/texture/stitcher/IconCoordinate;)Z";
        String sta = "renderStandalone(Lnet/minecraft/client/render/block/model/generic/BlockModelGeneric;Lnet/minecraft/client/render/tessellator/TessellatorGeneral;"
                + "DDDIBLnet/minecraft/client/render/block/color/BlockColor;)Z";
        for (String o : new String[] { sbm, "org/useless/dragonfly/models/block/mojang/StaticBlockModelMojang" }) {
            LIB_CALLS.put(o + "." + att, new String[] { "openhouse/v7/JsonModel", "attached", sbm_d });
            LIB_CALLS.put(o + "." + sta, new String[] { "openhouse/v7/JsonModel", "standalone", sbm_d });
        }

        for (String o : new String[] { "org/useless/dragonfly/models/entity/StaticEntityModel", "org/useless/dragonfly/models/entity/mojang/StaticEntityModelMojang" })
            LIB_CALLS.put(o + ".render()V", new String[] { "openhouse/v7/EntityModel", "render", "Ljava/lang/Object;" });
    }

    void force_owner(MethodInsnNode x) {
        if (!OLD_FORCE.isEmpty() && OLD_FORCE.containsKey(x.owner)) x.owner = OLD_FORCE.get(x.owner);
    }

    static final String[] GL_CLASSES = { "GL11", "GL12", "GL13", "GL14", "GL15", "GL20", "GL21", "GL30", "GL31", "GL32", "GL33", "GL40", "GL41", "GL42", "GL43", "GL44", "GL45" };
    static Boolean lwjgl2;
    static ClassLoader gl_cl;
    static final Map<String, String[]> GL_FOUND = new java.util.concurrent.ConcurrentHashMap<>();
    static final Map<String, Boolean> GL_CORE = new java.util.concurrent.ConcurrentHashMap<>();
    static boolean core_gl(MethodInsnNode x) {
        return GL_CORE.computeIfAbsent(x.name + x.desc, k -> {
            try {
                Class<?> c = Class.forName("org.lwjgl.opengl.GL11C", false, Vt.class.getClassLoader());
                for (java.lang.reflect.Method m : c.getMethods()) if (m.getName().equals(x.name) && Type.getMethodDescriptor(m).equals(x.desc)) return true;
                return false;
            } catch (Throwable t) { return true; }
        });
    }
    boolean gl_call(MethodInsnNode x) {

        if (BACK) {
            if (!x.owner.equals("org/lwjgl/opengl/GL11")) return false;
            ClassNode gl = shim.get("openhouse/v7/Gl");
            if (gl == null) return false;
            for (MethodNode m : gl.methods) if (m.name.equals(x.name) && m.desc.equals(x.desc) && (m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PUBLIC)) == (Opcodes.ACC_STATIC | Opcodes.ACC_PUBLIC)) { x.owner = gl.name; return true; }

            if (core_gl(x)) return false;
            MethodNode st = stub_call(x);
            x.owner = gen_class; x.name = st.name; x.desc = st.desc;
            stubbed++;
            return true;
        }

        if (gl_cl == null) {
            String j = System.getProperty("vt.lwjgl2");
            try { gl_cl = j != null ? new java.net.URLClassLoader(new java.net.URL[] { new File(j).toURI().toURL() }, null) : Vt.class.getClassLoader(); }
            catch (Exception e) { gl_cl = Vt.class.getClassLoader(); }
        }
        ClassLoader cl = gl_cl;
        if (lwjgl2 == null) lwjgl2 = cl != null && cl.getResource("org/lwjgl/opengl/Display.class") != null;
        if (!lwjgl2) return false;
        String key = x.owner + "." + x.name + x.desc;
        String[] got = GL_FOUND.get(key);
        if (got == null) {
            got = new String[0];
            java.util.List<String> names = new java.util.ArrayList<>();
            names.add(x.name);
            String n = x.name;
            if (n.endsWith("v")) { n = n.substring(0, n.length() - 1); names.add(n); }
            for (String suf : new String[] { "ui", "f", "i", "d", "s", "b" }) if (n.endsWith(suf) && n.length() > suf.length() + 2) names.add(n.substring(0, n.length() - suf.length()));
            org.objectweb.asm.Type want = org.objectweb.asm.Type.getMethodType(x.desc);
            java.util.List<String> owners = new java.util.ArrayList<>();
            owners.add(x.owner);
            for (String g : GL_CLASSES) owners.add("org/lwjgl/opengl/" + g);
            look:
            for (String o : owners) {
                Class<?> c;
                try { c = Class.forName(o.replace('/', '.'), false, cl); } catch (Throwable t) { continue; }
                for (String nm : names) for (java.lang.reflect.Method m : c.getDeclaredMethods()) {
                    if (!m.getName().equals(nm) || !java.lang.reflect.Modifier.isStatic(m.getModifiers()) || !java.lang.reflect.Modifier.isPublic(m.getModifiers())) continue;
                    if (org.objectweb.asm.Type.getMethodDescriptor(m).equals(want.getDescriptor())) { got = new String[] { o, nm }; break look; }
                }
            }
            GL_FOUND.put(key, got);
        }
        if (got.length == 0 || got[0].equals(x.owner) && got[1].equals(x.name)) return false;
        x.owner = got[0]; x.name = got[1]; x.itf = false;
        return true;
    }

    void kind(MethodNode in_m, MethodInsnNode x, MethodNode fm, String fm_in) {
        int op = x.getOpcode();
        if (op != Opcodes.INVOKEVIRTUAL && op != Opcodes.INVOKEINTERFACE) return;

        if (BACK && fm != OBJ_ANY && (fm.access & Opcodes.ACC_STATIC) != 0) {
            Type[] a = Type.getArgumentTypes(x.desc);
            InsnList il = new InsnList();
            int base = in_m.maxLocals, size = 0;
            int[] at = new int[a.length];
            for (int i = 0; i < a.length; i++) { at[i] = base + size; size += a[i].getSize(); }
            for (int i = a.length - 1; i >= 0; i--) il.add(new VarInsnNode(a[i].getOpcode(Opcodes.ISTORE), at[i]));
            il.add(new InsnNode(Opcodes.POP));
            for (int i = 0; i < a.length; i++) il.add(new VarInsnNode(a[i].getOpcode(Opcodes.ILOAD), at[i]));
            in_m.instructions.insertBefore(x, il);
            in_m.maxLocals += size;
            x.setOpcode(Opcodes.INVOKESTATIC);
            x.owner = fm_in;
            x.itf = is_itf(fm_in);
            rewired++;
            return;
        }
        ClassNode c = g7.containsKey(x.owner) ? g7.get(x.owner) : shim.get(x.owner);
        if (c == null) return;
        boolean itf = (c.access & Opcodes.ACC_INTERFACE) != 0;
        if (itf && op == Opcodes.INVOKEVIRTUAL) { x.setOpcode(Opcodes.INVOKEINTERFACE); x.itf = true; }
        else if (!itf && op == Opcodes.INVOKEINTERFACE) { x.setOpcode(Opcodes.INVOKEVIRTUAL); x.itf = false; }
    }

    boolean one_instance(MethodInsnNode x) {
        ClassNode c = g7.get(x.owner);
        if (c == null) return false;
        MethodNode t = null;
        for (MethodNode m : c.methods) if (m.name.equals(x.name) && m.desc.equals(x.desc)) t = m;
        if (t == null || (t.access & Opcodes.ACC_STATIC) != 0) return false;
        String self = "L" + x.owner + ";";
        AbstractInsnNode get = null;
        int ways = 0;
        for (MethodNode m : c.methods) if ((m.access & Opcodes.ACC_STATIC) != 0 && (m.access & Opcodes.ACC_PUBLIC) != 0 && m.desc.equals("()" + self)) { get = new MethodInsnNode(Opcodes.INVOKESTATIC, x.owner, m.name, m.desc, false); ways++; }
        for (FieldNode f : c.fields) if ((f.access & Opcodes.ACC_STATIC) != 0 && (f.access & Opcodes.ACC_PUBLIC) != 0 && f.desc.equals(self)) { get = new FieldInsnNode(Opcodes.GETSTATIC, x.owner, f.name, f.desc); ways++; }
        if (ways != 1) return false;
        String key = "one " + x.owner + "." + x.name + x.desc;
        MethodNode h = adapters.get(key);
        if (h == null) {
            h = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "o" + adapters.size() + "_" + x.name, x.desc, null, null);
            h.instructions.add(get);
            int slot = 0;
            for (Type a : Type.getArgumentTypes(x.desc)) { h.instructions.add(new VarInsnNode(a.getOpcode(Opcodes.ILOAD), slot)); slot += a.getSize(); }
            h.instructions.add(new MethodInsnNode((c.access & Opcodes.ACC_INTERFACE) != 0 ? Opcodes.INVOKEINTERFACE : Opcodes.INVOKEVIRTUAL, x.owner, x.name, x.desc, (c.access & Opcodes.ACC_INTERFACE) != 0));
            h.instructions.add(new InsnNode(Type.getReturnType(x.desc).getOpcode(Opcodes.IRETURN)));
            h.maxLocals = slot;
            h.maxStack = slot + 2;
            adapters.put(key, h);
        }
        x.owner = gen_class; x.name = h.name; x.itf = false;
        adapted++;
        return true;
    }

    void call(MethodNode in_m, MethodInsnNode x, String where) {
        if (x.owner.startsWith("[")) return;
        if (BACK && x.getOpcode() == Opcodes.INVOKESTATIC && game(x.owner) && one_instance(x)) return;
        if (BACK && x.getOpcode() == Opcodes.INVOKESPECIAL && x.name.equals("<init>") && world_ctor(in_m, x)) return;
        if (BACK && x.getOpcode() == Opcodes.INVOKESPECIAL && x.name.equals("<init>") && game(x.owner) && new_swap(in_m, x)) return;
        if (BACK && x.getOpcode() == Opcodes.INVOKESPECIAL && !x.name.equals("<init>") && fwd_super(in_m, x)) return;
        if (BACK && x.getOpcode() == Opcodes.INVOKEVIRTUAL && own_moved(x)) return;
        if (!BACK && x.getOpcode() == Opcodes.INVOKESPECIAL && !x.name.equals("<init>") && game(x.owner) && shaped_super(in_m, x)) return;

        boolean shim_own = cur_class != null && cur_class.startsWith("openhouse/v7/");
        String jdk = !shim_own && x.getOpcode() == Opcodes.INVOKESTATIC ? JDK_CALLS.get(x.owner + "." + x.name + x.desc) : null;

        if (jdk != null && x.name.equals("getInstance") && cur_class != null && cur_class.startsWith("openhouse/")) jdk = null;
        if (jdk != null) { x.owner = jdk; x.itf = false; rewired++; return; }
        if (x.getOpcode() == Opcodes.INVOKESTATIC && x.owner.startsWith("org/lwjgl/opengl/") && gl_call(x)) { rewired++; return; }

        String me = cur_node != null ? cur_node.name : cur_class;
        if (me != null && me.startsWith("turniplabs/halplibe/") && x.name.equals("forEach") && x.desc.equals("(Ljava/util/function/Consumer;)V")
                && (x.owner.equals("java/util/List") || x.owner.equals("java/util/ArrayList") || x.owner.equals("java/lang/Iterable") || x.owner.equals("java/util/Collection"))) {
            x.setOpcode(Opcodes.INVOKESTATIC); x.owner = "openhouse/v7/Miss"; x.name = "each"; x.desc = "(Ljava/lang/Iterable;Ljava/util/function/Consumer;)V"; x.itf = false;
            rewired++;
            return;
        }

        String[] lc = !shim_own && x.getOpcode() != Opcodes.INVOKESTATIC ? LIB_CALLS.get(x.owner + "." + x.name + x.desc) : null;

        if (lc == null && !shim_own && x.getOpcode() != Opcodes.INVOKESTATIC && x.owner.startsWith("org/useless/dragonfly/")) {
            int n = Type.getArgumentTypes(x.desc).length;
            for (Map.Entry<String, String[]> e : LIB_CALLS.entrySet()) {
                String k = e.getKey();
                int par = k.indexOf('(');
                if (k.startsWith(x.owner + "." + x.name + "(") && par == (x.owner + "." + x.name).length() && Type.getArgumentTypes(k.substring(par)).length == n && n > 0) { lc = e.getValue(); break; }
            }
        }
        if (lc != null) {
            x.setOpcode(Opcodes.INVOKESTATIC); x.owner = lc[0]; x.name = lc[1]; x.desc = "(" + lc[2] + x.desc.substring(1); x.itf = false;
            rewired++;
            return;
        }

        if (x.getOpcode() == Opcodes.INVOKEVIRTUAL && WRAP_SWAP != null && WRAP_SWAP.containsValue(x.owner)) { x.setOpcode(Opcodes.INVOKEINTERFACE); x.itf = true; }

        if (x.name.equals("copyUnpooled") && x.desc.equals("()Lnet/minecraft/core/util/pool/Poolable;") && x.getOpcode() != Opcodes.INVOKESTATIC) {
            in_m.instructions.set(x, new InsnNode(Opcodes.NOP));
            rewired++;
            return;
        }

        if ((x.getOpcode() == Opcodes.INVOKEINTERFACE || x.getOpcode() == Opcodes.INVOKESTATIC && x.itf) && own.containsKey(x.owner)) {
            ClassNode oc = own.get(x.owner);
            MethodNode om = null;
            for (MethodNode m : oc.methods) if (m.name.equals(x.name) && m.desc.equals(x.desc)) om = m;
            if (BACK && om != null && is_mixin(oc) && accessor_as_field(in_m, x, oc, om, where)) return;
            if (DEAD_ACC.contains(x.owner + "." + x.name + x.desc) || om != null && is_mixin(oc) && accessor_dead(oc, om)) {
                String[] si = inv_stand_in(x, oc, om);
                if (si != null) { x.setOpcode(Opcodes.INVOKESTATIC); x.owner = si[0]; x.name = si[1]; x.desc = si[2]; x.itf = false; rewired++; return; }
                MethodNode st = stub_call(x);
                x.setOpcode(Opcodes.INVOKESTATIC); x.owner = gen_class; x.name = st.name; x.desc = st.desc; x.itf = false;
                stubbed++;
                return;
            }
        }

        if (x.name.equals("<init>") && x.owner.startsWith(LAYER) && shim.containsKey(x.owner) && find(x.owner, "<init>", x.desc) == null) {
            if (layer_ctor(in_m, x)) return;
        }
        if (!game(x.owner)) {

            String go = own.containsKey(x.owner) && (BACK || x.getOpcode() != Opcodes.INVOKESTATIC) && !x.name.equals("<init>") ? game_owner(x.owner, x.name, x.desc, true) : null;

            if (go == null && BACK && x.getOpcode() == Opcodes.INVOKESPECIAL && !x.name.equals("<init>") && shim.containsKey(x.owner) && find(x.owner, x.name, x.desc) == null)
                go = game_owner(x.owner, x.name, x.desc, true);
            if (go == null) return;

            if (!known_class(go) && known_class(moved(go))) go = moved(go);

            if (!known_class(go)) {

                String p = go;
                for (int k = 0; k < 20 && p != null && !known_class(p); k++) p = parent(p);
                if (p == null || find(p, x.name, x.desc) == null) stub(go).methods.merge(x.name + x.desc, Opcodes.INVOKEVIRTUAL, (a, b) -> a);
                return;
            }
            MethodNode gm = find(go, x.name, x.desc);
            if (gm != null) { open_method(gm, found_in, true); return; }
            x.owner = go;
        }
        if (!known_class(x.owner) && fuzzy_owner_call(in_m, x)) return;
        if (!known_class(x.owner)) {
            unresolved.merge("class " + x.owner, 1, Integer::sum);
            NEED.merge(x.owner + "." + x.name + x.desc, 1, Integer::sum);
            Stub st = stub(x.owner);
            if (x.getOpcode() == Opcodes.INVOKEINTERFACE) st.itf = true;
            st.methods.merge(x.name + x.desc, x.getOpcode(), (a, b) -> a);
            return;
        }
        if (BACK && over_call(x)) return;
        MethodNode fm = find(x.owner, x.name, x.desc);
        if (fm != null) {
            open_method(fm, found_in, x.getOpcode() == Opcodes.INVOKESPECIAL && !x.name.equals("<init>"));

            String fm_in = found_in;
            force_owner(x);
            kind(in_m, x, fm, fm_in);
            return;
        }

        if (x.getOpcode() == Opcodes.INVOKESTATIC && g7.containsKey(x.owner)) {
            String head = x.desc.substring(0, x.desc.indexOf(')')), ret = x.desc.substring(x.desc.indexOf(')') + 1);
            for (MethodNode m : g7.get(x.owner).methods) {
                if (!m.name.equals(x.name) || (m.access & Opcodes.ACC_STATIC) == 0 || !m.desc.endsWith(")" + ret)) continue;
                boolean cls = m.desc.equals(head + "Ljava/lang/Class;)" + ret), obj = m.desc.equals(head + "Ljava/lang/Object;)" + ret);
                if (!cls && !obj) continue;

                if (obj) { boolean also = false; for (MethodNode m2 : g7.get(x.owner).methods) if (m2.name.equals(x.name) && m2.desc.equals(head + "Ljava/lang/Class;)" + ret)) also = true; if (also) continue; }

                in_m.instructions.insertBefore(x, cur_class != null ? new LdcInsnNode(Type.getObjectType(cur_class)) : new LdcInsnNode(Type.getObjectType("java/lang/Object")));
                x.desc = m.desc;
                in_m.maxStack += 1;
                open_method(m, found_in, false);
                rewired++;
                return;
            }
        }

        if (!OLD_M.isEmpty() && !x.name.startsWith("<")) for (String anc : ancestors(x.owner)) {
            String on = OLD_M.get(anc + " " + x.name + " " + x.desc);
            if (on == null) continue;
            MethodNode om = find(x.owner, on, x.desc);
            if (om == null) continue;
            x.name = on;
            open_method(om, found_in, x.getOpcode() == Opcodes.INVOKESPECIAL);
            force_owner(x);
            rewired++;
            return;
        }

        for (int pass = 0; pass < (BETA || OLD_C.isEmpty() ? 1 : 2); pass++)
        for (String anc : ancestors(x.owner)) for (String sh : BETA ? stand_in_names(anc) : pass == 1 ? stand_in_names(anc).subList(1, stand_in_names(anc).size()) : Collections.singletonList("openhouse/v7/S" + anc.substring(anc.lastIndexOf('/') + 1))) {
            ClassNode sc = shim.get(sh);
            if (sc == null) continue;
            String sd = x.getOpcode() == Opcodes.INVOKESTATIC ? x.desc : "(L" + anc + ";" + x.desc.substring(1);

            String sdt = BETA || !OLD_FORCE.isEmpty() ? to_target(sd) : sd;
            for (MethodNode m : sc.methods) if (m.name.equals(x.name) && (m.desc.equals(sd) || to_target(m.desc).equals(sdt))) {

                if (sh.equals(cur_class) && m.name.equals(in_m.name) && to_target(m.desc).equals(to_target(in_m.desc))) continue;

                x.setOpcode(Opcodes.INVOKESTATIC); x.owner = sh; x.desc = m.desc.equals(sd) ? (OLD_FORCE.isEmpty() ? sd : to_target(sd)) : sdt; x.itf = false; rewired++;
                return;
            }

            String er = erase(sd);
            if (!er.equals(sd)) for (MethodNode m : sc.methods) if (m.name.equals(x.name) && m.desc.equals(er)) {
                Type want = Type.getReturnType(sd);
                x.setOpcode(Opcodes.INVOKESTATIC); x.owner = sh; x.desc = er; x.itf = false; rewired++;
                if (!Type.getReturnType(er).equals(want) && want.getSort() == Type.OBJECT) in_m.instructions.insert(x, new TypeInsnNode(Opcodes.CHECKCAST, want.getInternalName()));
                return;
            }

            if (!OLD_C.isEmpty() && sd.contains("L" + LAYER) && sin_conv(in_m, x, sc, sh, sd)) return;
        }

        if (!x.name.equals("<init>")) {
            final String xdesc8 = x.desc;
            String args = x.desc.substring(0, x.desc.indexOf(')') + 1);
            boolean stat = x.getOpcode() == Opcodes.INVOKESTATIC;
            for (String anc : ancestors(x.owner)) {
                ClassNode c = g7.get(anc);
                if (c == null) continue;
                for (MethodNode m : c.methods) {
                    if (!m.name.equals(x.name) || !m.desc.startsWith(args) || m.desc.equals(x.desc) || ((m.access & Opcodes.ACC_STATIC) != 0) != stat) continue;

                    if (Type.getReturnType(x.desc).getSort() == Type.VOID && find(x.owner, x.name, m.desc) != null) {
                        open_method(find(x.owner, x.name, m.desc), found_in, x.getOpcode() == Opcodes.INVOKESPECIAL);
                        x.desc = m.desc;
                        in_m.instructions.insert(x, new InsnNode(Type.getReturnType(m.desc).getSize() == 2 ? Opcodes.POP2 : Opcodes.POP));
                        rewired++;
                        return;
                    }

                    Type have_r = Type.getReturnType(m.desc), want_r = Type.getReturnType(x.desc);

                    if (BACK && have_r.getSort() == Type.OBJECT && want_r.getSort() == Type.OBJECT && !stat && have_r.getInternalName().equals(x.owner)
                            && was_a(x.owner, want_r.getInternalName()) && !is_a(x.owner, want_r.getInternalName())) {
                        MethodNode self = find(x.owner, x.name, m.desc);
                        if (self != null && self != OBJ_ANY) {
                            open_method(self, found_in, x.getOpcode() == Opcodes.INVOKESPECIAL);
                            x.desc = m.desc;
                            fluent.add(x);
                            rewired++;
                            return;
                        }
                    }
                    if (have_r.getSort() == Type.OBJECT && want_r.getSort() == Type.OBJECT && is_a(have_r.getInternalName(), want_r.getInternalName())) {
                        MethodNode sub = find(x.owner, x.name, m.desc);
                        if (sub != null && sub != OBJ_ANY) {
                            open_method(sub, found_in, x.getOpcode() == Opcodes.INVOKESPECIAL);
                            x.desc = m.desc;
                            rewired++;
                            return;
                        }
                    }
                    String[] cv = converter(Type.getReturnType(m.desc).getDescriptor(), Type.getReturnType(x.desc).getDescriptor());
                    if (cv == null) continue;
                    MethodNode fm2 = find(x.owner, x.name, m.desc);
                    if (fm2 == null) continue;
                    open_method(fm2, found_in, x.getOpcode() == Opcodes.INVOKESPECIAL);
                    x.desc = m.desc;

                    Type orig_r = Type.getReturnType(xdesc8);
                    if (orig_r.getSort() == Type.OBJECT && !Type.getReturnType(cv[2]).equals(orig_r)) in_m.instructions.insert(x, new TypeInsnNode(Opcodes.CHECKCAST, orig_r.getInternalName()));
                    in_m.instructions.insert(x, new MethodInsnNode(Opcodes.INVOKESTATIC, cv[0], cv[1], cv[2], false));
                    rewired++;
                    return;
                }
            }
        }

        String rn = RENAMES.get(x.name);
        if (rn != null && !rn.equals(x.name) && !x.name.equals("<init>")) {
            MethodNode t = find(x.owner, rn, x.desc);
            if (t != null && t != OBJ_ANY && ((t.access & Opcodes.ACC_STATIC) != 0) == (x.getOpcode() == Opcodes.INVOKESTATIC)) {
                open_method(t, found_in, x.getOpcode() == Opcodes.INVOKESPECIAL);
                x.name = rn;
                force_owner(x);
                rewired++;
                return;
            }
        }
        String d7x = x.desc.replace(POSC, "III").replace(POS, "III");

        Type[] a8 = Type.getArgumentTypes(x.desc);
        String cut = a8.length > 0 && a8[a8.length - 1].getSort() == Type.INT ? minus_last_int(d7x) : null;

        String ids = block_ids(d7x), ids_cut = ids != null && cut != null ? block_ids(cut) : null;
        for (String d7 : new String[] { d7x.equals(x.desc) ? null : d7x, cut, ids, ids_cut }) if (d7 != null && !x.name.equals("<init>")) {

            List<String> names = new ArrayList<>(Arrays.asList(x.name, RENAMES.get(x.name)));
            if (!OLD_M.isEmpty()) for (String anc : ancestors(x.owner)) { String on = OLD_M.get(anc + " " + x.name + " " + d7); if (on != null && !names.contains(on)) names.add(on); }
            for (String n7 : names) {
                if (n7 == null) continue;
                MethodNode t = find(x.owner, n7, d7);
                if (t == null || t == OBJ_ANY || ((t.access & Opcodes.ACC_STATIC) != 0) != (x.getOpcode() == Opcodes.INVOKESTATIC)) continue;

                if (x.getOpcode() == Opcodes.INVOKESPECIAL) { unpack_inline(in_m, x, n7, d7); adapted++; return; }
                MethodNode a = adapter(x, n7, d7);
                x.setOpcode(Opcodes.INVOKESTATIC);
                x.owner = gen_class;
                x.name = a.name;
                x.desc = a.desc;
                x.itf = false;
                adapted++;
                return;
            }
        }
        if (!x.name.equals("<init>") && retyped_args(in_m, x)) return;
        if (!x.name.equals("<init>") && layer_args(in_m, x)) return;

        if (!x.name.equals("<init>") && a8.length > 0) {
            String ret = Type.getReturnType(x.desc).getDescriptor();
            Type last = a8[a8.length - 1];
            if ((last.getSort() == Type.OBJECT || last.getSort() == Type.ARRAY) && !last.getDescriptor().equals(POS) && !last.getDescriptor().equals(POSC)) {
                StringBuilder d = new StringBuilder("(");
                for (int i = 0; i < a8.length - 1; i++) d.append(a8[i].getDescriptor());
                String d7 = d.append(')').append(ret).toString();
                MethodNode t = find(x.owner, x.name, d7);
                if (t != null && t != OBJ_ANY && ((t.access & Opcodes.ACC_STATIC) != 0) == (x.getOpcode() == Opcodes.INVOKESTATIC)) {
                    open_method(t, found_in, x.getOpcode() == Opcodes.INVOKESPECIAL);
                    in_m.instructions.insertBefore(x, new InsnNode(Opcodes.POP));
                    x.desc = d7;
                    rewired++;
                    return;
                }
            }
            if (a8.length == 2 && a8[0].getSort() >= Type.ARRAY && a8[1].getSort() >= Type.ARRAY && !a8[0].equals(a8[1])) {
                String d7 = "(" + a8[1].getDescriptor() + a8[0].getDescriptor() + ")" + ret;
                MethodNode t = find(x.owner, x.name, d7);
                if (t != null && t != OBJ_ANY && ((t.access & Opcodes.ACC_STATIC) != 0) == (x.getOpcode() == Opcodes.INVOKESTATIC)) {
                    open_method(t, found_in, x.getOpcode() == Opcodes.INVOKESPECIAL);
                    in_m.instructions.insertBefore(x, new InsnNode(Opcodes.SWAP));
                    x.desc = d7;
                    rewired++;
                    return;
                }
            }
        }

        if (x.desc.contains("Ljava/lang/CharSequence;") && !x.name.equals("<init>")) {
            String args = x.desc.substring(1, x.desc.indexOf(')')), ret = x.desc.substring(x.desc.indexOf(')') + 1);
            String d7 = "(" + args.replace("Ljava/lang/CharSequence;", "Ljava/lang/String;") + ")" + ret;
            String n7 = x.name;
            MethodNode t = find(x.owner, n7, d7);

            if (t == null && !OLD_M.isEmpty()) for (String anc : ancestors(x.owner)) {
                String on = OLD_M.get(anc + " " + x.name + " " + d7);
                if (on != null && (t = find(x.owner, on, d7)) != null) { n7 = on; break; }
            }

            if (t == null) { String gn = "get" + Character.toUpperCase(x.name.charAt(0)) + x.name.substring(1); if ((t = find(x.owner, gn, d7)) != null) n7 = gn; }
            if (t != null && t != OBJ_ANY && ((t.access & Opcodes.ACC_STATIC) != 0) == (x.getOpcode() == Opcodes.INVOKESTATIC)) {
                open_method(t, found_in, false);
                MethodNode ad = text_adapter(x, n7, d7);
                x.setOpcode(Opcodes.INVOKESTATIC); x.owner = gen_class; x.name = ad.name; x.desc = ad.desc; x.itf = false;
                rewired++;
                return;
            }
        }

        if (x.getOpcode() != Opcodes.INVOKESTATIC && x.desc.startsWith("()") && !x.name.equals("<init>"))
            for (String o = x.owner; o != null && g7.containsKey(o); o = g7.get(o).superName)
                for (FieldNode f : g7.get(o).fields)
                    if (f.name.equals(x.name) && f.desc.equals(Type.getReturnType(x.desc).getDescriptor()) && (f.access & Opcodes.ACC_STATIC) == 0) {
                        open_field(f, o, false);
                        in_m.instructions.set(x, new FieldInsnNode(Opcodes.GETFIELD, o, f.name, f.desc));
                        rewired++;
                        return;
                    }
        if (BACK && pack_call(in_m, x)) return;
        if (BACK && less_tess(in_m, x)) return;
        if (!x.name.equals("<init>") && fuzzy_call(in_m, x)) return;
        unresolved.merge("method " + x.owner + "." + x.name + x.desc, 1, Integer::sum);
        if (x.name.equals("<init>")) {

            String key = "method " + x.owner + "." + x.name + x.desc, was = x.owner + x.name + x.desc;
            ctor(in_m, x);
            if (!was.equals(x.owner + x.name + x.desc)) unresolved.computeIfPresent(key, (k, n) -> n > 1 ? n - 1 : null);
            else if (BACK) ctor_fallback(in_m, x);
            return;
        }
        MethodNode st = stub_call(x);
        x.setOpcode(Opcodes.INVOKESTATIC); x.owner = gen_class; x.name = st.name; x.desc = st.desc; x.itf = false;
        stubbed++;
    }

    final List<String> guesses = new ArrayList<>();
    int guessed;

    void guess(String kind, String from, String to, double score) {
        String s = kind + " " + from + " -> " + to + String.format(Locale.ROOT, " (%.2f)", score);
        if (cur_hook != null) maybe.putIfAbsent(cur_hook, "guessed a " + kind.replaceAll(" \\(.*", "") + " it uses");
        if (guesses.contains(s)) return;
        guesses.add(s);
        Fuzzy.guessed(kind, from, to, score);
        guessed++;
    }

    boolean is_a(String from, String to) {
        return from.equals(to) || to.equals("java/lang/Object") || ancestors(from).contains(to) || sub_type(from, to);
    }
    static boolean int_like(int s) { return s == Type.INT || s == Type.SHORT || s == Type.BYTE || s == Type.CHAR; }

    static int widen(Type from, Type to) {
        int f = from.getSort(), t = to.getSort();
        if (f == t || int_like(f) && t == Type.INT) return Opcodes.NOP;
        if (int_like(f)) return t == Type.LONG ? Opcodes.I2L : t == Type.FLOAT ? Opcodes.I2F : t == Type.DOUBLE ? Opcodes.I2D : -1;
        if (f == Type.LONG) return t == Type.FLOAT ? Opcodes.L2F : t == Type.DOUBLE ? Opcodes.L2D : -1;
        if (f == Type.FLOAT) return t == Type.DOUBLE ? Opcodes.F2D : -1;
        return -1;
    }

    int arg_fit(Type have, Type want) {
        if (have.equals(want)) return 0;
        int hs = have.getSort(), ws = want.getSort();
        if (hs >= Type.ARRAY && ws >= Type.ARRAY) {
            if (hs == Type.OBJECT && ws == Type.OBJECT && is_a(have.getInternalName(), want.getInternalName())) return 0;
            if (converter(have.getDescriptor(), want.getDescriptor()) != null) return 1;
            if (have.getDescriptor().equals("Ljava/lang/CharSequence;") && want.getDescriptor().equals("Ljava/lang/String;")) return 1;
            return -1;
        }
        if (hs < Type.ARRAY && ws < Type.ARRAY && hs != Type.VOID && ws != Type.VOID) { int w = widen(have, want); return w < 0 ? -1 : w == Opcodes.NOP ? 0 : 1; }

        if (BACK && hs != Type.VOID && ws != Type.VOID && converter(have.getDescriptor(), want.getDescriptor()) != null) return 1;
        return -1;
    }

    int ret_fit(Type have, Type want) {
        if (have.equals(want)) return 0;
        if (want.getSort() == Type.VOID) return 1;
        if (have.getSort() == Type.VOID) return -1;
        return arg_fit(have, want);
    }

    void convert(InsnList il, Type have, Type want) {
        if (have.equals(want)) return;
        if (want.getSort() == Type.VOID) { if (have.getSort() != Type.VOID) il.add(new InsnNode(have.getSize() == 2 ? Opcodes.POP2 : Opcodes.POP)); return; }
        if (have.getSort() < Type.ARRAY && (want.getSort() < Type.ARRAY || !BACK)) { int w = widen(have, want); if (w != Opcodes.NOP && w > 0) il.add(new InsnNode(w)); return; }
        if (have.getSort() == Type.OBJECT && want.getSort() == Type.OBJECT && is_a(have.getInternalName(), want.getInternalName())) return;
        if (have.getDescriptor().equals("Ljava/lang/CharSequence;") && want.getDescriptor().equals("Ljava/lang/String;")) {
            il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "java/lang/String", "valueOf", "(Ljava/lang/Object;)Ljava/lang/String;", false));
            return;
        }
        String[] cv = converter(have.getDescriptor(), want.getDescriptor());
        if (cv != null) {
            il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, cv[0], cv[1], cv[2], false));
            if (want.getSort() == Type.OBJECT && !Type.getReturnType(cv[2]).equals(want)) il.add(new TypeInsnNode(Opcodes.CHECKCAST, want.getInternalName()));
        }
    }
    boolean is_itf(String o) { ClassNode c = g7.containsKey(o) ? g7.get(o) : shim.get(o); return c != null && (c.access & Opcodes.ACC_INTERFACE) != 0; }

    boolean sin_conv(MethodNode in_m, MethodInsnNode x, ClassNode sc, String sh, String sd) {
        String hd = OLD_FORCE.isEmpty() ? sd : to_target(sd);
        Type[] have = Type.getArgumentTypes(hd);
        Type hr = Type.getReturnType(hd);
        for (MethodNode m : sc.methods) {
            if (!m.name.equals(x.name) || (m.access & Opcodes.ACC_STATIC) == 0) continue;
            Type[] want = Type.getArgumentTypes(m.desc);
            if (want.length != have.length) continue;
            int conv = 0;
            boolean ok = true;
            for (int i = 0; i < want.length && ok; i++) {
                Type h = Type.getType(to_target(have[i].getDescriptor())), w = Type.getType(to_target(want[i].getDescriptor()));
                int f = arg_fit(h, w);
                if (f < 0) ok = false; else conv += f;
            }
            if (!ok) continue;
            int rf = ret_fit(Type.getType(to_target(Type.getReturnType(m.desc).getDescriptor())), Type.getType(to_target(hr.getDescriptor())));
            if (rf < 0 || conv + rf == 0) continue;
            String key = "sinconv:" + sh + "." + m.name + m.desc + "<" + hd;
            MethodNode h = adapters.get(key);
            if (h == null) {
                h = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "s" + adapters.size() + "_" + x.name, hd, null, null);
                int slot = 0;
                for (int i = 0; i < have.length; i++) {
                    h.instructions.add(new VarInsnNode(have[i].getOpcode(Opcodes.ILOAD), slot));
                    convert(h.instructions, Type.getType(to_target(have[i].getDescriptor())), Type.getType(to_target(want[i].getDescriptor())));
                    slot += have[i].getSize();
                }
                h.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, sh, m.name, m.desc, false));
                convert(h.instructions, Type.getType(to_target(Type.getReturnType(m.desc).getDescriptor())), Type.getType(to_target(hr.getDescriptor())));
                h.instructions.add(new InsnNode(hr.getOpcode(Opcodes.IRETURN)));
                h.maxLocals = slot;
                h.maxStack = slot * 2 + 6;
                adapters.put(key, h);
            }
            x.setOpcode(Opcodes.INVOKESTATIC); x.owner = gen_class; x.name = h.name; x.desc = hd; x.itf = false;
            adapted++;
            return true;
        }
        return false;
    }

    Object[] pick_method(MethodInsnNode x) {
        if (x.name.startsWith("<") || x.name.length() < 3 || JDK_NAMES.contains(x.name)) return null;
        boolean stat = x.getOpcode() == Opcodes.INVOKESTATIC;
        Type[] want = Type.getArgumentTypes(x.desc);
        Type wr = Type.getReturnType(x.desc);
        List<Object[]> cands = new ArrayList<>();
        List<Double> scores = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (String anc : ancestors(x.owner)) {
            ClassNode c = g7.containsKey(anc) ? g7.get(anc) : shim.get(anc);
            if (c == null) continue;
            for (MethodNode m : c.methods) {
                if (m.name.startsWith("<") || (m.access & (Opcodes.ACC_SYNTHETIC | Opcodes.ACC_BRIDGE)) != 0) continue;
                if (((m.access & Opcodes.ACC_STATIC) != 0) != stat || !seen.add(m.name + m.desc)) continue;
                double s = Fuzzy.name(x.name, m.name);
                if (s < 0.5) continue;
                Type[] have = Type.getArgumentTypes(m.desc);
                if (have.length != want.length) continue;

                if (in_g8(anc, m.name, have.length)) continue;
                int conv = 0;
                boolean ok = true;
                for (int i = 0; i < want.length && ok; i++) { int f = arg_fit(want[i], have[i]); if (f < 0) ok = false; else conv += f; }
                if (!ok) continue;
                int rf = ret_fit(Type.getReturnType(m.desc), wr);
                if (rf < 0) continue;
                conv += rf;

                cands.add(new Object[] { anc, m, conv });
                scores.add(s - 0.01 * conv);
            }
        }
        Object[] w = Fuzzy.pick(cands, scores);
        String how = "name";
        double score = w == null ? 0 : scores.get(cands.indexOf(w));

        if (w == null) {
            Object[] byc = by_code(x, stat, want, wr);
            if (byc == null) return null;
            w = new Object[] { byc[0], byc[1], byc[2] };
            score = (Double) byc[3];
            how = (String) byc[4];
        }
        return new Object[] { w[0], w[1], w[2], score, how };
    }

    boolean fuzzy_call(MethodNode in_m, MethodInsnNode x) {
        Object[] w = pick_method(x);
        if (w == null) return false;
        boolean stat = x.getOpcode() == Opcodes.INVOKESTATIC, special = x.getOpcode() == Opcodes.INVOKESPECIAL;
        Type[] want = Type.getArgumentTypes(x.desc);
        Type wr = Type.getReturnType(x.desc);
        double score = (Double) w[3];
        String how = (String) w[4];
        String anc = (String) w[0];
        MethodNode m = (MethodNode) w[1];
        int conv = (Integer) w[2];
        String from = x.owner + "." + x.name + x.desc;
        if (!how.equals("name")) from = from + " [" + how + "]";
        if (conv == 0) {

            open_method(m, anc, special);
            x.name = m.name;
            x.desc = m.desc;
            if (is_itf(anc) && !stat && !special) { x.setOpcode(Opcodes.INVOKEINTERFACE); x.owner = anc; x.itf = true; }
            guess("method", from, anc + "." + m.name + m.desc, score);
            rewired++;
            return true;
        }

        if (special) return false;
        open_method(m, anc, false);
        String ad = stat ? x.desc : "(L" + x.owner + ";" + x.desc.substring(1);
        String key = "fuzzy:" + x.owner + "." + x.name + x.desc + (stat ? "S" : "");
        MethodNode h = adapters.get(key);
        if (h == null) {
            h = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "f" + adapters.size() + "_" + x.name, ad, null, null);
            Type[] have = Type.getArgumentTypes(m.desc);
            int slot = 0;
            if (!stat) { h.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0)); slot = 1; }
            for (int i = 0; i < want.length; i++) {
                h.instructions.add(new VarInsnNode(want[i].getOpcode(Opcodes.ILOAD), slot));
                convert(h.instructions, want[i], have[i]);
                slot += want[i].getSize();
            }
            boolean itf = is_itf(anc);
            int op = stat ? Opcodes.INVOKESTATIC : itf ? Opcodes.INVOKEINTERFACE : Opcodes.INVOKEVIRTUAL;
            h.instructions.add(new MethodInsnNode(op, stat || itf ? anc : x.owner, m.name, m.desc, itf));
            convert(h.instructions, Type.getReturnType(m.desc), wr);
            h.instructions.add(new InsnNode(wr.getOpcode(Opcodes.IRETURN)));
            h.maxLocals = slot;
            h.maxStack = slot * 2 + 6;
            adapters.put(key, h);
        }
        x.setOpcode(Opcodes.INVOKESTATIC); x.owner = gen_class; x.name = h.name; x.desc = h.desc; x.itf = false;
        guess("method", from, anc + "." + m.name + m.desc + " (converted)", score);
        adapted++;
        return true;
    }

    Print print8(MethodInsnNode x, Type[] want) {
        Map<String, List<String[]>> t = Print.g8();
        if (t.isEmpty()) return null;
        for (String anc : ancestors(x.owner)) {
            List<String> names = new ArrayList<>(Collections.singletonList(anc));
            stand_in_names(anc);
            if (NEW_OF != null) names.addAll(NEW_OF.getOrDefault(anc, Collections.emptyList()));
            for (String o : names) {
                List<String[]> l = t.get(o + " " + x.name);
                if (l == null) continue;
                String[] one = null;
                int n = 0;
                for (String[] e : l) if (Type.getArgumentTypes(e[0]).length == want.length) { n++; one = e; if (e[0].equals(x.desc)) { n = 1; break; } }
                if (n == 1) return one[1].equals("-") ? null : Print.decode(one[1]);
            }
        }
        return null;
    }

    boolean in_g8(String owner, String name, int args) {
        Map<String, List<String[]>> t = Print.g8();
        for (String anc : ancestors(owner)) {
            List<String> names = new ArrayList<>(Collections.singletonList(anc));
            stand_in_names(anc);
            if (NEW_OF != null) names.addAll(NEW_OF.getOrDefault(anc, Collections.emptyList()));
            for (String o : names) {
                List<String[]> l = t.get(o + " " + name);
                if (l != null) for (String[] e : l) if (Type.getArgumentTypes(e[0]).length == args) return true;
            }
        }
        return false;
    }

    Object[] by_code(MethodInsnNode x, boolean stat, Type[] want, Type wr) {
        Print p8 = print8(x, want);
        if (p8 == null || p8.len < 6) return null;
        List<Object[]> cands = new ArrayList<>();
        List<Double> sc = new ArrayList<>();
        List<String> ev = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (String anc : ancestors(x.owner)) {
            if (!g7.containsKey(anc)) continue;
            ClassNode code = code7(anc);
            if (code == null) continue;
            for (MethodNode m : code.methods) {
                if (m.name.startsWith("<") || (m.access & (Opcodes.ACC_SYNTHETIC | Opcodes.ACC_BRIDGE | Opcodes.ACC_ABSTRACT)) != 0) continue;
                if (((m.access & Opcodes.ACC_STATIC) != 0) != stat || !seen.add(m.name + m.desc)) continue;
                Type[] have = Type.getArgumentTypes(m.desc);
                if (have.length != want.length) continue;
                int conv = 0;
                boolean ok = true;
                for (int i = 0; i < want.length && ok; i++) { int f = arg_fit(want[i], have[i]); if (f < 0) ok = false; else conv += f; }
                if (!ok) continue;
                int rf = ret_fit(Type.getReturnType(m.desc), wr);
                if (rf < 0) continue;
                conv += rf;
                if (Fuzzy.opposites(x.name, m.name) || in_g8(anc, m.name, have.length)) continue;
                Print pm = Print.of(m);
                double cs = Print.sim(p8, pm);
                if (cs < 0.55) continue;
                double ns = Fuzzy.name(x.name, m.name);

                boolean weak = Math.min(p8.len, pm.len) < 12 && ns < 0.3;
                cands.add(new Object[] { anc, m, conv, cs, weak });
                sc.add(0.75 * cs + 0.25 * ns - 0.01 * conv);
                ev.add(String.format(Locale.ROOT, "code %.2f, name %.2f", cs, ns));
            }
        }
        int best = -1;
        double b1 = 0, b2 = 0;
        for (int i = 0; i < sc.size(); i++) { double s = sc.get(i); if (s > b1) { b2 = b1; b1 = s; best = i; } else if (s > b2) b2 = s; }

        if (best < 0 || b1 < 0.62 || b1 - b2 < 0.10) return null;
        Object[] w = cands.get(best);
        if ((Double) w[3] < 0.72 || (Boolean) w[4]) return null;
        return new Object[] { w[0], w[1], w[2], b1, ev.get(best) };
    }

    static final Map<String, String> FIELD_ALIAS = new HashMap<>();
    static {
        FIELD_ALIAS.put("net/minecraft/core/item/Items.BUCKET_IRON", "BUCKET");
    }
    AbstractInsnNode fuzzy_field(FieldInsnNode x) {
        if (x.name.length() < 2) return null;
        String alias = FIELD_ALIAS.get(x.owner + "." + x.name);
        if (alias != null) x = new FieldInsnNode(x.getOpcode(), x.owner, alias, x.desc);
        boolean stat = x.getOpcode() == Opcodes.GETSTATIC || x.getOpcode() == Opcodes.PUTSTATIC;
        boolean put = x.getOpcode() == Opcodes.PUTFIELD || x.getOpcode() == Opcodes.PUTSTATIC;
        Type want = Type.getType(x.desc);
        List<Object[]> cands = new ArrayList<>();
        List<Double> scores = new ArrayList<>();
        for (String anc : ancestors(x.owner)) {
            ClassNode c = g7.containsKey(anc) ? g7.get(anc) : shim.get(anc);
            if (c == null) continue;
            for (FieldNode f : c.fields) {
                if (((f.access & Opcodes.ACC_STATIC) != 0) != stat || (f.access & Opcodes.ACC_SYNTHETIC) != 0) continue;
                double s = Fuzzy.name(x.name, f.name);
                if (s < 0.5) continue;
                Type ft = Type.getType(f.desc);
                int fit = put ? arg_fit(want, ft) : ret_fit(ft, want);
                if (fit < 0 || put && fit > 0) continue;

                if (put && (f.access & Opcodes.ACC_FINAL) != 0) continue;
                cands.add(new Object[] { anc, f, fit });
                scores.add(s - 0.01 * fit);
            }
        }
        Object[] w = Fuzzy.pick(cands, scores);
        double score = w == null ? 0 : scores.get(cands.indexOf(w));
        String from = x.owner + "." + x.name + " " + x.desc;

        if (w == null) {
            Object[] bu = by_use(x, stat, put, want);
            if (bu == null) bu = by_holder(x, stat, put);
            if (bu == null) return null;
            w = bu;
            score = (Double) bu[3];
            from = from + " [" + bu[4] + "]";
        }
        String anc = (String) w[0];
        FieldNode f = (FieldNode) w[1];
        open_field(f, anc, put);
        if ((Integer) w[2] == 0) {
            guess("field", from, anc + "." + f.name + " " + f.desc, score);
            rewired++;
            return new FieldInsnNode(x.getOpcode(), anc, f.name, f.desc);
        }
        String key = "fuzzyf:" + x.owner + "." + x.name + x.desc + (stat ? "S" : "");
        MethodNode h = adapters.get(key);
        if (h == null) {
            h = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "g" + adapters.size() + "_" + x.name, stat ? "()" + x.desc : "(L" + x.owner + ";)" + x.desc, null, null);
            if (stat) h.instructions.add(new FieldInsnNode(Opcodes.GETSTATIC, anc, f.name, f.desc));
            else { h.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0)); h.instructions.add(new FieldInsnNode(Opcodes.GETFIELD, anc, f.name, f.desc)); }
            convert(h.instructions, Type.getType(f.desc), want);
            h.instructions.add(new InsnNode(want.getOpcode(Opcodes.IRETURN)));
            h.maxLocals = stat ? 0 : 1;
            h.maxStack = 6;
            adapters.put(key, h);
        }
        guess("field", from, anc + "." + f.name + " " + f.desc + " (converted)", score);
        adapted++;
        return new MethodInsnNode(Opcodes.INVOKESTATIC, gen_class, h.name, h.desc, false);
    }

    Object[] by_holder(FieldInsnNode x, boolean stat, boolean put) {
        if (!stat || put || !game(x.owner)) return null;
        ClassNode h = g7.get(x.owner + "s");
        if (h == null || g7.containsKey(x.owner) && has_field(x.owner, x.name, x.desc)) return null;
        String want = x.name.replace("_", "").toLowerCase(Locale.ROOT);
        FieldNode one = null;
        for (FieldNode f : h.fields) {
            if ((f.access & Opcodes.ACC_STATIC) == 0 || !f.desc.equals(x.desc) || !f.name.replace("_", "").toLowerCase(Locale.ROOT).equals(want)) continue;
            if (one != null) return null;
            one = f;
        }
        return one == null ? null : new Object[] { h.name, one, 0, 1.0, "its name in " + h.name.substring(h.name.lastIndexOf('/') + 1) };
    }

    Object[] by_use(FieldInsnNode x, boolean stat, boolean put, Type want) {
        Print.load_uses();
        List<String> users = Print.USED_BY.get(x.name);
        if (users == null || GAME_JARS.isEmpty()) return null;

        Set<String> fam = new HashSet<>();
        for (String anc : ancestors(x.owner)) { fam.add(anc); stand_in_names(anc); if (NEW_OF != null) fam.addAll(NEW_OF.getOrDefault(anc, Collections.emptyList())); }
        char want_op = Print.op(x.getOpcode());
        String voted = null;
        int votes = 0, used = 0;
        for (String key : users) {
            String[][] seq = Print.USES.get(key);
            String[] k = key.split(" ");

            boolean ours = false;
            for (String[] u : seq) if (u[2].equals(x.name) && u[0].charAt(0) == want_op && fam.contains(u[1])) ours = true;
            if (!ours) continue;

            String o7 = g7.containsKey(k[0]) ? k[0] : OLD_C.getOrDefault(k[0], k[0]);
            if (!g7.containsKey(o7)) continue;
            ClassNode code = code7(o7);
            if (code == null) continue;
            String on = OLD_M.getOrDefault(k[0] + " " + k[1] + " " + k[2], k[1]);
            int args = Type.getArgumentTypes(k[2]).length;
            MethodNode m7 = null;
            int n = 0;
            for (MethodNode m : code.methods) if (m.name.equals(on) && Type.getArgumentTypes(m.desc).length == args) { n++; m7 = m; if (m.desc.equals(k[2])) { n = 1; break; } }
            if (n != 1 || m7.instructions == null) continue;

            String kind = want_op + x.desc;
            List<String[]> a8 = new ArrayList<>();
            for (String[] u : seq) if ((u[0].charAt(0) + to_target(u[3])).equals(kind)) a8.add(u);
            List<FieldInsnNode> a7 = new ArrayList<>();
            for (AbstractInsnNode i : m7.instructions) if (i instanceof FieldInsnNode && ((FieldInsnNode) i).owner.startsWith("net/minecraft/")
                    && (Print.op(i.getOpcode()) + ((FieldInsnNode) i).desc).equals(kind)) a7.add((FieldInsnNode) i);
            if (a8.size() != a7.size()) continue;

            boolean trust = true;
            for (int i = 0; i < a8.size() && trust; i++) {
                String n8 = a8.get(i)[2], n7 = a7.get(i).name;
                if (n8.equals(n7) || n8.equals(x.name)) continue;
                if (has_field_named(a7.get(i).owner, n8) || g8_field_named(a7.get(i).owner, n7)) trust = false;
            }
            if (!trust) continue;
            used++;
            for (int i = 0; i < a8.size(); i++) {
                if (!a8.get(i)[2].equals(x.name) || !fam.contains(a8.get(i)[1])) continue;
                FieldInsnNode g = a7.get(i);
                String v = g.owner + " " + g.name + " " + g.desc;
                if (voted == null) voted = v;
                else if (!voted.equals(v)) return null;
                votes++;
            }
        }
        if (voted == null) return null;
        String[] v = voted.split(" ");
        if (v[1].equals(x.name) || Fuzzy.opposites(x.name, v[1])) return null;
        FieldNode f = field_node(v[0], v[1], v[2]);
        if (f == null) return null;
        String decl = field_in;
        if (!ancestors(x.owner).contains(decl) && !(stat && game(decl))) return null;
        if (((f.access & Opcodes.ACC_STATIC) != 0) != stat || put && (f.access & Opcodes.ACC_FINAL) != 0) return null;

        if (g8_field_named(decl, v[1])) return null;
        Type ft = Type.getType(f.desc);
        int fit = put ? arg_fit(want, ft) : ret_fit(ft, want);
        if (fit < 0 || put && fit > 0) return null;

        if (votes < 2 && used < 2) return null;
        double score = Math.min(1, 0.8 + 0.05 * votes);
        return new Object[] { decl, f, fit, score, "used like it in " + used + " methods, " + votes + " places" };
    }

    boolean has_field_named(String owner, String name) {
        for (String anc : ancestors(owner)) { ClassNode c = g7.containsKey(anc) ? g7.get(anc) : shim.get(anc); if (c != null) for (FieldNode f : c.fields) if (f.name.equals(name)) return true; }
        return false;
    }
    boolean g8_field_named(String owner, String name) {
        for (String anc : ancestors(owner)) {
            List<String> names = new ArrayList<>(Collections.singletonList(anc));
            stand_in_names(anc);
            if (NEW_OF != null) names.addAll(NEW_OF.getOrDefault(anc, Collections.emptyList()));
            for (String o : names) { List<String[]> fs = g8_fields(o); if (fs != null) for (String[] e : fs) if (e[0].equals(name)) return true; }
        }
        return false;
    }

    final Map<String, List<String>> owner_guess = new HashMap<>();
    List<String> owners_like(String missing) {
        return owner_guess.computeIfAbsent(missing, k -> {
            String pkg = k.substring(0, Math.max(0, k.lastIndexOf('/'))), up = pkg.substring(0, Math.max(0, pkg.lastIndexOf('/')));
            String simple = k.substring(k.lastIndexOf('/') + 1);
            List<String> names = new ArrayList<>();
            List<Double> sc = new ArrayList<>();
            List<String> all = new ArrayList<>(g7.keySet());
            for (String s : shim.keySet()) if (game(s)) all.add(s);
            for (String c : all) {
                String cp = c.substring(0, Math.max(0, c.lastIndexOf('/')));
                if (!cp.equals(pkg) && !cp.equals(up) || c.equals(k) || c.contains("$")) continue;
                double s = Fuzzy.name(simple, c.substring(c.lastIndexOf('/') + 1));
                if (s < 0.6) continue;
                int at = 0;
                while (at < sc.size() && sc.get(at) >= s) at++;
                names.add(at, c); sc.add(at, s);
            }
            return names.size() > 6 ? new ArrayList<>(names.subList(0, 6)) : names;
        });
    }
    boolean fuzzy_owner_call(MethodNode in_m, MethodInsnNode x) {
        if (x.getOpcode() != Opcodes.INVOKESTATIC || x.name.startsWith("<")) return false;
        String was = x.owner;
        for (String o : owners_like(was)) {
            MethodNode m = find(o, x.name, x.desc);
            if (m != null && m != OBJ_ANY && (m.access & Opcodes.ACC_STATIC) != 0) {

                String decl = found_in;
                open_method(m, decl, false);
                x.owner = decl;
                x.itf = is_itf(decl);
                guess("class", was + "." + x.name + x.desc, decl + "." + x.name + x.desc, Fuzzy.name(was.substring(was.lastIndexOf('/') + 1), o.substring(o.lastIndexOf('/') + 1)));
                rewired++;
                return true;
            }
            x.owner = o;
            if (fuzzy_call(in_m, x)) return true;
            x.owner = was;
        }
        return false;
    }
    AbstractInsnNode fuzzy_owner_field(FieldInsnNode x) {
        if (x.getOpcode() != Opcodes.GETSTATIC && x.getOpcode() != Opcodes.PUTSTATIC) return null;
        String was = x.owner;
        for (String o : owners_like(was)) {
            FieldNode f = field_node(o, x.name, x.desc);
            if (f != null && (f.access & Opcodes.ACC_STATIC) != 0) {
                String decl = o;
                for (String a : ancestors(o)) { ClassNode c = g7.containsKey(a) ? g7.get(a) : shim.get(a); if (c != null && c.fields.contains(f)) { decl = a; break; } }
                o = decl;
                open_field(f, o, x.getOpcode() == Opcodes.PUTSTATIC);
                guess("class", was + "." + x.name + " " + x.desc, o + "." + x.name + " " + x.desc, Fuzzy.name(was.substring(was.lastIndexOf('/') + 1), o.substring(o.lastIndexOf('/') + 1)));
                rewired++;
                return new FieldInsnNode(x.getOpcode(), o, x.name, x.desc);
            }
            x.owner = o;
            AbstractInsnNode r = fuzzy_field(x);
            x.owner = was;
            if (r != null) return r;
        }
        return null;
    }

    boolean layer_args(MethodNode in_m, MethodInsnNode x) {
        if (!x.desc.contains("L" + LAYER)) return false;
        Type[] want = Type.getArgumentTypes(x.desc);
        Type[] have = new Type[want.length];
        String[][] cv = new String[want.length][];
        boolean any = false;
        StringBuilder d = new StringBuilder("(");
        for (int i = 0; i < want.length; i++) {
            have[i] = want[i];
            if (want[i].getSort() == Type.OBJECT && want[i].getInternalName().startsWith(LAYER)) {
                Type g = Type.getObjectType(want[i].getInternalName().substring(LAYER.length()));
                String[] c = converter(want[i].getDescriptor(), g.getDescriptor());
                if (c == null) return false;
                cv[i] = c; have[i] = g; any = true;
            }
            d.append(have[i].getDescriptor());
        }
        String ret = Type.getReturnType(x.desc).getDescriptor();

        String[] rcv = null;
        if (ret.contains("L" + LAYER)) {
            Type rt = Type.getReturnType(x.desc);
            if (rt.getSort() != Type.OBJECT) return false;
            String g7r = "L" + rt.getInternalName().substring(LAYER.length()) + ";";
            rcv = converter(g7r, ret);
            if (rcv == null) return false;
            ret = g7r;
        }
        if (!any && rcv == null) return false;
        String d7 = d.append(')').append(ret).toString();
        MethodNode t = find(x.owner, x.name, d7);

        String n7 = x.name;
        if ((t == null || t == OBJ_ANY) && !OLD_M.isEmpty()) for (String anc : ancestors(x.owner)) {
            String on = OLD_M.get(anc + " " + x.name + " " + d7);
            MethodNode t2 = on == null ? null : find(x.owner, on, d7);
            if (t2 != null && t2 != OBJ_ANY) { t = t2; n7 = on; break; }
        }
        if (t == null || t == OBJ_ANY || ((t.access & Opcodes.ACC_STATIC) != 0) != (x.getOpcode() == Opcodes.INVOKESTATIC)) return false;
        int base = in_m.maxLocals, size = 0;
        int[] at = new int[want.length];
        for (int i = 0; i < want.length; i++) { at[i] = base + size; size += want[i].getSize(); }
        InsnList il = new InsnList();
        for (int i = want.length - 1; i >= 0; i--) il.add(new VarInsnNode(want[i].getOpcode(Opcodes.ISTORE), at[i]));
        for (int i = 0; i < want.length; i++) {
            il.add(new VarInsnNode(want[i].getOpcode(Opcodes.ILOAD), at[i]));
            if (cv[i] != null) il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, cv[i][0], cv[i][1], cv[i][2], false));
        }
        in_m.instructions.insertBefore(x, il);
        in_m.maxLocals += size;
        in_m.maxStack += 2;
        open_method(t, x.owner, x.getOpcode() == Opcodes.INVOKESPECIAL);
        x.desc = d7;
        x.name = n7;
        if (rcv != null) {
            Type rt = Type.getType(Type.getReturnType(x.desc).getDescriptor());
            InsnList after = new InsnList();
            after.add(new MethodInsnNode(Opcodes.INVOKESTATIC, rcv[0], rcv[1], rcv[2], false));
            String want_r = "L" + LAYER + rt.getInternalName() + ";";
            if (!Type.getReturnType(rcv[2]).getDescriptor().equals(want_r)) after.add(new TypeInsnNode(Opcodes.CHECKCAST, LAYER + rt.getInternalName()));
            in_m.instructions.insert(x, after);
        }
        rewired++;
        return true;
    }

    boolean retyped_args(MethodNode in_m, MethodInsnNode x) {
        Type[] a8 = Type.getArgumentTypes(x.desc);
        boolean any = false;
        for (Type t : a8) { String d = t.getDescriptor(); any |= d.equals(TESS8) || d.equals(AABB8); }
        if (!any) return false;

        for (boolean no_t : new boolean[] { false, true }) for (String pos : new String[] { "III", "DDD" }) for (boolean ids : new boolean[] { false, true }) {
            StringBuilder b = new StringBuilder("(");
            for (Type t : a8) {
                String d = t.getDescriptor();
                b.append(d.equals(TESS8) ? (no_t ? "" : TESS7) : d.equals(AABB8) ? AABB7 : d.equals(POS) || d.equals(POSC) ? pos : ids && d.equals(BLOCK) ? "I" : d);
            }
            String d7 = b.append(')').append(Type.getReturnType(x.desc).getDescriptor()).toString();
            for (String n7 : new String[] { x.name, RENAMES.get(x.name) }) {
                if (n7 == null) continue;
                MethodNode t = find(x.owner, n7, d7);
                if (t == null || t == OBJ_ANY || ((t.access & Opcodes.ACC_STATIC) != 0) != (x.getOpcode() == Opcodes.INVOKESTATIC)) continue;
                open_method(t, found_in, x.getOpcode() == Opcodes.INVOKESPECIAL);
                int base = in_m.maxLocals, size = 0;
                int[] at = new int[a8.length];
                for (int i = 0; i < a8.length; i++) { at[i] = base + size; size += a8[i].getSize(); }
                InsnList il = new InsnList();
                for (int i = a8.length - 1; i >= 0; i--) il.add(new VarInsnNode(a8[i].getOpcode(Opcodes.ISTORE), at[i]));

                for (Type t8 : a8) if (t8.getDescriptor().equals(TESS8)) { il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "net/minecraft/client/render/renderer/GLRenderer", "flush", "()V", false)); break; }
                for (int i = 0; i < a8.length; i++) {
                    String d = a8[i].getDescriptor();
                    if (d.equals(TESS8)) { if (!no_t) il.add(new FieldInsnNode(Opcodes.GETSTATIC, "net/minecraft/client/render/tessellator/Tessellator", "instance", TESS7)); }
                    else if (d.equals(AABB8)) {
                        il.add(new VarInsnNode(Opcodes.ALOAD, at[i]));
                        il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Box", "to7", "(" + AABB8 + ")" + AABB7, false));
                    } else if (d.equals(POS) || d.equals(POSC)) {
                        for (String c : new String[] { "x", "y", "z" }) {
                            il.add(new VarInsnNode(Opcodes.ALOAD, at[i]));
                            il.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, "net/minecraft/core/world/pos/TilePosc", c, "()I", true));
                            if (pos.equals("DDD")) il.add(new InsnNode(Opcodes.I2D));
                        }
                    } else if (ids && d.equals(BLOCK)) {
                        il.add(new VarInsnNode(Opcodes.ALOAD, at[i]));
                        il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/SBlock", "id_of", "(" + BLOCK + ")I", false));
                    } else il.add(new VarInsnNode(a8[i].getOpcode(Opcodes.ILOAD), at[i]));
                }
                in_m.instructions.insertBefore(x, il);
                in_m.maxLocals += size;
                in_m.maxStack += 8;
                x.name = n7;
                x.desc = d7;
                rewired++;
                return true;
            }
        }
        return false;
    }

    String erase(String desc) {
        StringBuilder b = new StringBuilder();
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("L([^;]+);").matcher(desc);
        int at = 0;
        while (m.find()) {
            b.append(desc, at, m.start());
            String n = m.group(1);

            b.append(game(n) && !known_class(n) || n.startsWith(LAYER) ? "Ljava/lang/Object;" : m.group());
            at = m.end();
        }
        return b.append(desc.substring(at)).toString();
    }

    void ctor(MethodNode in_m, MethodInsnNode x) {
        if (x.getOpcode() != Opcodes.INVOKESPECIAL) return;

        String fr = "Lnet/minecraft/client/render/font/FontRenderer;", ft = "Lnet/minecraft/client/render/Font;";
        if (x.desc.contains(fr) && find(x.owner, "<init>", x.desc.replace(fr, ft)) != null) {
            swap_args(in_m, x, x.desc.replace(fr, ft), fr);
            rewired++;
            return;
        }
        String pre = "(Lnet/minecraft/client/option/GameSettings;" + x.desc.substring(1);
        if (find(x.owner, "<init>", pre) != null) {
            Type[] args = Type.getArgumentTypes(x.desc);
            int base = in_m.maxLocals, size = 0;
            int[] at = new int[args.length];
            for (int i = 0; i < args.length; i++) { at[i] = base + size; size += args[i].getSize(); }
            InsnList il = new InsnList();
            for (int i = args.length - 1; i >= 0; i--) il.add(new VarInsnNode(args[i].getOpcode(Opcodes.ISTORE), at[i]));
            il.add(get_mc());
            il.add(new FieldInsnNode(Opcodes.GETFIELD, "net/minecraft/client/Minecraft", "gameSettings", "Lnet/minecraft/client/option/GameSettings;"));
            for (int i = 0; i < args.length; i++) il.add(new VarInsnNode(args[i].getOpcode(Opcodes.ILOAD), at[i]));
            in_m.instructions.insertBefore(x, il);
            in_m.maxLocals += size;
            in_m.maxStack += 2;
            x.desc = pre;
            rewired++;
            return;
        }
        if (BACK && item_model_ns(in_m, x)) return;
        String ret = "(" + x.desc.substring(1, x.desc.indexOf(')')) + ")L" + x.owner + ";";

        String ret7 = ret.replace("L" + LAYER, "L");
        String fowner = null, fname = null;
        for (String anc : Collections.singletonList(x.owner)) {
            ClassNode sc = shim.get("openhouse/v7/S" + anc.substring(anc.lastIndexOf('/') + 1));
            if (sc != null) for (MethodNode m : sc.methods) if (m.name.equals("new_") && (m.desc.equals(ret) || m.desc.equals(ret7))) { fowner = sc.name; fname = m.name; }
        }
        if (fowner == null) {
            if (BACK && ctor_subseq(in_m, x)) return;
            if (super_init(in_m, x)) return;
            if (super_noarg(in_m, x)) return;
            MethodNode f = ctor_factory(x, ret);
            if (f == null) { if (!id_first(in_m, x) && !convert_args(in_m, x) && !plus_one(in_m, x)) fuzzy_ctor(in_m, x); return; }
            fowner = gen_class; fname = f.name;
        }
        AbstractInsnNode[] nd = new_dup(in_m, x);
        if (nd == null) { if (System.getProperty("vctor") != null) System.out.println("ctor: no NEW/DUP for " + x.owner + x.desc + " in " + in_m.name + " (" + why + ")"); return; }
        in_m.instructions.set(nd[0], new InsnNode(Opcodes.NOP));
        in_m.instructions.set(nd[1], new InsnNode(Opcodes.NOP));
        x.setOpcode(Opcodes.INVOKESTATIC); x.owner = fowner; x.name = fname; x.desc = ret; x.itf = false;
        if (!ret7.equals(ret) && !fowner.equals(gen_class)) layer_args(in_m, x);
        rewired++;
    }

    boolean item_model_ns(MethodNode in_m, MethodInsnNode x) {
        String it = "Lnet/minecraft/core/item/Item;";
        if (x.getOpcode() != Opcodes.INVOKESPECIAL || !x.owner.startsWith("net/minecraft/client/render/item/model/") || !x.desc.equals("(" + it + "Ljava/lang/String;)V")) return false;
        ClassNode k = g7.get(x.owner);
        if (k == null) return false;
        boolean has_z = false;
        for (MethodNode t : k.methods) {
            if (!t.name.equals("<init>")) continue;
            if (t.desc.equals(x.desc)) return false;
            if (t.desc.equals("(" + it + "Z)V")) has_z = true;
        }
        if (!has_z) return false;
        boolean fresh = new_dup(in_m, x) != null;
        if (!fresh && !in_m.name.equals("<init>")) return false;
        int ns = in_m.maxLocals++;
        InsnList pre = new InsnList(), post = new InsnList();
        pre.add(new VarInsnNode(Opcodes.ASTORE, ns));
        pre.add(new InsnNode(Opcodes.ICONST_0));
        post.add(fresh ? new InsnNode(Opcodes.DUP) : new VarInsnNode(Opcodes.ALOAD, 0));
        post.add(new VarInsnNode(Opcodes.ALOAD, ns));
        post.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/SItemModel", "by_key", "(Ljava/lang/Object;Ljava/lang/String;)V", false));
        in_m.instructions.insertBefore(x, pre);
        in_m.instructions.insert(x, post);
        x.desc = "(" + it + "Z)V";
        in_m.maxStack += 2;
        rewired++;
        return true;
    }

    void swap_args(MethodNode in_m, MethodInsnNode x, String desc7, String fr) {
        Type[] args = Type.getArgumentTypes(x.desc);
        int base = in_m.maxLocals, size = 0;
        int[] at = new int[args.length];
        for (int i = 0; i < args.length; i++) { at[i] = base + size; size += args[i].getSize(); }
        InsnList il = new InsnList();
        for (int i = args.length - 1; i >= 0; i--) il.add(new VarInsnNode(args[i].getOpcode(Opcodes.ISTORE), at[i]));
        for (int i = 0; i < args.length; i++) {
            if (args[i].getDescriptor().equals(fr)) {
                il.add(get_mc());
                il.add(new FieldInsnNode(Opcodes.GETFIELD, "net/minecraft/client/Minecraft", "font", "Lnet/minecraft/client/render/Font;"));
            } else il.add(new VarInsnNode(args[i].getOpcode(Opcodes.ILOAD), at[i]));
        }
        in_m.instructions.insertBefore(x, il);
        in_m.maxLocals += size;
        in_m.maxStack += 2;
        x.desc = desc7;
    }

    Object[] string_less(MethodInsnNode x) {
        Type[] want = Type.getArgumentTypes(x.desc);
        ClassNode c = ctor_cls(x.owner);
        if (c == null) return null;
        for (MethodNode m : c.methods) {
            if (!m.name.equals("<init>") || (m.access & Opcodes.ACC_PRIVATE) != 0) continue;
            Type[] have = Type.getArgumentTypes(m.desc);
            if (have.length != want.length - 1) continue;
            for (int skip = 0; skip < want.length; skip++) {

                boolean only8 = want[skip].getSort() == Type.OBJECT && game(want[skip].getInternalName()) && !known_class(want[skip].getInternalName());
                if (!want[skip].getDescriptor().equals("Ljava/lang/String;") && !only8) continue;
                boolean ok = true;
                for (int i = 0, j = 0; i < want.length && ok; i++) { if (i == skip) continue; ok = want[i].equals(have[j++]); }
                if (ok) return new Object[] { m, skip };
            }
        }
        return null;
    }

    MethodNode key_setter(String owner) {
        for (String anc : ancestors(owner)) {
            ClassNode k = g7.get(anc);
            if (k != null) for (MethodNode m : k.methods)
                if ((m.name.equals("setKey") || m.name.equals("setLanguageKey")) && m.desc.startsWith("(Ljava/lang/String;)") && (m.access & (Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC)) == Opcodes.ACC_PUBLIC) { found_in = anc; return m; }
        }
        return null;
    }

    boolean super_init(MethodNode in_m, MethodInsnNode x) {
        if (!in_m.name.equals("<init>") || cur_class == null || !own.containsKey(cur_class)) return false;
        String sup = own.get(cur_class).superName;
        if (sup == null || !moved(sup).equals(x.owner)) return false;
        Object[] sl = string_less(x);
        if (sl == null) return false;
        MethodNode m7 = (MethodNode) sl[0];
        int skip = (Integer) sl[1];
        Type[] args = Type.getArgumentTypes(x.desc);
        int base = in_m.maxLocals, size = 0;
        int[] at = new int[args.length];
        for (int i = 0; i < args.length; i++) { at[i] = base + size; size += args[i].getSize(); }
        InsnList il = new InsnList();
        for (int i = args.length - 1; i >= 0; i--) il.add(new VarInsnNode(args[i].getOpcode(Opcodes.ISTORE), at[i]));
        for (int i = 0; i < args.length; i++) if (i != skip) il.add(new VarInsnNode(args[i].getOpcode(Opcodes.ILOAD), at[i]));
        in_m.instructions.insertBefore(x, il);
        x.desc = m7.desc;
        open_method(m7, x.owner, true);
        MethodNode s = args[skip].getDescriptor().equals("Ljava/lang/String;") ? key_setter(x.owner) : null;
        if (s != null) {
            InsnList after = new InsnList();
            after.add(new VarInsnNode(Opcodes.ALOAD, 0));
            after.add(new VarInsnNode(Opcodes.ALOAD, at[skip]));
            after.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, x.owner, s.name, s.desc, false));
            if (Type.getReturnType(s.desc).getSort() != Type.VOID) after.add(new InsnNode(Opcodes.POP));
            in_m.instructions.insert(x, after);
        }
        in_m.maxLocals += size;
        in_m.maxStack += 2;
        rewired++;
        return true;
    }

    boolean super_noarg(MethodNode in_m, MethodInsnNode x) {
        if (!in_m.name.equals("<init>") || cur_class == null || !own.containsKey(cur_class) || x.desc.equals("()V")) return false;
        String sup = own.get(cur_class).superName;
        if (sup == null || !moved(sup).equals(x.owner)) return false;
        MethodNode none = find(x.owner, "<init>", "()V");
        if (none == null) return false;
        Type[] args = Type.getArgumentTypes(x.desc);
        int base = in_m.maxLocals, size = 0;
        int[] at = new int[args.length];
        for (int i = 0; i < args.length; i++) { at[i] = base + size; size += args[i].getSize(); }
        InsnList il = new InsnList();
        for (int i = args.length - 1; i >= 0; i--) il.add(new VarInsnNode(args[i].getOpcode(Opcodes.ISTORE), at[i]));
        in_m.instructions.insertBefore(x, il);
        String argd = x.desc.substring(1, x.desc.indexOf(')'));
        x.desc = "()V";
        open_method(none, x.owner, true);
        String sh = "openhouse/v7/S" + x.owner.substring(x.owner.lastIndexOf('/') + 1), want = "(L" + x.owner + ";" + argd + ")V";
        ClassNode sc = shim.get(sh);
        boolean kept = false;
        if (sc != null) for (MethodNode m : sc.methods) if (m.name.equals("init_") && m.desc.equals(want)) kept = true;
        if (kept) {
            InsnList after = new InsnList();
            after.add(new VarInsnNode(Opcodes.ALOAD, 0));
            for (int i = 0; i < args.length; i++) after.add(new VarInsnNode(args[i].getOpcode(Opcodes.ILOAD), at[i]));
            after.add(new MethodInsnNode(Opcodes.INVOKESTATIC, sh, "init_", want, false));
            in_m.instructions.insert(x, after);
        }
        in_m.maxLocals += size;
        in_m.maxStack += size + 1;
        rewired++;
        return true;
    }

    static final String ID8 = "(Lnet/minecraft/core/util/collection/NamespaceID;Ljava/lang/String;", KEYID7 = "(Ljava/lang/String;Ljava/lang/String;";
    boolean id_first(MethodNode in_m, MethodInsnNode x) {
        if (!x.desc.startsWith(ID8)) return false;
        String d7 = KEYID7 + x.desc.substring(ID8.length());
        if (find(x.owner, "<init>", d7) == null) return false;
        Type[] args = Type.getArgumentTypes(x.desc);
        int base = in_m.maxLocals, size = 0;
        int[] at = new int[args.length];
        for (int i = 0; i < args.length; i++) { at[i] = base + size; size += args[i].getSize(); }
        InsnList il = new InsnList();
        for (int i = args.length - 1; i >= 0; i--) il.add(new VarInsnNode(args[i].getOpcode(Opcodes.ISTORE), at[i]));
        il.add(new VarInsnNode(Opcodes.ALOAD, at[1]));
        il.add(new VarInsnNode(Opcodes.ALOAD, at[0]));
        il.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "net/minecraft/core/util/collection/NamespaceID", "toString", "()Ljava/lang/String;", false));
        for (int i = 2; i < args.length; i++) il.add(new VarInsnNode(args[i].getOpcode(Opcodes.ILOAD), at[i]));
        in_m.instructions.insertBefore(x, il);
        in_m.maxLocals += size;
        in_m.maxStack += 2;
        x.desc = d7;
        open_method(find(x.owner, "<init>", d7), x.owner, false);
        rewired++;
        return true;
    }

    boolean fuzzy_ctor(MethodNode in_m, MethodInsnNode x) {
        ClassNode c = ctor_cls(x.owner);
        if (c == null) return false;
        Type[] want = Type.getArgumentTypes(x.desc);
        MethodNode best = null;
        int best_cost = 4;
        int[] best_from = null;
        for (MethodNode m : c.methods) {
            if (!m.name.equals("<init>") || (m.access & Opcodes.ACC_PRIVATE) != 0) continue;
            Type[] have = Type.getArgumentTypes(m.desc);
            int w = want.length, h = have.length;
            int[][] cost = new int[w + 1][h + 1];
            for (int[] r : cost) Arrays.fill(r, 99);
            cost[0][0] = 0;
            for (int i = 0; i <= w; i++) for (int j = 0; j <= h; j++) {
                if (cost[i][j] >= 99) continue;
                if (i < w && j < h) {
                    int k = fit_cost(want[i], have[j]);
                    cost[i + 1][j + 1] = Math.min(cost[i + 1][j + 1], cost[i][j] + k);
                }
                if (i < w && droppable(want, i)) cost[i + 1][j] = Math.min(cost[i + 1][j], cost[i][j] + 1);
                if (j < h) cost[i][j + 1] = Math.min(cost[i][j + 1], cost[i][j] + 1);
            }
            if (cost[w][h] >= best_cost) continue;

            int[] from = new int[h];
            Arrays.fill(from, -1);
            for (int i = w, j = h; i > 0 || j > 0; ) {

                if (i > 0 && j > 1 && have[j - 1].equals(have[j - 2]) && cost[i][j] == cost[i][j - 1] + 1) { j--; continue; }
                if (i > 0 && j > 0) {
                    int k = fit_cost(want[i - 1], have[j - 1]);
                    if (cost[i][j] == cost[i - 1][j - 1] + k) { if (k < 2) from[j - 1] = i - 1; i--; j--; continue; }
                }
                if (i > 0 && droppable(want, i - 1) && cost[i][j] == cost[i - 1][j] + 1) { i--; continue; }
                j--;
            }
            best = m; best_cost = cost[w][h]; best_from = from;
        }
        if (best == null) return false;

        if (BACK && !(cur_class != null && in_m.name.equals("<init>"))) guess("constructor (lined up by type, cost " + best_cost + ")", x.owner + x.desc, best.desc, 0.0);
        int recv = ctor_receiver(in_m, x);
        Type[] have = Type.getArgumentTypes(best.desc);
        int base = in_m.maxLocals, size = 0;
        int[] at = new int[want.length];
        for (int i = 0; i < want.length; i++) { at[i] = base + size; size += want[i].getSize(); }
        InsnList il = new InsnList();
        for (int i = want.length - 1; i >= 0; i--) il.add(new VarInsnNode(want[i].getOpcode(Opcodes.ISTORE), at[i]));
        for (int j = 0; j < have.length; j++) {
            int i = best_from[j];
            if (i < 0) { if (!pick_fill(il, x.owner, "<init>", best.desc, j, best_from, at, want)) il.add(fill(have[j])); continue; }
            il.add(new VarInsnNode(want[i].getOpcode(Opcodes.ILOAD), at[i]));
            String[] cv = want[i].equals(have[j]) ? null : converter(want[i].getDescriptor(), have[j].getDescriptor());
            if (cv != null) { il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, cv[0], cv[1], cv[2], false)); continue; }
            if (!want[i].equals(have[j])) {

                LabelNode none = new LabelNode(), done = new LabelNode();
                il.add(new InsnNode(Opcodes.DUP));
                il.add(new JumpInsnNode(Opcodes.IFNULL, none));
                il.add(new InsnNode(Opcodes.DUP));
                il.add(new InsnNode(Opcodes.ARRAYLENGTH));
                il.add(new JumpInsnNode(Opcodes.IFEQ, none));
                il.add(new InsnNode(Opcodes.ICONST_0));
                il.add(new InsnNode(have[j].getOpcode(Opcodes.IALOAD)));
                il.add(new JumpInsnNode(Opcodes.GOTO, done));
                il.add(none);
                il.add(new InsnNode(Opcodes.POP));
                il.add(dflt_value(have[j]));
                il.add(done);
                frames_needed = true;
            }
        }
        in_m.instructions.insertBefore(x, il);
        in_m.maxLocals += size;
        in_m.maxStack += 6;
        boolean[] dropped = new boolean[want.length];
        Arrays.fill(dropped, true);
        for (int i : best_from) if (i >= 0) dropped[i] = false;
        ctor_hooks(in_m, x, want, at, dropped, recv);
        x.desc = best.desc;
        open_method(best, x.owner, false);
        rewired++;
        return true;
    }
    boolean frames_needed;

    int fit_cost(Type w, Type h) {
        if (w.equals(h)) return 0;
        if (w.getSort() == Type.OBJECT && h.getSort() == Type.OBJECT && converter(w.getDescriptor(), h.getDescriptor()) != null) return 0;
        return w.getSort() == Type.ARRAY && w.getElementType().equals(h) && w.getDimensions() == 1 ? 1 : 2;
    }

    static final int RECV_NONE = 0, RECV_THIS = 1, RECV_STACK = 2;
    int ctor_receiver(MethodNode in_m, MethodInsnNode x) {
        if (x.getOpcode() != Opcodes.INVOKESPECIAL) return RECV_NONE;
        if (new_dup(in_m, x) != null) return RECV_STACK;
        if (in_m.name.equals("<init>") && cur_class != null && own.containsKey(cur_class) && own.get(cur_class).superName != null && moved(own.get(cur_class).superName).equals(x.owner)) return RECV_THIS;
        return RECV_NONE;
    }

    boolean has_hook(String t) {
        ClassNode k = shim.get(t);
        if (k == null || g7.containsKey(t)) return false;
        for (MethodNode m : k.methods) if (m.name.equals("apply") && (m.access & Opcodes.ACC_STATIC) != 0 && m.desc.endsWith("L" + t + ";)V")) return true;
        return false;
    }

    MethodNode hook_for(String t, String built) {
        ClassNode k = shim.get(t);
        if (k == null || g7.containsKey(t)) return null;
        for (String a : ancestors(built))
            for (MethodNode m : k.methods)
                if (m.name.equals("apply") && (m.access & Opcodes.ACC_STATIC) != 0 && m.desc.equals("(L" + a + ";L" + t + ";)V")) return m;
        return null;
    }

    void ctor_hooks(MethodNode in_m, MethodInsnNode x, Type[] want, int[] at, boolean[] dropped, int recv) {
        if (recv == RECV_NONE) return;
        InsnList after = new InsnList();
        boolean key_done = false;
        for (int i = 0; i < want.length; i++) {
            if (!dropped[i]) continue;
            if (want[i].getDescriptor().equals("Ljava/lang/String;")) {
                if (key_done) continue;
                MethodNode s = key_setter(x.owner);
                if (s == null) continue;
                key_done = true;
                after.add(recv == RECV_THIS ? new VarInsnNode(Opcodes.ALOAD, 0) : new InsnNode(Opcodes.DUP));
                after.add(new VarInsnNode(Opcodes.ALOAD, at[i]));
                after.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, x.owner, s.name, s.desc, false));
                if (Type.getReturnType(s.desc).getSort() != Type.VOID) after.add(new InsnNode(Opcodes.POP));
                continue;
            }
            if (want[i].getSort() != Type.OBJECT) continue;
            MethodNode h = hook_for(want[i].getInternalName(), x.owner);
            if (h == null) continue;
            after.add(recv == RECV_THIS ? new VarInsnNode(Opcodes.ALOAD, 0) : new InsnNode(Opcodes.DUP));
            after.add(new VarInsnNode(Opcodes.ALOAD, at[i]));
            after.add(new MethodInsnNode(Opcodes.INVOKESTATIC, want[i].getInternalName(), h.name, h.desc, false));
        }
        if (after.size() > 0) { in_m.instructions.insert(x, after); in_m.maxStack += 2; }
    }

    boolean droppable(Type[] want, int i) {
        if (droppable(want[i])) return true;
        for (int k = i; k < want.length; k++) if (want[k].getSort() > Type.DOUBLE) return false;
        return true;
    }

    boolean droppable(Type t) {
        return t.getDescriptor().equals("Ljava/lang/String;") || t.getSort() == Type.OBJECT && game(t.getInternalName()) && (!known_class(t.getInternalName()) || has_hook(t.getInternalName()));
    }

    AbstractInsnNode fill(Type t) {
        ClassNode k = t.getSort() == Type.OBJECT ? g7.get(t.getInternalName()) : null;
        if (k != null && (k.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_INTERFACE)) == 0)
            for (MethodNode km : k.methods) if (km.name.equals("<init>") && km.desc.equals("()V") && (km.access & Opcodes.ACC_PUBLIC) != 0) return fresh(k.name);
        return dflt_value(t);
    }

    AbstractInsnNode fresh(String k) {
        String key = "n " + k;
        MethodNode g = stubs.get(key);
        if (g == null) {
            g = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "n" + stubs.size() + "_new", "()L" + k + ";", null, null);
            g.instructions.add(new TypeInsnNode(Opcodes.NEW, k));
            g.instructions.add(new InsnNode(Opcodes.DUP));
            g.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, k, "<init>", "()V", false));
            g.instructions.add(new InsnNode(Opcodes.ARETURN));
            stubs.put(key, g);
        }
        return new MethodInsnNode(Opcodes.INVOKESTATIC, gen_class, g.name, g.desc, false);
    }

    boolean plus_one(MethodNode in_m, MethodInsnNode x) {
        ClassNode c = ctor_cls(x.owner);
        if (c == null) return false;
        Type[] want = Type.getArgumentTypes(x.desc);
        for (MethodNode m : c.methods) {
            if (!m.name.equals("<init>") || (m.access & Opcodes.ACC_PRIVATE) != 0) continue;
            Type[] have = Type.getArgumentTypes(m.desc);
            if (have.length != want.length + 1) continue;

            int extra = -1;
            for (int e = 0; e < have.length; e++) {
                boolean ok = true;
                for (int i = 0, j = 0; i < have.length && ok; i++) { if (i == e) continue; ok = have[i].equals(want[j++]); }
                if (ok) extra = e;
            }
            if (extra < 0) continue;
            int base = in_m.maxLocals, size = 0;
            int[] at = new int[want.length];
            for (int i = 0; i < want.length; i++) { at[i] = base + size; size += want[i].getSize(); }
            InsnList il = new InsnList();
            for (int i = want.length - 1; i >= 0; i--) il.add(new VarInsnNode(want[i].getOpcode(Opcodes.ISTORE), at[i]));
            for (int i = 0, j = 0; i < have.length; i++) {
                if (i != extra) { il.add(new VarInsnNode(want[j].getOpcode(Opcodes.ILOAD), at[j])); j++; continue; }
                Type t = have[i];
                ClassNode k = t.getSort() == Type.OBJECT ? g7.get(t.getInternalName()) : null;
                boolean fresh = false;
                if (k != null && (k.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_INTERFACE)) == 0)
                    for (MethodNode km : k.methods) if (km.name.equals("<init>") && km.desc.equals("()V") && (km.access & Opcodes.ACC_PUBLIC) != 0) fresh = true;
                int[] from = new int[have.length], at2 = at;
                for (int q = 0, r = 0; q < have.length; q++) from[q] = q == extra ? -1 : r++;
                if (pick_fill(il, x.owner, "<init>", m.desc, i, from, at2, want)) continue;
                if (fresh) {
                    il.add(new TypeInsnNode(Opcodes.NEW, k.name));
                    il.add(new InsnNode(Opcodes.DUP));
                    il.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, k.name, "<init>", "()V", false));
                } else il.add(dflt_value(t));
            }
            in_m.instructions.insertBefore(x, il);
            in_m.maxLocals += size;
            in_m.maxStack += 4;
            x.desc = m.desc;
            open_method(m, x.owner, false);
            rewired++;
            return true;
        }
        return false;
    }

    boolean convert_args(MethodNode in_m, MethodInsnNode x) {
        ClassNode c = ctor_cls(x.owner);
        if (c == null) return false;
        Type[] want = Type.getArgumentTypes(x.desc);
        for (MethodNode m : c.methods) {
            if (!m.name.equals("<init>") || (m.access & Opcodes.ACC_PRIVATE) != 0) continue;
            Type[] have = Type.getArgumentTypes(m.desc);
            if (have.length != want.length) continue;
            String[][] cv = new String[want.length][];
            boolean ok = true, any = false;
            for (int i = 0; i < want.length && ok; i++) {
                if (want[i].equals(have[i])) continue;
                cv[i] = converter(want[i].getDescriptor(), have[i].getDescriptor());
                int same = 0;
                for (Type h : have) if (h.equals(have[i])) same++;

                ok = cv[i] != null && (same == 1 || cv[i][1].startsWith("from_"));
                any = true;
            }
            if (!ok || !any) continue;
            int base = in_m.maxLocals, size = 0;
            int[] at = new int[want.length];
            for (int i = 0; i < want.length; i++) { at[i] = base + size; size += want[i].getSize(); }
            InsnList il = new InsnList();
            for (int i = want.length - 1; i >= 0; i--) il.add(new VarInsnNode(want[i].getOpcode(Opcodes.ISTORE), at[i]));
            for (int i = 0; i < want.length; i++) {
                il.add(new VarInsnNode(want[i].getOpcode(Opcodes.ILOAD), at[i]));
                if (cv[i] != null) il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, cv[i][0], cv[i][1], cv[i][2], false));
            }

            boolean lay = false;
            for (String[] v : cv) if (v != null && v[1].equals("game") && v[0].equals("openhouse/layer/Adapter72")) lay = true;
            int snap = base + size;
            if (lay && x.owner.startsWith("net/minecraft/core/item/") && !x.owner.equals("net/minecraft/core/item/ItemStack") && new_dup(in_m, x) != null) {
                il.insert(new VarInsnNode(Opcodes.ASTORE, snap));
                il.insert(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/layer/Adapter72", "snap", "()Ljava/lang/Object;", false));
                InsnList after = new InsnList();
                after.add(new VarInsnNode(Opcodes.ALOAD, snap));
                after.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/layer/Adapter72", "unsnap", "(Ljava/lang/Object;)V", false));
                in_m.instructions.insert(x, after);
                size++;
            }
            in_m.instructions.insertBefore(x, il);
            in_m.maxLocals += size;
            in_m.maxStack += 2;
            x.desc = m.desc;
            open_method(m, x.owner, false);
            rewired++;
            return true;
        }
        return false;
    }

    ClassNode ctor_cls(String o) {
        ClassNode c = g7.get(o);
        return c != null ? c : game(o) ? shim.get(o) : null;
    }

    boolean layer_ctor(MethodNode in_m, MethodInsnNode x) {
        ClassNode c = shim.get(x.owner);
        if (c == null) return false;
        Type[] want = Type.getArgumentTypes(x.desc);
        for (MethodNode m : c.methods) {
            if (!m.name.equals("<init>") || (m.access & Opcodes.ACC_PRIVATE) != 0) continue;
            Type[] have = Type.getArgumentTypes(m.desc);
            if (have.length == want.length) continue;
            int[] from = new int[have.length];
            if (have.length > want.length) {

                int j = 0;
                for (int i = 0; i < have.length; i++) from[i] = j < want.length && have[i].equals(want[j]) ? j++ : -1;
                if (j != want.length) continue;
            } else {

                int j = 0;
                boolean ok = true;
                for (int i = 0; i < have.length && ok; i++) {
                    while (j < want.length && !want[j].equals(have[i])) j++;
                    if (j == want.length) ok = false; else from[i] = j++;
                }
                if (!ok) continue;
            }
            int base = in_m.maxLocals, size = 0;
            int[] at = new int[want.length];
            for (int i = 0; i < want.length; i++) { at[i] = base + size; size += want[i].getSize(); }
            InsnList il = new InsnList();
            for (int i = want.length - 1; i >= 0; i--) il.add(new VarInsnNode(want[i].getOpcode(Opcodes.ISTORE), at[i]));
            for (int i = 0; i < have.length; i++) il.add(from[i] >= 0 ? new VarInsnNode(want[from[i]].getOpcode(Opcodes.ILOAD), at[from[i]]) : zero(have[i]));
            in_m.instructions.insertBefore(x, il);
            in_m.maxLocals += size;
            in_m.maxStack += have.length * 2;
            x.desc = m.desc;
            rewired++;
            return true;
        }
        return false;
    }

    MethodNode ctor_factory(MethodInsnNode x, String ret) {
        Object[] sl = string_less(x);
        if (sl == null) return null;
        MethodNode m = (MethodNode) sl[0];
        int skip = (Integer) sl[1];
        Type[] want = Type.getArgumentTypes(x.desc);
        String key = "c " + x.owner + x.desc;
        MethodNode have_f = stubs.get(key);
        if (have_f != null) return have_f;
        MethodNode f = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "c" + stubs.size() + "_new", ret, null, null);
        f.instructions.add(new TypeInsnNode(Opcodes.NEW, x.owner));
        f.instructions.add(new InsnNode(Opcodes.DUP));
        int slot = 0, key_slot = 0;
        for (int i = 0; i < want.length; i++) {
            if (i != skip) f.instructions.add(new VarInsnNode(want[i].getOpcode(Opcodes.ILOAD), slot));
            else key_slot = slot;
            slot += want[i].getSize();
        }
        f.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, x.owner, "<init>", m.desc, false));
        if ((m.access & Opcodes.ACC_PUBLIC) == 0) widen.add("accessible method " + x.owner + " <init> " + m.desc);
        MethodNode s = want[skip].getDescriptor().equals("Ljava/lang/String;") ? key_setter(x.owner) : null;
        if (s != null) {
            f.instructions.add(new InsnNode(Opcodes.DUP));
            f.instructions.add(new VarInsnNode(Opcodes.ALOAD, key_slot));
            f.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, x.owner, s.name, s.desc, false));
            if (Type.getReturnType(s.desc).getSort() != Type.VOID) f.instructions.add(new InsnNode(Opcodes.POP));
        }
        f.instructions.add(new InsnNode(Opcodes.ARETURN));
        f.maxLocals = slot;
        f.maxStack = slot + 8;
        stubs.put(key, f);
        return f;
    }

    AbstractInsnNode[] new_dup(MethodNode m, MethodInsnNode x) {
        AbstractInsnNode[] nd = new_pair(m, x);

        if (nd != null) for (AbstractInsnNode i = nd[0]; i != null && i != x; i = i.getNext()) if (i instanceof FrameNode) return null;
        return nd;
    }

    AbstractInsnNode[] new_pair(MethodNode m, MethodInsnNode x) {
        try {
            org.objectweb.asm.tree.analysis.Analyzer<org.objectweb.asm.tree.analysis.SourceValue> an =
                    new org.objectweb.asm.tree.analysis.Analyzer<>(new org.objectweb.asm.tree.analysis.SourceInterpreter());
            org.objectweb.asm.tree.analysis.Frame<org.objectweb.asm.tree.analysis.SourceValue>[] fr = an.analyze("x", m);
            int at = m.instructions.indexOf(x);
            org.objectweb.asm.tree.analysis.Frame<org.objectweb.asm.tree.analysis.SourceValue> f = fr[at];
            if (f == null) return null;
            int nargs = Type.getArgumentTypes(x.desc).length;
            org.objectweb.asm.tree.analysis.SourceValue recv = f.getStack(f.getStackSize() - nargs - 1);
            if (recv.insns.size() != 1) return null;
            AbstractInsnNode dup = recv.insns.iterator().next();
            if (dup.getOpcode() != Opcodes.DUP) return null;
            org.objectweb.asm.tree.analysis.Frame<org.objectweb.asm.tree.analysis.SourceValue> fd = fr[m.instructions.indexOf(dup)];
            org.objectweb.asm.tree.analysis.SourceValue made = fd.getStack(fd.getStackSize() - 1);
            if (made.insns.size() != 1) return null;
            AbstractInsnNode nw = made.insns.iterator().next();
            if (nw.getOpcode() != Opcodes.NEW) return null;
            return new AbstractInsnNode[] { nw, dup };
        } catch (Exception e) {
            why = e.toString();
            return null;
        }
    }
    String why = "";

    String cast_after;
    AbstractInsnNode field(FieldInsnNode x, String where) {

        if (x.owner.startsWith(LAYER) && shim.containsKey(x.owner) && x.getOpcode() == Opcodes.GETSTATIC && !has_field(x.owner, x.name, x.desc)) return stub_field(x);

        if (!BACK && x.getOpcode() == Opcodes.GETFIELD && game(x.owner)) {
            String s = "openhouse/v7/S" + x.owner.substring(x.owner.lastIndexOf('/') + 1), d = "(L" + x.owner + ";)" + x.desc;
            ClassNode sc = shim.get(s);
            if (sc != null) for (MethodNode m : sc.methods) if (m.name.equals("as_" + x.name) && m.desc.equals(d)) { rewired++; return new MethodInsnNode(Opcodes.INVOKESTATIC, s, m.name, d, false); }
        }
        AbstractInsnNode ov = BACK ? over_field(x) : null;
        if (ov != null) return ov;
        if (!game(x.owner)) {
            String go = own.containsKey(x.owner) ? game_owner(x.owner, x.name, x.desc, false) : null;

            if (go != null && !known_class(go)) go = moved(go);

            if (go != null && !known_class(go) && x.getOpcode() == Opcodes.GETSTATIC) return stub_field(new FieldInsnNode(Opcodes.GETSTATIC, go, x.name, x.desc));
            if (go == null || !known_class(go)) return null;

            if (BACK && cur_node != null && x.owner.equals(cur_node.name) && cur_class != null && !cur_class.equals(cur_node.name) && x.getOpcode() == Opcodes.GETFIELD
                    && !has_field(go, x.name, x.desc) && has_field(cur_class, x.name, x.desc) && ancestors(cur_class).contains(go)) {
                if (!has_own_field(cur_node, x.name, x.desc)) {
                    FieldNode sf = new FieldNode(Opcodes.ACC_PROTECTED, x.name, x.desc, null, null);
                    sf.invisibleAnnotations = new ArrayList<>(Collections.singletonList(new AnnotationNode(SHADOW)));
                    cur_node.fields.add(sf);
                }
                rewired++;
                return null;
            }
            if (has_field(go, x.name, x.desc)) {

                FieldNode fn = field_node(go, x.name, x.desc);
                if (fn != null && (fn.access & Opcodes.ACC_PROTECTED) == 0) open_field(fn, field_in, x.getOpcode() == Opcodes.PUTFIELD || x.getOpcode() == Opcodes.PUTSTATIC);
                return null;
            }
            x.owner = go;
        }
        if (!known_class(x.owner)) {

            ClassNode gs = x.getOpcode() == Opcodes.GETSTATIC ? shim.get("openhouse/v7/S" + x.owner.substring(x.owner.lastIndexOf('/') + 1)) : null;
            if (gs != null) for (MethodNode m : gs.methods) if (m.name.equals("get_" + x.name) && m.desc.equals("()" + x.desc)) { rewired++; return new MethodInsnNode(Opcodes.INVOKESTATIC, gs.name, m.name, m.desc, false); }
            AbstractInsnNode cs = constant(x);
            if (cs != null) return cs;
            AbstractInsnNode fo = fuzzy_owner_field(x);
            if (fo != null) return fo;
            unresolved.merge("class " + x.owner, 1, Integer::sum);
            NEED.merge(x.owner + "." + x.name + " " + x.desc, 1, Integer::sum);
            stub(x.owner).fields.put(x.name + " " + x.desc, x.getOpcode() == Opcodes.GETSTATIC || x.getOpcode() == Opcodes.PUTSTATIC);
            return null;
        }
        if (!OLD_F.isEmpty() && !has_field(x.owner, x.name, x.desc)) for (String anc : ancestors(x.owner)) {
            String on = OLD_F.get(anc + " " + x.name + " " + x.desc);
            if (on == null) continue;
            int sp = on.indexOf(' ');
            if (sp < 0) { if (has_field(x.owner, on, x.desc)) { x.name = on; rewired++; break; } continue; }

            String oname = on.substring(0, sp), odesc = on.substring(sp + 1);
            if (!has_field(x.owner, oname, odesc)) continue;
            String nd = x.desc;
            x.name = oname; x.desc = odesc; rewired++;
            if (x.getOpcode() == Opcodes.GETFIELD || x.getOpcode() == Opcodes.GETSTATIC) cast_after = Type.getType(nd).getInternalName();
            break;
        }
        if (has_field(x.owner, x.name, x.desc)) {
            FieldNode fn = field_node(x.owner, x.name, x.desc);
            boolean put = x.getOpcode() == Opcodes.PUTFIELD || x.getOpcode() == Opcodes.PUTSTATIC;
            if (fn != null) open_field(fn, field_in, put);
            if (fn == null || (fn.access & Opcodes.ACC_PROTECTED) == 0 || cur_class == null || same_pkg(cur_class, x.owner)) return null;
            if (x.name.equals("mc") && x.desc.equals("Lnet/minecraft/client/Minecraft;") && x.getOpcode() == Opcodes.GETFIELD) {
                MethodNode g = stubs.get("mc");
                if (g == null) {

                    g = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "mc", "(Ljava/lang/Object;)Lnet/minecraft/client/Minecraft;", null, null);
                    g.instructions.add(get_mc());
                    g.instructions.add(new InsnNode(Opcodes.ARETURN));
                    stubs.put("mc", g);
                }
                rewired++;
                return new MethodInsnNode(Opcodes.INVOKESTATIC, gen_class, "mc", g.desc, false);
            }
            if (x.getOpcode() == Opcodes.GETFIELD && !x.desc.startsWith("[") && x.desc.length() > 1) {

                String key = "r " + x.owner + "." + x.name;
                MethodNode g = stubs.get(key);
                if (g == null) {
                    g = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "r" + stubs.size() + "_" + x.name, "(Ljava/lang/Object;)" + x.desc, null, null);
                    g.instructions.add(new LdcInsnNode(Type.getObjectType(x.owner)));
                    g.instructions.add(new LdcInsnNode(x.name));
                    g.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    g.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Miss", "read", "(Ljava/lang/Class;Ljava/lang/String;Ljava/lang/Object;)Ljava/lang/Object;", false));
                    g.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST, Type.getType(x.desc).getInternalName()));
                    g.instructions.add(new InsnNode(Opcodes.ARETURN));
                    stubs.put(key, g);
                }
                rewired++;
                return new MethodInsnNode(Opcodes.INVOKESTATIC, gen_class, g.name, g.desc, false);
            }
            return null;
        }
        if (x.owner.equals("net/minecraft/client/option/GameSettings") && x.getOpcode() == Opcodes.GETSTATIC) {
            String camel = camel(x.name);
            if (has_field(x.owner, camel, x.desc)) {
                String key = "o " + camel + x.desc;
                MethodNode g = stubs.get(key);
                if (g == null) {
                    g = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "o" + stubs.size() + "_" + camel, "()" + x.desc, null, null);
                    g.instructions.add(get_mc());
                    g.instructions.add(new FieldInsnNode(Opcodes.GETFIELD, "net/minecraft/client/Minecraft", "gameSettings", "Lnet/minecraft/client/option/GameSettings;"));
                    g.instructions.add(new FieldInsnNode(Opcodes.GETFIELD, x.owner, camel, x.desc));
                    g.instructions.add(new InsnNode(Opcodes.ARETURN));
                    stubs.put(key, g);
                }
                rewired++;
                return new MethodInsnNode(Opcodes.INVOKESTATIC, gen_class, g.name, g.desc, false);
            }
        }

        for (String anc : ancestors(x.owner)) for (String sh : BETA ? stand_in_names(anc) : Collections.singletonList("openhouse/v7/S" + anc.substring(anc.lastIndexOf('/') + 1))) {
            ClassNode sc = shim.get(sh);
            if (sc == null) continue;
            String want = x.getOpcode() == Opcodes.GETSTATIC ? "()" + x.desc : x.getOpcode() == Opcodes.GETFIELD ? "(L" + anc + ";)" + x.desc
                    : x.getOpcode() == Opcodes.PUTFIELD ? "(L" + anc + ";" + x.desc + ")V" : "(" + x.desc + ")V";
            String nm = (x.getOpcode() == Opcodes.GETSTATIC || x.getOpcode() == Opcodes.GETFIELD ? "get_" : "set_") + x.name;
            String wt = BETA ? to_target(want) : want;
            for (MethodNode m : sc.methods) if (m.name.equals(nm) && (m.desc.equals(want) || (BETA && to_target(m.desc).equals(wt)))) {
                if (sh.equals(cur_class) && cur_m != null && m.name.equals(cur_m.name) && m.desc.equals(cur_m.desc)) continue;
                rewired++;
                return new MethodInsnNode(Opcodes.INVOKESTATIC, sh, m.name, m.desc.equals(want) ? want : wt, false);
            }
        }
        AbstractInsnNode gt = BACK ? field_getter(x) : null;
        if (gt != null) return gt;
        AbstractInsnNode cv = convert_read(x);
        if (cv != null) return cv;
        AbstractInsnNode rt = retyped_read(x);
        if (rt != null) return rt;
        AbstractInsnNode wr = BACK ? whole_read(x) : null;
        if (wr != null) return wr;
        AbstractInsnNode cs = constant(x);
        if (cs != null) return cs;
        AbstractInsnNode bn = BACK ? by_number(x) : null;
        if (bn != null) return bn;
        AbstractInsnNode ns = BACK ? now_static(x) : null;
        if (ns != null) return ns;
        AbstractInsnNode st = same_type_field(x);
        if (st != null) return st;
        AbstractInsnNode wd = BACK ? worded_field(x) : null;
        if (wd != null) return wd;
        AbstractInsnNode fz = fuzzy_field(x);
        if (fz != null) return fz;
        unresolved.merge("field " + x.owner + "." + x.name + " " + x.desc, 1, Integer::sum);
        return stub_field(x);
    }

    static Map<String, String[]> CONV;
    static final String LAYER = "openhouse/bta/";
    String[] converter(String from, String to) {
        if (CONV == null) {
            Map<String, String[]> m = new HashMap<>();
            for (ClassNode c : shim.values()) {
                if (!c.name.startsWith("openhouse/v7/conv/")) continue;
                for (MethodNode mn : c.methods) {
                    if ((mn.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PUBLIC)) != (Opcodes.ACC_STATIC | Opcodes.ACC_PUBLIC)) continue;
                    Type[] a = Type.getArgumentTypes(mn.desc);
                    if (a.length != 1) continue;
                    m.put(a[0].getDescriptor() + ">" + Type.getReturnType(mn.desc).getDescriptor(), new String[] { c.name, mn.name, mn.desc });

                    if (mn.name.startsWith("from_") && a[0].getDescriptor().equals("Ljava/lang/Object;")) m.put("N:" + mn.name.substring(5) + ">" + Type.getReturnType(mn.desc).getDescriptor(), new String[] { c.name, mn.name, mn.desc });
                }
            }
            CONV = m;
        }
        String[] cv = CONV.get(from + ">" + to);

        if (cv == null && from.equals("L" + LAYER + "net/minecraft/core/block/Block;") && to.equals("Lnet/minecraft/core/block/Block;") && (shim.containsKey("openhouse/layer/Adapter72") || shim.containsKey(LAYER + "net/minecraft/core/block/BlockLogic")))
            cv = new String[] { "openhouse/layer/Adapter72", "game", "(Ljava/lang/Object;)Lnet/minecraft/core/block/Block;" };

        if (cv == null && (from.equals("Lnet/minecraft/core/block/Block;") || from.equals("Ljava/lang/Object;")) && to.equals("L" + LAYER + "net/minecraft/core/block/Block;") && (shim.containsKey("openhouse/layer/Adapter72") || shim.containsKey(LAYER + "net/minecraft/core/block/BlockLogic")))
            cv = lay_typed(to);
        if (cv == null && from.startsWith("L") && !known_class(from.substring(1, from.length() - 1))) cv = CONV.get("N:" + from.substring(from.lastIndexOf('/') + 1, from.length() - 1) + ">" + to);
        return cv;
    }

    String[] lay_typed(String to) {
        String key = "laycast:" + to;
        MethodNode h = adapters.get(key);
        if (h == null) {
            h = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "lay" + adapters.size(), "(Ljava/lang/Object;)" + to, null, null);
            h.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            h.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/layer/Adapter72", "lay", "(Ljava/lang/Object;)Ljava/lang/Object;", false));
            h.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST, Type.getType(to).getInternalName()));
            h.instructions.add(new InsnNode(Opcodes.ARETURN));
            h.maxLocals = 1;
            h.maxStack = 1;
            adapters.put(key, h);
        }
        return new String[] { gen_class, h.name, h.desc };
    }

    AbstractInsnNode constant(FieldInsnNode x) {
        if (x.getOpcode() != Opcodes.GETSTATIC) return null;
        List<String> owners = new ArrayList<>(Collections.singletonList(x.owner));
        Type t = Type.getType(x.desc);
        if (t.getSort() == Type.OBJECT && !owners.contains(t.getInternalName())) owners.add(t.getInternalName());
        Set<String> names = new LinkedHashSet<>(Arrays.asList(x.name, camel(x.name), x.name.toLowerCase(Locale.ROOT)));
        for (String o : owners) {
            ClassNode c = g7.get(o);

            boolean ours = c == null && o.startsWith("openhouse/bta/") && shim != null && (c = shim.get(o)) != null;
            if (c == null) continue;
            for (String n : names) for (FieldNode f : c.fields)
                if (f.name.equals(n) && f.desc.equals(x.desc) && (f.access & Opcodes.ACC_STATIC) != 0) {
                    if (!ours) open_field(f, o, false);
                    rewired++;
                    return new FieldInsnNode(Opcodes.GETSTATIC, o, n, x.desc);
                }
        }
        return null;
    }

    static Map<String, String[]> CONST7;
    static Map<String, String> CONST8;
    static synchronized void consts() {
        if (CONST7 != null) return;
        Map<String, String[]> c7 = new HashMap<>();
        Map<String, String> c8 = new HashMap<>();
        try (InputStream in = table("consts")) {
            if (in != null) for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                String[] p = l.trim().split(" ");
                if (p.length == 4) c7.put(p[0] + " " + p[1], new String[] { p[2], p[3] });
            }
            for (String l : Tables.consts(GAME_JARS.toArray(new String[0])).split("\n")) {
                String[] p = l.trim().split(" ");
                if (p.length != 4) continue;
                c8.putIfAbsent(p[0] + " ns " + p[3], p[1]);
                c8.putIfAbsent(p[0] + " id " + p[2], p[1]);
            }
        } catch (IOException ignored) { }
        CONST8 = c8;
        CONST7 = c7;
    }
    AbstractInsnNode by_number(FieldInsnNode x) {
        if (x.getOpcode() != Opcodes.GETSTATIC || GAME_JARS.isEmpty()) return null;
        String kind = x.owner.equals("net/minecraft/core/block/Blocks") ? "B" : x.owner.equals("net/minecraft/core/item/Items") ? "I" : null;
        if (kind == null) return null;
        consts();
        String[] c7 = CONST7.get(kind + " " + x.name);
        if (c7 == null) return null;
        String f8 = CONST8.get(kind + " ns " + c7[1]);
        if (f8 == null) f8 = CONST8.get(kind + " id " + c7[0]);
        ClassNode c = g7.get(x.owner);
        if (f8 == null || c == null) return null;
        for (FieldNode f : c.fields) if (f.name.equals(f8) && f.desc.equals(x.desc) && (f.access & Opcodes.ACC_STATIC) != 0) {
            guess("constant by its number (" + c7[0] + ")", x.owner + "." + x.name, x.owner + "." + f8, 1.0);
            rewired++;
            return new FieldInsnNode(Opcodes.GETSTATIC, x.owner, f8, x.desc);
        }
        return null;
    }

    AbstractInsnNode now_static(FieldInsnNode x) {
        if (x.getOpcode() != Opcodes.GETFIELD || !g7.containsKey(x.owner) || cur_m == null) return null;
        String want = x.name.replace("_", "").toLowerCase(Locale.ROOT);
        FieldNode one = null;
        String in = null;
        for (String o = x.owner; o != null && g7.containsKey(o); o = g7.get(o).superName)
            for (FieldNode f : g7.get(o).fields) {
                if (!f.desc.equals(x.desc) || !f.name.replace("_", "").toLowerCase(Locale.ROOT).equals(want)) continue;
                if ((f.access & Opcodes.ACC_STATIC) == 0 || one != null) return null;
                one = f;
                in = o;
            }
        if (one == null) return null;
        open_field(one, in, false);
        cur_m.instructions.insertBefore(x, new InsnNode(Opcodes.POP));
        rewired++;
        return new FieldInsnNode(Opcodes.GETSTATIC, in, one.name, one.desc);
    }

    AbstractInsnNode same_type_field(FieldInsnNode x) {
        boolean st8 = x.getOpcode() == Opcodes.GETSTATIC || x.getOpcode() == Opcodes.PUTSTATIC;
        String rn = renamed_field(g7, x.owner, x.name, x.desc, st8);
        if (rn != null) {
            for (String o = x.owner; o != null && g7.containsKey(o); o = g7.get(o).superName)
                for (FieldNode f : g7.get(o).fields) if (f.name.equals(rn) && f.desc.equals(x.desc)) {
                    open_field(f, o, x.getOpcode() == Opcodes.PUTFIELD || x.getOpcode() == Opcodes.PUTSTATIC);
                    rewired++;
                    return new FieldInsnNode(x.getOpcode(), o, f.name, f.desc);
                }
        }
        Type t = Type.getType(x.desc);
        if (t.getSort() != Type.OBJECT && t.getSort() != Type.ARRAY || x.desc.equals("Ljava/lang/String;")) return null;
        boolean stat = x.getOpcode() == Opcodes.GETSTATIC || x.getOpcode() == Opcodes.PUTSTATIC;
        FieldNode only = null;
        String in = null;
        int n = 0;
        for (String o = x.owner; o != null && g7.containsKey(o); o = g7.get(o).superName)
            for (FieldNode f : g7.get(o).fields) if (f.desc.equals(x.desc) && ((f.access & Opcodes.ACC_STATIC) != 0) == stat) { only = f; in = o; n++; }
        if (n != 1) return null;
        open_field(only, in, x.getOpcode() == Opcodes.PUTFIELD || x.getOpcode() == Opcodes.PUTSTATIC);
        rewired++;
        return new FieldInsnNode(x.getOpcode(), in, only.name, only.desc);
    }

    static final String I2O = "Lit/unimi/dsi/fastutil/ints/Int2ObjectMap;";
    AbstractInsnNode whole_read(FieldInsnNode x) {
        boolean stat = x.getOpcode() == Opcodes.GETSTATIC;
        if (!stat && x.getOpcode() != Opcodes.GETFIELD) return null;
        Type t = Type.getType(x.desc);
        if (t.getSort() != Type.OBJECT || !WHOLE.containsKey(t.getInternalName())) return null;
        String st = t.getInternalName();
        for (String o = x.owner; o != null && g7.containsKey(o); o = g7.get(o).superName)
            for (FieldNode f : g7.get(o).fields) {
                if (!f.name.equals(x.name) || ((f.access & Opcodes.ACC_STATIC) != 0) != stat || !f.desc.equals(I2O)) continue;
                open_field(f, o, false);
                rewired++;
                String key = "w " + o + "." + f.name;
                MethodNode g = stubs.get(key);
                if (g == null) {
                    g = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "w" + stubs.size() + "_" + f.name, (stat ? "()" : "(L" + o + ";)") + x.desc, null, null);
                    g.instructions.add(new TypeInsnNode(Opcodes.NEW, st));
                    g.instructions.add(new InsnNode(Opcodes.DUP));
                    g.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, st, "<init>", "()V", false));
                    g.instructions.add(new InsnNode(Opcodes.DUP));
                    if (!stat) g.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    g.instructions.add(new FieldInsnNode(x.getOpcode(), o, f.name, f.desc));
                    g.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "openhouse/v7/IntHashMap7", "over", "(" + I2O + ")V", false));
                    g.instructions.add(new InsnNode(Opcodes.ARETURN));
                    g.maxStack = 4;
                    g.maxLocals = stat ? 0 : 1;
                    stubs.put(key, g);
                }
                return new MethodInsnNode(Opcodes.INVOKESTATIC, gen_class, g.name, g.desc, false);
            }
        return null;
    }
    AbstractInsnNode retyped_read(FieldInsnNode x) {
        boolean stat = x.getOpcode() == Opcodes.GETSTATIC;
        if (!stat && x.getOpcode() != Opcodes.GETFIELD) return null;
        Type t8 = Type.getType(x.desc);
        if (t8.getSort() != Type.OBJECT) return null;
        for (String o = x.owner; o != null && g7.containsKey(o); o = g7.get(o).superName)
            for (FieldNode f : g7.get(o).fields) {
                if (!f.name.equals(x.name) || ((f.access & Opcodes.ACC_STATIC) != 0) != stat) continue;
                Type t7 = Type.getType(f.desc);
                if (t7.getSort() != Type.OBJECT) return null;
                String a = t7.getInternalName(), b = t8.getInternalName();
                boolean wide = sub_type(a, b);

                if (!wide && !((g7.containsKey(b) || shim.containsKey(b)) && sub_type(b, a))) return null;
                open_field(f, o, false);
                rewired++;
                if (wide) return new FieldInsnNode(x.getOpcode(), o, f.name, f.desc);
                String key = "n " + o + "." + f.name;
                MethodNode g = stubs.get(key);
                if (g == null) {
                    g = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "n" + stubs.size() + "_" + f.name, (stat ? "()" : "(L" + o + ";)") + x.desc, null, null);
                    if (!stat) g.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    g.instructions.add(new FieldInsnNode(x.getOpcode(), o, f.name, f.desc));
                    g.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST, b));
                    g.instructions.add(new InsnNode(Opcodes.ARETURN));
                    g.maxStack = 1;
                    g.maxLocals = stat ? 0 : 1;
                    stubs.put(key, g);
                }
                return new MethodInsnNode(Opcodes.INVOKESTATIC, gen_class, g.name, g.desc, false);
            }
        return null;
    }

    boolean sub_type(String from, String to) {
        if (from.equals(to) || to.equals("java/lang/Object")) return true;
        if (game(from) || game(to)) return ancestors(from).contains(to);

        if (from.startsWith("it/unimi/dsi/fastutil/") && to.startsWith("java/util/")) {
            String k = from.endsWith("List") ? "java/util/List" : from.endsWith("Set") ? "java/util/Set" : from.endsWith("Map") ? "java/util/Map" : null;
            if (k == null) return false;
            from = k;
        }
        if (!from.startsWith("java/") || !to.startsWith("java/")) return false;
        try { return Class.forName(to.replace('/', '.'), false, null).isAssignableFrom(Class.forName(from.replace('/', '.'), false, null)); }
        catch (Throwable e) { return false; }
    }

    AbstractInsnNode convert_read(FieldInsnNode x) {
        boolean stat = x.getOpcode() == Opcodes.GETSTATIC;
        if (!stat && x.getOpcode() != Opcodes.GETFIELD) return null;
        FieldNode f7 = null;
        String in7 = null;
        for (String o = x.owner; o != null && f7 == null; ) {
            ClassNode c = g7.get(o);
            if (c == null) break;
            for (FieldNode f : c.fields) if (f.name.equals(x.name) && ((f.access & Opcodes.ACC_STATIC) != 0) == stat) { f7 = f; in7 = o; }
            o = c.superName;
        }
        if (f7 == null) return null;
        String[] cv = converter(f7.desc, x.desc);
        if (cv == null) return null;
        String key = "v " + x.owner + "." + x.name + x.desc;
        MethodNode g = stubs.get(key);
        if (g == null) {
            g = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "v" + stubs.size() + "_" + x.name, stat ? "()" + x.desc : "(L" + x.owner + ";)" + x.desc, null, null);
            if (!stat) g.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            g.instructions.add(new FieldInsnNode(x.getOpcode(), in7, f7.name, f7.desc));
            g.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, cv[0], cv[1], cv[2], false));

            g.instructions.add(new InsnNode(Type.getType(x.desc).getOpcode(Opcodes.IRETURN)));
            stubs.put(key, g);

            if ((f7.access & Opcodes.ACC_PUBLIC) == 0) widen.add("accessible field " + in7 + " " + f7.name + " " + f7.desc);
        }
        rewired++;
        return new MethodInsnNode(Opcodes.INVOKESTATIC, gen_class, g.name, g.desc, false);
    }

    static boolean drops_last(String d8, String d7) {
        Type[] a = Type.getArgumentTypes(d8);
        if (a.length == 0 || a[a.length - 1].getSort() != Type.INT) return false;
        String cut = d8.replace(POSC, "III").replace(POS, "III");
        cut = cut.substring(0, cut.lastIndexOf(")") - 1) + cut.substring(cut.lastIndexOf(")"));
        return cut.equals(d7) || d7.equals(block_ids(cut));
    }

    static String minus_last_int(String d) {
        int r = d.lastIndexOf(')');
        return r > 1 && d.charAt(r - 1) == 'I' && (r < 2 || d.charAt(r - 2) != '[') ? d.substring(0, r - 1) + d.substring(r) : null;
    }

    MethodNode text_adapter(MethodInsnNode x, String n7, String d7) {
        boolean stat = x.getOpcode() == Opcodes.INVOKESTATIC;
        String ad = stat ? x.desc : "(L" + x.owner + ";" + x.desc.substring(1);
        String key = "text:" + x.owner + "." + x.name + x.desc + (stat ? "S" : "");
        MethodNode have = adapters.get(key);
        if (have != null) return have;
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "t" + adapters.size() + "_" + x.name, ad, null, null);
        int slot = 0;
        for (Type t : Type.getArgumentTypes(ad)) {
            m.instructions.add(new VarInsnNode(t.getOpcode(Opcodes.ILOAD), slot));
            if (t.getDescriptor().equals("Ljava/lang/CharSequence;"))
                m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "java/lang/String", "valueOf", "(Ljava/lang/Object;)Ljava/lang/String;", false));
            slot += t.getSize();
        }
        m.instructions.add(new MethodInsnNode(stat ? Opcodes.INVOKESTATIC : x.getOpcode() == Opcodes.INVOKEINTERFACE ? Opcodes.INVOKEINTERFACE : Opcodes.INVOKEVIRTUAL, x.owner, n7, d7, x.itf));
        m.instructions.add(new InsnNode(Type.getReturnType(ad).getOpcode(Opcodes.IRETURN)));
        m.maxLocals = slot;
        m.maxStack = slot * 2 + 4;
        adapters.put(key, m);
        return m;
    }

    boolean less_tess(MethodNode in_m, MethodInsnNode x) {
        if (x.name.equals("<init>") || !x.desc.contains(TESS)) return false;
        String d8 = x.desc.replace(TESS, "");
        MethodNode t = find(x.owner, x.name, d8);
        if (t == null || t == OBJ_ANY) return false;
        boolean stat = x.getOpcode() == Opcodes.INVOKESTATIC;
        if (((t.access & Opcodes.ACC_STATIC) != 0) != stat || (t.access & Opcodes.ACC_PRIVATE) != 0) return false;
        String ad = stat ? x.desc : "(L" + x.owner + ";" + x.desc.substring(1);
        String key = "tess:" + x.owner + "." + x.name + x.desc + (stat ? "S" : "");
        MethodNode m = adapters.get(key);
        if (m == null) {
            m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "d" + adapters.size() + "_" + x.name, ad, null, null);
            int slot = 0;

            if (!stat && ancestors(x.owner).contains("net/minecraft/client/render/font/FontRenderer")) {
                m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/SFontRenderer", "ready", "(Lnet/minecraft/client/render/font/FontRenderer;)V", false));
            }
            for (Type a : Type.getArgumentTypes(ad)) {
                if (!a.getDescriptor().equals(TESS)) m.instructions.add(new VarInsnNode(a.getOpcode(Opcodes.ILOAD), slot));
                slot += a.getSize();
            }
            m.instructions.add(new MethodInsnNode(x.getOpcode() == Opcodes.INVOKESPECIAL ? Opcodes.INVOKEVIRTUAL : x.getOpcode(), x.owner, x.name, d8, x.itf));
            m.instructions.add(new InsnNode(Type.getReturnType(ad).getOpcode(Opcodes.IRETURN)));
            m.maxLocals = slot;
            m.maxStack = slot + 4;
            adapters.put(key, m);
        }
        x.setOpcode(Opcodes.INVOKESTATIC); x.owner = gen_class; x.name = m.name; x.desc = m.desc; x.itf = false;
        rewired++;
        return true;
    }

    MethodNode adapter(MethodInsnNode x, String n7, String d7) {
        boolean stat = x.getOpcode() == Opcodes.INVOKESTATIC;
        String ad = stat ? x.desc : "(L" + x.owner + ";" + x.desc.substring(1);
        String key = x.owner + "." + x.name + x.desc + (stat ? "S" : "");
        MethodNode have = adapters.get(key);
        if (have != null) return have;
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "a" + adapters.size() + "_" + x.name, ad, null, null);
        Type[] args = Type.getArgumentTypes(ad);
        int slot = 0;
        boolean drop = drops_last(x.desc, d7), ids = wants_ids(x.desc, d7);
        for (int ai = 0; ai < args.length; ai++) {
            Type t = args[ai];
            if (drop && ai == args.length - 1) { slot += t.getSize(); continue; }
            if (t.getDescriptor().equals(POSC) || t.getDescriptor().equals(POS)) {
                String io = t.getInternalName();
                for (String axis : new String[] { "x", "y", "z" }) {
                    m.instructions.add(new VarInsnNode(Opcodes.ALOAD, slot));
                    m.instructions.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, "net/minecraft/core/world/pos/TilePosc", axis, "()I", true));
                }
            } else if (ids && t.getDescriptor().equals(BLOCK) && (stat || ai > 0)) {
                m.instructions.add(new VarInsnNode(Opcodes.ALOAD, slot));
                m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/SBlock", "id_of", "(Lnet/minecraft/core/block/Block;)I", false));
            } else m.instructions.add(new VarInsnNode(t.getOpcode(Opcodes.ILOAD), slot));
            slot += t.getSize();
        }
        int op = x.getOpcode();
        m.instructions.add(new MethodInsnNode(op, x.owner, n7, d7, x.itf));
        m.instructions.add(new InsnNode(Type.getReturnType(ad).getOpcode(Opcodes.IRETURN)));
        m.maxLocals = slot;
        m.maxStack = slot * 3 + 4;
        adapters.put(key, m);
        return m;
    }

    void open_gen(ClassNode c) {
        for (MethodNode m : c.methods) for (AbstractInsnNode i : m.instructions) {
            if (i instanceof MethodInsnNode) {
                MethodInsnNode x = (MethodInsnNode) i;
                if (x.owner.startsWith("[") || !game(x.owner)) continue;
                open_class(x.owner);
                MethodNode t = find(x.owner, x.name, x.desc);
                if (t == null || t == OBJ_ANY || !g7.containsKey(found_in)) continue;
                open_class(found_in);
                if ((t.access & Opcodes.ACC_PUBLIC) != 0) continue;
                widen.add("accessible method " + found_in + " " + t.name + " " + t.desc);
                if ((t.access & (Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC)) == Opcodes.ACC_PRIVATE && !t.name.equals("<init>")) widen.add("extendable method " + found_in + " " + t.name + " " + t.desc);
            } else if (i instanceof FieldInsnNode) {
                FieldInsnNode x = (FieldInsnNode) i;
                if (!game(x.owner)) continue;
                open_class(x.owner);
                FieldNode f = field_node(x.owner, x.name, x.desc);
                if (f == null || !g7.containsKey(field_in)) continue;
                open_class(field_in);
                if ((f.access & Opcodes.ACC_PUBLIC) == 0) widen.add("accessible field " + field_in + " " + f.name + " " + f.desc);
                if ((x.getOpcode() == Opcodes.PUTFIELD || x.getOpcode() == Opcodes.PUTSTATIC) && (f.access & Opcodes.ACC_FINAL) != 0) widen.add("mutable field " + field_in + " " + f.name + " " + f.desc);
            } else if (i instanceof TypeInsnNode) {
                String d = ((TypeInsnNode) i).desc;
                if (!d.startsWith("[")) open_class(d);
            }
        }
    }
    void open_class(String n) {
        ClassNode k = g7.get(n);
        if (k != null && (k.access & Opcodes.ACC_PUBLIC) == 0) widen.add("accessible class " + n);
    }

    byte[] gen() {
        ClassNode c = new ClassNode();
        c.version = Opcodes.V17;
        c.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL;
        c.name = gen_class;
        c.superName = "java/lang/Object";
        c.methods.addAll(adapters.values());
        c.methods.addAll(stubs.values());
        if (BACK) plain_new(c);
        open_gen(c);
        if (!hold_fields.isEmpty()) {
            MethodNode ci = new MethodNode(Opcodes.ACC_STATIC, "<clinit>", "()V", null, null);
            for (Map.Entry<String, String> f : hold_fields.entrySet()) {
                c.fields.add(new FieldNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, f.getKey(), f.getValue(), null, null));

                String col = f.getValue().equals("Ljava/util/List;") || f.getValue().equals("Ljava/util/Collection;") ? "java/util/ArrayList"
                        : f.getValue().equals("Ljava/util/Map;") ? "java/util/HashMap" : f.getValue().equals("Ljava/util/Set;") ? "java/util/HashSet" : null;

                if (col == null && f.getValue().startsWith("L")) {
                    String t = f.getValue().substring(1, f.getValue().length() - 1);
                    ClassNode tc = g7.containsKey(t) ? g7.get(t) : shim.get(t);
                    if (tc != null && (tc.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_INTERFACE)) == 0)
                        for (MethodNode mm : tc.methods) if (mm.name.equals("<init>") && mm.desc.equals("()V") && (mm.access & Opcodes.ACC_PUBLIC) != 0) col = t;

                    if (col == null && STUBS.containsKey(t) && !STUBS.get(t).itf) { STUBS.get(t).methods.put("<init>()V", Opcodes.INVOKESPECIAL); col = t; }
                }
                if (col == null) continue;

                LabelNode t0 = new LabelNode(), t1 = new LabelNode(), th = new LabelNode(), done = new LabelNode();
                ci.instructions.add(t0);
                ci.instructions.add(new TypeInsnNode(Opcodes.NEW, col));
                ci.instructions.add(new InsnNode(Opcodes.DUP));
                ci.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, col, "<init>", "()V", false));
                ci.instructions.add(new FieldInsnNode(Opcodes.PUTSTATIC, c.name, f.getKey(), f.getValue()));
                ci.instructions.add(t1);
                ci.instructions.add(new JumpInsnNode(Opcodes.GOTO, done));
                ci.instructions.add(th);
                ci.instructions.add(new InsnNode(Opcodes.POP));
                ci.instructions.add(done);
                ci.tryCatchBlocks.add(new TryCatchBlockNode(t0, t1, th, "java/lang/Throwable"));
            }
            ci.instructions.add(new InsnNode(Opcodes.RETURN));
            c.methods.add(ci);
        }
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_FRAMES | ClassWriter.COMPUTE_MAXS) {
            @Override protected String getCommonSuperClass(String a, String b) { return common(a, b); }
        };
        c.accept(w);
        return w.toByteArray();
    }

    static boolean is_mixin(ClassNode c) {
        if (c.invisibleAnnotations != null) for (AnnotationNode a : c.invisibleAnnotations) if (a.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;")) return true;
        if (c.visibleAnnotations != null) for (AnnotationNode a : c.visibleAnnotations) if (a.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;")) return true;
        return false;
    }

    static final Map<String, String> MIXIN_SELECTORS = new HashMap<>();
    static {
        String pc = "net/minecraft/client/net/handler/PacketHandlerClient.";
        MIXIN_SELECTORS.put(pc + "handleMoveEntity", "handleEntity");
        MIXIN_SELECTORS.put(pc + "handleTeleportEntity", "handleEntityTeleport");
        MIXIN_SELECTORS.put(pc + "handleAddEntity", "handleVehicleSpawn");
        MIXIN_SELECTORS.put("net/minecraft/server/net/handler/PacketHandlerServer.handleMessage", "handleChat");
        MIXIN_SELECTORS.put("net/minecraft/server/net/handler/PacketHandlerServer.handlePlayerAction", "handleBlockDig");
        MIXIN_SELECTORS.put("net/minecraft/client/sound/SoundEngine.playBackgroundSound", "tick");
        MIXIN_SELECTORS.put("net/minecraft/client/sound/SoundEngine.tickBackgroundMusic", "tick");

        String mrp = "net/minecraft/client/render/entity/MobRendererPlayer.", tg = "Lnet/minecraft/client/render/tessellator/TessellatorGeneral;",
                pl = "Lnet/minecraft/core/entity/player/Player;";
        MIXIN_SELECTORS.put(mrp + "renderAdditional(" + tg + pl + "F)V", "renderSpecials(" + pl + "F)V");
        MIXIN_SELECTORS.put(mrp + "renderSpecials(" + tg + pl + "DDD)V", "renderSpecials(Lnet/minecraft/client/render/tessellator/Tessellator;" + pl + "DDD)V");

        MIXIN_SELECTORS.put("net/minecraft/client/Minecraft.startWorld(Ljava/lang/String;)V", "startWorld(Ljava/lang/String;Ljava/lang/String;J)V");

        for (String d : new String[] { "block/model/BlockModelDispatcher", "item/model/ItemModelDispatcher", "block/color/BlockColorDispatcher", "EntityRenderDispatcher", "TileEntityRenderDispatcher" })
            MIXIN_SELECTORS.put("net/minecraft/client/render/" + d + ".reload", "<init>");

        MIXIN_SELECTORS.put("net/minecraft/client/render/texturepack/TexturePackList.init", "<init>");

        for (String o : new String[] { "net/minecraft/server/world/WorldManager.", "net/minecraft/client/render/RenderGlobal." }) {
            MIXIN_SELECTORS.put(o + "addParticle(Ljava/lang/String;DDDDDDIDZ)V", "addParticle(Ljava/lang/String;DDDDDDID)V");
            MIXIN_SELECTORS.put(o + "addParticle(Ljava/lang/String;DDDDDDIZ)V", "addParticle(Ljava/lang/String;DDDDDDI)V");
        }
    }

    final boolean ours;
    String guess_selector(String tgt, String sel) {
        if (ours) return null;
        int p = sel.indexOf('(');
        String nm = p < 0 ? sel : sel.substring(0, p);
        if (nm.isEmpty() || nm.startsWith("<") || nm.contains("*") || !g7.containsKey(tgt) || has_method_named(tgt, nm)) return null;
        String d8 = p < 0 ? null : sel.substring(p);
        if (d8 == null) {

            Set<String> ds = new HashSet<>();
            for (String anc : ancestors(tgt)) {
                List<String> names = new ArrayList<>(Collections.singletonList(anc));
                stand_in_names(anc);
                if (NEW_OF != null) names.addAll(NEW_OF.getOrDefault(anc, Collections.emptyList()));
                for (String o : names) { List<String[]> l = Print.g8().get(o + " " + nm); if (l != null) for (String[] e : l) ds.add(e[0]); }
            }
            if (ds.size() != 1) return null;
            d8 = ds.iterator().next();
        }
        String d7 = to_target(d8);
        Object[] hit = null;
        for (int op : new int[] { Opcodes.INVOKEVIRTUAL, Opcodes.INVOKESTATIC }) {
            Object[] w = pick_method(new MethodInsnNode(op, tgt, nm, d7, false));
            if (w == null) continue;
            if (hit != null) return null;
            hit = w;
        }
        if (hit == null || !tgt.equals(hit[0]) || (Integer) hit[2] != 0) return null;
        MethodNode m = (MethodNode) hit[1];
        if (!m.desc.equals(d7)) return null;
        String how = (String) hit[4];
        guess("mixin", tgt + "." + nm + d8 + (how.equals("name") ? "" : " [" + how + "]"), tgt + "." + m.name + m.desc, (Double) hit[3]);
        return m.name + m.desc;
    }

    String mixin_target(ClassNode c) {
        for (List<AnnotationNode> l : Arrays.asList(c.visibleAnnotations, c.invisibleAnnotations)) if (l != null) for (AnnotationNode a : l)
            if (a.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;") && a.values != null) for (int i = 0; i < a.values.size(); i += 2) {
                Object v = a.values.get(i + 1);
                if (a.values.get(i).equals("value") && v instanceof List && !((List<?>) v).isEmpty()) return moved(((Type) ((List<?>) v).get(0)).getInternalName());
                if (a.values.get(i).equals("targets") && v instanceof List && !((List<?>) v).isEmpty()) return moved(((String) ((List<?>) v).get(0)).replace('.', '/'));
            }
        return null;
    }

    static final String[][] MIXIN_HOMES = {
        { "net/minecraft/core/block/piston/BlockLogicPistonBaseSteel", "net/minecraft/core/block/piston/BlockLogicPistonBase" },

        { "net/minecraft/core/player/gamemode/GamemodeSurvival", "net/minecraft/core/player/gamemode/Gamemode" },
        { "net/minecraft/core/player/gamemode/GamemodeCreative", "net/minecraft/core/player/gamemode/Gamemode" },
    };

    void same_as(MethodNode m, MethodInsnNode g) {
        if (g.getOpcode() != Opcodes.INVOKESTATIC || !g.name.startsWith("get_") || !g.desc.startsWith("()L") || !shim.containsKey(g.owner)) return;
        AbstractInsnNode nx = g.getNext();
        while (nx != null && nx.getOpcode() < 0) nx = nx.getNext();
        if (!(nx instanceof JumpInsnNode j) || nx.getOpcode() != Opcodes.IF_ACMPEQ && nx.getOpcode() != Opcodes.IF_ACMPNE) return;
        String is = "is_" + g.name.substring(4);
        boolean has = false;
        for (MethodNode q : shim.get(g.owner).methods) has |= q.name.equals(is) && q.desc.equals("(Ljava/lang/Object;)Z") && (q.access & Opcodes.ACC_STATIC) != 0;
        if (!has) return;
        m.instructions.set(g, new MethodInsnNode(Opcodes.INVOKESTATIC, g.owner, is, "(Ljava/lang/Object;)Z", false));
        j.setOpcode(nx.getOpcode() == Opcodes.IF_ACMPEQ ? Opcodes.IFNE : Opcodes.IFEQ);
    }

    final Map<String, String> homed = new HashMap<>();
    @SuppressWarnings("unchecked")
    void mixin_homes(ClassNode c) {
        for (List<AnnotationNode> l : Arrays.asList(c.visibleAnnotations, c.invisibleAnnotations)) if (l != null) for (AnnotationNode a : l) {
            if (!a.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;") || a.values == null) continue;
            for (int i = 0; i + 1 < a.values.size(); i += 2) {
                if (!(a.values.get(i + 1) instanceof List)) continue;
                List<Object> v = new ArrayList<>((List<Object>) a.values.get(i + 1));
                for (int k = 0; k < v.size(); k++) for (String[] r : MIXIN_HOMES) {
                    if (g7.containsKey(r[0]) || !g7.containsKey(r[1])) continue;
                    if (a.values.get(i).equals("value") && v.get(k) instanceof Type t && t.getInternalName().equals(r[0])) { v.set(k, Type.getObjectType(r[1])); homed.put(c.name, r[0]); rewired++; }
                    else if (a.values.get(i).equals("targets") && r[0].equals(String.valueOf(v.get(k)).replace('.', '/'))) { v.set(k, r[1].replace('/', '.')); homed.put(c.name, r[0]); rewired++; }
                }
                a.values.set(i + 1, v);
            }
        }
    }

    @SuppressWarnings("unchecked")
    void mixin_drops(ClassNode c) {
        for (int pass = 0, real = 0; pass < 2 && (pass == 0 || real > 0); pass++)
            for (List<AnnotationNode> l : Arrays.asList(c.visibleAnnotations, c.invisibleAnnotations)) if (l != null) for (AnnotationNode a : l) {
                if (!a.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;") || a.values == null) continue;
                for (int i = 0; i + 1 < a.values.size(); i += 2) {
                    boolean types = a.values.get(i).equals("value");
                    if (!types && !a.values.get(i).equals("targets") || !(a.values.get(i + 1) instanceof List)) continue;
                    List<Object> was = (List<Object>) a.values.get(i + 1), keep = new ArrayList<>();
                    int at = 0;
                    for (Object o : was) {

                        String n = types ? ((Type) o).getInternalName() : moved(String.valueOf(o).replace('.', '/'));
                        if (g7.containsKey(n)) real++;
                        if (keep.contains(o) || !g7.containsKey(n) && game(n) && !PACK.containsKey(n) && !mixin_fits(c, n)) continue;

                        keep.add(g7.containsKey(n) ? at++ : keep.size(), o);
                    }
                    if (pass == 1 && !keep.equals(was)) { a.values.set(i + 1, keep); rewired++; }
                }
            }
    }
    boolean mixin_fits(ClassNode c, String tg) {
        if (!shim.containsKey(tg)) return false;
        if (c.superName == null || c.superName.equals("java/lang/Object")) return true;
        for (String a = tg; a != null; ) {
            if (a.equals(c.superName)) return true;
            ClassNode k = g7.containsKey(a) ? g7.get(a) : shim.get(a);
            a = k == null ? null : k.superName;
        }
        return false;
    }

    static final String BK7 = "net/minecraft/core/item/ItemBucket", BUCKETS7 = "openhouse/v7/Buckets7", STACK_D = "Lnet/minecraft/core/item/ItemStack;";
    static final String[][] BUCKET_IS = { { BK7 + "Empty", "is_empty" }, { BK7, "is_filled" }, { BK7 + "IceCream", "is_icecream" } };
    static final Set<String> BUCKET_GETS = new HashSet<>(Arrays.asList("get_BUCKET", "get_BUCKET_WATER", "get_BUCKET_LAVA", "get_BUCKET_MILK", "get_BUCKET_ICECREAM"));

    boolean bucket_is(MethodNode m, TypeInsnNode t) {
        if (t.getOpcode() != Opcodes.INSTANCEOF || g7.containsKey(BK7 + "Empty")) return false;
        for (String[] r : BUCKET_IS) if (r[0].equals(t.desc)) {
            m.instructions.set(t, new MethodInsnNode(Opcodes.INVOKESTATIC, BUCKETS7, r[1], "(Ljava/lang/Object;)Z", false));
            rewired++;
            return true;
        }
        return false;
    }

    boolean bucket_mixin(ClassNode c) {
        if (g7.containsKey(BK7 + "Empty")) return false;
        int n = 0;
        for (List<AnnotationNode> l : Arrays.asList(c.visibleAnnotations, c.invisibleAnnotations)) if (l != null) for (AnnotationNode a : l)
            if (a.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;") && a.values != null) for (int i = 0; i + 1 < a.values.size(); i += 2) {
                if (!(a.values.get(i + 1) instanceof List)) continue;
                for (Object o : (List<?>) a.values.get(i + 1)) {
                    String t = o instanceof Type ? ((Type) o).getInternalName() : String.valueOf(o).replace('.', '/');
                    if (!t.equals(BK7) && !t.equals(BK7 + "Empty") && !t.equals(BK7 + "IceCream")) return false;
                    n++;
                }
            }
        return n > 0;
    }

    static AbstractInsnNode real_next(AbstractInsnNode i) { do i = i.getNext(); while (i != null && i.getOpcode() < 0); return i; }
    static AbstractInsnNode real_prev(AbstractInsnNode i) { do i = i.getPrevious(); while (i != null && i.getOpcode() < 0); return i; }
    static boolean bucket_get(AbstractInsnNode i) {
        return i instanceof MethodInsnNode x && i.getOpcode() == Opcodes.INVOKESTATIC && x.owner.equals("openhouse/v7/SItems") && BUCKET_GETS.contains(x.name);
    }

    void bucket_self(ClassNode c) {
        Set<String> me = new HashSet<>(), not = new HashSet<>();
        for (MethodNode m : c.methods) for (AbstractInsnNode in : m.instructions) {
            if (in.getOpcode() != Opcodes.PUTFIELD || !((FieldInsnNode) in).owner.equals(c.name)) continue;
            AbstractInsnNode v = real_prev(in), o = v == null ? null : real_prev(v);
            boolean self = (m.access & Opcodes.ACC_STATIC) == 0 && v instanceof VarInsnNode a && a.getOpcode() == Opcodes.ALOAD && a.var == 0 && o instanceof VarInsnNode b && b.getOpcode() == Opcodes.ALOAD && b.var == 0;
            (self ? me : not).add(((FieldInsnNode) in).name);
        }
        me.removeAll(not);
        for (MethodNode m : c.methods) {
            if ((m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT)) != 0 || m.name.startsWith("<")) continue;
            int p = -1, stacks = 0, at = 1;
            for (Type t : Type.getArgumentTypes(m.desc)) {
                if (t.getDescriptor().equals(STACK_D)) { if (p < 0) p = at; stacks++; }
                at += t.getSize();
            }
            if (p < 0) continue;
            boolean kept = true, hit = false, hook = false;
            for (AbstractInsnNode in : m.instructions) kept &= !(in instanceof VarInsnNode v && v.getOpcode() == Opcodes.ASTORE && v.var == p);
            if (!kept) continue;
            for (AbstractInsnNode in : m.instructions.toArray()) {
                if (!(in instanceof VarInsnNode v) || v.getOpcode() != Opcodes.ALOAD || v.var != 0) continue;
                AbstractInsnNode end = real_next(in);
                if (!(end instanceof FieldInsnNode f && end.getOpcode() == Opcodes.GETFIELD && f.owner.equals(c.name) && me.contains(f.name))) end = in;
                AbstractInsnNode nx = real_next(end), nn = nx == null ? null : real_next(nx), pv = real_prev(in);
                boolean cmp = nx != null && (nx.getOpcode() == Opcodes.IF_ACMPEQ || nx.getOpcode() == Opcodes.IF_ACMPNE);
                boolean cmp2 = nn != null && (nn.getOpcode() == Opcodes.IF_ACMPEQ || nn.getOpcode() == Opcodes.IF_ACMPNE);
                boolean asked = nx instanceof MethodInsnNode x && x.owner.equals(BUCKETS7) && x.name.startsWith("is_") || bucket_get(nx) && cmp2 || cmp && bucket_get(pv);
                if (!asked) continue;
                InsnList il = new InsnList();
                il.add(new VarInsnNode(Opcodes.ALOAD, p));
                il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, BUCKETS7, "self", "(Ljava/lang/Object;" + STACK_D + ")Ljava/lang/Object;", false));
                m.instructions.insert(end, il);
                hit = true;
            }

            for (List<AnnotationNode> l : Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) if (l != null) for (AnnotationNode a : l) hook |= a.desc.startsWith("Lorg/spongepowered/") || a.desc.startsWith("Lcom/llamalad7/");
            if (stacks == 1 && !hook && Type.getReturnType(m.desc).getDescriptor().equals(STACK_D)) for (AbstractInsnNode in : m.instructions.toArray()) {
                if (in.getOpcode() != Opcodes.ARETURN) continue;
                InsnList il = new InsnList();
                il.add(new VarInsnNode(Opcodes.ALOAD, p));
                il.add(new InsnNode(Opcodes.SWAP));
                il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, BUCKETS7, "onto_copy", "(" + STACK_D + STACK_D + ")" + STACK_D, false));
                m.instructions.insertBefore(in, il);
                hit = true;
            }
            if (hit) { m.maxStack += 1; rewired++; }
        }
    }

    void reselect(ClassNode c) {
        String tgt = mixin_target(c);
        if (tgt == null) return;
        List<MethodNode> add = new ArrayList<>();
        for (MethodNode m : new ArrayList<>(c.methods)) for (int vis = 0; vis < 2; vis++) {
            List<AnnotationNode> l = vis == 0 ? m.visibleAnnotations : m.invisibleAnnotations;
            if (l == null) continue;
            for (AnnotationNode a : new ArrayList<>(l)) {

                if (!(a.desc.startsWith("Lorg/spongepowered/asm/mixin/injection/") || (BETA || BACK) && a.desc.startsWith("Lcom/llamalad7/mixinextras/injector/")) || a.values == null) continue;
                if (BETA) beta_at_targets(a);
                at_guess(a);
                for (int i = 0; i < a.values.size(); i += 2) {
                    if (!"method".equals(a.values.get(i)) || !(a.values.get(i + 1) instanceof List)) continue;
                    List<Object> sels = new ArrayList<>((List<?>) a.values.get(i + 1));
                    String from = null, to = null;
                    for (int k = 0; k < sels.size(); k++) {
                        String sel = (String) sels.get(k), n7 = MIXIN_SELECTORS.get(tgt + "." + sel);
                        if (n7 == null && !sel.contains("(") && a.desc.equals("Lorg/spongepowered/asm/mixin/injection/Inject;")) {
                            String args = target_args(m);
                            if (args != null) {
                                String key = tgt + "." + sel + "(" + args + ")";
                                for (Map.Entry<String, String> e : MIXIN_SELECTORS.entrySet()) if (e.getKey().startsWith(key)) { n7 = e.getValue(); sel = sel + e.getKey().substring(key.length() - args.length() - 2); }
                                if (n7 == null && (args.contains(POS) || args.contains(POSC))) {

                                    String want = "(" + args.replace(POSC, "III").replace(POS, "III") + ")";
                                    ClassNode tc = g7.get(tgt);
                                    if (tc != null) for (MethodNode tm : tc.methods) if (tm.name.equals(sel) && tm.desc.startsWith(want)) { n7 = sel + tm.desc; sel = sel + "(" + args + ")" + Type.getReturnType(tm.desc).getDescriptor(); }
                                }

                                if (n7 == null && !BACK) {
                                    ClassNode tc = g7.get(tgt);
                                    MethodNode one = null;
                                    int cnt = 0;
                                    boolean as_is = false;
                                    if (tc != null) for (MethodNode tm : tc.methods) if (tm.name.equals(sel)) {
                                        if (tm.desc.startsWith("(" + args)) as_is = true;
                                        else if (all_fed(m, args, tm.desc) && cb_fits(m, Type.getReturnType(tm.desc))) { one = tm; cnt++; }
                                    }
                                    if (cnt == 1 && !as_is) { n7 = sel + one.desc; sel = sel + "(" + args + ")" + Type.getReturnType(one.desc).getDescriptor(); }
                                }
                            }
                        }

                        if (!OLD_M.isEmpty()) {
                            String cur = n7 != null ? n7 : sel;
                            int p = cur.indexOf('(');
                            String nm = p < 0 ? cur : cur.substring(0, p), rest = p < 0 ? "" : cur.substring(p);
                            String on = null;

                            if (BETA && !rest.isEmpty() && !has_method_named(tgt, nm)) {
                                String rd = to_target(rest);
                                for (String anc : ancestors(tgt)) { on = OLD_M.get(anc + " " + nm + " " + rd); if (on != null) break; }
                                if (on != null) rest = rd;
                            }
                            if (on == null) on = has_method_named(tgt, nm) ? null : old_method_name(tgt, nm);
                            if (on != null) n7 = on + (BETA ? to_target(rest) : rest);
                        }
                        boolean inj = a.desc.equals("Lorg/spongepowered/asm/mixin/injection/Inject;");

                        if (BACK && n7 == null && inj) {
                            String[] hit = back_inject(tgt, sel, m);
                            if (hit != null) { sel = hit[0]; n7 = hit[1]; }
                        }

                        if (n7 == null) n7 = by_packet(tgt, sel, m, inj);

                        if (!BACK && n7 == null && inj && sel.contains("(")) {
                            String nm = sel.substring(0, sel.indexOf('(')), d7 = to_target(sel.substring(sel.indexOf('('))), args = target_args(m);
                            ClassNode tc = g7.get(tgt);
                            MethodNode one = null;
                            int cnt = 0;
                            boolean exact = false;
                            if (tc != null && args != null) for (MethodNode tm : tc.methods) if (tm.name.equals(nm)) {
                                if (tm.desc.equals(d7)) exact = true;
                                else if (all_fed(m, args, tm.desc) && Type.getReturnType(tm.desc).equals(Type.getReturnType(d7)) && cb_fits(m, Type.getReturnType(tm.desc))) { one = tm; cnt++; }
                            }
                            if (cnt == 1 && !exact) {
                                n7 = nm + one.desc;
                                sel = nm + "(" + args + ")" + Type.getReturnType(one.desc).getDescriptor();
                            }
                        }

                        if (n7 == null) { n7 = guess_selector(tgt, sel); if (n7 != null) maybe.putIfAbsent(c.name + "." + m.name, "where it hooks in was guessed"); }
                        if (n7 == null) continue;
                        sels.set(k, n7);
                        final_sels.add(n7);
                        rewired++;
                        if (sel.contains("(") && n7.contains("(") && !sel.substring(sel.indexOf('(')).equals(n7.substring(n7.indexOf('(')))) { from = sel; to = n7; }
                    }
                    a.values.set(i + 1, sels);
                    if (from == null || !a.desc.equals("Lorg/spongepowered/asm/mixin/injection/Inject;")) continue;
                    MethodNode ad = inject_adapter(c, m, from, to);
                    if (ad == null) continue;
                    l.remove(a);
                    if (vis == 0) { if (ad.visibleAnnotations == null) ad.visibleAnnotations = new ArrayList<>(); ad.visibleAnnotations.add(a); }
                    else { if (ad.invisibleAnnotations == null) ad.invisibleAnnotations = new ArrayList<>(); ad.invisibleAnnotations.add(a); }
                    add.add(ad);
                }
            }
        }
        c.methods.addAll(add);
    }

    @SuppressWarnings("unchecked")
    void beta_at_targets(AnnotationNode a) {
        for (int i = 0; i < a.values.size(); i += 2) {
            if (!"at".equals(a.values.get(i))) continue;
            Object v = a.values.get(i + 1);
            List<Object> ats = v instanceof List ? (List<Object>) v : java.util.Collections.singletonList(v);
            for (Object o : ats) {
                if (!(o instanceof AnnotationNode) || ((AnnotationNode) o).values == null) continue;
                List<Object> av = ((AnnotationNode) o).values;
                for (int k = 0; k < av.size(); k += 2) {
                    if (!"target".equals(av.get(k)) || !(av.get(k + 1) instanceof String)) continue;
                    String t = (String) av.get(k + 1);
                    if (!t.startsWith("L") || t.indexOf(';') < 0) continue;
                    String owner = t.substring(1, t.indexOf(';')), rest = t.substring(t.indexOf(';') + 1);
                    if (!game(owner)) continue;
                    String o2 = moved(owner);
                    int p = rest.indexOf('('), f = rest.indexOf(':');
                    String out;
                    if (p >= 0) {
                        String nm = rest.substring(0, p), d2 = to_target(rest.substring(p)), nn = nm;
                        if (find(o2, nm, d2) == null) for (String anc : ancestors(o2)) { String on = OLD_M.get(anc + " " + nm + " " + d2); if (on != null) { nn = on; break; } }
                        out = "L" + o2 + ";" + nn + d2;
                    } else if (f >= 0) {
                        String nm = rest.substring(0, f), d2 = to_target(rest.substring(f + 1)), nn = nm;
                        if (!has_field(o2, nm, d2)) for (String anc : ancestors(o2)) { String on = OLD_F.get(anc + " " + nm + " " + d2); if (on != null) { nn = on.split(" ")[0]; break; } }
                        out = "L" + o2 + ";" + nn + ":" + d2;
                    } else continue;
                    if (!out.equals(t)) { av.set(k + 1, out); rewired++; }
                }
            }
        }
    }

    @SuppressWarnings("unchecked")
    void at_guess(AnnotationNode a) {
        if (ours) return;
        for (int i = 0; i < a.values.size(); i += 2) {
            if (!"at".equals(a.values.get(i))) continue;
            Object v = a.values.get(i + 1);
            List<Object> ats = v instanceof List ? (List<Object>) v : java.util.Collections.singletonList(v);
            for (Object o : ats) {
                if (!(o instanceof AnnotationNode) || ((AnnotationNode) o).values == null) continue;
                List<Object> av = ((AnnotationNode) o).values;
                for (int k = 0; k < av.size(); k += 2) {
                    if (!"target".equals(av.get(k)) || !(av.get(k + 1) instanceof String)) continue;
                    String t = (String) av.get(k + 1);
                    if (!t.startsWith("L") || t.indexOf(';') < 0) continue;
                    String owner = t.substring(1, t.indexOf(';')), rest = t.substring(t.indexOf(';') + 1);
                    if (!game(owner) || !g7.containsKey(owner)) continue;
                    int p = rest.indexOf('('), f = rest.indexOf(':');
                    String out = null;
                    if (p > 0) {
                        String nm = rest.substring(0, p), d = rest.substring(p);
                        if (find(owner, nm, d) != null) continue;
                        Object[] hit = null;
                        for (int op : new int[] { Opcodes.INVOKEVIRTUAL, Opcodes.INVOKESTATIC }) {
                            Object[] w = pick_method(new MethodInsnNode(op, owner, nm, d, false));
                            if (w == null) continue;
                            if (hit != null) { hit = null; break; }
                            hit = w;
                        }
                        if (hit == null || (Integer) hit[2] != 0 || !((MethodNode) hit[1]).desc.equals(d)) continue;
                        MethodNode m = (MethodNode) hit[1];
                        out = "L" + owner + ";" + m.name + m.desc;
                        guess("mixin at", t + (hit[4].equals("name") ? "" : " [" + hit[4] + "]"), out, (Double) hit[3]);
                    } else if (f > 0) {
                        String nm = rest.substring(0, f), d = rest.substring(f + 1);
                        if (has_field(owner, nm, d)) continue;
                        for (int op : new int[] { Opcodes.GETFIELD, Opcodes.GETSTATIC }) {
                            AbstractInsnNode r = fuzzy_field(new FieldInsnNode(op, owner, nm, d));
                            if (r instanceof FieldInsnNode && ((FieldInsnNode) r).desc.equals(d)) { out = "L" + owner + ";" + ((FieldInsnNode) r).name + ":" + d; break; }
                        }
                    }
                    if (out != null && !out.equals(t)) { av.set(k + 1, out); rewired++; }
                }
            }
        }
    }

    boolean has_method_named(String o, String nm) {
        for (String anc : ancestors(o)) {
            ClassNode c = g7.get(anc);
            if (c != null) for (MethodNode m : c.methods) if (m.name.equals(nm)) return true;
        }
        return false;
    }

    static String old_method_name(String o, String nm) {
        String found = null;
        for (Map.Entry<String, String> e : OLD_M.entrySet()) {
            String[] k = e.getKey().split(" ");
            if (!k[1].equals(nm) || !inherits(o, k[0])) continue;
            if (found != null && !found.equals(e.getValue())) return null;
            found = e.getValue();
        }
        return found;
    }
    static boolean inherits(String o, String anc) {
        for (int i = 0; o != null && i < 32; i++) {
            if (o.equals(anc)) return true;
            ClassNode c = G7 == null ? null : G7.get(o);
            o = c == null ? null : c.superName;
        }
        return false;
    }

    static String target_args(MethodNode m) {
        Type[] h = Type.getArgumentTypes(m.desc);
        StringBuilder b = new StringBuilder();
        for (Type t : h) {
            String d = t.getDescriptor();
            if (d.startsWith("Lorg/spongepowered/asm/mixin/injection/callback/")) return b.length() == 0 ? null : b.toString();
            b.append(d);
        }
        return null;
    }

    String by_packet(String tgt, String sel, MethodNode h, boolean inject) {
        int p = sel.indexOf('(');
        String nm = p < 0 ? sel : sel.substring(0, p);
        ClassNode tc = g7.get(tgt);
        if (tc == null || nm.isEmpty() || nm.startsWith("<") || nm.contains("*") || nm.startsWith("lambda$") || has_method_named(tgt, nm)) return null;
        String args, ret = null;
        if (p >= 0) { String d7 = to_target(sel.substring(p)); args = d7.substring(1, d7.indexOf(')')); ret = d7.substring(d7.indexOf(')') + 1); }
        else if (inject && (args = target_args(h)) != null) { }
        else return null;
        Type[] at = Type.getArgumentTypes("(" + args + ")V");
        String pk = moved("net/minecraft/core/net/packet/Packet");
        if (at.length != 1 || at[0].getSort() != Type.OBJECT || at[0].getInternalName().equals(pk) || !ancestors(at[0].getInternalName()).contains(pk)) return null;
        MethodNode one = null;
        int n = 0;
        for (MethodNode tm : tc.methods) {
            if (tm.name.startsWith("<") || (tm.access & Opcodes.ACC_STATIC) != 0 || !tm.desc.startsWith("(" + args + ")") || ret != null && !tm.desc.endsWith(")" + ret)) continue;
            one = tm; n++;
        }
        return n == 1 ? one.name + one.desc : null;
    }

    static boolean never_read(MethodNode h, int slot) {
        if (h.instructions == null) return false;
        for (AbstractInsnNode i : h.instructions) {
            if (i instanceof VarInsnNode && ((VarInsnNode) i).var == slot) return false;
            if (i instanceof IincInsnNode && ((IincInsnNode) i).var == slot) return false;
        }
        return true;
    }

    static String singleton(Type t) {
        if (t.getSort() != Type.OBJECT) return null;
        ClassNode c = G7 == null ? null : G7.get(t.getInternalName());
        if (c != null) for (FieldNode f : c.fields) if (f.name.equals("instance") && (f.access & Opcodes.ACC_STATIC) != 0 && (f.access & Opcodes.ACC_PUBLIC) != 0 && f.desc.equals(t.getDescriptor())) return f.name;
        return null;
    }

    static boolean nothing_real(Type t) { return t.getSort() == Type.OBJECT && G7 != null && !G7.containsKey(t.getInternalName()) && (game(t.getInternalName()) || t.getInternalName().startsWith("openhouse/")); }

    static boolean all_fed(MethodNode hm, String args, String desc7) {
        Type[] h = Type.getArgumentTypes("(" + args + ")V"), a7 = Type.getArgumentTypes(desc7);
        int p = 0, slot = (hm.access & Opcodes.ACC_STATIC) != 0 ? 0 : 1;
        int idx = -1;
        for (Type t : h) {
            idx++;
            int at = slot;
            slot += t.getSize();
            String d = t.getDescriptor();
            if ((d.equals(POS) || d.equals(POSC)) && p + 2 < a7.length && a7[p].getSort() == Type.INT && a7[p + 1].getSort() == Type.INT && a7[p + 2].getSort() == Type.INT) { p += 3; continue; }
            if ((d.equals(CPOS) || d.equals(CPOSC)) && p + 1 < a7.length && a7[p].getSort() == Type.INT && a7[p + 1].getSort() == Type.INT) { p += 2; continue; }

            if (p < a7.length && a7[p].equals(t)) { p++; continue; }
            if (singleton(t) != null || nothing_real(t) || never_read(hm, at)) {

                if (never_read(hm, at) && h.length == a7.length && p == idx) p++;
                continue;
            }
            return false;
        }

        return p == a7.length;
    }

    static Map<String, Object[]> DEFAULTS;
    static final boolean DBG_DFLT = System.getProperty("vdflt") != null;
    static synchronized Map<String, Object[]> defaults() {
        if (DEFAULTS != null) return DEFAULTS;
        Map<String, Object[]> m = new HashMap<>();
        try (InputStream in = table("defaults")) {
            if (in != null) for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                String[] p = l.split("\\|", -1);
                if (p.length != 3) continue;
                Map<Integer, String> k = new TreeMap<>();
                if (!p[2].isEmpty()) for (String e : p[2].split(",")) { int q = e.indexOf('='); k.put(Integer.parseInt(e.substring(0, q)), e.substring(q + 1)); }
                m.put(p[0], new Object[] { p[1], k });
            }
        } catch (Exception ignored) { }
        DEFAULTS = m;
        return m;
    }

    final Map<MethodNode, Map<Integer, String>> dflt_of = new HashMap<>();

    static Map<String, Object[]> PICKS;
    static synchronized Map<String, Object[]> picks() {
        if (PICKS != null) return PICKS;
        Map<String, Object[]> m = new HashMap<>();
        try (InputStream in = table("picks")) {
            if (in != null) for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                String[] p = l.split("\\|", -1);
                if (p.length != 5) continue;
                Map<String, String> by = new LinkedHashMap<>();
                if (!p[3].isEmpty()) for (String e : p[3].split(",")) { int q = e.lastIndexOf('='); by.put(e.substring(0, q), e.substring(q + 1)); }
                m.put(p[0] + "#" + p[1], new Object[] { Integer.parseInt(p[2]), by, p[4] });
            }
        } catch (Exception ignored) { }
        return PICKS = m;
    }

    boolean pick_fill(InsnList il, String owner, String name, String desc, int a, int[] from, int[] at, Type[] want) {
        if (!BACK) return false;
        Object[] p = picks().get(owner + " " + name + " " + desc + "#" + a);
        if (p == null) return false;
        int key = (Integer) p[0];
        @SuppressWarnings("unchecked") Map<String, String> by = (Map<String, String>) p[1];
        String dflt = (String) p[2];
        if (!fresh_ok(dflt)) return false;
        int mine = key >= 0 && key < from.length ? from[key] : -1;
        if (mine < 0 || want[mine].getSort() < Type.ARRAY || by.isEmpty()) { il.add(fresh(dflt)); rewired++; return true; }
        Type ret = Type.getArgumentTypes(desc)[a];
        String hk = "pick " + owner + " " + name + desc + "#" + a;
        MethodNode h = adapters.get(hk);
        if (h == null) {
            h = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "p" + adapters.size() + "_pick", "(Ljava/lang/Object;)" + ret.getDescriptor(), null, null);
            for (Map.Entry<String, String> e : by.entrySet()) {
                String f = e.getKey(), k = e.getValue();
                int sp = f.indexOf(' '), dot = f.lastIndexOf('.', sp);
                if (dot < 0 || !fresh_ok(k)) continue;
                LabelNode no = new LabelNode();
                h.instructions.add(new FieldInsnNode(Opcodes.GETSTATIC, f.substring(0, dot), f.substring(dot + 1, sp), f.substring(sp + 1)));
                h.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                h.instructions.add(new JumpInsnNode(Opcodes.IF_ACMPNE, no));
                h.instructions.add(new TypeInsnNode(Opcodes.NEW, k));
                h.instructions.add(new InsnNode(Opcodes.DUP));
                h.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, k, "<init>", "()V", false));
                h.instructions.add(new InsnNode(Opcodes.ARETURN));
                h.instructions.add(no);
            }

            h.instructions.add(new TypeInsnNode(Opcodes.NEW, dflt));
            h.instructions.add(new InsnNode(Opcodes.DUP));
            h.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, dflt, "<init>", "()V", false));
            h.instructions.add(new InsnNode(Opcodes.ARETURN));
            h.maxLocals = 1;
            h.maxStack = 2;
            adapters.put(hk, h);
        }
        il.add(new VarInsnNode(Opcodes.ALOAD, at[mine]));
        il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, gen_class, h.name, h.desc, false));
        rewired++;
        return true;
    }

    boolean fresh_ok(String k) {
        ClassNode c = g7.get(k);
        if (c == null || (c.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_INTERFACE)) != 0 || (c.access & Opcodes.ACC_PUBLIC) == 0) return false;
        for (MethodNode m : c.methods) if (m.name.equals("<init>") && m.desc.equals("()V") && (m.access & Opcodes.ACC_PUBLIC) != 0) return true;
        return false;
    }

    static void push_konst(InsnList il, String dv) {
        int q = dv.indexOf('=');
        Type t = Type.getType(dv.substring(0, q));
        String v = dv.substring(q + 1);
        switch (t.getSort()) {
            case Type.BOOLEAN: case Type.CHAR: case Type.BYTE: case Type.SHORT: case Type.INT: il.add(new LdcInsnNode(Integer.parseInt(v))); break;
            case Type.LONG: il.add(new LdcInsnNode(Long.parseLong(v))); break;
            case Type.FLOAT: il.add(new LdcInsnNode(Float.parseFloat(v))); break;
            case Type.DOUBLE: il.add(new LdcInsnNode(Double.parseDouble(v))); break;
            default: if (v.equals("null")) il.add(new InsnNode(Opcodes.ACONST_NULL)); else il.add(new LdcInsnNode(v.substring(1)));
        }
    }

    String[] back_default(String tgt, String nm, Type[] mine, MethodNode h) {
        StringBuilder la = new StringBuilder("(");
        for (Type t : mine) la.append(t.getDescriptor());
        la.append(')');
        Object[] d = null;
        for (String anc : ancestors(tgt)) { d = defaults().get(anc + " " + nm + " " + la); if (d != null) break; }
        if (d == null) d = defaults().get(tgt + " " + nm + " " + la);
        if (DBG_DFLT) System.err.println("back_default " + tgt + " " + nm + la + " -> " + (d == null ? "no row" : d[0] + " " + d[1]));
        if (d == null) return null;
        @SuppressWarnings("unchecked") Map<Integer, String> k = (Map<Integer, String>) d[1];
        List<Type> short_ = new ArrayList<>();
        for (int i = 0; i < mine.length; i++) if (!k.containsKey(i)) short_.add(mine[i]);
        Type[] sm = short_.toArray(new Type[0]);
        ClassNode tc = g7.get(tgt);
        if (tc == null) return null;
        MethodNode one = null;
        int cnt = 0;
        for (MethodNode tm : tc.methods) {
            if (!tm.name.equals(nm) || (tm.access & (Opcodes.ACC_SYNTHETIC | Opcodes.ACC_BRIDGE)) != 0) continue;
            Type[] theirs = Type.getArgumentTypes(tm.desc);
            Type ret = Type.getReturnType(tm.desc);
            if (in_plan(sm, theirs, tgt, nm, tm) == null || !cb_fits(h, ret) || !returns_fit(h, ret)) continue;
            one = tm;
            cnt++;
        }
        if (cnt != 1) return null;
        dflt_of.put(h, k);
        return new String[] { nm + la + Type.getReturnType(one.desc).getDescriptor(), one.name + one.desc };
    }

    String[] back_inject(String tgt, String sel, MethodNode h) {
        boolean was = loose_ok;
        loose_ok = false;
        String[] r;
        try { r = back_inject0(tgt, sel, h); } finally { loose_ok = was; }
        return r != null ? r : back_inject0(tgt, sel, h);
    }
    String[] back_inject0(String tgt, String sel, MethodNode h) {
        ClassNode tc = g7.get(tgt);
        String args = target_args(h);
        if (tc == null || args == null) return null;
        int p = sel.indexOf('(');
        String nm = p < 0 ? sel : sel.substring(0, p);
        Type[] mine = Type.getArgumentTypes("(" + args + ")V");
        Set<String> names = names7(nm);
        Set<String> fwds = new HashSet<>();
        if (!GAME_JARS.isEmpty()) for (String a : ancestors(tgt)) if (g7.containsKey(a)) for (Map.Entry<String, Fwd> e : fwd_in(a).entrySet()) {
            if (e.getValue().hook) continue;
            if (e.getKey().startsWith(nm + "(")) names.add(e.getValue().g_name);
            fwds.add(e.getKey());
        }
        MethodNode one = null;
        int cnt = 0;
        for (MethodNode tm : tc.methods) {
            if (!names.contains(tm.name) || (tm.access & (Opcodes.ACC_SYNTHETIC | Opcodes.ACC_BRIDGE)) != 0) continue;

            Fwd own_f = fwd_in(tgt).get(tm.name + tm.desc);

            boolean is_new = false;
            for (String anc : ancestors(tgt)) if (g7.containsKey(anc)) for (Fwd fo : fwd_in(anc).values()) is_new |= !fo.hook && fo.g_name.equals(tm.name) && fo.g_desc.equals(tm.desc);
            boolean fw = own_f != null && !own_f.hook && !is_new;
            Type[] theirs = Type.getArgumentTypes(tm.desc);
            Type ret = Type.getReturnType(tm.desc);
            if (!fw && tm.name.equals(nm) && Arrays.equals(mine, theirs)) return null;
            boolean by_fwd = !fw && names.contains(tm.name) && in_plan(mine, theirs, tgt, nm, tm) == null && (fwd_to(tgt, nm, mine, theirs) != null || align_fwd(mine, theirs, h) != null);
            if (fw || in_plan(mine, theirs, tgt, nm, tm) == null && !by_fwd || !cb_fits(h, ret) || !returns_fit(h, ret)) continue;
            one = tm;
            cnt++;
        }
        if (DBG_DFLT) System.err.println("back_inject " + tgt + " " + sel + " args=" + args + " found " + cnt + " names=" + names + " fwd=" + (fwd_to(tgt, nm, mine, null) == null ? null : fwd_to(tgt, nm, mine, null).g_name + fwd_to(tgt, nm, mine, null).g_desc));
        if (cnt != 1) return cnt == 0 ? back_default(tgt, nm, mine, h) : null;
        return new String[] { nm + "(" + args + ")" + Type.getReturnType(one.desc).getDescriptor(), one.name + one.desc };
    }

    static final String OP_ITF = "com/llamalad7/mixinextras/injector/wrapoperation/Operation", OP_CALL = "([Ljava/lang/Object;)Ljava/lang/Object;";
    final Map<String, byte[]> op_classes = new LinkedHashMap<>();

    void unbox(InsnList il, Type t) {
        if (t.getSort() == Type.VOID) { il.add(new InsnNode(Opcodes.POP)); return; }
        if (t.getSort() >= Type.ARRAY) { il.add(new TypeInsnNode(Opcodes.CHECKCAST, t.getInternalName())); return; }
        String b = boxed(t);
        String[] names = { "", "booleanValue", "charValue", "byteValue", "shortValue", "intValue", "floatValue", "longValue", "doubleValue" };
        il.add(new TypeInsnNode(Opcodes.CHECKCAST, b));
        il.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, b, names[t.getSort()], "()" + t.getDescriptor(), false));
    }
    void box(InsnList il, Type t) {
        if (t.getSort() == Type.VOID) { il.add(new InsnNode(Opcodes.ACONST_NULL)); return; }
        if (t.getSort() >= Type.ARRAY) return;
        String b = boxed(t);
        il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, b, "valueOf", "(" + t.getDescriptor() + ")L" + b + ";", false));
    }

    static int[] plan_of(Fwd w, int mine) {
        if (w == null) return null;
        int[] plan = new int[w.src.length];
        int next = 0;
        for (int j = 0; j < w.src.length; j++) {
            Object[] s = w.src[j];
            if (s[0] == F_CONST) continue;
            if (s[0] != F_ARG || (Integer) s[1] != next) return null;
            plan[j] = 1;
            next++;
        }
        return next == mine ? plan : null;
    }

    boolean back_ways(Type[] mine, Type[] theirs, int[] plan) {
        int i = 0;
        for (int j = 0; j < theirs.length; j++) {
            if (plan[j] >= 2) i += plan[j];
            else if (plan[j] == 1) { if (arg_fit(mine[i], theirs[j]) < 0) return false; i++; }
        }
        return true;
    }

    String op_class(Type[] mine, Type[] theirs, int[] plan, Type r7, Type r8) {
        String name = gen_class.replace(GEN + "A_", GEN + "O" + op_classes.size() + "_");
        ClassNode k = new ClassNode();
        k.version = Opcodes.V17;
        k.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL;
        k.name = name;
        k.superName = "java/lang/Object";
        k.interfaces.add(OP_ITF);
        k.fields.add(new FieldNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_FINAL, "to", "L" + OP_ITF + ";", null, null));
        k.fields.add(new FieldNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_FINAL, "ex", "[Ljava/lang/Object;", null, null));

        boolean keeps = r7.getSort() == Type.VOID && r8.getSort() != Type.VOID;
        k.fields.add(new FieldNode(Opcodes.ACC_PUBLIC, "out", "Ljava/lang/Object;", null, null));
        MethodNode in = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", "(L" + OP_ITF + ";[Ljava/lang/Object;)V", null, null);
        in.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        in.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false));
        if (keeps) {
            in.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            dflt_value(in.instructions, r8);
            box(in.instructions, r8);
            in.instructions.add(new FieldInsnNode(Opcodes.PUTFIELD, name, "out", "Ljava/lang/Object;"));
        }
        in.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        in.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        in.instructions.add(new FieldInsnNode(Opcodes.PUTFIELD, name, "to", "L" + OP_ITF + ";"));
        in.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        in.instructions.add(new VarInsnNode(Opcodes.ALOAD, 2));
        in.instructions.add(new FieldInsnNode(Opcodes.PUTFIELD, name, "ex", "[Ljava/lang/Object;"));
        in.instructions.add(new InsnNode(Opcodes.RETURN));
        in.maxLocals = 3; in.maxStack = 4;
        k.methods.add(in);
        MethodNode call = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_VARARGS, "call", OP_CALL, null, null);
        InsnList il = call.instructions;
        il.add(new VarInsnNode(Opcodes.ALOAD, 0));
        il.add(new FieldInsnNode(Opcodes.GETFIELD, name, "to", "L" + OP_ITF + ";"));
        il.add(new LdcInsnNode(theirs.length));
        il.add(new TypeInsnNode(Opcodes.ANEWARRAY, "java/lang/Object"));
        int i = 0;
        for (int j = 0; j < theirs.length; j++) {
            il.add(new InsnNode(Opcodes.DUP));
            il.add(new LdcInsnNode(j));
            if (plan[j] >= 2) {
                String pc = plan[j] == 3 ? "net/minecraft/core/world/pos/TilePos" : "net/minecraft/core/world/pos/ChunkPos";
                il.add(new TypeInsnNode(Opcodes.NEW, pc));
                il.add(new InsnNode(Opcodes.DUP));
                for (int q = 0; q < plan[j]; q++) {
                    il.add(new VarInsnNode(Opcodes.ALOAD, 1));
                    il.add(new LdcInsnNode(i + q));
                    il.add(new InsnNode(Opcodes.AALOAD));
                    unbox(il, Type.INT_TYPE);
                }
                il.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, pc, "<init>", plan[j] == 3 ? "(III)V" : "(II)V", false));
                i += plan[j];
            } else if (plan[j] == 1) {
                il.add(new VarInsnNode(Opcodes.ALOAD, 1));
                il.add(new LdcInsnNode(i));
                il.add(new InsnNode(Opcodes.AALOAD));
                unbox(il, mine[i]);
                convert(il, mine[i], theirs[j]);
                box(il, theirs[j]);
                i++;
            } else {
                il.add(new VarInsnNode(Opcodes.ALOAD, 0));
                il.add(new FieldInsnNode(Opcodes.GETFIELD, name, "ex", "[Ljava/lang/Object;"));
                il.add(new LdcInsnNode(j));
                il.add(new InsnNode(Opcodes.AALOAD));
            }
            il.add(new InsnNode(Opcodes.AASTORE));
        }
        il.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, OP_ITF, "call", OP_CALL, true));
        if (keeps) {
            il.add(new InsnNode(Opcodes.DUP));
            il.add(new VarInsnNode(Opcodes.ALOAD, 0));
            il.add(new InsnNode(Opcodes.SWAP));
            il.add(new FieldInsnNode(Opcodes.PUTFIELD, name, "out", "Ljava/lang/Object;"));
        }
        else if (r8.getSort() != Type.VOID && !r8.equals(r7)) { unbox(il, r8); convert(il, r8, r7); box(il, r7); }
        il.add(new InsnNode(Opcodes.ARETURN));
        call.maxLocals = 2; call.maxStack = 12;
        k.methods.add(call);
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        k.accept(w);
        op_classes.put(name, w.toByteArray());
        return name;
    }

    static final String SHARE = "Lcom/llamalad7/mixinextras/sugar/Share;";
    Type[] sugar_now = new Type[0];
    @SuppressWarnings("unchecked")
    static int shares(MethodNode m) {
        int n = Type.getArgumentTypes(m.desc).length, first = n;
        for (List<AnnotationNode>[] pa : new List[][] { m.visibleParameterAnnotations, m.invisibleParameterAnnotations }) {
            if (pa == null) continue;

            int off = n - pa.length;
            for (int i = 0; i < pa.length; i++) {
                if (pa[i] == null || pa[i].isEmpty()) continue;
                for (AnnotationNode an : pa[i]) if (!an.desc.equals(SHARE)) return -1;
                first = Math.min(first, i + off);
            }
        }
        for (int i = first; i < n; i++) {
            boolean has = false;
            for (List<AnnotationNode>[] pa : new List[][] { m.visibleParameterAnnotations, m.invisibleParameterAnnotations }) if (pa != null) { int k = i - (n - pa.length); has |= k >= 0 && pa[k] != null && !pa[k].isEmpty(); }
            if (!has) return -1;
        }
        return n - first;
    }

    static final String LOCAL = "Lcom/llamalad7/mixinextras/sugar/Local;";
    @SuppressWarnings("unchecked")
    int sole_locals(MethodNode m, ClassNode tc0, AnnotationNode a) { return sole_locals(m, tc0, a, false); }

    @SuppressWarnings("unchecked")
    int sole_locals(MethodNode m, ClassNode tc0, AnnotationNode a, boolean as_block) {
        ClassNode tc = code7_vars(tc0.name);
        if (tc == null) return -1;
        List<MethodNode> in = new ArrayList<>();
        for (int i = 0; i + 1 < a.values.size(); i += 2) if (a.values.get(i).equals("method") && a.values.get(i + 1) instanceof List) for (Object o : (List<?>) a.values.get(i + 1)) {
            String sl = (String) o, nm = sl.contains("(") ? sl.substring(0, sl.indexOf('(')) : sl, ds = sl.contains("(") ? sl.substring(sl.indexOf('(')) : null;
            for (MethodNode tm : tc.methods) if (tm.name.equals(nm) && (ds == null || tm.desc.equals(ds))) in.add(tm);
        }
        List<String> ats = at_targets(a);
        if (in.isEmpty() || ats.size() != 1 || !ats.get(0).startsWith("L") || ats.get(0).indexOf(';') < 0 || ats.get(0).indexOf('(') < 0) return -1;
        String call = ats.get(0).substring(ats.get(0).indexOf(';') + 1, ats.get(0).indexOf('('));
        String on = ats.get(0).substring(1, ats.get(0).indexOf(';'));
        Type[] at = Type.getArgumentTypes(m.desc);
        int n = at.length, first = n;
        for (List<AnnotationNode>[] pa : new List[][] { m.visibleParameterAnnotations, m.invisibleParameterAnnotations }) {
            if (pa == null) continue;
            int off = n - pa.length;
            for (int i = 0; i < pa.length; i++) {
                if (pa[i] == null || pa[i].isEmpty()) continue;
                for (AnnotationNode an : pa[i]) {
                    if (an.desc.equals(SHARE)) continue;
                    if (as_block && an.desc.equals(LOCAL) && (an.values == null || an.values.isEmpty()) && at[i + off].getSort() == Type.INT) {

                        String bd = "Lnet/minecraft/core/block/Block;";
                        if (alive(in, call, on, "I") != 0 || alive(in, call, on, bd) != 1) return -1;
                        sugar_as.put(i + off, Type.getType(bd));
                        continue;
                    }
                    if (!an.desc.equals(LOCAL) || an.values != null && !an.values.isEmpty() || at[i + off].getSort() != Type.OBJECT) return -1;
                    for (MethodNode tm : in) {
                        if (tm.localVariables == null) return -1;
                        for (AbstractInsnNode x : tm.instructions) {
                            if (!(x instanceof MethodInsnNode y) || !y.name.equals(call) || !y.owner.equals(on)) continue;
                            int here = tm.instructions.indexOf(x);
                            Set<Integer> slots = new HashSet<>();
                            for (LocalVariableNode lv : tm.localVariables) if (lv.desc.equals(at[i + off].getDescriptor()) && tm.instructions.indexOf(lv.start) <= here && here < tm.instructions.indexOf(lv.end)) slots.add(lv.index);
                            if (slots.size() != 1) return -1;
                        }
                    }
                }
                first = Math.min(first, i + off);
            }
        }
        for (int i = first; i < n; i++) {
            boolean has = false;
            for (List<AnnotationNode>[] pa : new List[][] { m.visibleParameterAnnotations, m.invisibleParameterAnnotations }) if (pa != null) { int k = i - (n - pa.length); has |= k >= 0 && pa[k] != null && !pa[k].isEmpty(); }
            if (!has) return -1;
        }
        return n - first;
    }

    @SuppressWarnings("unchecked")
    static void move_sugar(MethodNode m, MethodNode ad, int sugar) {
        int n7 = Type.getArgumentTypes(m.desc).length, n8 = Type.getArgumentTypes(ad.desc).length;
        for (int vis = 0; vis < 2; vis++) {
            List<AnnotationNode>[] src = vis == 0 ? m.visibleParameterAnnotations : m.invisibleParameterAnnotations;
            if (src == null) continue;
            List<AnnotationNode>[] dst = new List[n8];

            for (int q = 0; q < sugar; q++) { int k = n7 - sugar + q - (n7 - src.length); if (k >= 0 && src[k] != null) dst[n8 - sugar + q] = new ArrayList<>(src[k]); }
            if (vis == 0) { ad.visibleParameterAnnotations = dst; ad.visibleAnnotableParameterCount = n8; }
            else { ad.invisibleParameterAnnotations = dst; ad.invisibleAnnotableParameterCount = n8; }
        }
    }

    MethodNode shape8(ClassNode c, MethodNode m, Type[] mine, Type[] theirs, int[] plan, Type r7, Type r8, boolean op) { return shape8(c, m, mine, theirs, plan, r7, r8, op, new Type[0], new Type[0], new int[0]); }

    MethodNode shape8(ClassNode c, MethodNode m, Type[] mine, Type[] theirs, int[] plan, Type r7, Type r8, boolean op, Type[] tail7, Type[] tail8, int[] plan2) {
        List<Type> nd = new ArrayList<>(Arrays.asList(theirs));
        if (op) nd.add(Type.getObjectType(OP_ITF));
        nd.addAll(Arrays.asList(tail8));
        for (int q = 0; q < sugar_now.length; q++) nd.add(sugar_as.getOrDefault(sugar_from + q, sugar_now[q]));
        boolean stat = (m.access & Opcodes.ACC_STATIC) != 0;
        MethodNode ad = new MethodNode(Opcodes.ACC_PRIVATE | (stat ? Opcodes.ACC_STATIC : 0), m.name + "$v8", Type.getMethodDescriptor(r8, nd.toArray(new Type[0])), null, null);
        InsnList il = ad.instructions;
        int first = stat ? 0 : 1, slot = first, i = 0;

        boolean keeps = op && r7.getSort() == Type.VOID && r8.getSort() != Type.VOID;
        int held = first + 1;
        for (Type t : nd) held += t.getSize();
        String kept = null;
        if (!stat) il.add(new VarInsnNode(Opcodes.ALOAD, 0));
        for (int j = 0; j < theirs.length; j++) {
            if (plan[j] >= 2) { unpack_pos(il, slot, plan[j]); i += plan[j]; }
            else if (plan[j] == 1) { il.add(new VarInsnNode(theirs[j].getOpcode(Opcodes.ILOAD), slot)); convert(il, theirs[j], mine[i++]); }
            slot += theirs[j].getSize();
        }
        if (op) {
            String oc = op_class(mine, theirs, plan, r7, r8);
            il.add(new TypeInsnNode(Opcodes.NEW, oc));
            il.add(new InsnNode(Opcodes.DUP));
            il.add(new VarInsnNode(Opcodes.ALOAD, slot));
            il.add(new LdcInsnNode(theirs.length));
            il.add(new TypeInsnNode(Opcodes.ANEWARRAY, "java/lang/Object"));
            int s2 = first;
            for (int j = 0; j < theirs.length; j++) {
                il.add(new InsnNode(Opcodes.DUP));
                il.add(new LdcInsnNode(j));
                il.add(new VarInsnNode(theirs[j].getOpcode(Opcodes.ILOAD), s2));
                box(il, theirs[j]);
                il.add(new InsnNode(Opcodes.AASTORE));
                s2 += theirs[j].getSize();
            }
            il.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, oc, "<init>", "(L" + OP_ITF + ";[Ljava/lang/Object;)V", false));
            if (keeps) { il.add(new InsnNode(Opcodes.DUP)); il.add(new VarInsnNode(Opcodes.ASTORE, held)); kept = oc; }
        }
        int ts = slot + (op ? 1 : 0), ti = 0;
        for (int j = 0; j < tail8.length; j++) {
            if (plan2[j] >= 2) { unpack_pos(il, ts, plan2[j]); ti += plan2[j]; }
            else if (plan2[j] == 1) { il.add(new VarInsnNode(tail8[j].getOpcode(Opcodes.ILOAD), ts)); convert(il, tail8[j], tail7[ti++]); }
            ts += tail8[j].getSize();
        }
        for (int q = 0; q < sugar_now.length; q++) {
            Type t8 = sugar_as.getOrDefault(sugar_from + q, sugar_now[q]);
            il.add(new VarInsnNode(t8.getOpcode(Opcodes.ILOAD), ts));
            convert(il, t8, sugar_now[q]);
            ts += t8.getSize();
        }
        il.add(new MethodInsnNode(stat ? Opcodes.INVOKESTATIC : Opcodes.INVOKESPECIAL, c.name, m.name, m.desc, false));
        if (kept != null) {
            il.add(new VarInsnNode(Opcodes.ALOAD, held));
            il.add(new FieldInsnNode(Opcodes.GETFIELD, kept, "out", "Ljava/lang/Object;"));
            unbox(il, r8);
        }
        else if (r7.getSort() == Type.VOID && r8.getSort() != Type.VOID) dflt_value(il, r8);
        else convert(il, r7, r8);
        il.add(new InsnNode(r8.getOpcode(Opcodes.IRETURN)));
        ad.maxLocals = Math.max(ts, held) + 1;
        ad.maxStack = ts + 24;
        return ad;
    }

    @SuppressWarnings("unchecked")
    void back_calls(ClassNode c) {
        if (System.getProperty("vcalls") != null) System.err.println("calls: in " + c.name + " jars=" + GAME_JARS.size() + " tgt=" + mixin_target(c) + " code=" + (mixin_target(c) == null ? null : code7(mixin_target(c)) != null));
        if (GAME_JARS.isEmpty()) return;
        String tgt = mixin_target(c);
        ClassNode tc = tgt == null ? null : code7(tgt);
        if (tc == null) return;
        List<MethodNode> add = new ArrayList<>();
        for (MethodNode m : new ArrayList<>(c.methods)) for (int vis = 0; vis < 2; vis++) {
            List<AnnotationNode> l = vis == 0 ? m.visibleAnnotations : m.invisibleAnnotations;
            if (l == null) continue;
            for (AnnotationNode a : new ArrayList<>(l)) {
                boolean wrap = a.desc.equals(WRAP_OP);
                if (!wrap && !a.desc.equals("Lorg/spongepowered/asm/mixin/injection/Redirect;") || a.values == null) continue;
                sugar_as.clear();
                int sugar = shares(m);
                if (sugar < 0) sugar = sole_locals(m, tc, a, true);
                if (sugar < 0) { if (System.getProperty("vcalls") != null) System.err.println("calls: " + c.name.substring(c.name.lastIndexOf('/') + 1) + "." + m.name + " has annotated arguments"); continue; }
                List<String> ats = at_targets(a);
                if (ats.size() != 1) { if (System.getProperty("vcalls") != null) System.err.println("calls: " + c.name.substring(c.name.lastIndexOf('/') + 1) + "." + m.name + " at targets: " + ats.size() + ""); continue; }
                String t = ats.get(0);
                if (!t.startsWith("L") || t.indexOf(';') < 0 || t.indexOf('(') < 0) continue;
                String owner = t.substring(1, t.indexOf(';')), name = t.substring(t.indexOf(';') + 1, t.indexOf('(')), desc = t.substring(t.indexOf('('));
                if (name.startsWith("<") || !game(owner)) continue;
                Type[] h_all = Type.getArgumentTypes(m.desc), h = Arrays.copyOf(h_all, h_all.length - sugar);
                Type r7 = Type.getReturnType(m.desc);
                int opi = -1;
                for (int q = 0; wrap && q < h.length && opi < 0; q++) if (h[q].getDescriptor().equals(OPERATION)) opi = q;
                if (wrap && opi < 0) continue;
                Type[] mine = wrap ? Arrays.copyOf(h, opi) : h, tail7 = wrap ? Arrays.copyOfRange(h, opi + 1, h.length) : new Type[0];

                List<MethodNode> in = new ArrayList<>();
                boolean wild = false, renamed = false;
                int sel_at = -1;
                for (int i = 0; i + 1 < a.values.size(); i += 2) if (a.values.get(i).equals("method") && a.values.get(i + 1) instanceof List) for (Object o : (List<?>) a.values.get(i + 1)) {
                    String s = (String) o, nm = s.contains("(") ? s.substring(0, s.indexOf('(')) : s, ds = s.contains("(") ? s.substring(s.indexOf('(')) : null;
                    sel_at = i + 1;
                    if (nm.contains("*")) wild = true;
                    for (MethodNode tm : tc.methods) if (tm.name.equals(nm) && (ds == null || tm.desc.equals(ds))) in.add(tm);

                    if (in.isEmpty() && !wild) for (String anc : ancestors(tgt)) if (g7.containsKey(anc)) for (Map.Entry<String, Fwd> fe : fwd_in(anc).entrySet()) {
                        if (!fe.getKey().startsWith(nm + "(") || fe.getValue().hook) continue;
                        for (MethodNode tm : tc.methods) if (tm.name.equals(fe.getValue().g_name) && tm.desc.equals(fe.getValue().g_desc) && !in.contains(tm)) { in.add(tm); renamed = true; }
                    }

                    if (in.isEmpty() && !wild) for (MethodNode tm : tc.methods) if (!tm.name.equals(nm) && names7(nm).contains(tm.name) && (tm.access & (Opcodes.ACC_SYNTHETIC | Opcodes.ACC_BRIDGE)) == 0) { in.add(tm); renamed = true; }
                }
                if (renamed && in.size() != 1) in.clear();
                if (wild || in.isEmpty()) { if (System.getProperty("vcalls") != null) System.err.println("calls: " + c.name.substring(c.name.lastIndexOf('/') + 1) + "." + m.name + " no method by the selector"); continue; }
                Map<String, MethodInsnNode> seen = new LinkedHashMap<>();
                boolean exact = false;
                MethodInsnNode same = null;
                List<String> up = ancestors(owner);

                Set<String> names = names7(name);
                for (String anc : up) if (g7.containsKey(anc)) for (Map.Entry<String, Fwd> fe : fwd_in(anc).entrySet()) if (fe.getKey().startsWith(name + "(") && !fe.getValue().hook) names.add(fe.getValue().g_name);
                for (MethodNode tm : in) for (AbstractInsnNode x : tm.instructions) {
                    if (!(x instanceof MethodInsnNode)) continue;
                    MethodInsnNode y = (MethodInsnNode) x;
                    if (!names.contains(y.name)) continue;
                    if (y.owner.equals(owner) && y.desc.equals(desc) && y.name.equals(name)) { exact = true; same = y; }
                    if (y.owner.equals(owner) || up.contains(y.owner) || ancestors(y.owner).contains(owner)) seen.put(y.owner + "." + y.desc + (y.getOpcode() == Opcodes.INVOKESTATIC), y);
                }

                if (!exact && seen.isEmpty()) {
                    String to = by_body(in, owner, name, desc, false);
                    if (to != null) for (MethodNode tm : in) for (AbstractInsnNode x : tm.instructions) if (x instanceof MethodInsnNode z && to.equals("L" + z.owner + ";" + z.name + z.desc)) seen.put(z.owner + "." + z.desc + (z.getOpcode() == Opcodes.INVOKESTATIC), z);
                }

                if (!exact && seen.size() != 1) { if (System.getProperty("vcalls") != null) System.err.println("calls: " + c.name.substring(c.name.lastIndexOf('/') + 1) + "." + m.name + " calls by that name: " + seen.keySet() + " for " + t); continue; }
                MethodInsnNode y = exact ? same : seen.values().iterator().next();
                boolean stat = y.getOpcode() == Opcodes.INVOKESTATIC;
                List<Type> tl = new ArrayList<>();
                if (!stat) tl.add(Type.getObjectType(y.owner));
                tl.addAll(Arrays.asList(Type.getArgumentTypes(y.desc)));
                Type[] theirs = tl.toArray(new Type[0]);
                Type r8 = Type.getReturnType(y.desc);
                if (!wrap) {

                    int n7 = Type.getArgumentTypes(desc).length + (stat ? 0 : 1);
                    if (h.length < n7) continue;
                    mine = Arrays.copyOf(h, n7);
                    tail7 = Arrays.copyOfRange(h, n7, h.length);
                }
                Type[] tail8 = new Type[0];
                int[] plan2 = new int[0];
                if (tail7.length > 0) {
                    if (in.size() != 1) { if (System.getProperty("vcalls") != null) System.err.println("calls: " + c.name.substring(c.name.lastIndexOf('/') + 1) + "." + m.name + " takes the method's arguments and the selector means " + in.size() + " methods"); continue; }
                    Type[] all8 = Type.getArgumentTypes(in.get(0).desc);
                    int[] p2 = null;
                    int k8 = 0;
                    while (p2 == null && k8++ < all8.length) p2 = back_plan(tail7, Arrays.copyOf(all8, k8), true);
                    if (p2 == null) { if (System.getProperty("vcalls") != null) System.err.println("calls: " + c.name.substring(c.name.lastIndexOf('/') + 1) + "." + m.name + " method arguments don't line up: " + Arrays.toString(tail7) + " vs " + in.get(0).name + in.get(0).desc); continue; }
                    tail8 = Arrays.copyOf(all8, k8);
                    plan2 = p2;
                }
                if (exact && !renamed && Arrays.equals(tail7, tail8)) continue;
                if (mine.length == 0 || !stat && mine[0].getSort() != Type.OBJECT) continue;
                int[] plan = in_plan(mine, theirs, owner, name, null);
                if (plan == null || wrap && !back_ways(mine, theirs, plan)) { if (System.getProperty("vcalls") != null) System.err.println("calls: " + c.name.substring(c.name.lastIndexOf('/') + 1) + "." + m.name + " no plan " + m.desc + " vs " + y.owner + "." + y.name + y.desc + ""); continue; }
                boolean keeps = wrap && r7.getSort() == Type.VOID && r8.getSort() != Type.VOID;

                if (!wrap && r7.getSort() == Type.VOID && r8.getSort() != Type.VOID) {
                    keeps = true;
                    for (MethodNode tm : in) for (AbstractInsnNode x : tm.instructions) if (x instanceof MethodInsnNode z && z.owner.equals(y.owner) && z.name.equals(y.name) && z.desc.equals(y.desc)) {
                        AbstractInsnNode nx = z.getNext();
                        while (nx != null && nx.getOpcode() < 0) nx = nx.getNext();
                        keeps &= nx != null && (nx.getOpcode() == Opcodes.POP || nx.getOpcode() == Opcodes.POP2);
                    }
                }
                if (!keeps && r8.getSort() == Type.VOID != (r7.getSort() == Type.VOID)) continue;
                if (!keeps && r8.getSort() != Type.VOID && (arg_fit(r7, r8) < 0 || wrap && arg_fit(r8, r7) < 0)) continue;

                boolean had = false;
                for (MethodNode q : add) had |= q.name.equals(m.name + "$v8");
                if (had) continue;
                sugar_now = Arrays.copyOfRange(h_all, h.length, h_all.length);
                sugar_from = h.length;
                MethodNode ad;
                try { ad = shape8(c, m, mine, theirs, plan, r7, r8, wrap, tail7, tail8, plan2); } finally { sugar_now = new Type[0]; sugar_as.clear(); }
                if (sugar > 0) move_sugar(m, ad, sugar);
                String t8 = "L" + y.owner + ";" + y.name + y.desc;
                for (int i = 0; i + 1 < a.values.size(); i += 2) {
                    if (!a.values.get(i).equals("at")) continue;
                    Object v = a.values.get(i + 1);
                    for (Object o : v instanceof List ? (List<Object>) v : Collections.singletonList(v)) {
                        if (!(o instanceof AnnotationNode) || ((AnnotationNode) o).values == null) continue;
                        List<Object> av = ((AnnotationNode) o).values;
                        for (int k = 0; k + 1 < av.size(); k += 2) if ("target".equals(av.get(k)) && t.equals(av.get(k + 1))) av.set(k + 1, t8);
                    }
                }
                final_sels.add(t8);
                if (renamed) {
                    String n8 = in.get(0).name + in.get(0).desc;
                    a.values.set(sel_at, new ArrayList<>(Collections.singletonList(n8)));
                    final_sels.add(n8);
                }
                guess("hook's call", tgt + "." + in.get(0).name + " " + t, t8, 1.0);
                ad.visibleAnnotations = m.visibleAnnotations != null ? m.visibleAnnotations : new ArrayList<>();
                ad.invisibleAnnotations = m.invisibleAnnotations;
                m.visibleAnnotations = null;
                m.invisibleAnnotations = null;
                add.add(ad);
                rewired++;
                break;
            }
        }
        c.methods.addAll(add);
    }

    void back_wraps(ClassNode c) {
        String tgt = mixin_target(c);
        ClassNode tc = tgt == null ? null : g7.get(tgt);
        if (tc == null) return;
        List<MethodNode> add = new ArrayList<>();
        for (MethodNode m : new ArrayList<>(c.methods)) for (int vis = 0; vis < 2; vis++) {
            List<AnnotationNode> l = vis == 0 ? m.visibleAnnotations : m.invisibleAnnotations;
            if (l == null) continue;
            for (AnnotationNode a : new ArrayList<>(l)) {
                if (!a.desc.equals(WRAP_METHOD) || a.values == null) continue;
                if (m.visibleParameterAnnotations != null || m.invisibleParameterAnnotations != null) continue;
                Type[] h = Type.getArgumentTypes(m.desc);
                Type r7 = Type.getReturnType(m.desc);
                if (h.length == 0 || !h[h.length - 1].getDescriptor().equals("L" + OP_ITF + ";")) continue;
                Type[] mine = Arrays.copyOf(h, h.length - 1);
                List<String> sels = new ArrayList<>();
                int at = -1;
                for (int i = 0; i + 1 < a.values.size(); i += 2) if (a.values.get(i).equals("method") && a.values.get(i + 1) instanceof List) { at = i + 1; for (Object o : (List<?>) a.values.get(i + 1)) sels.add((String) o); }
                if (sels.size() != 1) continue;
                String sel = sels.get(0), nm = sel.contains("(") ? sel.substring(0, sel.indexOf('(')) : sel;
                MethodNode one = null;
                int[] plan = null;
                int cnt = 0;
                boolean as_is = false;
                for (MethodNode tm : tc.methods) {
                    if (!names7(nm).contains(tm.name) || (tm.access & (Opcodes.ACC_SYNTHETIC | Opcodes.ACC_BRIDGE)) != 0) continue;
                    Type[] theirs = Type.getArgumentTypes(tm.desc);
                    Type r8 = Type.getReturnType(tm.desc);
                    if (Arrays.equals(mine, theirs) && r8.equals(r7)) { as_is = true; break; }
                    int[] p = in_plan(mine, theirs, tgt, nm, tm);
                    if (p == null) p = plan_of(align_fwd(mine, theirs), mine.length);
                    if (p == null || !back_ways(mine, theirs, p)) continue;
                    boolean keeps = r7.getSort() == Type.VOID && r8.getSort() != Type.VOID;
                    if (!keeps && r8.getSort() == Type.VOID != (r7.getSort() == Type.VOID)) continue;
                    if (!keeps && r8.getSort() != Type.VOID && (arg_fit(r7, r8) < 0 || arg_fit(r8, r7) < 0)) continue;
                    one = tm; plan = p; cnt++;
                }
                if (as_is || cnt != 1) continue;
                Type[] theirs = Type.getArgumentTypes(one.desc);
                Type r8 = Type.getReturnType(one.desc);
                MethodNode ad = shape8(c, m, mine, theirs, plan, r7, r8, true);
                String n8 = one.name + one.desc;
                a.values.set(at, new ArrayList<>(Collections.singletonList(n8)));
                final_sels.add(n8);

                ad.visibleAnnotations = m.visibleAnnotations != null ? m.visibleAnnotations : new ArrayList<>();
                ad.invisibleAnnotations = m.invisibleAnnotations;
                m.visibleAnnotations = null;
                m.invisibleAnnotations = null;
                add.add(ad);
                rewired++;
                break;
            }
        }
        c.methods.addAll(add);
    }

    void value_fit(ClassNode c) {
        String tgt = mixin_target(c);
        ClassNode tc = tgt == null ? null : g7.get(tgt);
        if (tc == null) return;
        for (MethodNode m : c.methods) for (List<AnnotationNode> l : Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) {
            if (l == null) continue;
            for (AnnotationNode a : l) {
                if (!a.desc.equals(MEV) || a.values == null) continue;
                if (m.visibleParameterAnnotations != null || m.invisibleParameterAnnotations != null) continue;
                Type[] h = Type.getArgumentTypes(m.desc);
                if (h.length < 2) continue;
                Type[] mine = Arrays.copyOfRange(h, 1, h.length);
                List<String> sels = new ArrayList<>();
                for (int i = 0; i + 1 < a.values.size(); i += 2) if (a.values.get(i).equals("method") && a.values.get(i + 1) instanceof List) for (Object o : (List<?>) a.values.get(i + 1)) sels.add((String) o);
                if (sels.size() != 1 || sels.get(0).contains("*")) continue;
                String sel = sels.get(0), nm = sel.contains("(") ? sel.substring(0, sel.indexOf('(')) : sel, ds = sel.contains("(") ? sel.substring(sel.indexOf('(')) : null;
                boolean named = false, fits = false;
                for (MethodNode tm : tc.methods) {
                    if (!tm.name.equals(nm) || ds != null && !tm.desc.equals(ds)) continue;
                    Type[] theirs = Type.getArgumentTypes(tm.desc);
                    named = true;
                    fits |= mine.length <= theirs.length && Arrays.equals(mine, Arrays.copyOf(theirs, mine.length));
                }
                if (!named || fits) continue;
                List<Object> a_was = a.values;
                a.desc = UNIQUE;
                a.values = null;
                m.instructions = new InsnList();
                m.tryCatchBlocks = new ArrayList<>();
                m.localVariables = null;
                dflt(m, Type.getReturnType(m.desc));
                m.maxStack = 2;
                m.maxLocals = Type.getArgumentsAndReturnSizes(m.desc) >> 2;
                DEAD_HOOKS.add(c.name + "." + m.name + ": the method's arguments aren't the same on 7.3 [" + why_dead(a_was, m) + "]");
                stubbed++;
            }
        }
    }

    static final String MRV = "Lcom/llamalad7/mixinextras/injector/ModifyReturnValue;", MEV = "Lcom/llamalad7/mixinextras/injector/ModifyExpressionValue;";
    void back_values(ClassNode c) {
        String tgt = mixin_target(c);
        ClassNode tc = tgt == null ? null : g7.get(tgt);
        if (tc == null) return;
        List<MethodNode> add = new ArrayList<>();
        for (MethodNode m : new ArrayList<>(c.methods)) for (int vis = 0; vis < 2; vis++) {
            List<AnnotationNode> l = vis == 0 ? m.visibleAnnotations : m.invisibleAnnotations;
            if (l == null) continue;
            for (AnnotationNode a : new ArrayList<>(l)) {
                boolean mrv = a.desc.equals(MRV);
                if (!mrv && !a.desc.equals(MEV) || a.values == null) continue;
                if (m.visibleParameterAnnotations != null || m.invisibleParameterAnnotations != null) continue;
                Type[] h = Type.getArgumentTypes(m.desc);
                Type hret = Type.getReturnType(m.desc);
                if (h.length < 2 || !h[0].equals(hret)) continue;
                Type[] mine = Arrays.copyOfRange(h, 1, h.length);
                List<String> sels = new ArrayList<>();
                int at = -1;
                for (int i = 0; i + 1 < a.values.size(); i += 2) if (a.values.get(i).equals("method") && a.values.get(i + 1) instanceof List) { at = i + 1; for (Object o : (List<?>) a.values.get(i + 1)) sels.add((String) o); }
                if (sels.size() != 1) continue;
                String sel = sels.get(0), nm = sel.contains("(") ? sel.substring(0, sel.indexOf('(')) : sel;
                MethodNode one = null;
                int[] plan = null;
                int cnt = 0;
                boolean as_is = false, named = false;
                for (MethodNode tm : tc.methods) {
                    if (!names7(nm).contains(tm.name) || (tm.access & (Opcodes.ACC_SYNTHETIC | Opcodes.ACC_BRIDGE)) != 0) continue;
                    Type[] theirs = Type.getArgumentTypes(tm.desc);
                    Type r8 = Type.getReturnType(tm.desc);
                    named = true;
                    if (Arrays.equals(mine, theirs) && (!mrv || r8.equals(hret))) { as_is = true; break; }

                    if (!mrv && mine.length < theirs.length && Arrays.equals(mine, Arrays.copyOf(theirs, mine.length))) { as_is = true; break; }
                    int[] p = Arrays.equals(mine, theirs) ? back_plan(mine, theirs, true) : in_plan(mine, theirs, tgt, nm, tm);
                    if (p == null || mrv && (arg_fit(r8, h[0]) < 0 || arg_fit(hret, r8) < 0)) continue;
                    one = tm; plan = p; cnt++;
                }
                if (as_is || cnt != 1) continue;
                Type[] theirs = Type.getArgumentTypes(one.desc);
                Type v8 = mrv ? Type.getReturnType(one.desc) : h[0];
                List<Type> nd = new ArrayList<>();
                nd.add(v8);
                nd.addAll(Arrays.asList(theirs));
                boolean stat = (m.access & Opcodes.ACC_STATIC) != 0;
                MethodNode ad = new MethodNode(Opcodes.ACC_PRIVATE | (stat ? Opcodes.ACC_STATIC : 0), m.name + "$v8", Type.getMethodDescriptor(v8, nd.toArray(new Type[0])), null, null);
                InsnList il = ad.instructions;
                int slot = stat ? 0 : 1, i = 0;
                if (!stat) il.add(new VarInsnNode(Opcodes.ALOAD, 0));
                il.add(new VarInsnNode(v8.getOpcode(Opcodes.ILOAD), slot));
                convert(il, v8, h[0]);
                slot += v8.getSize();
                for (int j = 0; j < theirs.length; j++) {
                    if (plan[j] >= 2) { unpack_pos(il, slot, plan[j]); i += plan[j]; }
                    else if (plan[j] == 1) { il.add(new VarInsnNode(theirs[j].getOpcode(Opcodes.ILOAD), slot)); convert(il, theirs[j], mine[i++]); }
                    slot += theirs[j].getSize();
                }
                il.add(new MethodInsnNode(stat ? Opcodes.INVOKESTATIC : Opcodes.INVOKESPECIAL, c.name, m.name, m.desc, false));
                convert(il, hret, v8);
                il.add(new InsnNode(v8.getOpcode(Opcodes.IRETURN)));
                ad.maxLocals = slot;
                ad.maxStack = slot + 8;
                String n8 = one.name + one.desc;
                a.values.set(at, new ArrayList<>(Collections.singletonList(n8)));
                final_sels.add(n8);

                ad.visibleAnnotations = m.visibleAnnotations != null ? m.visibleAnnotations : new ArrayList<>();
                ad.invisibleAnnotations = m.invisibleAnnotations;
                m.visibleAnnotations = null;
                m.invisibleAnnotations = null;
                add.add(ad);
                rewired++;
                break;
            }
        }
        c.methods.addAll(add);
    }

    MethodNode inject_unpack(ClassNode c, MethodNode m, Type[] mine, Type[] theirs, String name) {
        Type[] h = Type.getArgumentTypes(m.desc);
        String tgt = mixin_target(c);
        if (h.length != mine.length + 1 || tgt == null) return null;

        Map<Integer, String> konst = dflt_of.getOrDefault(m, Collections.emptyMap());
        Type[] given = mine;
        if (!konst.isEmpty()) {
            List<Type> g = new ArrayList<>();
            for (int i = 0; i < mine.length; i++) if (!konst.containsKey(i)) g.add(mine[i]);
            given = g.toArray(new Type[0]);
        }
        int[] plan = in_plan(given, theirs, tgt, name, null);
        boolean stat = (m.access & Opcodes.ACC_STATIC) != 0;

        if (plan == null) {
            Fwd w = konst.isEmpty() ? fwd_to(tgt, name, mine, theirs) : null;
            if (w == null && konst.isEmpty()) w = align_fwd(mine, theirs, m);
            if (w == null) return null;
            List<Type> nd = new ArrayList<>(Arrays.asList(theirs));
            nd.add(h[mine.length]);
            MethodNode ad = new MethodNode(Opcodes.ACC_PRIVATE | (stat ? Opcodes.ACC_STATIC : 0), m.name + "$v8", Type.getMethodDescriptor(Type.getReturnType(m.desc), nd.toArray(new Type[0])), null, null);
            int[] g_at = new int[theirs.length];
            int slot = stat ? 0 : 1;
            for (int j = 0; j < theirs.length; j++) { g_at[j] = slot; slot += theirs[j].getSize(); }
            if (!stat) ad.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            if (!fwd_args(ad.instructions, w, mine, theirs, g_at)) return null;
            ad.instructions.add(new VarInsnNode(Opcodes.ALOAD, slot++));
            ad.instructions.add(new MethodInsnNode(stat ? Opcodes.INVOKESTATIC : Opcodes.INVOKESPECIAL, c.name, m.name, m.desc, false));
            ad.instructions.add(new InsnNode(Type.getReturnType(m.desc).getOpcode(Opcodes.IRETURN)));
            ad.maxLocals = slot;
            ad.maxStack = slot + 8;
            rewired++;
            return ad;
        }
        List<Type> nd = new ArrayList<>(Arrays.asList(theirs));
        nd.add(h[mine.length]);
        MethodNode ad = new MethodNode(Opcodes.ACC_PRIVATE | (stat ? Opcodes.ACC_STATIC : 0), m.name + "$v8", Type.getMethodDescriptor(Type.getReturnType(m.desc), nd.toArray(new Type[0])), null, null);
        InsnList il = ad.instructions;
        int slot = stat ? 0 : 1, i = 0, fi = 0;
        if (!stat) il.add(new VarInsnNode(Opcodes.ALOAD, 0));
        for (int j = 0; j < theirs.length; j++) {
            while (konst.containsKey(fi)) push_konst(il, konst.get(fi++));
            if (plan[j] >= 2) { unpack_pos(il, slot, plan[j]); i += plan[j]; fi += plan[j]; }
            else if (plan[j] == 1) { il.add(new VarInsnNode(theirs[j].getOpcode(Opcodes.ILOAD), slot)); convert(il, theirs[j], given[i++]); fi++; }
            slot += theirs[j].getSize();
        }
        while (konst.containsKey(fi)) push_konst(il, konst.get(fi++));
        il.add(new VarInsnNode(Opcodes.ALOAD, slot++));
        il.add(new MethodInsnNode(stat ? Opcodes.INVOKESTATIC : Opcodes.INVOKESPECIAL, c.name, m.name, m.desc, false));
        il.add(new InsnNode(Type.getReturnType(m.desc).getOpcode(Opcodes.IRETURN)));
        ad.maxLocals = slot;
        ad.maxStack = slot + 8;
        rewired++;
        return ad;
    }

    MethodNode inject_adapter(ClassNode c, MethodNode m, String s8, String s7) {
        Type[] a8 = Type.getArgumentTypes(s8.substring(s8.indexOf('('))), a7 = Type.getArgumentTypes(s7.substring(s7.indexOf('('))), h = Type.getArgumentTypes(m.desc);
        if (h.length < a8.length + 1) return null;
        for (int i = 0; i < a8.length; i++) if (!h[i].equals(a8[i])) return null;
        if (BACK) { MethodNode ad = inject_unpack(c, m, a8, a7, s8.substring(0, s8.indexOf('('))); return ad != null ? ad : tail_unpack(c, m, a8, a7, s8.substring(0, s8.indexOf('('))); }
        List<Type> nd = new ArrayList<>(Arrays.asList(a7));
        for (int i = a8.length; i < h.length; i++) nd.add(h[i]);
        boolean stat = (m.access & Opcodes.ACC_STATIC) != 0;
        MethodNode ad = new MethodNode(Opcodes.ACC_PRIVATE | (stat ? Opcodes.ACC_STATIC : 0), m.name + "$v7", Type.getMethodDescriptor(Type.getReturnType(m.desc), nd.toArray(new Type[0])), null, null);
        int slot = stat ? 0 : 1;
        int[] at7 = new int[a7.length];
        for (int i = 0; i < a7.length; i++) { at7[i] = slot; slot += a7[i].getSize(); }
        InsnList il = ad.instructions;
        if (!stat) il.add(new VarInsnNode(Opcodes.ALOAD, 0));
        int p = 0;
        for (int i = 0; i < a8.length; i++) {
            String hd = h[i].getDescriptor();
            if ((hd.equals(POS) || hd.equals(POSC)) && p + 2 < a7.length && a7[p].getSort() == Type.INT && a7[p + 1].getSort() == Type.INT && a7[p + 2].getSort() == Type.INT) {
                il.add(new TypeInsnNode(Opcodes.NEW, "net/minecraft/core/world/pos/TilePos"));
                il.add(new InsnNode(Opcodes.DUP));
                for (int q = 0; q < 3; q++) il.add(new VarInsnNode(Opcodes.ILOAD, at7[p + q]));
                il.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "net/minecraft/core/world/pos/TilePos", "<init>", "(III)V", false));
                p += 3;
                continue;
            }
            if ((hd.equals(CPOS) || hd.equals(CPOSC)) && p + 1 < a7.length && a7[p].getSort() == Type.INT && a7[p + 1].getSort() == Type.INT) {
                il.add(new TypeInsnNode(Opcodes.NEW, "net/minecraft/core/world/pos/ChunkPos"));
                il.add(new InsnNode(Opcodes.DUP));
                for (int q = 0; q < 2; q++) il.add(new VarInsnNode(Opcodes.ILOAD, at7[p + q]));
                il.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "net/minecraft/core/world/pos/ChunkPos", "<init>", "(II)V", false));
                p += 2;
                continue;
            }
            int got = -1;
            for (int j = p; j < a7.length && got < 0; j++) if (a7[j].equals(h[i])) got = j;
            if (got >= 0) { il.add(new VarInsnNode(h[i].getOpcode(Opcodes.ILOAD), at7[got])); p = got + 1; }
            else if (singleton(h[i]) != null) il.add(new FieldInsnNode(Opcodes.GETSTATIC, h[i].getInternalName(), singleton(h[i]), h[i].getDescriptor()));
            else switch (h[i].getSort()) {
                case Type.LONG: il.add(new InsnNode(Opcodes.LCONST_0)); break;
                case Type.FLOAT: il.add(new InsnNode(Opcodes.FCONST_0)); break;
                case Type.DOUBLE: il.add(new InsnNode(Opcodes.DCONST_0)); break;
                case Type.OBJECT: case Type.ARRAY: il.add(new InsnNode(Opcodes.ACONST_NULL)); break;
                default: il.add(new InsnNode(Opcodes.ICONST_0));
            }
        }
        for (int i = a8.length; i < h.length; i++) { il.add(new VarInsnNode(h[i].getOpcode(Opcodes.ILOAD), slot)); slot += h[i].getSize(); }
        il.add(new MethodInsnNode(stat ? Opcodes.INVOKESTATIC : Opcodes.INVOKESPECIAL, c.name, m.name, m.desc, false));
        il.add(new InsnNode(Type.getReturnType(m.desc).getOpcode(Opcodes.IRETURN)));
        ad.maxLocals = slot;
        ad.maxStack = slot + 4;
        rewired++;
        return ad;
    }

    static final java.util.regex.Pattern LNAME = java.util.regex.Pattern.compile("L((?:net/minecraft|com/mojang)/[A-Za-z0-9_/$]+);");
    void rename_strings(AnnotationNode a) {
        if (a.values == null) return;
        for (int i = 1; i < a.values.size(); i += 2) a.values.set(i, rename_value(a.values.get(i)));
    }

    final Set<String> final_sels = new HashSet<>();
    Object rename_value(Object v) {
        if (v instanceof String && final_sels.contains(v)) return v;
        if (v instanceof String) {
            java.util.regex.Matcher mt = LNAME.matcher((String) v);
            StringBuffer sb = new StringBuffer();
            while (mt.find()) mt.appendReplacement(sb, java.util.regex.Matcher.quoteReplacement("L" + moved(mt.group(1)) + ";"));
            mt.appendTail(sb);
            return sb.toString();
        }
        if (v instanceof AnnotationNode) { rename_strings((AnnotationNode) v); return v; }
        if (v instanceof List) { List<Object> l = new ArrayList<>((List<?>) v); for (int i = 0; i < l.size(); i++) l.set(i, rename_value(l.get(i))); return l; }
        return v;
    }

    static final String[][] SEL_MOVES = {

        { "net/minecraft/client/render/PostProcessingManager", "update", "tick()V" },

        { "net/minecraft/core/block/piston/BlockLogicPistonBase", "canPushLine", "flingBlock(Lnet/minecraft/core/world/World;Lnet/minecraft/core/world/pos/TilePosc;Lnet/minecraft/core/util/helper/Direction;)V" },
    };

    @SuppressWarnings("unchecked")

    void back_pins(ClassNode c) {
        String tgt = mixin_target(c);
        ClassNode tc = tgt == null ? null : g7.get(tgt);
        if (tc == null) return;
        for (MethodNode m : c.methods) for (List<AnnotationNode> l : Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) if (l != null) for (AnnotationNode a : l) {
            if (a.values == null || !a.desc.startsWith("Lorg/spongepowered/asm/mixin/injection/") && !a.desc.startsWith("Lcom/llamalad7/mixinextras/injector/")) continue;
            for (int i = 0; i + 1 < a.values.size(); i += 2) {
                if (!a.values.get(i).equals("method") || !(a.values.get(i + 1) instanceof List)) continue;
                List<Object> sels = new ArrayList<>((List<Object>) a.values.get(i + 1));
                for (int k = 0; k < sels.size(); k++) {
                    String sel = (String) sels.get(k);
                    if (sel.contains("*")) continue;
                    if (sel.contains("(")) {

                        String nm = sel.substring(0, sel.indexOf('(')), args = sel.substring(sel.indexOf('('), sel.indexOf(')') + 1);
                        String one = null;
                        int n = 0;
                        for (MethodNode tm : tc.methods) { if (!tm.name.equals(nm)) continue; if (tm.desc.equals(sel.substring(sel.indexOf('(')))) { n = 9; break; } if (tm.desc.startsWith(args)) { one = tm.name + tm.desc; n++; } }
                        if (n == 1 && sel.indexOf(')') > 0 && !nm.startsWith("<")) { sels.set(k, one); rewired++; }
                        continue;
                    }
                    boolean here = false;
                    for (MethodNode tm : tc.methods) here |= tm.name.equals(sel);
                    if (here) continue;
                    for (String[] r : SEL_MOVES) if (r[0].equals(tgt) && r[1].equals(sel)) for (MethodNode tm : tc.methods) if ((tm.name + tm.desc).equals(r[2])) { sels.set(k, r[2]); final_sels.add(r[2]); rewired++; }
                    for (String to : NAMES7.getOrDefault(sel, Collections.emptyList())) if (to.contains("(")) for (MethodNode tm : tc.methods) if ((tm.name + tm.desc).equals(to)) { sels.set(k, to); rewired++; }
                }
                a.values.set(i + 1, sels);
            }
        }
    }

    @SuppressWarnings("unchecked")
    void back_sels(ClassNode c) {
        String tgt = mixin_target(c);
        ClassNode tc = tgt == null ? null : g7.get(tgt);
        if (tc == null) return;
        for (MethodNode m : c.methods) {
            if (m.visibleParameterAnnotations != null || m.invisibleParameterAnnotations != null) continue;
            for (List<AnnotationNode> l : Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) if (l != null) for (AnnotationNode a : l) {
                if (a.values == null || a.desc.equals(INJECT) || a.desc.equals(WRAP_METHOD)) continue;
                if (!a.desc.startsWith("Lorg/spongepowered/asm/mixin/injection/") && !a.desc.startsWith("Lcom/llamalad7/mixinextras/injector/")) continue;
                for (int i = 0; i + 1 < a.values.size(); i += 2) {
                    if (!a.values.get(i).equals("method") || !(a.values.get(i + 1) instanceof List)) continue;
                    List<Object> sels = new ArrayList<>((List<Object>) a.values.get(i + 1));
                    for (int k = 0; k < sels.size(); k++) {
                        String sel = (String) sels.get(k);
                        int p = sel.indexOf('(');
                        if (sel.contains("*")) continue;
                        if (p < 0) {

                            String to = null;
                            int nn = 0;

                            String exact = null;
                            for (MethodNode tm : tc.methods) { if (tm.name.equals(sel)) { nn = 9; break; } if ((tm.access & (Opcodes.ACC_SYNTHETIC | Opcodes.ACC_BRIDGE)) != 0) continue; if (names7(sel).contains(tm.name + tm.desc)) exact = tm.name + tm.desc; else if (names7(sel).contains(tm.name)) { to = tm.name; nn++; } }
                            if (nn != 9 && exact != null) { sels.set(k, exact); rewired++; }
                            else if (nn == 1) { sels.set(k, to); rewired++; }
                            continue;
                        }
                        String nm = sel.substring(0, p), ds = sel.substring(p);
                        boolean there = false;
                        for (MethodNode tm : tc.methods) there |= tm.name.equals(nm) && tm.desc.equals(ds);
                        if (there) continue;
                        Type[] mine = Type.getArgumentTypes(ds);
                        Set<String> names = names7(nm);
                        for (String anc : ancestors(tgt)) if (g7.containsKey(anc)) for (Map.Entry<String, Fwd> e : fwd_in(anc).entrySet())
                            if (!e.getValue().hook && e.getKey().startsWith(nm + "(")) names.add(e.getValue().g_name);
                        MethodNode hit = null;
                        int n = 0;
                        for (MethodNode tm : tc.methods) {
                            if (!names.contains(tm.name) || (tm.access & (Opcodes.ACC_SYNTHETIC | Opcodes.ACC_BRIDGE)) != 0) continue;
                            Fwd own_f = fwd_in(tgt).get(tm.name + tm.desc);
                            boolean is_new = false;
                            for (String anc : ancestors(tgt)) if (g7.containsKey(anc)) for (Fwd fo : fwd_in(anc).values()) is_new |= !fo.hook && fo.g_name.equals(tm.name) && fo.g_desc.equals(tm.desc);
                            if (own_f != null && !own_f.hook && !is_new) continue;
                            Type[] theirs = Type.getArgumentTypes(tm.desc);
                            boolean conv = theirs.length == mine.length;
                            for (int q = 0; conv && q < mine.length; q++) conv = arg_fit(mine[q], theirs[q]) >= 0 || arg_fit(theirs[q], mine[q]) >= 0;
                            if (conv || fwd_to(tgt, nm, mine, theirs) != null || align_fwd(mine, theirs) != null) { hit = tm; n++; }
                        }
                        if (n != 1) continue;
                        sels.set(k, hit.name + hit.desc);
                        rewired++;
                    }
                    a.values.set(i + 1, sels);
                }
            }
        }
    }

    void back_light(ClassNode c) {
        String tgt = mixin_target(c);
        ClassNode tc = tgt == null ? null : g7.get(tgt);
        if (tc == null || ours) return;
        String cir = CIR.substring(1, CIR.length() - 1), ci = CI.substring(1, CI.length() - 1), pos = "net/minecraft/core/world/pos/TilePosc";
        List<MethodNode> add = new ArrayList<>();
        for (MethodNode m : new ArrayList<>(c.methods)) for (int vis = 0; vis < 2; vis++) {
            List<AnnotationNode> l = vis == 0 ? m.visibleAnnotations : m.invisibleAnnotations;
            if (l == null || m.visibleParameterAnnotations != null || m.invisibleParameterAnnotations != null) continue;
            for (AnnotationNode a : new ArrayList<>(l)) {
                if (!a.desc.equals(INJECT) || a.values == null || plain_ats(a) == null) continue;
                int sel_at = -1;
                List<?> sels = null;
                for (int i = 0; i + 1 < a.values.size(); i += 2) if (a.values.get(i).equals("method") && a.values.get(i + 1) instanceof List) { sel_at = i + 1; sels = (List<?>) a.values.get(i + 1); }
                if (sels == null || sels.size() != 1) continue;
                String sel = (String) sels.get(0);
                boolean by_pos = m.desc.equals("(IIII" + CIR + ")V"), by_tick = m.desc.equals("(F" + CIR + ")V");
                if (!by_pos && !by_tick || (m.access & Opcodes.ACC_STATIC) != 0) continue;
                if (!sel.equals("getLightmapCoord") && !sel.equals(by_pos ? "getLightmapCoord(IIII)I" : "getLightmapCoord(F)I")) continue;
                String d8 = by_pos ? "(L" + pos + ";I)B" : "(F)B";
                boolean there = false, old = false;
                for (MethodNode tm : tc.methods) {
                    there |= tm.name.equals("getLightIndex") && tm.desc.equals(d8) && (tm.access & Opcodes.ACC_ABSTRACT) == 0;
                    old |= tm.name.equals("getLightmapCoord");
                }
                if (!there || old) continue;
                MethodNode ad = new MethodNode(Opcodes.ACC_PRIVATE, m.name + "$l8", d8.substring(0, d8.length() - 2) + CIR + ")V", null, null);
                InsnList il = ad.instructions;
                int c8 = by_pos ? 3 : 2, c7 = c8 + 1;
                il.add(new TypeInsnNode(Opcodes.NEW, cir));
                il.add(new InsnNode(Opcodes.DUP));
                il.add(new VarInsnNode(Opcodes.ALOAD, c8));
                il.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, ci, "getId", "()Ljava/lang/String;", false));
                il.add(new InsnNode(Opcodes.ICONST_1));
                il.add(new VarInsnNode(Opcodes.ALOAD, c8));
                il.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, cir, "getReturnValue", "()Ljava/lang/Object;", false));
                il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Light", "hook_in", "(Ljava/lang/Object;)Ljava/lang/Integer;", false));
                il.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, cir, "<init>", "(Ljava/lang/String;ZLjava/lang/Object;)V", false));
                il.add(new VarInsnNode(Opcodes.ASTORE, c7));
                il.add(new VarInsnNode(Opcodes.ALOAD, 0));
                if (by_pos) {
                    for (String ax : new String[] { "x", "y", "z" }) {
                        il.add(new VarInsnNode(Opcodes.ALOAD, 1));
                        il.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, pos, ax, "()I", true));
                    }
                    il.add(new VarInsnNode(Opcodes.ILOAD, 2));
                }
                else il.add(new VarInsnNode(Opcodes.FLOAD, 1));
                il.add(new VarInsnNode(Opcodes.ALOAD, c7));
                il.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, c.name, m.name, m.desc, false));
                LabelNode end = new LabelNode();
                il.add(new VarInsnNode(Opcodes.ALOAD, c7));
                il.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, ci, "isCancelled", "()Z", false));
                il.add(new JumpInsnNode(Opcodes.IFEQ, end));
                il.add(new VarInsnNode(Opcodes.ALOAD, c8));
                il.add(new VarInsnNode(Opcodes.ALOAD, c7));
                il.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, cir, "getReturnValue", "()Ljava/lang/Object;", false));
                il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Light", "hook_out", "(Ljava/lang/Object;)Ljava/lang/Byte;", false));
                il.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, cir, "setReturnValue", "(Ljava/lang/Object;)V", false));
                il.add(end);
                il.add(new InsnNode(Opcodes.RETURN));
                frames_needed = true;
                ad.maxLocals = c7 + 1;
                ad.maxStack = 10;
                String n8 = "getLightIndex" + d8;
                a.values.set(sel_at, new ArrayList<>(Collections.singletonList(n8)));
                set(a, "cancellable", Boolean.TRUE);
                final_sels.add(n8);
                l.remove(a);
                if (vis == 0) { if (ad.visibleAnnotations == null) ad.visibleAnnotations = new ArrayList<>(); ad.visibleAnnotations.add(a); }
                else { if (ad.invisibleAnnotations == null) ad.invisibleAnnotations = new ArrayList<>(); ad.invisibleAnnotations.add(a); }
                add.add(ad);
                rewired++;
            }
        }
        c.methods.addAll(add);
    }

    void back_returns(ClassNode c) {
        String tgt = mixin_target(c);
        ClassNode tc = tgt == null ? null : g7.get(tgt);
        if (tc == null || ours) return;
        List<MethodNode> add = new ArrayList<>();
        for (MethodNode m : new ArrayList<>(c.methods)) for (int vis = 0; vis < 2; vis++) {
            List<AnnotationNode> l = vis == 0 ? m.visibleAnnotations : m.invisibleAnnotations;
            int sugar = l == null ? -1 : trailing_sugar(m);
            if (sugar < 0) continue;
            for (AnnotationNode a : new ArrayList<>(l)) {
                if (!a.desc.equals(INJECT) || a.values == null) continue;
                List<String> sels = new ArrayList<>();
                boolean cancel = false, caps = false;
                int sel_at = -1;
                for (int i = 0; i + 1 < a.values.size(); i += 2) {
                    if (a.values.get(i).equals("method") && a.values.get(i + 1) instanceof List) { sel_at = i + 1; for (Object o : (List<?>) a.values.get(i + 1)) sels.add((String) o); }
                    if (a.values.get(i).equals("cancellable")) cancel = Boolean.TRUE.equals(a.values.get(i + 1));
                    if (a.values.get(i).equals("locals")) caps = true;
                }
                List<String> ats = plain_ats(a);
                if (sels.size() != 1 || caps) continue;
                String sel = sels.get(0), nm = sel.contains("(") ? sel.substring(0, sel.indexOf('(')) : sel, args = target_args(m);
                if (nm.startsWith("<") || nm.contains("*")) continue;
                Type[] h = Type.getArgumentTypes(m.desc);
                Type[] mine = args == null ? new Type[0] : Type.getArgumentTypes("(" + args + ")V");
                int n_args = mine.length;
                if (h.length != n_args + 1 + sugar) continue;
                String cbh = h[n_args].getDescriptor();
                if (!cbh.equals(CI) && !cbh.equals(CIR)) continue;
                MethodNode one = null;
                int[] plan = null;
                int cnt = 0;
                for (MethodNode tm : tc.methods) {
                    if (!names7(nm).contains(tm.name) || (tm.access & (Opcodes.ACC_SYNTHETIC | Opcodes.ACC_BRIDGE | Opcodes.ACC_ABSTRACT)) != 0) continue;
                    int[] pl = null;

                    if (args != null && !tm.desc.startsWith("(" + args + ")")) { pl = in_plan(mine, Type.getArgumentTypes(tm.desc), tgt, nm, tm); if (pl == null) continue; }
                    one = tm; plan = pl; cnt++;
                }
                if (cnt != 1) continue;
                Type r8 = Type.getReturnType(one.desc);
                if (r8.getSort() == Type.VOID || returns_fit(m, r8)) continue;
                Type t7 = null;
                if (cbh.equals(CIR)) {
                    if (m.signature == null || ats == null || !ats.stream().allMatch("HEAD"::equals)) continue;
                    int at = m.signature.indexOf("callback/CallbackInfoReturnable<L");
                    if (at < 0) continue;
                    String rest = m.signature.substring(at + "callback/CallbackInfoReturnable<L".length());
                    int end = rest.indexOf(';'), lt = rest.indexOf('<');
                    String t = rest.substring(0, lt >= 0 && lt < end ? lt : end);
                    t7 = Type.getObjectType(t);
                    for (Type pt : new Type[] { Type.BOOLEAN_TYPE, Type.BYTE_TYPE, Type.CHAR_TYPE, Type.SHORT_TYPE, Type.INT_TYPE, Type.LONG_TYPE, Type.FLOAT_TYPE, Type.DOUBLE_TYPE }) if (boxed(pt).equals(t)) t7 = pt;
                    if (arg_fit(t7, r8) < 0) continue;
                }
                else if (cancel) continue;
                Type[] ta = Type.getArgumentTypes(one.desc), sug = Arrays.copyOfRange(h, n_args + 1, h.length);
                boolean stat = (m.access & Opcodes.ACC_STATIC) != 0;
                List<Type> nd = new ArrayList<>(Arrays.asList(ta));
                nd.add(Type.getType(CIR));
                nd.addAll(Arrays.asList(sug));
                MethodNode ad = new MethodNode(Opcodes.ACC_PRIVATE | (stat ? Opcodes.ACC_STATIC : 0), m.name + "$r8", Type.getMethodDescriptor(Type.VOID_TYPE, nd.toArray(new Type[0])), null, null);
                InsnList il = ad.instructions;
                int slot = stat ? 0 : 1;
                int[] at = new int[ta.length];
                for (int j = 0; j < ta.length; j++) { at[j] = slot; slot += ta[j].getSize(); }
                int c8 = slot++;
                int[] s_at = new int[sug.length];
                for (int q = 0; q < sug.length; q++) { s_at[q] = slot; slot += sug[q].getSize(); }
                int c7 = slot;
                String own7 = cbh.substring(1, cbh.length() - 1), ci = CI.substring(1, CI.length() - 1), cir = CIR.substring(1, CIR.length() - 1);
                il.add(new TypeInsnNode(Opcodes.NEW, own7));
                il.add(new InsnNode(Opcodes.DUP));
                il.add(new VarInsnNode(Opcodes.ALOAD, c8));
                il.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, ci, "getId", "()Ljava/lang/String;", false));
                il.add(new InsnNode(t7 != null && cancel ? Opcodes.ICONST_1 : Opcodes.ICONST_0));
                il.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, own7, "<init>", "(Ljava/lang/String;Z)V", false));
                il.add(new VarInsnNode(Opcodes.ASTORE, c7));
                if (!stat) il.add(new VarInsnNode(Opcodes.ALOAD, 0));
                if (plan == null) for (int j = 0; j < n_args; j++) il.add(new VarInsnNode(ta[j].getOpcode(Opcodes.ILOAD), at[j]));
                else for (int j = 0, i = 0; j < ta.length; j++) {
                    if (plan[j] >= 2) { unpack_pos(il, at[j], plan[j]); i += plan[j]; }
                    else if (plan[j] == 1) { il.add(new VarInsnNode(ta[j].getOpcode(Opcodes.ILOAD), at[j])); convert(il, ta[j], mine[i++]); }
                }
                il.add(new VarInsnNode(Opcodes.ALOAD, c7));
                for (int q = 0; q < sug.length; q++) il.add(new VarInsnNode(sug[q].getOpcode(Opcodes.ILOAD), s_at[q]));
                il.add(new MethodInsnNode(stat ? Opcodes.INVOKESTATIC : Opcodes.INVOKESPECIAL, c.name, m.name, m.desc, false));
                if (t7 != null) {
                    LabelNode end = new LabelNode();
                    il.add(new VarInsnNode(Opcodes.ALOAD, c7));
                    il.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, ci, "isCancelled", "()Z", false));
                    il.add(new JumpInsnNode(Opcodes.IFEQ, end));
                    il.add(new VarInsnNode(Opcodes.ALOAD, c8));
                    il.add(new VarInsnNode(Opcodes.ALOAD, c7));
                    il.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, cir, "getReturnValue", "()Ljava/lang/Object;", false));
                    unbox(il, t7);
                    convert(il, t7, r8);
                    box(il, r8);
                    il.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, cir, "setReturnValue", "(Ljava/lang/Object;)V", false));
                    il.add(end);
                    frames_needed = true;
                }
                il.add(new InsnNode(Opcodes.RETURN));
                ad.maxLocals = c7 + 1;
                ad.maxStack = c7 + 8;
                if (sugar > 0) move_sugar(m, ad, sugar);
                String n8 = one.name + one.desc;
                a.values.set(sel_at, new ArrayList<>(Collections.singletonList(n8)));
                if (cbh.equals(CIR) && cancel) set(a, "cancellable", Boolean.TRUE);
                final_sels.add(n8);
                l.remove(a);
                if (vis == 0) { if (ad.visibleAnnotations == null) ad.visibleAnnotations = new ArrayList<>(); ad.visibleAnnotations.add(a); }
                else { if (ad.invisibleAnnotations == null) ad.invisibleAnnotations = new ArrayList<>(); ad.invisibleAnnotations.add(a); }
                add.add(ad);
                rewired++;
            }
        }
        c.methods.addAll(add);
    }

    @SuppressWarnings("unchecked")
    static int trailing_sugar(MethodNode m) {
        int n = Type.getArgumentTypes(m.desc).length, first = n;
        for (List<AnnotationNode>[] pa : new List[][] { m.visibleParameterAnnotations, m.invisibleParameterAnnotations }) {
            if (pa == null) continue;
            int off = n - pa.length;
            for (int i = 0; i < pa.length; i++) {
                if (pa[i] == null || pa[i].isEmpty()) continue;
                for (AnnotationNode an : pa[i]) if (!an.desc.startsWith("Lcom/llamalad7/mixinextras/sugar/")) return -1;
                first = Math.min(first, i + off);
            }
        }
        for (int i = first; i < n; i++) {
            boolean has = false;
            for (List<AnnotationNode>[] pa : new List[][] { m.visibleParameterAnnotations, m.invisibleParameterAnnotations }) if (pa != null) { int k = i - (n - pa.length); has |= k >= 0 && pa[k] != null && !pa[k].isEmpty(); }
            if (!has) return -1;
        }
        return n - first;
    }

    static final String MIC = "net/minecraft/core/player/inventory/menu/MenuInventoryCreative", HAS_TAG = "hasTag(Lnet/minecraft/core/data/tag/Tag;)Z";
    void creative_loop(ClassNode c) {
        if (ours || !MIC.equals(mixin_target(c)) || g7.get(MIC) == null) return;
        boolean list = false;
        for (FieldNode f : g7.get(MIC).fields) list |= f.name.equals("creativeContents") && f.desc.equals("Ljava/util/List;") && (f.access & Opcodes.ACC_STATIC) != 0;
        if (!list) return;
        List<MethodNode> add = new ArrayList<>();
        for (MethodNode m : new ArrayList<>(c.methods)) for (int vis = 0; vis < 2; vis++) {
            List<AnnotationNode> l = vis == 0 ? m.visibleAnnotations : m.invisibleAnnotations;
            if (l == null || (m.access & Opcodes.ACC_STATIC) == 0) continue;
            for (AnnotationNode a : new ArrayList<>(l)) {
                if (!a.desc.equals(INJECT) || a.values == null) continue;
                int mi = a.values.indexOf("method");
                List<String> ats = at_targets(a);
                if (mi < 0 || !(a.values.get(mi + 1) instanceof List<?> sl) || sl.size() != 1 || !"<clinit>".equals(sl.get(0)) || ats.size() != 1) continue;
                boolean blocks = ats.get(0).equals("Lnet/minecraft/core/block/Block;" + HAS_TAG), items = ats.get(0).equals("Lnet/minecraft/core/item/Item;" + HAS_TAG);
                Type[] h = Type.getArgumentTypes(m.desc);

                if (!blocks && !items || h.length < 2 || h.length > 3 || !h[0].getDescriptor().equals(CI) || h[h.length - 1].getSort() != Type.INT || h[1].getSort() != Type.INT) continue;
                String arr_o = blocks ? "net/minecraft/core/block/Blocks" : "net/minecraft/core/item/Item", arr_n = blocks ? "blocksList" : "itemsList", arr_d = blocks ? "[Lnet/minecraft/core/block/Block;" : "[Lnet/minecraft/core/item/Item;";
                MethodNode ad = new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC, m.name + "$c8", "(" + CI + ")V", null, null);
                InsnList il = ad.instructions;
                LabelNode top = new LabelNode(), next = new LabelNode(), end = new LabelNode();

                if (blocks) il.add(new InsnNode(Opcodes.ICONST_0));
                else { il.add(new FieldInsnNode(Opcodes.GETSTATIC, "net/minecraft/core/block/Blocks", "blocksList", "[Lnet/minecraft/core/block/Block;")); il.add(new InsnNode(Opcodes.ARRAYLENGTH)); }
                il.add(new VarInsnNode(Opcodes.ISTORE, 1));
                il.add(top);
                il.add(new VarInsnNode(Opcodes.ILOAD, 1));
                il.add(new FieldInsnNode(Opcodes.GETSTATIC, arr_o, arr_n, arr_d));
                il.add(new InsnNode(Opcodes.ARRAYLENGTH));
                il.add(new JumpInsnNode(Opcodes.IF_ICMPGE, end));
                il.add(new FieldInsnNode(Opcodes.GETSTATIC, arr_o, arr_n, arr_d));
                il.add(new VarInsnNode(Opcodes.ILOAD, 1));
                il.add(new InsnNode(Opcodes.AALOAD));
                il.add(new JumpInsnNode(Opcodes.IFNULL, next));
                il.add(new VarInsnNode(Opcodes.ALOAD, 0));
                if (h.length == 3) {
                    il.add(new FieldInsnNode(Opcodes.GETSTATIC, MIC, "creativeContents", "Ljava/util/List;"));
                    il.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, "java/util/List", "size", "()I", true));
                }
                il.add(new VarInsnNode(Opcodes.ILOAD, 1));
                il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, c.name, m.name, m.desc, false));
                il.add(next);
                il.add(new IincInsnNode(1, 1));
                il.add(new JumpInsnNode(Opcodes.GOTO, top));
                il.add(end);
                il.add(new InsnNode(Opcodes.RETURN));
                ad.maxLocals = 2;
                ad.maxStack = 4;
                frames_needed = true;
                AnnotationNode inj = new AnnotationNode(INJECT);
                inj.values = new ArrayList<>(Arrays.asList("method", new ArrayList<>(Collections.singletonList("<clinit>")), "at", new ArrayList<>(Collections.singletonList(at_node("TAIL")))));
                l.remove(a);
                if (vis == 0) ad.visibleAnnotations = new ArrayList<>(Collections.singletonList(inj)); else ad.invisibleAnnotations = new ArrayList<>(Collections.singletonList(inj));
                add.add(ad);
                rewired++;
            }
        }
        c.methods.addAll(add);
    }

    static final String OPT = "net/minecraft/client/option/Option", GSET = "net/minecraft/client/option/GameSettings", LDATA = "net/minecraft/core/world/save/LevelData", NTAG = "Lcom/mojang/nbt/tags/CompoundTag;";

    static final String[][] MOVED_HOOKS = {
        { GSET, "getDisplayString", "(L" + OPT + ";)", OPT, "getDisplayString()Ljava/lang/String;", "global", "this" },
        { GSET, "optionChanged", "(L" + OPT + ";)", OPT, "onUpdate()V", "global", "this" },
        { LDATA, "readFromCompoundTag", "(" + NTAG + ")", LDATA, "deserialize(" + NTAG + ")L" + LDATA + ";", "ret", "0" },
        { LDATA, "updateTagCompound", "(" + NTAG + NTAG + ")", LDATA, "serialize(L" + LDATA + ";" + NTAG + ")" + NTAG, "0", "1,null" },
    };
    final Map<String, List<String>> born = new LinkedHashMap<>();
    int born_n;

    static List<String> plain_ats(AnnotationNode a) {
        List<String> out = new ArrayList<>();
        for (int i = 0; i + 1 < a.values.size(); i += 2) {
            String k = (String) a.values.get(i);
            Object v = a.values.get(i + 1);
            if (k.equals("at")) for (Object o : v instanceof List ? (List<?>) v : Collections.singletonList(v)) {
                AnnotationNode at = (AnnotationNode) o;
                String val = null;
                for (int q = 0; at.values != null && q + 1 < at.values.size(); q += 2) {
                    if (at.values.get(q).equals("value")) val = (String) at.values.get(q + 1);
                    else if (!at.values.get(q).equals("remap")) return null;
                }
                if (val == null || !(val.equals("HEAD") || val.equals("TAIL") || val.equals("RETURN"))) return null;
                out.add(val);
            }
            else if (!(k.equals("method") || k.equals("cancellable") || k.equals("require") || k.equals("expect") || k.equals("allow") || k.equals("remap"))) return null;
        }
        return out.isEmpty() ? null : out;
    }

    static AnnotationNode at_node(String v) {
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(Arrays.asList("value", v));
        return at;
    }

    void rehome(ClassNode c) {
        String tgt = mixin_target(c);
        ClassNode tc = tgt == null ? null : g7.get(tgt);
        if (tc == null || ours || (c.access & Opcodes.ACC_INTERFACE) != 0) return;
        List<MethodNode> add = new ArrayList<>();
        for (MethodNode m : new ArrayList<>(c.methods)) for (int vis = 0; vis < 2; vis++) {
            List<AnnotationNode> l = vis == 0 ? m.visibleAnnotations : m.invisibleAnnotations;

            int sugar = l == null ? -1 : shares(m);
            if (sugar < 0) continue;
            for (AnnotationNode a : new ArrayList<>(l)) {
                if (!a.desc.equals(INJECT) || a.values == null) continue;
                List<String> sels = new ArrayList<>();
                boolean cancel = false;
                for (int i = 0; i + 1 < a.values.size(); i += 2) {
                    if (a.values.get(i).equals("method") && a.values.get(i + 1) instanceof List) for (Object o : (List<?>) a.values.get(i + 1)) sels.add((String) o);
                    if (a.values.get(i).equals("cancellable")) cancel = Boolean.TRUE.equals(a.values.get(i + 1));
                }
                List<String> ats = plain_ats(a);
                if (sels.size() != 1 || ats == null) continue;
                String sel = sels.get(0);
                int p = sel.indexOf('(');
                String nm = p < 0 ? sel : sel.substring(0, p);
                if (nm.startsWith("<") || nm.contains("*")) continue;
                boolean here = false;
                for (MethodNode tm : tc.methods) here |= names7(nm).contains(tm.name);
                if (here) continue;
                String args = target_args(m);
                Type[] h = Type.getArgumentTypes(m.desc);
                int n_args = args == null ? 0 : Type.getArgumentTypes("(" + args + ")V").length;
                if (h.length != n_args + 1 + sugar || !h[n_args].getDescriptor().startsWith("Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo")) continue;
                Type[] sug = Arrays.copyOfRange(h, n_args + 1, h.length);

                String[] home = null, row = null;
                MethodNode callee = m, ad = null;
                for (String anc : ancestors(tgt)) {
                    ClassNode ac = anc.equals(tgt) ? null : g7.get(anc);
                    if (ac == null || (ac.access & Opcodes.ACC_INTERFACE) != 0) continue;
                    MethodNode as_is = null;
                    int n = 0, named = 0;
                    for (MethodNode tm : ac.methods) {
                        if (!tm.name.equals(nm) || (tm.access & (Opcodes.ACC_SYNTHETIC | Opcodes.ACC_BRIDGE)) != 0) continue;
                        named++;
                        if (p >= 0 ? tm.desc.equals(sel.substring(p)) : args == null || tm.desc.startsWith("(" + args + ")")) { as_is = tm; n++; }
                    }
                    if (n == 1) {
                        Type r = Type.getReturnType(as_is.desc);
                        if ((as_is.access & (Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT)) == 0 && returns_fit(m, r) && (args != null || named == 1)) home = new String[] { anc, as_is.name, as_is.desc };
                        break;
                    }
                    if (n > 1 || args == null) { if (named > 0) break; continue; }
                    String[] hit = sugar > 0 ? null : back_inject(anc, sel, m);

                    if (hit == null) {
                        Type[] mine = Type.getArgumentTypes("(" + args + ")V");
                        MethodNode one = null;
                        Type[] one_t = null;
                        int cnt = 0;
                        for (MethodNode tm : ac.methods) {
                            if (!names7(nm).contains(tm.name) || (tm.access & (Opcodes.ACC_SYNTHETIC | Opcodes.ACC_BRIDGE | Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT)) != 0) continue;
                            Type[] theirs = Type.getArgumentTypes(tm.desc);
                            if (theirs.length != mine.length || !returns_fit(m, Type.getReturnType(tm.desc))) continue;
                            Type[] t2 = theirs.clone();
                            boolean fit = true;
                            for (int q = 0; q < mine.length && fit; q++) {
                                if (arg_fit(theirs[q], mine[q]) >= 0) continue;
                                if (mine[q].getSort() == Type.OBJECT && theirs[q].getSort() == Type.OBJECT && is_a(mine[q].getInternalName(), theirs[q].getInternalName())) t2[q] = mine[q];
                                else fit = false;
                            }
                            if (fit) { one = tm; one_t = t2; cnt++; }
                        }
                        boolean own = false;
                        if (cnt == 1) for (MethodNode x : tc.methods) own |= x.name.equals(one.name) && x.desc.equals(one.desc);
                        if (cnt == 1 && !own) {
                            ad = sugar > 0 ? sugar_unpack(c, m, mine, one_t, sug) : inject_unpack(c, m, mine, one_t, nm);
                            if (ad != null) { callee = ad; home = new String[] { anc, one.name, one.desc }; }
                            break;
                        }
                    }
                    if (hit == null) { if (named > 0) break; continue; }
                    MethodNode tm = null;
                    for (MethodNode x : ac.methods) if ((x.name + x.desc).equals(hit[1])) tm = x;
                    boolean own = false;
                    for (MethodNode x : tc.methods) own |= (x.name + x.desc).equals(hit[1]);
                    if (tm == null || own || (tm.access & (Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT)) != 0) break;
                    ad = inject_unpack(c, m, Type.getArgumentTypes("(" + args + ")V"), Type.getArgumentTypes(tm.desc), nm);
                    if (ad == null) break;
                    callee = ad;
                    home = new String[] { anc, tm.name, tm.desc };
                    break;
                }

                if (home == null && args != null) for (String[] r : MOVED_HOOKS) if (r[0].equals(tgt) && r[1].equals(nm) && r[2].equals("(" + args + ")") && g7.containsKey(r[3])) {
                    for (MethodNode x : g7.get(r[3]).methods) if ((x.name + x.desc).equals(r[4]) && (x.access & Opcodes.ACC_ABSTRACT) == 0) { home = new String[] { r[3], x.name, x.desc }; row = r; }
                }
                if (home == null) continue;
                boolean h_stat = false;
                for (MethodNode x : g7.get(home[0]).methods) if (x.name.equals(home[1]) && x.desc.equals(home[2])) h_stat = (x.access & Opcodes.ACC_STATIC) != 0;
                Type[] ta = Type.getArgumentTypes(home[2]), ca = Type.getArgumentTypes(callee.desc);
                Type h_ret = Type.getReturnType(home[2]);
                String cb = h_ret.getSort() == Type.VOID ? CI : CIR, want_cb = ca[ca.length - 1 - sugar].getDescriptor();

                if (!want_cb.equals(cb) && !want_cb.equals(CI)) continue;
                int n = born_n++;
                String itf = gen_class.replace(GEN + "A_", GEN + "H" + n + "_"), call = "rube$" + itf.substring(itf.lastIndexOf('/') + 1), xn = c.name + "_rube" + n;
                int[] at = new int[ta.length];
                int slot = h_stat ? 0 : 1;
                for (int j = 0; j < ta.length; j++) { at[j] = slot; slot += ta[j].getSize(); }
                int ci_at = slot;
                int[] sug_at = new int[sugar];
                slot++;
                for (int q = 0; q < sugar; q++) { sug_at[q] = slot; slot += sug[q].getSize(); }

                InsnList il = new InsnList();
                LabelNode end = new LabelNode(), mark = new LabelNode();
                String self = row == null ? "this" : row[5];
                boolean ok = !(self.equals("this") && h_stat);
                for (int round = 0; round < 2 && ok; round++) {
                    if (self.equals("this")) il.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    else if (self.equals("global")) { if (NOW_GLOBAL.contains("L" + tgt + ";")) global(il, Type.getObjectType(tgt)); else ok = false; }
                    else if (self.equals("ret")) {
                        if (!cb.equals(CIR)) ok = false;
                        il.add(new VarInsnNode(Opcodes.ALOAD, ci_at));
                        il.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, CIR.substring(1, CIR.length() - 1), "getReturnValue", "()Ljava/lang/Object;", false));
                    }
                    else { int k = Integer.parseInt(self); if (k >= ta.length || ta[k].getSort() != Type.OBJECT) ok = false; else il.add(new VarInsnNode(Opcodes.ALOAD, at[k])); }
                    if (round == 0) { il.add(new TypeInsnNode(Opcodes.INSTANCEOF, itf)); il.add(new JumpInsnNode(Opcodes.IFEQ, end)); il.add(mark); }
                    else il.add(new TypeInsnNode(Opcodes.CHECKCAST, itf));
                }
                if (row == null) {
                    ok &= ca.length == ta.length + 1 + sugar;
                    InsnList pre = new InsnList();
                    for (int j = 0; ok && j < ta.length; j++) {
                        il.add(new VarInsnNode(ta[j].getOpcode(Opcodes.ILOAD), at[j]));
                        if (ca[j].equals(ta[j])) continue;
                        ok = ca[j].getSort() == Type.OBJECT && ta[j].getSort() == Type.OBJECT && is_a(ca[j].getInternalName(), ta[j].getInternalName());
                        if (!ok) break;
                        pre.add(new VarInsnNode(Opcodes.ALOAD, at[j]));
                        pre.add(new TypeInsnNode(Opcodes.INSTANCEOF, ca[j].getInternalName()));
                        pre.add(new JumpInsnNode(Opcodes.IFEQ, end));
                        il.add(new TypeInsnNode(Opcodes.CHECKCAST, ca[j].getInternalName()));
                    }
                    il.insert(mark, pre);
                } else {
                    String[] from = row[6].split(",");
                    Set<Integer> unused = unused_args(m, n_args);
                    ok &= from.length == ca.length - 1 - sugar;
                    for (int j = 0; ok && j < from.length; j++) {
                        if (from[j].equals("this")) { ok = !h_stat && ca[j].getSort() == Type.OBJECT; if (ok) { il.add(new VarInsnNode(Opcodes.ALOAD, 0)); il.add(new TypeInsnNode(Opcodes.CHECKCAST, ca[j].getInternalName())); } }
                        else if (from[j].equals("null")) { ok = unused.contains(j); dflt_value(il, ca[j]); }
                        else { int k = Integer.parseInt(from[j]); ok = k < ta.length && ta[k].equals(ca[j]); if (ok) il.add(new VarInsnNode(ta[k].getOpcode(Opcodes.ILOAD), at[k])); }
                    }
                }
                if (!ok) { born_n--; continue; }
                if (want_cb.equals(cb)) il.add(new VarInsnNode(Opcodes.ALOAD, ci_at));
                else {
                    il.add(new TypeInsnNode(Opcodes.NEW, CI.substring(1, CI.length() - 1)));
                    il.add(new InsnNode(Opcodes.DUP));
                    il.add(new LdcInsnNode(nm));
                    il.add(new InsnNode(Opcodes.ICONST_0));
                    il.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, CI.substring(1, CI.length() - 1), "<init>", "(Ljava/lang/String;Z)V", false));
                }
                for (int q = 0; q < sugar; q++) il.add(new VarInsnNode(sug[q].getOpcode(Opcodes.ILOAD), sug_at[q]));
                il.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, itf, call, callee.desc, true));
                il.add(end);
                il.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
                il.add(new InsnNode(Opcodes.RETURN));

                ClassNode k = new ClassNode();
                k.version = Opcodes.V1_8;
                k.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT;
                k.name = itf;
                k.superName = "java/lang/Object";
                k.methods.add(new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, call, callee.desc, null, null));
                ClassWriter kw = new ClassWriter(0);
                k.accept(kw);
                op_classes.put(itf, kw.toByteArray());
                boolean c_stat = (callee.access & Opcodes.ACC_STATIC) != 0;
                MethodNode br = new MethodNode(Opcodes.ACC_PUBLIC, call, callee.desc, null, null);
                int bs = 1;
                if (!c_stat) br.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                for (Type t : ca) { br.instructions.add(new VarInsnNode(t.getOpcode(Opcodes.ILOAD), bs)); bs += t.getSize(); }
                br.instructions.add(new MethodInsnNode(c_stat ? Opcodes.INVOKESTATIC : Opcodes.INVOKESPECIAL, c.name, callee.name, callee.desc, false));
                br.instructions.add(new InsnNode(Opcodes.RETURN));
                br.maxLocals = bs;
                br.maxStack = bs + 1;
                c.interfaces.add(itf);
                add.add(br);
                if (ad != null) add.add(ad);
                l.remove(a);

                ClassNode x = new ClassNode();
                x.version = Opcodes.V1_8;
                x.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT | Opcodes.ACC_SUPER;
                x.name = xn;
                x.superName = "java/lang/Object";
                AnnotationNode mx = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
                mx.values = new ArrayList<>(Arrays.asList("value", new ArrayList<>(Collections.singletonList(Type.getObjectType(home[0]))), "remap", Boolean.FALSE));
                x.invisibleAnnotations = new ArrayList<>(Collections.singletonList(mx));
                MethodNode init = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
                init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                init.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false));
                init.instructions.add(new InsnNode(Opcodes.RETURN));
                init.maxLocals = 1;
                init.maxStack = 1;
                x.methods.add(init);
                List<Type> hd = new ArrayList<>(Arrays.asList(ta));
                hd.add(Type.getType(cb));
                hd.addAll(Arrays.asList(sug));
                MethodNode hm = new MethodNode(Opcodes.ACC_PRIVATE | (h_stat ? Opcodes.ACC_STATIC : 0), "rube$" + m.name + n, Type.getMethodDescriptor(Type.VOID_TYPE, hd.toArray(new Type[0])), null, null);
                hm.instructions = il;
                hm.maxLocals = slot + 1;
                hm.maxStack = slot + 8;
                if (sugar > 0) {
                    move_sugar(m, hm, sugar);

                    for (List<AnnotationNode>[] pa : new List[][] { hm.visibleParameterAnnotations, hm.invisibleParameterAnnotations }) if (pa != null) for (int q = 0; q < pa.length; q++) if (pa[q] != null) {
                        List<AnnotationNode> cp = new ArrayList<>();
                        for (AnnotationNode an : pa[q]) {
                            AnnotationNode a2 = new AnnotationNode(an.desc);
                            a2.values = an.values == null ? new ArrayList<>() : new ArrayList<>(an.values);
                            if (!a2.values.contains("namespace")) { a2.values.add("namespace"); a2.values.add(c.name.replace('/', '.')); }
                            cp.add(a2);
                        }
                        pa[q] = cp;
                    }
                }
                AnnotationNode inj = new AnnotationNode(INJECT);
                List<Object> at_l = new ArrayList<>();

                for (String v : ats) at_l.add(at_node(self.equals("ret") ? "RETURN" : v));
                inj.values = new ArrayList<>(Arrays.asList("method", new ArrayList<>(Collections.singletonList(home[1] + home[2])), "at", at_l, "require", 0));
                if (cancel && want_cb.equals(cb)) { inj.values.add("cancellable"); inj.values.add(Boolean.TRUE); }
                hm.visibleAnnotations = new ArrayList<>(Collections.singletonList(inj));
                x.methods.add(hm);
                ClassWriter xw = new ClassWriter(0);
                x.accept(xw);
                op_classes.put(xn, xw.toByteArray());
                born.computeIfAbsent(c.name, q -> new ArrayList<>()).add(xn);
                rewired++;
            }
        }
        c.methods.addAll(add);
    }

    MethodNode sugar_unpack(ClassNode c, MethodNode m, Type[] mine, Type[] theirs, Type[] sug) {
        Type[] h = Type.getArgumentTypes(m.desc);
        boolean stat = (m.access & Opcodes.ACC_STATIC) != 0;
        List<Type> nd = new ArrayList<>(Arrays.asList(theirs));
        nd.add(h[mine.length]);
        nd.addAll(Arrays.asList(sug));
        MethodNode ad = new MethodNode(Opcodes.ACC_PRIVATE | (stat ? Opcodes.ACC_STATIC : 0), m.name + "$v8", Type.getMethodDescriptor(Type.getReturnType(m.desc), nd.toArray(new Type[0])), null, null);
        InsnList il = ad.instructions;
        int slot = stat ? 0 : 1;
        if (!stat) il.add(new VarInsnNode(Opcodes.ALOAD, 0));
        for (int j = 0; j < theirs.length; j++) {
            if (arg_fit(theirs[j], mine[j]) < 0) return null;
            il.add(new VarInsnNode(theirs[j].getOpcode(Opcodes.ILOAD), slot));
            convert(il, theirs[j], mine[j]);
            slot += theirs[j].getSize();
        }
        il.add(new VarInsnNode(Opcodes.ALOAD, slot++));
        for (Type t : sug) { il.add(new VarInsnNode(t.getOpcode(Opcodes.ILOAD), slot)); slot += t.getSize(); }
        il.add(new MethodInsnNode(stat ? Opcodes.INVOKESTATIC : Opcodes.INVOKESPECIAL, c.name, m.name, m.desc, false));
        il.add(new InsnNode(Type.getReturnType(m.desc).getOpcode(Opcodes.IRETURN)));
        ad.maxLocals = slot;
        ad.maxStack = slot + 8;
        return ad;
    }

    byte[] born_json(byte[] b, String cls, List<String> ours) {
        String s = new String(b, StandardCharsets.UTF_8);
        java.util.regex.Matcher pm = java.util.regex.Pattern.compile("\"package\"\\s*:\\s*\"([^\"]+)\"").matcher(s);
        if (!pm.find()) return b;
        String pkg = pm.group(1).replace('.', '/') + "/";
        if (!cls.startsWith(pkg)) return b;
        String rel = "\"" + cls.substring(pkg.length()).replace('/', '.') + "\"";
        int at = s.indexOf(rel);
        if (at < 0) return b;
        StringBuilder nw = new StringBuilder(rel);
        for (String o : ours) nw.append(", \"").append(o.substring(pkg.length()).replace('/', '.')).append('"');
        return (s.substring(0, at) + nw + s.substring(at + rel.length())).getBytes(StandardCharsets.UTF_8);
    }

    static final List<String> DEAD_HOOKS = new ArrayList<>();
    void hooks(ClassNode c) {
        List<String> targets = new ArrayList<>();
        for (List<AnnotationNode> l : Arrays.asList(c.visibleAnnotations, c.invisibleAnnotations)) {
            if (l == null) continue;
            for (AnnotationNode a : l) if (a.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;") && a.values != null)
                for (int i = 0; i < a.values.size(); i += 2) {
                    Object v = a.values.get(i + 1);
                    if (a.values.get(i).equals("value") && v instanceof List) for (Object t : (List<?>) v) targets.add(((Type) t).getInternalName());
                    if (a.values.get(i).equals("targets") && v instanceof List) for (Object t : (List<?>) v) targets.add(((String) t).replace('.', '/'));
                }
        }
        for (String t : targets) {
            ClassNode tc = g7.get(t);

            if (tc == null && PACK.containsKey(t)) continue;

            if (tc == null && BACK && shim.containsKey(t)) tc = shim.get(t);
            if (tc == null) { DEAD_HOOKS.add(c.name + ": target class " + t + " not in 7.3"); continue; }
            for (MethodNode m : c.methods) for (List<AnnotationNode> l : Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) {
                if (l == null) continue;
                for (AnnotationNode a : l) {
                    if (!a.desc.startsWith("Lorg/spongepowered/asm/mixin/injection/") || a.values == null) continue;
                    for (int i = 0; i < a.values.size(); i += 2) {
                        if (!a.values.get(i).equals("method") || !(a.values.get(i + 1) instanceof List)) continue;
                        for (Object sel : (List<?>) a.values.get(i + 1)) {
                            String s = (String) sel, nm = s.contains("(") ? s.substring(0, s.indexOf('(')) : s.replace("*", ""), ds = s.contains("(") ? s.substring(s.indexOf('(')) : null;
                            boolean hit = false;
                            for (MethodNode tm : tc.methods) if (tm.name.equals(nm) && (ds == null || tm.desc.equals(ds))) hit = true;
                            if (!hit) DEAD_HOOKS.add(c.name + "." + m.name + ": " + t.substring(t.lastIndexOf('/') + 1) + "." + s + " not in 7.3");
                        }
                    }
                }
            }
        }
    }

    static final List<String> SILENT_HOOKS = new ArrayList<>();

    static final String MCONST = "Lorg/spongepowered/asm/mixin/injection/ModifyConstant;";
    @SuppressWarnings("unchecked")
    void const_field(ClassNode c) {
        if (GAME_JARS.isEmpty()) return;
        String tgt = mixin_target(c);
        ClassNode tc = tgt == null ? null : code7(tgt);
        if (tc == null) return;
        for (MethodNode m : c.methods) for (List<AnnotationNode> l : Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) {
            if (l == null) continue;
            for (AnnotationNode a : l) {
                if (a.values == null || !(a.desc.startsWith("Lorg/spongepowered/asm/mixin/injection/") || a.desc.startsWith("Lcom/llamalad7/mixinextras/injector/"))) continue;
                List<MethodNode> in = new ArrayList<>();
                for (int i = 0; i + 1 < a.values.size(); i += 2) if (a.values.get(i).equals("method") && a.values.get(i + 1) instanceof List) for (Object o : (List<?>) a.values.get(i + 1)) {
                    String sl = (String) o, nm = sl.contains("(") ? sl.substring(0, sl.indexOf('(')) : sl, ds = sl.contains("(") ? sl.substring(sl.indexOf('(')) : null;
                    for (MethodNode tm : tc.methods) if (tm.name.equals(nm) && (ds == null || tm.desc.equals(ds))) in.add(tm);
                }
                if (in.isEmpty()) continue;
                List<AnnotationNode> ats = new ArrayList<>();
                boolean mc = a.desc.equals(MCONST);
                for (int i = 0; i + 1 < a.values.size(); i += 2) {
                    Object v = a.values.get(i + 1);
                    if (a.values.get(i).equals("at")) for (Object o : v instanceof List ? (List<?>) v : Collections.singletonList(v)) if (o instanceof AnnotationNode) ats.add((AnnotationNode) o);

                    if (mc && a.values.get(i).equals("constant")) for (Object o : v instanceof List ? (List<?>) v : Collections.singletonList(v)) if (o instanceof AnnotationNode) ats.add((AnnotationNode) o);
                }
                for (AnnotationNode at : ats) {
                    Integer want = null;
                    boolean konst_at = at.desc.equals("Lorg/spongepowered/asm/mixin/injection/Constant;");
                    if (at.values == null) continue;
                    for (int i = 0; i + 1 < at.values.size(); i += 2) {
                        Object v = at.values.get(i + 1);
                        if (konst_at && at.values.get(i).equals("intValue") && v instanceof Integer) want = (Integer) v;
                        if (!konst_at && at.values.get(i).equals("args") && v instanceof List) for (Object o : (List<?>) v)
                            if (o instanceof String && ((String) o).startsWith("intValue=")) try { want = Integer.parseInt(((String) o).substring(9).trim()); } catch (NumberFormatException ignored) { }
                    }
                    if (!konst_at && !"CONSTANT".equals(at_value(at))) continue;
                    if (want == null) continue;
                    boolean there = false;
                    Set<String> fields = new LinkedHashSet<>();
                    for (MethodNode tm : in) for (AbstractInsnNode x : tm.instructions) {
                        Integer k = int_konst(x);
                        if (k != null && k.intValue() == want) there = true;
                        if (x.getOpcode() == Opcodes.GETSTATIC && ((FieldInsnNode) x).desc.equals("I")) {
                            FieldInsnNode y = (FieldInsnNode) x;
                            Integer sv = static_int(y.owner, y.name);
                            if (sv != null && sv.intValue() == want) fields.add(y.owner + " " + y.name);
                        }
                    }
                    if (there || fields.size() != 1) continue;
                    String[] f = fields.iterator().next().split(" ");
                    AnnotationNode now = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
                    now.values = new ArrayList<>(Arrays.asList("value", "FIELD", "target", "L" + f[0] + ";" + f[1] + ":I", "opcode", Opcodes.GETSTATIC));
                    if (konst_at) {

                        a.desc = MEV;
                        List<Object> nv = new ArrayList<>();
                        for (int i = 0; i + 1 < a.values.size(); i += 2) if (!a.values.get(i).equals("constant") && !a.values.get(i).equals("slice")) { nv.add(a.values.get(i)); nv.add(a.values.get(i + 1)); }
                        nv.add("at"); nv.add(now);
                        a.values = nv;
                        break;
                    }
                    at.values = now.values;
                    rewired++;
                    if (DBG_DFLT) System.err.println("const_field " + c.name + "." + m.name + ": " + want + " -> " + f[0] + "." + f[1]);
                }
            }
        }
    }

    static String at_value(AnnotationNode at) {
        if (at.values != null) for (int i = 0; i + 1 < at.values.size(); i += 2) if (at.values.get(i).equals("value")) return String.valueOf(at.values.get(i + 1));
        return null;
    }

    static Integer int_konst(AbstractInsnNode x) {
        int op = x.getOpcode();
        if (op >= Opcodes.ICONST_M1 && op <= Opcodes.ICONST_5) return op - Opcodes.ICONST_0;
        if (op == Opcodes.BIPUSH || op == Opcodes.SIPUSH) return ((IntInsnNode) x).operand;
        if (op == Opcodes.LDC && ((LdcInsnNode) x).cst instanceof Integer) return (Integer) ((LdcInsnNode) x).cst;
        return null;
    }

    Integer static_int(String owner, String name) {
        ClassNode k = code7(owner);
        if (k == null) return null;
        for (FieldNode f : k.fields) if (f.name.equals(name) && (f.access & (Opcodes.ACC_STATIC | Opcodes.ACC_FINAL)) == (Opcodes.ACC_STATIC | Opcodes.ACC_FINAL) && f.value instanceof Integer) return (Integer) f.value;
        for (MethodNode m : k.methods) {
            if (!m.name.equals("<clinit>") || m.instructions == null) continue;
            for (AbstractInsnNode x : m.instructions) {
                if (x.getOpcode() != Opcodes.PUTSTATIC || !((FieldInsnNode) x).owner.equals(owner) || !((FieldInsnNode) x).name.equals(name)) continue;
                AbstractInsnNode p = x.getPrevious();
                while (p != null && p.getOpcode() < 0) p = p.getPrevious();
                if (p == null) return null;
                Integer v = int_konst(p);
                if (v != null) return v;
                if (p.getOpcode() != Opcodes.ARRAYLENGTH) return null;
                AbstractInsnNode q = p.getPrevious();
                while (q != null && q.getOpcode() < 0) q = q.getPrevious();
                if (!(q instanceof MethodInsnNode) || !((MethodInsnNode) q).name.equals("values") || q.getOpcode() != Opcodes.INVOKESTATIC) return null;
                ClassNode e = code7(((MethodInsnNode) q).owner);
                if (e == null || (e.access & Opcodes.ACC_ENUM) == 0) return null;
                int n = 0;
                for (FieldNode f : e.fields) if ((f.access & Opcodes.ACC_ENUM) != 0) n++;
                return n;
            }
        }
        return null;
    }

    String at_reaim(AnnotationNode a, List<MethodNode> in, String owner, String rest, int p, int f) {
        boolean inj = a.desc.equals("Lorg/spongepowered/asm/mixin/injection/Inject;"), mev = a.desc.startsWith("Lcom/llamalad7/mixinextras/injector/ModifyExpressionValue");
        Set<String> hits = new LinkedHashSet<>();

        if (p >= 0 && owner.startsWith("org/lwjgl/")) {
            String nm = rest.substring(0, p), desc = rest.substring(p), core = nm.replaceFirst("^gl", "").toLowerCase(Locale.ROOT);
            for (MethodNode tm : in) for (AbstractInsnNode x : tm.instructions) if (x instanceof MethodInsnNode y && x.getOpcode() == Opcodes.INVOKESTATIC && y.desc.equals(desc)) {
                String yn = y.name.toLowerCase(Locale.ROOT);
                if (yn.equals(core) || yn.equals("set" + core) || yn.equals("gl" + core)) hits.add("L" + y.owner + ";" + y.name + y.desc);
            }
            if (hits.size() == 1) return hits.iterator().next();
            hits.clear();

            if (inj && (nm.equals("glEnable") || nm.equals("glDisable")) && desc.equals("(I)V") && plain_invoke(a, "L" + owner + ";" + rest)) {
                String to = nm.equals("glEnable") ? "enableState" : "disableState";
                for (MethodNode tm : in) for (AbstractInsnNode x : tm.instructions) if (x instanceof MethodInsnNode y && x.getOpcode() == Opcodes.INVOKESTATIC && y.name.equals(to) && Type.getArgumentTypes(y.desc).length == 1) hits.add("L" + y.owner + ";" + y.name + y.desc);
                if (hits.size() == 1) return hits.iterator().next();
                hits.clear();
            }

        if ((nm.equals("glTranslatef") || nm.equals("glScalef")) && desc.equals("(FFF)V") && plain_invoke(a, "L" + owner + ";" + rest)
                && (inj || a.desc.equals("Lorg/spongepowered/asm/mixin/injection/ModifyArg;") || a.desc.equals("Lorg/spongepowered/asm/mixin/injection/ModifyArgs;"))) {
            String to = nm.equals("glTranslatef") ? "translate" : "scale", d8 = "(FFF)Lorg/joml/Matrix4f;";
            int n = 0;
            boolean model = true;
            for (MethodNode tm : in) for (AbstractInsnNode x : tm.instructions) if (x instanceof MethodInsnNode y && y.owner.equals("org/joml/Matrix4f") && y.name.equals(to) && y.desc.equals(d8)) { n++; model &= on_model(tm, y); }
            if (n > 0 && model) return "Lorg/joml/Matrix4f;" + to + d8;
        }
        }

        if (p >= 0 && rest.charAt(p + 1) != ')' && a.desc.equals("Lorg/spongepowered/asm/mixin/injection/ModifyArg;")) {
            String nm = rest.substring(0, p), desc = rest.substring(p);
            for (MethodNode tm : in) for (AbstractInsnNode x : tm.instructions) if (x instanceof MethodInsnNode y && y.name.equals(nm) && y.desc.equals(desc)) hits.add("L" + y.owner + ";" + y.name + y.desc);
            if (hits.size() == 1) return hits.iterator().next();
            hits.clear();
        }
        if (!inj && !mev) return null;
        List<String> up = ancestors(owner);
        if (p < 0) {
            String nm = rest.substring(0, f), desc = rest.substring(f + 1);
            List<String> w = words(nm);
            for (MethodNode tm : in) for (AbstractInsnNode x : tm.instructions) if (x instanceof FieldInsnNode y) {
                if (!y.desc.equals(desc) || !words(y.name).equals(w)) continue;
                if (y.owner.equals(owner) || up.contains(y.owner) || ancestors(y.owner).contains(owner)) hits.add("L" + y.owner + ";" + y.name + ":" + y.desc);
            }

            if (hits.isEmpty() && !writes_at(a)) {
                String up1 = Character.toUpperCase(nm.charAt(0)) + nm.substring(1);
                Set<String> gn = new HashSet<>(Arrays.asList(nm, "get" + up1, "is" + up1, "has" + up1));
                for (MethodNode tm : in) for (AbstractInsnNode x : tm.instructions) if (x instanceof MethodInsnNode y && gn.contains(y.name) && y.desc.equals("()" + desc)) hits.add("L" + y.owner + ";" + y.name + y.desc);
            }
        } else {
            String nm = rest.substring(0, p), desc = rest.substring(p);
            Set<String> names = names7(nm);
            for (String anc : up) if (g7.containsKey(anc)) for (Map.Entry<String, Fwd> fe : fwd_in(anc).entrySet()) if (fe.getKey().startsWith(nm + "(") && !fe.getValue().hook) names.add(fe.getValue().g_name);
            for (MethodNode tm : in) for (AbstractInsnNode x : tm.instructions) if (x instanceof MethodInsnNode y) {
                if (!names.contains(y.name)) continue;
                if (mev && !Type.getReturnType(y.desc).equals(Type.getReturnType(desc))) continue;
                if (y.owner.equals(owner) || up.contains(y.owner) || ancestors(y.owner).contains(owner)) hits.add("L" + y.owner + ";" + y.name + y.desc);
            }
            if (hits.isEmpty()) { String to = by_body(in, owner, nm, desc, mev); if (to != null) return to; }
        }
        return hits.size() == 1 ? hits.iterator().next() : null;
    }

    String by_body(List<MethodNode> in, String owner, String nm, String desc, boolean same_ret) {
        if (find(owner, nm, desc) != null) return null;
        List<String> up = ancestors(owner);
        Map<String, MethodInsnNode> same = new LinkedHashMap<>(), near = new LinkedHashMap<>();
        Type[] mine = Type.getArgumentTypes(desc);
        for (MethodNode tm : in) for (AbstractInsnNode x : tm.instructions) if (x instanceof MethodInsnNode y && !y.name.startsWith("<")) {
            if (!(y.owner.equals(owner) || up.contains(y.owner) || ancestors(y.owner).contains(owner))) continue;

            boolean old = false;
            for (String anc : ancestors(y.owner)) old |= Print.g8().containsKey(anc + " " + y.name);
            for (String anc : up) old |= Print.g8().containsKey(anc + " " + y.name);
            if (old) continue;
            String k = "L" + y.owner + ";" + y.name + y.desc;
            if (y.desc.equals(desc)) { same.put(k, y); continue; }
            if (same_ret && !Type.getReturnType(y.desc).equals(Type.getReturnType(desc))) continue;
            Type[] theirs = Type.getArgumentTypes(y.desc);
            if (mine.length == 0 ? theirs.length == 0 : align_fwd(mine, theirs) != null) near.put(k, y);
        }
        if (same.size() == 1) { String to = same.keySet().iterator().next(); guess("mixin at", "L" + owner + ";" + nm + desc + " [the one call of that shape]", to, 1.0); return to; }
        if (!same.isEmpty() || near.isEmpty()) return null;
        List<Object[]> cands = new ArrayList<>();
        List<Double> scores = new ArrayList<>();
        for (Map.Entry<String, MethodInsnNode> e : near.entrySet()) {
            double sc = Fuzzy.name(nm, e.getValue().name);
            if (sc < 0.5) continue;
            cands.add(new Object[] { e.getKey() });
            scores.add(sc);
        }
        Object[] w = Fuzzy.pick(cands, scores);
        if (w == null) return null;
        guess("mixin at", "L" + owner + ";" + nm + desc + " [by its arguments]", (String) w[0], scores.get(cands.indexOf(w)));
        return (String) w[0];
    }

    @SuppressWarnings("unchecked")
    static boolean writes_at(AnnotationNode a) {
        for (int i = 0; i + 1 < a.values.size(); i += 2) {
            if (!a.values.get(i).equals("at")) continue;
            Object v = a.values.get(i + 1);
            for (Object o : v instanceof List ? (List<Object>) v : Collections.singletonList(v)) if (o instanceof AnnotationNode at && at.values != null)
                for (int k = 0; k + 1 < at.values.size(); k += 2) if (at.values.get(k).equals("opcode") && (Integer.valueOf(Opcodes.PUTFIELD).equals(at.values.get(k + 1)) || Integer.valueOf(Opcodes.PUTSTATIC).equals(at.values.get(k + 1)))) return true;
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    void set_at_target(AnnotationNode a, String was, String to) {
        boolean stat = false;
        int c = to.indexOf(':');
        if (c > 0) {
            String o = to.substring(1, to.indexOf(';')), n = to.substring(to.indexOf(';') + 1, c);
            for (String k = o; k != null && g7.containsKey(k); k = g7.get(k).superName) for (FieldNode fn : g7.get(k).fields) if (fn.name.equals(n)) stat |= (fn.access & Opcodes.ACC_STATIC) != 0;
        }
        for (int i = 0; i + 1 < a.values.size(); i += 2) {
            if (!a.values.get(i).equals("at")) continue;
            Object v = a.values.get(i + 1);
            List<Object> ats = v instanceof List ? (List<Object>) v : Collections.singletonList(v);
            for (Object o : ats) if (o instanceof AnnotationNode at && at.values != null) {
                boolean mine = false;
                for (int k = 0; k + 1 < at.values.size(); k += 2) if (at.values.get(k).equals("target") && was.equals(at.values.get(k + 1))) { at.values.set(k + 1, to); mine = true; }

                if (mine && was.indexOf('(') < 0 && to.indexOf('(') >= 0) {
                    for (int k = 0; k + 1 < at.values.size(); k += 2) if (at.values.get(k).equals("value")) at.values.set(k + 1, "INVOKE");
                    for (int k = 0; k + 1 < at.values.size(); k += 2) if (at.values.get(k).equals("opcode")) { at.values.remove(k + 1); at.values.remove(k); break; }
                    continue;
                }
                if (mine) for (int k = 0; k + 1 < at.values.size(); k += 2) if (at.values.get(k).equals("opcode") && at.values.get(k + 1) instanceof Integer op) {
                    if (stat && (op == Opcodes.GETFIELD || op == Opcodes.PUTFIELD)) at.values.set(k + 1, op - 2);
                    else if (!stat && c > 0 && (op == Opcodes.GETSTATIC || op == Opcodes.PUTSTATIC)) at.values.set(k + 1, op + 2);
                }
            }
        }
    }

    void orphans(ClassNode c) {
        for (MethodNode m : c.methods) {
            boolean hook = false, expr = false;
            for (List<AnnotationNode> l : Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) if (l != null) for (AnnotationNode a : l) {
                if (a.desc.startsWith("Lcom/llamalad7/mixinextras/expression/")) expr = true;
                else if (a.desc.startsWith("Lorg/spongepowered/asm/mixin/injection/") || a.desc.startsWith("Lcom/llamalad7/mixinextras/injector/")) hook = true;
            }
            if (hook) continue;
            if (expr) for (List<AnnotationNode> l : Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) if (l != null) l.removeIf(a -> a.desc.startsWith("Lcom/llamalad7/mixinextras/expression/"));
            for (List<AnnotationNode>[] pl : Arrays.asList(m.visibleParameterAnnotations, m.invisibleParameterAnnotations)) if (pl != null)
                for (List<AnnotationNode> l : pl) if (l != null) l.removeIf(a -> a.desc.startsWith("Lcom/llamalad7/mixinextras/sugar/"));
        }
    }

    @SuppressWarnings("unchecked")
    void ctor_tail(ClassNode c) {
        if (GAME_JARS.isEmpty()) return;
        String tgt = mixin_target(c);
        ClassNode tc = tgt == null ? null : code7(tgt);
        if (tc == null) return;
        for (MethodNode m : c.methods) for (List<AnnotationNode> l : Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) {
            if (l == null) continue;
            for (AnnotationNode a : l) {
                if (!a.desc.equals(INJECT) || a.values == null) continue;
                boolean locals = false;
                List<MethodNode> in = new ArrayList<>();
                for (int i = 0; i + 1 < a.values.size(); i += 2) {
                    if (a.values.get(i).equals("locals")) locals = true;
                    if (!a.values.get(i).equals("method") || !(a.values.get(i + 1) instanceof List)) continue;
                    for (Object o : (List<?>) a.values.get(i + 1)) {
                        String sel = (String) o, nm = sel.contains("(") ? sel.substring(0, sel.indexOf('(')) : sel, ds = sel.contains("(") ? sel.substring(sel.indexOf('(')) : null;
                        if (!nm.equals("<init>")) continue;
                        for (MethodNode tm : tc.methods) if (tm.name.equals("<init>") && (ds == null || tm.desc.equals(ds))) in.add(tm);
                    }
                }
                if (in.isEmpty() || locals) continue;
                for (int i = 0; i + 1 < a.values.size(); i += 2) {
                    if (!a.values.get(i).equals("at")) continue;
                    Object v = a.values.get(i + 1);
                    for (Object o : v instanceof List ? (List<Object>) v : Collections.singletonList(v)) {
                        if (!(o instanceof AnnotationNode at) || at.values == null) continue;
                        String val = null, t = null;
                        for (int k = 0; k + 1 < at.values.size(); k += 2) { if (at.values.get(k).equals("value")) val = (String) at.values.get(k + 1); if (at.values.get(k).equals("target")) t = (String) at.values.get(k + 1); }
                        if (val == null || t == null || !(val.equals("INVOKE") || val.equals("FIELD") || val.equals("NEW") || val.equals("INVOKE_ASSIGN"))) continue;
                        if (ctor_has(in, val, t)) continue;
                        at.values = new ArrayList<>(Arrays.asList("value", "TAIL"));
                        rewired++;
                    }
                }
            }
        }
    }

    static boolean ctor_has(List<MethodNode> in, String val, String t) {
        String cls = null;
        if (val.equals("NEW")) cls = t.startsWith("(") ? Type.getReturnType(t).getInternalName() : t.startsWith("L") && t.endsWith(";") ? t.substring(1, t.length() - 1) : t;
        for (MethodNode tm : in) for (AbstractInsnNode x : tm.instructions) {
            if (cls != null) { if (x instanceof TypeInsnNode ti && x.getOpcode() == Opcodes.NEW && ti.desc.equals(cls)) return true; continue; }
            if (x instanceof MethodInsnNode y && t.equals("L" + y.owner + ";" + y.name + y.desc)) return true;
            if (x instanceof FieldInsnNode y && t.equals("L" + y.owner + ";" + y.name + ":" + y.desc)) return true;
        }
        return false;
    }

    boolean redirect_getter(AnnotationNode a, MethodNode h, List<MethodNode> in, String owner, String fn, String fd, String t) {
        if (!a.desc.equals("Lorg/spongepowered/asm/mixin/injection/Redirect;") || !h.desc.equals("(L" + owner + ";)" + fd) || writes_at(a)) return false;
        MethodInsnNode like = null;
        Set<String> getters = new HashSet<>(), named = new HashSet<>(), with = new HashSet<>();

        for (MethodNode tm : in) {
            boolean here = false;
            named.add(tm.name);
            for (AbstractInsnNode x : tm.instructions) if (x instanceof MethodInsnNode y && y.desc.startsWith("()") && x.getOpcode() != Opcodes.INVOKESTATIC) {
                if (like != null && y.owner.equals(like.owner)) getters.add(y.name + y.desc);
                if (!y.name.equals(fn) || !y.desc.equals("()" + fd)) continue;
                if (like != null && !like.owner.equals(y.owner)) return false;
                if (like == null) { like = y; getters.add(y.name + y.desc); }
                here = true;
            }
            if (here) with.add(tm.name);
        }
        if (like == null || like.owner.equals(owner) || !with.equals(named)) return false;
        for (MethodNode tm : in) for (AbstractInsnNode x : tm.instructions) if (x instanceof MethodInsnNode y && y.owner.equals(like.owner) && y.desc.startsWith("()")) getters.add(y.name + y.desc);
        String od = "L" + owner + ";";
        for (AbstractInsnNode x : h.instructions) {
            if (x instanceof FieldInsnNode y && y.owner.equals(owner) && (x.getOpcode() != Opcodes.GETFIELD || !getters.contains(y.name + "()" + y.desc))) return false;
            if (x instanceof MethodInsnNode y && (y.owner.equals(owner) || y.desc.contains(od))) return false;
            if (x instanceof TypeInsnNode y && y.desc.equals(owner)) return false;
            if (x instanceof InvokeDynamicInsnNode y && y.desc.contains(od)) return false;
            if (x instanceof VarInsnNode y && x.getOpcode() == Opcodes.ASTORE && y.var == ((h.access & Opcodes.ACC_STATIC) != 0 ? 0 : 1)) return false;
        }
        for (AbstractInsnNode x : h.instructions.toArray()) if (x instanceof FieldInsnNode y && y.owner.equals(owner))
            h.instructions.set(x, new MethodInsnNode(like.getOpcode(), like.owner, y.name, "()" + y.desc, like.itf));
        h.desc = "(L" + like.owner + ";)" + fd;
        h.signature = null;
        if (h.localVariables != null) for (LocalVariableNode lv : h.localVariables) if (lv.desc.equals(od)) { lv.desc = "L" + like.owner + ";"; lv.signature = null; }
        set_at_target(a, t, "L" + like.owner + ";" + fn + "()" + fd);
        return true;
    }

    static final String[][] AT_MOVES = {
        { "net/minecraft/client/Minecraft", "run", "Lnet/minecraft/core/util/phys/AABB;initializePool()V", "Lnet/minecraft/core/util/pool/ObjectPool;resetAllPools()V" },
    };
    String at_moved(String tgt, List<MethodNode> in, String t) {
        for (String[] r : AT_MOVES) {
            if (!r[0].equals(tgt) || !r[2].equals(t)) continue;
            int n = 0;
            for (MethodNode tm : in) {
                if (!tm.name.equals(r[1])) return null;
                for (AbstractInsnNode x : tm.instructions) if (x instanceof MethodInsnNode y && ("L" + y.owner + ";" + y.name + y.desc).equals(r[3])) n++;
            }
            if (n == 1) return r[3];
        }
        return null;
    }

    static final String SEM = "Lorg/useless/dragonfly/models/entity/StaticEntityModel;render()V", MB = "Lnet/minecraft/client/render/model/ModelBase;";
    static final String[][] AT_SPOTS = {
        { "net/minecraft/client/render/entity/MobRenderer", "render", MB + "render(FFFFFF)V", "2", SEM, "0", "" },
        { "net/minecraft/client/render/entity/MobRenderer", "render", MB + "render(FFFFFF)V", "5", SEM, "1", "" },
        { "net/minecraft/client/render/entity/MobRenderer", "render", MB + "render(FFFFFF)V", "8", SEM, "2", "" },
        { "net/minecraft/client/render/entity/MobRenderer", "render", MB + "setLivingAnimations(Lnet/minecraft/core/entity/Mob;FFF)V", "3", SEM, "0", "BEFORE" },

        { "net/minecraft/client/Minecraft", "respawn", "Lnet/minecraft/client/player/controller/PlayerController;adjustPlayer(Lnet/minecraft/core/entity/player/Player;)V", "", "Lnet/minecraft/client/Minecraft;prepareLevel(Ljava/lang/String;)V", "", "BEFORE" },

        { "net/minecraft/client/Minecraft", "run", "Lnet/minecraft/client/gui/toasts/GuiElementToastsHud;render(F)V", "", "Lnet/minecraft/client/sound/SoundEngine;setMuted(Z)V", "", "" },

        { "net/minecraft/client/render/entity/MobRenderer", "render", "Lorg/lwjgl/opengl/GL11;glScalef(FFF)V", "", "Lnet/minecraft/client/render/entity/MobRenderer;preRenderTransform(Lnet/minecraft/core/entity/Mob;DDDFF)V", "", "" },

        { "net/minecraft/client/gui/hud/component/HudComponentHotbar", "render", "Lnet/minecraft/core/player/inventory/container/ContainerInventory;getCurrentItemIndex()I", "",
            "Lnet/minecraft/client/gui/hud/component/HudComponentHotbar;drawOrientedBackgrounds(Lnet/minecraft/client/gui/Gui;IIIIZZ)V", "", "AFTER" },

        { "net/minecraft/client/gui/hud/HudIngame", "renderGameOverlay", "Lnet/minecraft/client/option/GameSettings;heldItemCountOverlay:Lnet/minecraft/client/option/OptionBoolean;", "",
            "Lnet/minecraft/client/gui/hud/HudIngame;drawRecordPlayingOverlay(IIF)V", "", "BEFORE" },

        { "net/minecraft/core/world/World", "updateBlocksAndPlayCaveSounds", "Ljava/util/Set;clear()V", "0", "Lit/unimi/dsi/fastutil/longs/LongOpenHashSet;clear()V", "0", "" },

        { "net/minecraft/core/block/BlockLogicDoor", "onPlacedOnSide", "Lnet/minecraft/core/world/World;setBlockMetadataWithNotify(IIII)V", "",
            "Lnet/minecraft/core/world/World;setBlockData(Lnet/minecraft/core/world/pos/TilePosc;I)Z", "*", "" },

        { "net/minecraft/core/block/BlockLogicDoor", "onPoweredBlockChange", "Lnet/minecraft/core/world/World;getBlockMetadata(III)I", "1",
            "Lnet/minecraft/core/world/World;getBlockData(Lnet/minecraft/core/world/pos/TilePosc;)I", "1", "" },

        { "net/minecraft/client/render/TextureManager", "refreshTextures", "Ljava/lang/System;nanoTime()J", "", "Lnet/minecraft/client/render/customatlas/CustomAtlasHandler;beforeRefreshTextures()V", "", "AFTER" },
        { "net/minecraft/client/render/TextureManager", "refreshTextures", "Ljava/lang/System;nanoTime()J", "", "Lnet/minecraft/client/render/TextureManager;initDynamicTextures(Ljava/util/Collection;)V", "", "BEFORE" },

        { "net/minecraft/core/block/BlockLogicRail", "onNeighborChanged", "Lnet/minecraft/core/block/Blocks;getBlock(I)Lnet/minecraft/core/block/Block;", "", "Lnet/minecraft/core/block/Blocks;RAIL_POWERED:Lnet/minecraft/core/block/Block;", "", "BEFORE" },
    };

    static boolean plain_invoke(AnnotationNode a, String t) { return plain_invoke(a, t, false); }

    static boolean plain_invoke(AnnotationNode a, String t, boolean side) {
        for (int i = 0; i + 1 < a.values.size(); i += 2) {
            if (a.values.get(i).equals("slice")) return false;
            if (!a.values.get(i).equals("at")) continue;
            Object v = a.values.get(i + 1);
            for (Object o : v instanceof List ? (List<?>) v : Collections.singletonList(v)) if (o instanceof AnnotationNode at && at.values != null) {
                boolean mine = false, plain = true;
                for (int k = 0; k + 1 < at.values.size(); k += 2) {
                    Object key = at.values.get(k), val = at.values.get(k + 1);
                    if (key.equals("target")) mine = t.equals(val);
                    else if (key.equals("value")) plain &= "INVOKE".equals(val);

                    else if (key.equals("shift") && val instanceof String[] sh && sh.length == 2 && (side || sh[1].equals("BEFORE"))) { }
                    else if (!key.equals("remap")) plain = false;
                }
                if (mine) return plain;
            }
        }
        return false;
    }

    boolean at_pulled_out(AnnotationNode a, MethodNode h, ClassNode tc, List<MethodNode> in, String t, String owner, String rest, int p, int f) {
        boolean inj = a.desc.equals(INJECT);
        boolean on_call = a.desc.equals("Lcom/llamalad7/mixinextras/injector/wrapoperation/WrapOperation;") || a.desc.equals("Lorg/spongepowered/asm/mixin/injection/Redirect;")
            || a.desc.equals("Lorg/spongepowered/asm/mixin/injection/ModifyArg;") || a.desc.startsWith("Lcom/llamalad7/mixinextras/injector/ModifyExpressionValue");

        int sug = 0;
        if (inj && !h.desc.equals("(" + CI + ")V")) {
            Type[] ht = Type.getArgumentTypes(h.desc);
            if (ht.length < 2 || !ht[0].getDescriptor().equals(CI)) return false;
            sug = ht.length - 1;
        }
        if (in.size() != 1 || !inj && !(on_call && h.visibleParameterAnnotations == null && h.invisibleParameterAnnotations == null)) return false;
        MethodNode from = in.get(0), to = null, same_to = null;
        String aim = null, same_aim = null;
        int n = 0, same = 0;
        for (MethodNode tm : tc.methods) {

            if (tm == from || !(tm.desc.equals("()V") || inj && sug == 0 && tm.desc.endsWith(")V")) || tm.name.startsWith("<") || tm.instructions == null) continue;
            if (((tm.access ^ from.access) & Opcodes.ACC_STATIC) != 0) continue;
            boolean called = false;
            for (AbstractInsnNode x : from.instructions) called |= x instanceof MethodInsnNode y && y.owner.equals(tc.name) && y.name.equals(tm.name) && y.desc.equals(tm.desc);
            if (!called) continue;
            boolean hit = false;
            for (AbstractInsnNode x : tm.instructions) hit |= x instanceof MethodInsnNode y && y.owner.equals(owner) && y.name.equals(rest.substring(0, p)) && y.desc.equals(rest.substring(p));
            String re = hit ? t : inj ? at_reaim(a, Collections.singletonList(tm), owner, rest, p, f) : null;
            if (re == null) continue;

            if (sug > 0 && (!hit || sole_locals(h, tc, at_method(a, tm.name + tm.desc)) != sug)) continue;
            to = tm; aim = re; n++;
            if (re.startsWith("L" + owner + ";" + rest.substring(0, p) + "(")) { same_to = tm; same_aim = re; same++; }
        }

        if (n > 1 && same == 1) { to = same_to; aim = same_aim; n = 1; }
        if (n != 1) return false;
        if (inj) pulled_inj.add(new Object[] { h, a, to.name + to.desc });
        for (int i = 0; i + 1 < a.values.size(); i += 2) if (a.values.get(i).equals("method")) a.values.set(i + 1, new ArrayList<>(Collections.singletonList(to.name + to.desc)));
        if (!aim.equals(t)) set_at_target(a, t, aim);
        return true;
    }

    void at_check(ClassNode c) {
        if (GAME_JARS.isEmpty()) return;
        String tgt = mixin_target(c);
        ClassNode tc = tgt == null ? null : code7(tgt);
        if (tc == null) return;
        for (MethodNode m : c.methods) for (List<AnnotationNode> l : Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) {
            if (l == null) continue;
            for (AnnotationNode a : l) {
                if (!(a.desc.startsWith("Lorg/spongepowered/asm/mixin/injection/") || a.desc.startsWith("Lcom/llamalad7/mixinextras/injector/")) || a.values == null) continue;
                List<MethodNode> in = new ArrayList<>();
                boolean any = false, wild = false;
                for (int i = 0; i + 1 < a.values.size(); i += 2) if (a.values.get(i).equals("method") && a.values.get(i + 1) instanceof List) for (Object o : (List<?>) a.values.get(i + 1)) {
                    String s = (String) o, nm = s.contains("(") ? s.substring(0, s.indexOf('(')) : s, ds = s.contains("(") ? s.substring(s.indexOf('(')) : null;
                    any = true;
                    if (nm.contains("*")) wild = true;
                    for (MethodNode tm : tc.methods) if (tm.name.equals(nm) && (ds == null || tm.desc.equals(ds))) in.add(tm);
                }
                if (!any || wild || in.isEmpty()) continue;
                for (String t : at_targets(a)) {
                    if (!t.startsWith("L") || t.indexOf(';') < 0) continue;

                    if (at_ignores_target(a, t)) continue;
                    String owner = t.substring(1, t.indexOf(';')), rest = t.substring(t.indexOf(';') + 1);
                    int p = rest.indexOf('('), f = rest.indexOf(':');
                    if (p < 0 && f < 0 || rest.isEmpty()) continue;
                    boolean hit = false;
                    for (MethodNode tm : in) for (AbstractInsnNode x : tm.instructions) {
                        if (p >= 0 && x instanceof MethodInsnNode) { MethodInsnNode y = (MethodInsnNode) x; hit |= y.owner.equals(owner) && y.name.equals(rest.substring(0, p)) && y.desc.equals(rest.substring(p)); }
                        if (p < 0 && x instanceof FieldInsnNode) { FieldInsnNode y = (FieldInsnNode) x; hit |= y.owner.equals(owner) && y.name.equals(rest.substring(0, f)) && y.desc.equals(rest.substring(f + 1)); }
                    }
                    if (!hit && BACK && p < 0 && redirect_getter(a, m, in, owner, rest.substring(0, f), rest.substring(f + 1), t)) { rewired++; continue; }
                    if (!hit && BACK && a.desc.equals(INJECT) && at_spot(a, tgt, in, t)) { rewired++; continue; }
                    if (!hit && BACK) {
                        String to = at_reaim(a, in, owner, rest, p, f);
                        if (to != null) { set_at_target(a, t, to); rewired++; continue; }
                    }
                    if (!hit && BACK && p >= 0 && plain_invoke(a, t)) {
                        String to = a.desc.equals(INJECT) ? at_moved(tgt, in, t) : null;
                        if (to != null) { set_at_target(a, t, to); rewired++; continue; }
                        if (at_pulled_out(a, m, tc, in, t, owner, rest, p, f)) { rewired++; continue; }
                    }

                    if (!hit && BACK && p >= 0 && a.desc.equals(INJECT) && !plain_invoke(a, t) && plain_invoke(a, t, true) && at_pulled_out(a, m, tc, in, t, owner, rest, p, f)) { rewired++; continue; }
                    if (!hit) SILENT_HOOKS.add(c.name + "." + m.name + ": " + tgt.substring(tgt.lastIndexOf('/') + 1) + "." + in.get(0).name + " never gets to " + t);
                }
            }
        }
    }

    static final String GEN_PKG = "net/minecraft/core/world/generate/";
    static boolean gen_type(String n) { return n.startsWith(GEN_PKG) && !n.startsWith(GEN_PKG + "feature/"); }
    boolean take_turns(ClassNode c, boolean mixin) {
        if ((c.access & Opcodes.ACC_INTERFACE) != 0) return false;
        List<MethodNode> l = new ArrayList<>();
        if (mixin) {
            boolean in = false;
            for (String t : mixin_targets(c)) in |= gen_type(t);
            if (!in) return false;
            for (MethodNode m : c.methods) if (shadow_of(m.visibleAnnotations, m.invisibleAnnotations) == null && (hook_handler(m) || overwrites(m))) l.add(m);
        } else {

            List<String> up = new ArrayList<>();
            String s = c.superName;
            Set<String> seen = new HashSet<>();
            List<String> it = new ArrayList<>(c.interfaces);
            while (s != null && own.containsKey(s) && seen.add(s)) { it.addAll(own.get(s).interfaces); s = own.get(s).superName; }
            if (s != null && game(s)) up.addAll(ancestors(s));
            for (String i : it) if (game(i)) up.addAll(ancestors(i));
            up.removeIf(n -> !gen_type(n) || n.endsWith("Decorator") || !g7.containsKey(n));
            if (up.isEmpty() || !keeps(c.name, new HashSet<>())) return false;
            for (MethodNode m : c.methods) {
                if ((m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE)) != 0 || m.name.startsWith("<")) continue;
                for (String n : up) if (has(g7.get(n), m)) { l.add(m); break; }
            }
        }
        boolean any = false;
        for (MethodNode m : l) if (m.instructions != null && m.instructions.size() > 0 && !m.name.startsWith("<")) { turn_round(c, m); any = true; }
        return any;
    }
    static boolean has(ClassNode k, MethodNode m) { for (MethodNode e : k.methods) if (e.name.equals(m.name) && e.desc.equals(m.desc)) return true; return false; }
    static boolean overwrites(MethodNode m) {
        for (List<AnnotationNode> l : Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) if (l != null)
            for (AnnotationNode a : l) if (a.desc.equals("Lorg/spongepowered/asm/mixin/Overwrite;")) return true;
        return false;
    }
    static List<String> mixin_targets(ClassNode c) {
        List<String> r = new ArrayList<>();
        for (List<AnnotationNode> l : Arrays.asList(c.visibleAnnotations, c.invisibleAnnotations)) if (l != null)
            for (AnnotationNode a : l) if (a.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;") && a.values != null)
                for (int i = 0; i < a.values.size(); i += 2) if (a.values.get(i + 1) instanceof List)
                    for (Object t : (List<?>) a.values.get(i + 1)) { if (t instanceof Type) r.add(((Type) t).getInternalName()); else if (a.values.get(i).equals("targets")) r.add(((String) t).replace('.', '/')); }
        return r;
    }

    boolean keeps(String n, Set<String> seen) {
        if (!seen.add(n) || !own.containsKey(n)) return false;
        ClassNode k = own.get(n);
        for (FieldNode f : k.fields) {
            if (f.desc.startsWith("Ljava/util/")) return true;
            Type t = Type.getType(f.desc);
            if (t.getSort() == Type.OBJECT && keeps(t.getInternalName(), seen)) return true;
        }
        for (MethodNode m : k.methods) if (m.instructions != null) for (AbstractInsnNode x : m.instructions) if (x instanceof FieldInsnNode) {
            FieldInsnNode f = (FieldInsnNode) x;
            if (f.desc.equals("Ljava/util/Random;") && f.owner.equals(GEN_PKG + "LargeFeature")) return true;
            if (!m.name.startsWith("<") && (f.getOpcode() == Opcodes.PUTFIELD || f.getOpcode() == Opcodes.PUTSTATIC) && own.containsKey(f.owner)) return true;
        }
        return k.superName != null && keeps(k.superName, seen);
    }

    final Set<String> churned = new HashSet<>();
    static final Set<String> CHURN = new HashSet<>(Arrays.asList("clear", "remove", "removeIf", "removeAll", "retainAll", "poll", "pollFirst", "pollLast", "pop", "removeFirst", "removeLast"));
    static boolean bag(String d) {
        if (!d.startsWith("Ljava/util/") || d.startsWith("Ljava/util/concurrent/")) return false;
        return d.endsWith("List;") || d.endsWith("Map;") || d.endsWith("Set;") || d.endsWith("Queue;") || d.endsWith("Deque;") || d.endsWith("Collection;") || d.endsWith("Stack;") || d.endsWith("Vector;");
    }
    void churn_scan(Map<String, byte[]> files) {
        churned.clear();
        Set<String> cand = new HashSet<>();
        for (String n : owed_file) {
            ClassNode k = own.get(n);
            if (k == null) continue;
            boolean mx = is_mixin(k);
            for (FieldNode f : k.fields) if (bag(f.desc) && ((f.access & Opcodes.ACC_STATIC) != 0 || mx) && shadow_of(f.visibleAnnotations, f.invisibleAnnotations) == null) cand.add(n + "." + f.name);
        }
        if (cand.isEmpty()) return;
        for (String n : owed_file) {
            ClassNode k = new ClassNode();
            new ClassReader(files.get(n + ".class")).accept(k, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            for (MethodNode m : k.methods) {
                if (m.instructions == null || m.name.equals("<clinit>")) continue;
                for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
                    if (!(in instanceof FieldInsnNode f) || in.getOpcode() != Opcodes.GETSTATIC && in.getOpcode() != Opcodes.GETFIELD || !cand.contains(f.owner + "." + f.name)) continue;
                    int seen = 0;
                    for (AbstractInsnNode x = in.getNext(); x != null && seen < 5; x = x.getNext()) {
                        if (x.getOpcode() < 0) continue;
                        seen++;
                        if (x instanceof FieldInsnNode) break;
                        if (!(x instanceof MethodInsnNode mi)) continue;
                        if (mi.owner.startsWith("java/util/") && CHURN.contains(mi.name)) churned.add(f.owner + "." + f.name);
                        break;
                    }
                }
            }
        }
    }
    boolean churn_turns(ClassNode c) {
        if (churned.isEmpty() || (c.access & Opcodes.ACC_INTERFACE) != 0) return false;
        boolean any = false;
        for (MethodNode m : c.methods) {
            if (m.instructions == null || m.instructions.size() == 0 || m.name.startsWith("<")) continue;
            boolean uses = false;
            for (AbstractInsnNode in : m.instructions) if (in instanceof FieldInsnNode f && churned.contains(f.owner + "." + f.name)) { uses = true; break; }
            if (uses) { turn_round(c, m, "#lists"); any = true; }
        }
        return any;
    }
    void turn_round(ClassNode c, MethodNode m) { turn_round(c, m, ""); }
    void turn_round(ClassNode c, MethodNode m, String tail) {
        int at = Math.max(m.maxLocals, (Type.getArgumentsAndReturnSizes(m.desc) >> 2) + 1);
        m.maxLocals = at + 2;
        LabelNode s0 = new LabelNode(), s1 = new LabelNode();
        for (AbstractInsnNode x : m.instructions.toArray()) if (x.getOpcode() >= Opcodes.IRETURN && x.getOpcode() <= Opcodes.RETURN) {
            m.instructions.insertBefore(x, new VarInsnNode(Opcodes.ALOAD, at));
            m.instructions.insertBefore(x, new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Miss", "turned", "(Ljava/lang/Object;)V", false));
        }
        InsnList go = new InsnList();
        String[] p = c.name.split("/");
        go.add(new LdcInsnNode((real_id != null ? real_id : p.length > 2 ? p[0] + "/" + p[1] : c.name) + tail));
        go.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Miss", "turn", "(Ljava/lang/String;)Ljava/lang/Object;", false));
        go.add(new VarInsnNode(Opcodes.ASTORE, at));
        go.add(s0);
        m.instructions.insert(go);
        m.instructions.add(s1);
        m.instructions.add(new VarInsnNode(Opcodes.ASTORE, at + 1));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, at));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Miss", "turned", "(Ljava/lang/Object;)V", false));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, at + 1));
        m.instructions.add(new InsnNode(Opcodes.ATHROW));
        m.tryCatchBlocks.add(new TryCatchBlockNode(s0, s1, s1, null));
        for (AbstractInsnNode i : m.instructions.toArray()) if (i instanceof FrameNode) m.instructions.remove(i);
    }

    boolean wrap(ClassNode c) { return wrap(c, false); }

    boolean wrap(ClassNode c, boolean every) {
        boolean any = false;
        for (MethodNode m : c.methods) {
            if (m.instructions == null || m.instructions.size() == 0 || !Type.getReturnType(m.desc).equals(Type.VOID_TYPE) || m.name.startsWith("<")) continue;
            boolean inject = every;
            for (List<AnnotationNode> l : Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations))
                if (l != null) for (AnnotationNode a : l) if (a.desc.equals("Lorg/spongepowered/asm/mixin/injection/Inject;")) inject = true;

            if (!inject && BACK && is_mixin(c) && m.visibleAnnotations == null && m.invisibleAnnotations == null
                    && (m.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC)) == 0) inject = true;
            if (!inject) continue;
            LabelNode s0 = new LabelNode(), s1 = new LabelNode(), h = new LabelNode();
            m.instructions.insert(s0);

            int tok = Math.max(m.maxLocals, (Type.getArgumentsAndReturnSizes(m.desc) >> 2) + 1);
            m.maxLocals = tok + 1;
            m.instructions.insert(new VarInsnNode(Opcodes.ISTORE, tok));
            m.instructions.insert(BACK ? new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Miss", "enter", "()I", false) : new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Miss", "drawing", "()Z", false));
            m.instructions.add(s1);
            m.instructions.add(h);
            m.instructions.add(new LdcInsnNode(c.name.substring(c.name.lastIndexOf('/') + 1) + "." + m.name));
            m.instructions.add(new VarInsnNode(Opcodes.ILOAD, tok));
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Miss", "caught", BACK ? "(Ljava/lang/Throwable;Ljava/lang/String;I)V" : "(Ljava/lang/Throwable;Ljava/lang/String;Z)V", false));
            m.instructions.add(new InsnNode(Opcodes.RETURN));
            m.maxStack = Math.max(m.maxStack, 3);
            pass_declared(m, s0, s1);
            m.tryCatchBlocks.add(new TryCatchBlockNode(s0, s1, h, "java/lang/Throwable"));

            for (AbstractInsnNode i : m.instructions.toArray()) if (i instanceof FrameNode) m.instructions.remove(i);
            any = true;
        }
        any |= wrap_modifiers(c);
        return any;
    }

    static final Set<String> TOO_BROAD = new HashSet<>(Arrays.asList("java/lang/Throwable", "java/lang/Exception", "java/lang/RuntimeException", "java/lang/Error"));
    void pass_declared(MethodNode m, LabelNode s0, LabelNode s1) {
        if (m.exceptions == null) return;
        for (String ex : m.exceptions) {
            if (TOO_BROAD.contains(ex)) continue;
            LabelNode hp = new LabelNode();
            m.instructions.add(hp);
            m.instructions.add(new InsnNode(Opcodes.ATHROW));
            m.tryCatchBlocks.add(new TryCatchBlockNode(s0, s1, hp, ex));
        }
    }

    static final Set<String> MODIFIERS = new HashSet<>(Arrays.asList("Lcom/llamalad7/mixinextras/injector/ModifyReturnValue;",
            "Lorg/spongepowered/asm/mixin/injection/ModifyVariable;", "Lorg/spongepowered/asm/mixin/injection/ModifyArg;",
            "Lorg/spongepowered/asm/mixin/injection/ModifyConstant;"));
    boolean wrap_modifiers(ClassNode c) {
        boolean any = false;
        for (MethodNode m : c.methods) {
            if (m.instructions == null || m.instructions.size() == 0 || m.name.startsWith("<")) continue;
            Type ret = Type.getReturnType(m.desc);
            Type[] args = Type.getArgumentTypes(m.desc);
            if (ret.equals(Type.VOID_TYPE) || args.length == 0 || !args[0].equals(ret)) continue;
            boolean mod = false;
            for (List<AnnotationNode> l : Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations))
                if (l != null) for (AnnotationNode a : l) if (MODIFIERS.contains(a.desc)) mod = true;
            if (!mod) continue;
            int first = (m.access & Opcodes.ACC_STATIC) != 0 ? 0 : 1;
            LabelNode s0 = new LabelNode(), s1 = new LabelNode(), h = new LabelNode();
            m.instructions.insert(s0);
            m.instructions.add(s1);
            m.instructions.add(h);
            m.instructions.add(new LdcInsnNode(c.name.substring(c.name.lastIndexOf('/') + 1) + "." + m.name));
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Miss", "caught", "(Ljava/lang/Throwable;Ljava/lang/String;)V", false));
            m.instructions.add(new VarInsnNode(ret.getOpcode(Opcodes.ILOAD), first));
            m.instructions.add(new InsnNode(ret.getOpcode(Opcodes.IRETURN)));
            pass_declared(m, s0, s1);
            m.tryCatchBlocks.add(new TryCatchBlockNode(s0, s1, h, "java/lang/Throwable"));
            for (AbstractInsnNode i : m.instructions.toArray()) if (i instanceof FrameNode) m.instructions.remove(i);
            m.maxStack = Math.max(m.maxStack, 2 + ret.getSize());
            any = true;
        }
        return any;
    }

    String common(String a, String b) {
        List<String> ca = chain(a), cb = chain(b);
        for (String x : ca) if (cb.contains(x)) return x;
        return "java/lang/Object";
    }
    List<String> chain(String n) {
        List<String> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        while (n != null && seen.add(n)) {
            out.add(n);
            ClassNode c = own.containsKey(n) ? own.get(n) : g7.containsKey(n) ? g7.get(n) : shim.get(n);
            if (c == null && (n.startsWith("java/") || n.startsWith("javax/"))) {

                try {
                    Class<?> k = Class.forName(n.replace('/', '.'), false, null);
                    n = k.getSuperclass() == null ? null : k.getSuperclass().getName().replace('.', '/');
                    continue;
                } catch (Throwable ignored) { }
            }
            n = c == null ? null : c.superName;
        }
        return out;
    }

    static final List<String> GAME_JARS = new ArrayList<>();
    static final Map<String, ClassNode> CODE7 = new HashMap<>();
    static synchronized ClassNode code7(String owner) {
        if (CODE7.containsKey(owner)) return CODE7.get(owner);
        ClassNode c = null;
        for (String j : GAME_JARS) {
            try (ZipFile z = new ZipFile(j)) {
                ZipEntry e = z.getEntry(owner + ".class");
                if (e == null) continue;
                c = new ClassNode();
                new ClassReader(z.getInputStream(e)).accept(c, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                break;
            } catch (IOException ignored) { }
        }
        Passes.see(c);
        CODE7.put(owner, c);
        return c;
    }

    static ClassNode code7_vars(String owner) {
        for (String j : GAME_JARS) {
            try (ZipFile z = new ZipFile(j)) {
                ZipEntry e = z.getEntry(owner + ".class");
                if (e == null) continue;
                ClassNode c = new ClassNode();
                new ClassReader(z.getInputStream(e)).accept(c, ClassReader.SKIP_FRAMES);
                Passes.see(c);
                return c;
            } catch (IOException ignored) { }
        }
        return null;
    }

    static final String WRAP_OP = "Lcom/llamalad7/mixinextras/injector/wrapoperation/WrapOperation;", OPERATION = "Lcom/llamalad7/mixinextras/injector/wrapoperation/Operation;";
    boolean own_way(ClassNode c, List<?> sel, ClassNode t) {
        Set<String> calls = new HashSet<>();
        for (Object so : sel) {
            String s = (String) so, nm = s.contains("(") ? s.substring(0, s.indexOf('(')) : s;
            for (MethodNode tm : t.methods) if (tm.name.equals(nm) && tm.instructions != null) for (AbstractInsnNode x : tm.instructions)
                if (x instanceof MethodInsnNode mi) calls.add(mi.owner + "." + mi.name + mi.desc);
        }
        for (MethodNode o : c.methods) for (List<AnnotationNode> l : Arrays.asList(o.visibleAnnotations, o.invisibleAnnotations)) if (l != null) for (AnnotationNode a : l) {
            if (!a.desc.equals("Lorg/spongepowered/asm/mixin/injection/Redirect;") || a.values == null) continue;
            List<?> s2 = null;
            Object at = null;
            for (int i = 0; i < a.values.size(); i += 2) { if (a.values.get(i).equals("method")) s2 = (List<?>) a.values.get(i + 1); if (a.values.get(i).equals("at")) at = a.values.get(i + 1); }
            if (s2 == null || Collections.disjoint(s2, sel) || !(at instanceof AnnotationNode an) || an.values == null) continue;
            String tg = null;
            for (int i = 0; i < an.values.size(); i += 2) if (an.values.get(i).equals("target")) tg = (String) an.values.get(i + 1);
            if (tg == null || !tg.startsWith("L") || !tg.contains(";") || !tg.contains("(")) continue;
            String k = tg.substring(1, tg.indexOf(';')) + "." + tg.substring(tg.indexOf(';') + 1);
            if (calls.contains(k)) continue;
            String pre = k.substring(0, k.indexOf('(') + 1);
            for (String cl : calls) if (cl.startsWith(pre)) return true;
        }
        return false;
    }

    void moved_wraps(ClassNode c) {
        if (cur_class == null || GAME_JARS.isEmpty()) return;
        ClassNode t = code7(cur_class);
        if (t == null) return;
        List<MethodNode> add = new ArrayList<>();
        for (MethodNode m : c.methods) {
            for (List<AnnotationNode> l : Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) {
                if (l == null) continue;
                for (Iterator<AnnotationNode> it = l.iterator(); it.hasNext(); ) {
                    AnnotationNode a = it.next();
                    if (!a.desc.equals(WRAP_OP) || a.values == null) continue;
                    List<?> sel = null, at = null;
                    for (int i = 0; i < a.values.size(); i += 2) {
                        if (a.values.get(i).equals("method")) sel = (List<?>) a.values.get(i + 1);
                        if (a.values.get(i).equals("at")) at = a.values.get(i + 1) instanceof List ? (List<?>) a.values.get(i + 1) : List.of(a.values.get(i + 1));
                    }
                    if (sel == null || at == null || at.isEmpty()) continue;
                    AnnotationNode an = (AnnotationNode) at.get(0);
                    String target = null;
                    for (int i = 0; an.values != null && i < an.values.size(); i += 2) if (an.values.get(i).equals("target")) target = (String) an.values.get(i + 1);
                    if (target == null || !target.startsWith("L") || !target.contains(";")) continue;
                    String towner = target.substring(1, target.indexOf(';'));
                    if (!target.substring(target.indexOf(';') + 1).contains("(")) continue;
                    String rest = target.substring(target.indexOf(';') + 1), tname = rest.substring(0, rest.indexOf('(')), tdesc = rest.substring(rest.indexOf('('));
                    MethodInsnNode ctor = null;
                    boolean has = false, one = true;
                    for (Object so : sel) {
                        String s = (String) so, nm = s.contains("(") ? s.substring(0, s.indexOf('(')) : s;
                        for (MethodNode tm : t.methods) if (tm.name.equals(nm) && tm.instructions != null) for (AbstractInsnNode x : tm.instructions) {
                            if (!(x instanceof MethodInsnNode mi) || !mi.owner.equals(towner)) continue;
                            if (mi.name.equals(tname) && mi.desc.equals(tdesc)) has = true;
                            else if (mi.name.equals("<init>")) { if (ctor != null) one = false; ctor = mi; }
                        }
                    }
                    if (has || ctor == null || !one) continue;

                    if (!OLD_C.isEmpty() && own_way(c, sel, t)) { it.remove(); DEAD_HOOKS.add(c.name + "." + m.name + ": release does it itself"); continue; }
                    it.remove();
                    boolean stat = (m.access & Opcodes.ACC_STATIC) != 0;
                    MethodNode b = new MethodNode(Opcodes.ACC_PRIVATE | (stat ? Opcodes.ACC_STATIC : 0), "oh$moved_" + m.name, "(Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V", null, null);
                    AnnotationNode inj = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
                    AnnotationNode at2 = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");

                    AbstractInsnNode nx = ctor.getNext();
                    while (nx != null && nx.getOpcode() < 0) nx = nx.getNext();
                    if (nx instanceof FieldInsnNode fs && (fs.getOpcode() == Opcodes.PUTFIELD || fs.getOpcode() == Opcodes.PUTSTATIC))
                        at2.values = new ArrayList<>(List.of("value", "FIELD", "target", "L" + fs.owner + ";" + fs.name + ":" + fs.desc, "opcode", fs.getOpcode(), "shift", new String[] { "Lorg/spongepowered/asm/mixin/injection/At$Shift;", "AFTER" }));
                    else at2.values = new ArrayList<>(List.of("value", "INVOKE", "target", "L" + towner + ";<init>" + ctor.desc, "shift", new String[] { "Lorg/spongepowered/asm/mixin/injection/At$Shift;", "AFTER" }));
                    inj.values = new ArrayList<>(List.of("method", new ArrayList<>(sel), "at", new ArrayList<>(List.of(at2)), "require", 0));
                    b.visibleAnnotations = new ArrayList<>(List.of(inj));
                    if (!stat) b.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    for (Type p : Type.getArgumentTypes(m.desc)) {
                        if (p.getDescriptor().equals(OPERATION)) {
                            b.instructions.add(new TypeInsnNode(Opcodes.NEW, "openhouse/v7/NoOp"));
                            b.instructions.add(new InsnNode(Opcodes.DUP));
                            b.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "openhouse/v7/NoOp", "<init>", "()V", false));
                        } else b.instructions.add(zero(p));
                    }
                    b.instructions.add(new MethodInsnNode(stat ? Opcodes.INVOKESTATIC : Opcodes.INVOKEVIRTUAL, c.name, m.name, m.desc, false));
                    Type r = Type.getReturnType(m.desc);
                    if (r.getSize() == 1) b.instructions.add(new InsnNode(Opcodes.POP)); else if (r.getSize() == 2) b.instructions.add(new InsnNode(Opcodes.POP2));
                    b.instructions.add(new InsnNode(Opcodes.RETURN));
                    b.maxStack = Type.getArgumentsAndReturnSizes(m.desc) + 4;
                    b.maxLocals = stat ? 1 : 2;
                    add.add(b);
                    rewired++;
                }
            }
        }
        c.methods.addAll(add);
    }

    static AbstractInsnNode zero(Type p) {
        switch (p.getSort()) {
            case Type.LONG: return new InsnNode(Opcodes.LCONST_0);
            case Type.FLOAT: return new InsnNode(Opcodes.FCONST_0);
            case Type.DOUBLE: return new InsnNode(Opcodes.DCONST_0);
            case Type.OBJECT: case Type.ARRAY: return new InsnNode(Opcodes.ACONST_NULL);
            default: return new InsnNode(Opcodes.ICONST_0);
        }
    }

    void drop_layer_bridges(ClassNode c) {
        if (!is_mixin(c)) return;
        c.methods.removeIf(m -> {
            if ((m.access & Opcodes.ACC_BRIDGE) == 0 || m.instructions == null) return false;
            for (AbstractInsnNode i : m.instructions)
                if (i instanceof TypeInsnNode t && i.getOpcode() == Opcodes.CHECKCAST && t.desc.startsWith(LAYER)) return true;
            return false;
        });
    }

    void soften(ClassNode c) {

        for (List<AnnotationNode> l : Arrays.asList(c.visibleAnnotations, c.invisibleAnnotations)) if (l != null) for (AnnotationNode a : l)
            if (a.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;") && a.values != null) for (int i = 0; i < a.values.size(); i += 2)
                if (a.values.get(i).equals("targets") && a.values.get(i + 1) instanceof List) {
                    List<Object> t = new ArrayList<>((List<?>) a.values.get(i + 1));
                    for (int k = 0; k < t.size(); k++) t.set(k, moved(((String) t.get(k)).replace('.', '/')).replace('/', '.'));
                    a.values.set(i + 1, t);
                }
        final_sels.clear();

        String own_tg = mixin_target(c);
        if (own_tg != null && own_tg.equals(c.superName) && g7.get(own_tg) != null && g7.get(own_tg).superName != null) c.superName = g7.get(own_tg).superName;
        reselect(c);
        if (BACK) split_hooks(c);
        drop_layer_bridges(c);
        for (MethodNode m : c.methods) for (List<AnnotationNode> l : Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations))
            if (l != null) for (AnnotationNode a : l) rename_strings(a);
        accessors(c);
        shadows(c);
        if (BACK) drop_lost_overwrites(c);
        overwrites(c);
        if (BACK) back_sites(c);
        if (BACK) creative_loop(c);
        moved_wraps(c);
        if (BACK) back_pins(c);
        if (BACK) back_ctors(c);
        if (BACK) back_sels(c);
        if (BACK) back_guards(c);
        if (BACK) back_values(c);
        if (BACK) back_wraps(c);
        if (BACK) wrap_new_owner(c);
        if (BACK) call_shapes(c);
        if (BACK) calls_pulled_out(c);
        if (BACK) back_calls(c);
        if (BACK) gate_pulled(c);
        if (BACK) back_arg(c);
        if (BACK) back_kept(c);
        if (BACK) back_light(c);
        if (BACK) back_returns(c);
        if (BACK) rehome(c);
        if (BACK) part_anchor(c);
        call_hooks(c);
        hooks(c);
        if (BACK) const_field(c);
        if (BACK) ctor_tail(c);
        at_check(c);
        if (BACK) override_copies(c);
        if (BACK) locals_fit(c);
        if (BACK) value_fit(c);
        orphans(c);
        for (MethodNode m : c.methods) {
            for (List<AnnotationNode> l : Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) {
                if (l == null) continue;
                for (AnnotationNode a : l) {
                    if (!a.desc.startsWith("Lorg/spongepowered/asm/mixin/injection/") && !a.desc.startsWith("Lcom/llamalad7/mixinextras/injector/")) continue;
                    if (a.values == null) a.values = new ArrayList<>();
                    set(a, "require", 0);
                    set(a, "expect", 0);
                }
            }
        }
    }

    static final String ACCESSOR = "Lorg/spongepowered/asm/mixin/gen/Accessor;", INVOKER = "Lorg/spongepowered/asm/mixin/gen/Invoker;";

    static Map<String, List<String[]>> G8F;
    static synchronized List<String[]> g8_fields(String owner) {
        if (G8F == null) {
            G8F = new HashMap<>();
            try (InputStream in = table("fields")) {
                if (in != null) for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                    String[] t = l.trim().split(" ");
                    List<String[]> fs = new ArrayList<>();
                    for (int i = 1; i < t.length; i++) { String[] p = t[i].split(":"); if (p.length >= 2) fs.add(new String[] { p[0], p[1], p.length > 2 ? "s" : "" }); }
                    G8F.put(t[0], fs);
                }
            } catch (IOException ignored) { }
        }
        List<String[]> l = G8F.get(owner);
        if (l == null && G8.containsKey(owner) && !G8.get(owner).fields.isEmpty()) {
            l = new ArrayList<>();
            for (FieldNode f : G8.get(owner).fields) l.add(new String[] { f.name, f.desc, (f.access & Opcodes.ACC_STATIC) != 0 ? "s" : "" });
        }
        return l;
    }

    static String renamed_field(Map<String, ClassNode> g7, String owner, String name, String desc, boolean stat) {
        for (String o = owner; o != null; ) {
            List<String[]> f8 = g8_fields(o);
            ClassNode c7 = g7.get(o);
            if (f8 != null && c7 != null) {
                boolean here = false;
                for (String[] f : f8) here |= f[0].equals(name) && f[1].equals(desc);
                if (here) {
                    Set<String> n7 = new HashSet<>(), n8 = new HashSet<>();
                    for (FieldNode f : c7.fields) n7.add(f.name);
                    for (String[] f : f8) n8.add(f[0]);
                    List<String> l8 = new ArrayList<>(), l7 = new ArrayList<>();
                    for (String[] f : f8) if (f[1].equals(desc) && f[2].isEmpty() != stat && !n7.contains(f[0])) l8.add(f[0]);
                    for (FieldNode f : c7.fields) if (f.desc.equals(desc) && ((f.access & Opcodes.ACC_STATIC) != 0) == stat && !n8.contains(f.name)) l7.add(f.name);
                    int i = l8.indexOf(name);
                    return i >= 0 && l8.size() == l7.size() ? l7.get(i) : null;
                }
            }
            ClassNode n = G8.get(o);
            o = n != null ? n.superName : c7 != null ? c7.superName : null;
        }
        return null;
    }
    void accessors(ClassNode c) {
        if ((c.access & Opcodes.ACC_INTERFACE) == 0 || cur_class == null) return;
        ClassNode t = g7.get(cur_class);
        List<MethodNode> dead = new ArrayList<>();
        for (MethodNode m : c.methods) {
            for (List<AnnotationNode> l : Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) {
                if (l == null) continue;
                for (Iterator<AnnotationNode> it = l.iterator(); it.hasNext(); ) {
                    AnnotationNode a = it.next();
                    boolean acc = a.desc.equals(ACCESSOR);
                    if (!acc && !a.desc.equals(INVOKER)) continue;
                    String named = null;
                    if (a.values != null) for (int i = 0; i < a.values.size(); i += 2) if (a.values.get(i).equals("value")) named = (String) a.values.get(i + 1);
                    boolean stat = (m.access & Opcodes.ACC_STATIC) != 0;
                    if (acc) {
                        Type[] args = Type.getArgumentTypes(m.desc);
                        String fd = args.length == 0 ? Type.getReturnType(m.desc).getDescriptor() : args[0].getDescriptor();
                        String fn = named != null ? named : accessor_field(m.name);
                        if (t == null || has_own_field(t, fn, fd)) continue;
                        String rn = renamed_field(g7, cur_class, fn, fd, stat);
                        if (rn != null) { if (a.values == null) a.values = new ArrayList<>(); set(a, "value", rn); rewired++; continue; }
                        FieldNode only = null;
                        int n = 0;
                        for (FieldNode f : t.fields) if (f.desc.equals(fd) && ((f.access & Opcodes.ACC_STATIC) != 0) == stat) { only = f; n++; }
                        if (n == 1) { if (a.values == null) a.values = new ArrayList<>(); set(a, "value", only.name); rewired++; continue; }
                    } else {
                        String mn = named != null ? named : accessor_method(m.name);

                        Type rt = Type.getReturnType(m.desc);
                        if (mn.equals("<init>") || stat && rt.getSort() == Type.OBJECT && rt.getInternalName().equals(cur_class)) continue;
                        if (t == null || find(cur_class, mn, m.desc) != null) continue;
                    }

                    dead.add(m);
                    DEAD_ACC.add(c.name + "." + m.name + m.desc);
                    if (!acc && !stat) DEAD_INV.put(c.name + "." + m.name + m.desc, cur_class + " " + (named != null ? named : accessor_method(m.name)));
                    stubbed++;
                }
            }
        }
        c.methods.removeAll(dead);
    }

    boolean accessor_as_field(MethodNode in_m, MethodInsnNode x, ClassNode oc, MethodNode om, String where) {
        AnnotationNode acc = null;
        for (List<AnnotationNode> l : Arrays.asList(om.visibleAnnotations, om.invisibleAnnotations)) if (l != null) for (AnnotationNode a : l) if (a.desc.equals(ACCESSOR)) acc = a;
        String tgt = acc == null ? null : mixin_target(oc);
        if (tgt == null) return false;
        String named = null;
        if (acc.values != null) for (int i = 0; i < acc.values.size(); i += 2) if (acc.values.get(i).equals("value")) named = (String) acc.values.get(i + 1);
        Type[] args = Type.getArgumentTypes(om.desc);
        boolean getter = args.length == 0, stat = (om.access & Opcodes.ACC_STATIC) != 0;
        if (!getter && args.length != 1) return false;
        String fd = getter ? Type.getReturnType(om.desc).getDescriptor() : args[0].getDescriptor();
        String fn = named != null ? named : accessor_field(om.name);
        int op = stat ? (getter ? Opcodes.GETSTATIC : Opcodes.PUTSTATIC) : (getter ? Opcodes.GETFIELD : Opcodes.PUTFIELD);
        FieldInsnNode f = new FieldInsnNode(op, tgt, fn, fd);
        AbstractInsnNode r = over_field(f);
        if (r == null && (DEAD_ACC.contains(x.owner + "." + x.name + x.desc) || accessor_dead(oc, om))) {
            String was = f.owner + f.name + f.desc;
            MethodNode keep = cur_m;
            cur_m = in_m;
            r = field(f, where);
            cur_m = keep;
            if (r == null && !was.equals(f.owner + f.name + f.desc)) r = f;

            if (r != null && !(r instanceof MethodInsnNode && ((MethodInsnNode) r).owner.startsWith("openhouse/v7/S")) && r != f) r = null;
        }
        if (r == null) return false;
        InsnList il = new InsnList();
        String cast = known_class(tgt) ? tgt : moved(tgt);
        if (!stat && getter) il.add(new TypeInsnNode(Opcodes.CHECKCAST, cast));
        else if (!stat) {

            Type vt = Type.getType(fd);
            int t = in_m.maxLocals;
            in_m.maxLocals += vt.getSize();
            il.add(new VarInsnNode(vt.getOpcode(Opcodes.ISTORE), t));
            il.add(new TypeInsnNode(Opcodes.CHECKCAST, cast));
            il.add(new VarInsnNode(vt.getOpcode(Opcodes.ILOAD), t));
        }
        il.add(r);
        in_m.instructions.insertBefore(x, il);
        in_m.instructions.remove(x);
        in_m.maxStack += 1;
        rewired++;
        return true;
    }

    static final Set<String> DEAD_ACC = java.util.concurrent.ConcurrentHashMap.newKeySet();

    static final Map<String, String> DEAD_INV = new java.util.concurrent.ConcurrentHashMap<>();
    String[] inv_stand_in(MethodInsnNode x, ClassNode oc, MethodNode om) {
        String t = DEAD_INV.get(x.owner + "." + x.name + x.desc);

        if (t == null && om != null && (om.access & Opcodes.ACC_STATIC) == 0) {
            String tgt = mixin_target(oc);
            for (List<AnnotationNode> l : Arrays.asList(om.visibleAnnotations, om.invisibleAnnotations)) if (l != null && tgt != null) for (AnnotationNode a : l) if (a.desc.equals(INVOKER)) {
                String named = null;
                if (a.values != null) for (int i = 0; i < a.values.size(); i += 2) if (a.values.get(i).equals("value")) named = (String) a.values.get(i + 1);
                t = tgt + " " + (named != null ? named : accessor_method(om.name));
            }
        }
        if (t == null || x.getOpcode() != Opcodes.INVOKEINTERFACE) return null;
        String tgt = t.substring(0, t.indexOf(' ')), mn = t.substring(t.indexOf(' ') + 1);
        ClassNode sc = shim.get("openhouse/v7/S" + tgt.substring(tgt.lastIndexOf('/') + 1));
        if (sc == null) return null;
        String d = "(Ljava/lang/Object;" + x.desc.substring(1);
        for (MethodNode s : sc.methods) if (s.name.equals(mn) && s.desc.equals(d) && (s.access & Opcodes.ACC_STATIC) != 0) return new String[] { sc.name, s.name, s.desc };
        return null;
    }

    boolean accessor_dead(ClassNode iface, MethodNode m) {
        if (DEAD_ACC.contains(iface.name + "." + m.name + m.desc)) return true;
        String tgt = null;
        for (List<AnnotationNode> l : Arrays.asList(iface.visibleAnnotations, iface.invisibleAnnotations)) if (l != null) for (AnnotationNode a : l)
            if (a.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;") && a.values != null) for (int i = 0; i < a.values.size(); i += 2)
                if (a.values.get(i).equals("value") && a.values.get(i + 1) instanceof List && !((List<?>) a.values.get(i + 1)).isEmpty())
                    tgt = ((Type) ((List<?>) a.values.get(i + 1)).get(0)).getInternalName();
        ClassNode t = tgt == null ? null : g7.get(tgt);

        if (t == null && tgt != null && BACK) t = g7.get(tgt = moved(tgt));
        if (t == null) return false;
        for (List<AnnotationNode> l : Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) {
            if (l == null) continue;
            for (AnnotationNode a : l) {
                boolean acc = a.desc.equals(ACCESSOR);
                if (!acc && !a.desc.equals(INVOKER)) continue;
                String named = null;
                if (a.values != null) for (int i = 0; i < a.values.size(); i += 2) if (a.values.get(i).equals("value")) named = (String) a.values.get(i + 1);
                boolean stat = (m.access & Opcodes.ACC_STATIC) != 0;
                if (acc) {
                    Type[] args = Type.getArgumentTypes(m.desc);
                    String fd = args.length == 0 ? Type.getReturnType(m.desc).getDescriptor() : args[0].getDescriptor();
                    String fn = named != null ? named : accessor_field(m.name);
                    if (has_own_field(t, fn, fd) || renamed_field(g7, tgt, fn, fd, stat) != null) return false;
                    int n = 0;
                    for (FieldNode f : t.fields) if (f.desc.equals(fd) && ((f.access & Opcodes.ACC_STATIC) != 0) == stat) n++;
                    return n != 1;
                }
                String mn = named != null ? named : accessor_method(m.name);
                Type rt = Type.getReturnType(m.desc);
                if (mn.equals("<init>") || stat && rt.getSort() == Type.OBJECT && rt.getInternalName().equals(tgt)) return false;
                return find(tgt, mn, m.desc) == null;
            }
        }
        return false;
    }

    static final String SHADOW = "Lorg/spongepowered/asm/mixin/Shadow;", UNIQUE = "Lorg/spongepowered/asm/mixin/Unique;";
    final Set<String> colls = new HashSet<>();

    boolean parent_private(ClassNode c, FieldNode f, AnnotationNode sh) {
        if (!(f.desc.startsWith("L") || f.desc.startsWith("["))) return false;
        ClassNode me = g7.get(cur_class);
        if (me == null) return false;
        for (FieldNode t : me.fields) if (t.name.equals(f.name)) return false;
        String at = null;
        for (String o = me.superName; o != null && g7.containsKey(o) && at == null; o = g7.get(o).superName)
            for (FieldNode t : g7.get(o).fields) if (t.name.equals(f.name) && t.desc.equals(f.desc)) {
                if ((t.access & Opcodes.ACC_PRIVATE) == 0 || (t.access & Opcodes.ACC_STATIC) != 0) return false;
                at = o;
            }
        if (at == null) return false;
        for (MethodNode m : c.methods) if (m.instructions != null) for (AbstractInsnNode in : m.instructions.toArray()) {
            if (!(in instanceof FieldInsnNode)) continue;
            FieldInsnNode fx = (FieldInsnNode) in;
            if (!fx.owner.equals(c.name) || !fx.name.equals(f.name) || !fx.desc.equals(f.desc)) continue;
            InsnList r = new InsnList();
            r.add(new LdcInsnNode(at.replace('/', '.')));
            r.add(new LdcInsnNode(f.name));
            if (in.getOpcode() == Opcodes.GETFIELD) {
                r.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Miss", "above", "(Ljava/lang/Object;Ljava/lang/String;Ljava/lang/String;)Ljava/lang/Object;", false));
                r.add(new TypeInsnNode(Opcodes.CHECKCAST, f.desc.startsWith("L") ? f.desc.substring(1, f.desc.length() - 1) : f.desc));
            } else if (in.getOpcode() == Opcodes.PUTFIELD) {
                r.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Miss", "above_set", "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/String;Ljava/lang/String;)V", false));
            } else continue;
            m.instructions.insertBefore(in, r);
            m.instructions.remove(in);
            m.maxStack += 2;
        }
        f.access = f.access & ~(Opcodes.ACC_FINAL | Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED) | Opcodes.ACC_PRIVATE;
        sh.desc = UNIQUE; sh.values = null;
        return true;
    }

    void shadows(ClassNode c) {
        if ((c.access & Opcodes.ACC_INTERFACE) != 0 || cur_class == null || !g7.containsKey(cur_class)) return;
        Map<String, String> renamed = new HashMap<>();
        for (FieldNode f : c.fields) {
            AnnotationNode sh = shadow_of(f.visibleAnnotations, f.invisibleAnnotations);
            if (sh == null) { if (BACK && twin_shadow(c, f)) rewired++; continue; }
            boolean stat = (f.access & Opcodes.ACC_STATIC) != 0;
            if (BACK && !stat && parent_private(c, f, sh)) { rewired++; continue; }
            if (has_field(cur_class, f.name, f.desc)) {
                if (flip_static(c, f, stat)) rewired++;
                if (BACK && mutable_shadow(c, f)) rewired++;
                continue;
            }

            if (!OLD_F.isEmpty()) {
                String on = null;
                for (String anc : ancestors(cur_class)) {
                    on = OLD_F.get(anc + " " + f.name + " " + f.desc);
                    if (on == null) on = OLD_F.get(anc + " " + f.name + " " + to_target(f.desc));
                    if (on != null) break;
                }
                if (on != null && on.indexOf(' ') < 0 && has_field(cur_class, on, f.desc)) { renamed.put(f.name + " " + f.desc, on); f.name = on; rewired++; continue; }
            }
            FieldNode only = null;
            int n = 0;
            for (String o = cur_class; o != null && g7.containsKey(o); o = g7.get(o).superName)
                for (FieldNode t : g7.get(o).fields) if (t.desc.equals(f.desc) && ((t.access & Opcodes.ACC_STATIC) != 0) == stat) { only = t; n++; }
            String rn = n == 1 ? null : renamed_field(g7, cur_class, f.name, f.desc, stat);

            String to = n == 1 ? only.name : rn;
            if (to != null) for (FieldNode o : c.fields) if (o != f && o.name.equals(to) && o.desc.equals(f.desc)) { n = 0; rn = null; }
            if (n == 1) { renamed.put(f.name + " " + f.desc, only.name); f.name = only.name; rewired++; }
            else if (rn != null) { renamed.put(f.name + " " + f.desc, rn); f.name = rn; rewired++; }
            else if (retyped_shadow(c, f, stat)) rewired++;
            else if (BACK && shadow_getter(c, f, stat)) rewired++;
            else if (BACK && shadow_standin(c, f, stat)) rewired++;
            else {

                f.access = f.access & ~(Opcodes.ACC_FINAL | Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED) | Opcodes.ACC_PRIVATE;
                sh.desc = UNIQUE; sh.values = null; stubbed++;
                if (BACK && (f.access & Opcodes.ACC_STATIC) == 0) lost.add(f.name + " " + f.desc);
                if (stat && EMPTY_OF.containsKey(f.desc)) colls.add(f.name + " " + f.desc);
            }
        }

        for (MethodNode m : c.methods) if (m.instructions != null) for (AbstractInsnNode in : m.instructions.toArray())
            if (in instanceof FieldInsnNode && in.getOpcode() == Opcodes.PUTSTATIC && ((FieldInsnNode) in).owner.equals(c.name)) colls.remove(((FieldInsnNode) in).name + " " + ((FieldInsnNode) in).desc);
        if (!colls.isEmpty()) for (MethodNode m : c.methods) if (m.instructions != null) for (AbstractInsnNode in : m.instructions.toArray()) {
            if (!(in instanceof FieldInsnNode) || in.getOpcode() != Opcodes.GETSTATIC) continue;
            FieldInsnNode fx = (FieldInsnNode) in;
            if (!fx.owner.equals(c.name) || !colls.contains(fx.name + " " + fx.desc)) continue;
            InsnList r = new InsnList();
            r.add(new LdcInsnNode(cur_class + "." + fx.name));
            r.add(new LdcInsnNode(EMPTY_OF.get(fx.desc).replace('/', '.')));
            r.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Missing", "coll", "(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/Object;", false));
            r.add(new TypeInsnNode(Opcodes.CHECKCAST, fx.desc.substring(1, fx.desc.length() - 1)));
            m.instructions.insertBefore(fx, r);
            m.instructions.remove(fx);
            m.maxStack += 2;
            rewired++;
        }
        colls.clear();
        if (!renamed.isEmpty()) for (MethodNode m : c.methods) if (m.instructions != null) for (AbstractInsnNode in : m.instructions.toArray())
            if (in instanceof FieldInsnNode && ((FieldInsnNode) in).owner.equals(c.name)) {
                String r = renamed.get(((FieldInsnNode) in).name + " " + ((FieldInsnNode) in).desc);
                if (r != null) ((FieldInsnNode) in).name = r;
            }
        for (MethodNode m : c.methods) {
            if (m.name.startsWith("<")) continue;
            AnnotationNode sh = shadow_of(m.visibleAnnotations, m.invisibleAnnotations);
            if (sh == null) continue;
            String name = m.name.startsWith("shadow$") ? m.name.substring(7) : m.name;

            boolean above = false;
            if (find(cur_class, name, m.desc) != null) {
                if (!BACK || declared(cur_class, name, m.desc)) continue;
                above = true;
            }
            sh.desc = UNIQUE;
            sh.values = null;

            if ((m.access & Opcodes.ACC_STATIC) != 0) m.access = m.access & ~(Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED) | Opcodes.ACC_PRIVATE;
            boolean stat = (m.access & Opcodes.ACC_STATIC) != 0;
            m.access &= ~(Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE);
            m.instructions = new InsnList();
            m.tryCatchBlocks = new ArrayList<>();
            int slot = 0;
            if (!stat) m.instructions.add(new VarInsnNode(Opcodes.ALOAD, slot++));
            for (Type t : Type.getArgumentTypes(m.desc)) { m.instructions.add(new VarInsnNode(t.getOpcode(Opcodes.ILOAD), slot)); slot += t.getSize(); }
            MethodInsnNode x = new MethodInsnNode(stat ? Opcodes.INVOKESTATIC : Opcodes.INVOKEVIRTUAL, cur_class, name, m.desc, false);
            m.instructions.add(x);
            m.instructions.add(new InsnNode(Type.getReturnType(m.desc).getOpcode(Opcodes.IRETURN)));
            m.maxLocals = slot;
            m.maxStack = slot + 4;
            call(m, x, c.name);
            rewired++;
            if (above) {
                String was = m.name, now = "oh$up$" + name;
                for (MethodNode o : c.methods) if (o.instructions != null) for (AbstractInsnNode in : o.instructions.toArray())
                    if (in instanceof MethodInsnNode && ((MethodInsnNode) in).owner.equals(c.name) && ((MethodInsnNode) in).name.equals(was) && ((MethodInsnNode) in).desc.equals(m.desc)) ((MethodInsnNode) in).name = now;
                m.name = now;
            }
        }
    }
    boolean declared(String cls, String name, String desc) {
        ClassNode t = g7.get(cls);
        if (t != null) for (MethodNode e : t.methods) if (e.name.equals(name) && (e.desc.equals(desc) || e.desc.equals(to_target(desc)))) return true;
        return false;
    }

    boolean mutable_shadow(ClassNode c, FieldNode f) {
        FieldNode t = null;
        for (String o = cur_class; o != null && g7.containsKey(o) && t == null; o = g7.get(o).superName)
            for (FieldNode k : g7.get(o).fields) if (k.name.equals(f.name) && k.desc.equals(f.desc)) t = k;
        if (t == null || (t.access & Opcodes.ACC_FINAL) == 0) return false;
        boolean writes = false;
        for (MethodNode m : c.methods) if (m.instructions != null) for (AbstractInsnNode in : m.instructions)

            if (in instanceof FieldInsnNode && (in.getOpcode() == Opcodes.PUTFIELD || in.getOpcode() == Opcodes.PUTSTATIC) && (((FieldInsnNode) in).owner.equals(c.name) || ((FieldInsnNode) in).owner.equals(cur_class)) && ((FieldInsnNode) in).name.equals(f.name)) writes = true;
        if (!writes) return false;
        String mut = "Lorg/spongepowered/asm/mixin/Mutable;";
        for (List<AnnotationNode> l : Arrays.asList(f.visibleAnnotations, f.invisibleAnnotations)) if (l != null) for (AnnotationNode a : l) if (a.desc.equals(mut)) return false;
        if (f.visibleAnnotations == null) f.visibleAnnotations = new ArrayList<>();
        f.visibleAnnotations.add(new AnnotationNode(mut));
        f.access &= ~Opcodes.ACC_FINAL;
        return true;
    }

    boolean twin_shadow(ClassNode c, FieldNode f) {
        if ((f.access & Opcodes.ACC_STATIC) != 0 || cur_class == null || !g7.containsKey(cur_class)) return false;
        boolean uniq = false;
        for (List<AnnotationNode> l : Arrays.asList(f.visibleAnnotations, f.invisibleAnnotations)) if (l != null) for (AnnotationNode a : l) uniq |= a.desc.equals(UNIQUE);
        if (uniq && (f.access & (Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED)) != 0) return false;
        FieldNode t = null;
        for (FieldNode k : g7.get(cur_class).fields) if (k.name.equals(f.name) && k.desc.equals(f.desc)) t = k;
        if (t == null || (t.access & Opcodes.ACC_STATIC) != 0 || !mutable_shadow(c, f)) return false;
        for (List<AnnotationNode> l : Arrays.asList(f.visibleAnnotations, f.invisibleAnnotations)) if (l != null) l.removeIf(a -> a.desc.equals(UNIQUE));
        f.visibleAnnotations.add(new AnnotationNode(SHADOW));
        return true;
    }

    boolean flip_static(ClassNode c, FieldNode f, boolean stat) {
        FieldNode t = null;
        for (String o = cur_class; o != null && g7.containsKey(o) && t == null; o = g7.get(o).superName)
            for (FieldNode k : g7.get(o).fields) if (k.name.equals(f.name) && k.desc.equals(f.desc)) t = k;
        if (t == null || ((t.access & Opcodes.ACC_STATIC) != 0) == stat || Type.getType(f.desc).getSize() != 1) return false;
        List<Object[]> uses = new ArrayList<>();
        for (MethodNode m : c.methods) if (m.instructions != null) for (AbstractInsnNode in : m.instructions.toArray()) {
            if (!(in instanceof FieldInsnNode)) continue;
            FieldInsnNode x = (FieldInsnNode) in;
            if (!x.owner.equals(c.name) || !x.name.equals(f.name) || !x.desc.equals(f.desc)) continue;
            if (stat && (m.access & Opcodes.ACC_STATIC) != 0) return false;
            uses.add(new Object[] { m, x });
        }
        for (Object[] u : uses) {
            MethodNode m = (MethodNode) u[0];
            FieldInsnNode x = (FieldInsnNode) u[1];
            int op = x.getOpcode();
            if (stat) {
                m.instructions.insertBefore(x, new VarInsnNode(Opcodes.ALOAD, 0));
                if (op == Opcodes.PUTSTATIC) m.instructions.insertBefore(x, new InsnNode(Opcodes.SWAP));
                x.setOpcode(op == Opcodes.GETSTATIC ? Opcodes.GETFIELD : Opcodes.PUTFIELD);
                m.maxStack += 2;
            } else {
                if (op == Opcodes.PUTFIELD) m.instructions.insertBefore(x, new InsnNode(Opcodes.SWAP));
                m.instructions.insertBefore(x, new InsnNode(Opcodes.POP));
                x.setOpcode(op == Opcodes.GETFIELD ? Opcodes.GETSTATIC : Opcodes.PUTSTATIC);
            }
        }
        f.access ^= Opcodes.ACC_STATIC;
        return true;
    }

    static final String OVERWRITE = "Lorg/spongepowered/asm/mixin/Overwrite;";

    final Set<String> lost = new HashSet<>();
    void drop_lost_overwrites(ClassNode c) {
        if (lost.isEmpty()) return;
        for (MethodNode m : new ArrayList<>(c.methods)) {
            boolean ow = false;
            for (List<AnnotationNode> l : Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) if (l != null) for (AnnotationNode a : l) ow |= a.desc.equals("Lorg/spongepowered/asm/mixin/Overwrite;");
            if (!ow || m.instructions == null) continue;
            boolean reads = false;
            for (AbstractInsnNode x : m.instructions) if (x instanceof FieldInsnNode fx && fx.getOpcode() == Opcodes.GETFIELD && fx.owner.equals(c.name) && lost.contains(fx.name + " " + fx.desc)) reads = true;
            if (!reads) continue;
            c.methods.remove(m);
            DEAD_HOOKS.add(c.name + "." + m.name + ": an overwrite reading a field this BTA hasn't got (left out, the game's own stays)");
            stubbed++;
        }
        lost.clear();
    }

    void overwrites(ClassNode c) {
        if ((c.access & Opcodes.ACC_INTERFACE) != 0 || cur_class == null || !g7.containsKey(cur_class)) return;
        for (MethodNode m : c.methods) {
            if (m.name.startsWith("<")) continue;
            for (List<AnnotationNode> l : Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) if (l != null) for (AnnotationNode a : l) {
                if (!a.desc.equals(OVERWRITE) || find(cur_class, m.name, m.desc) != null) continue;

                String on = null;
                for (String anc : ancestors(cur_class)) { on = OLD_M.get(anc + " " + m.name + " " + m.desc); if (on != null) break; }
                if (on != null && find(cur_class, on, m.desc) != null) { m.name = on; rewired++; continue; }
                a.desc = UNIQUE; a.values = null;
                if ((m.access & Opcodes.ACC_STATIC) != 0) m.access = m.access & ~(Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED) | Opcodes.ACC_PRIVATE;
                stubbed++;
            }
        }
    }

    boolean retyped_shadow(ClassNode c, FieldNode f, boolean stat) {
        FieldNode real = null;
        for (String o = cur_class; o != null && g7.containsKey(o) && real == null; o = g7.get(o).superName)
            for (FieldNode t : g7.get(o).fields) if (t.name.equals(f.name) && ((t.access & Opcodes.ACC_STATIC) != 0) == stat) real = t;
        if (real == null) return false;
        String[] cv = converter(real.desc, f.desc);
        if (cv == null) return false;
        int put = stat ? Opcodes.PUTSTATIC : Opcodes.PUTFIELD, get = stat ? Opcodes.GETSTATIC : Opcodes.GETFIELD;
        List<FieldInsnNode> reads = new ArrayList<>();
        for (MethodNode m : c.methods) if (m.instructions != null) for (AbstractInsnNode in : m.instructions.toArray()) {
            if (!(in instanceof FieldInsnNode)) continue;
            FieldInsnNode x = (FieldInsnNode) in;
            if (!x.owner.equals(c.name) || !x.name.equals(f.name) || !x.desc.equals(f.desc)) continue;
            if (x.getOpcode() == put) return false;
            if (x.getOpcode() == get) reads.add(x);
        }
        for (MethodNode m : c.methods) if (m.instructions != null) for (FieldInsnNode x : reads) if (m.instructions.contains(x)) {
            m.instructions.insert(x, new MethodInsnNode(Opcodes.INVOKESTATIC, cv[0], cv[1], cv[2], false));
            x.desc = real.desc;
        }
        f.desc = real.desc;
        f.signature = null;
        return true;
    }

    static final Set<String> CALL_HOOKS = new HashSet<>(Arrays.asList("Lorg/spongepowered/asm/mixin/injection/Redirect;",
            "Lcom/llamalad7/mixinextras/injector/wrapoperation/WrapOperation;"));

    static final String INJECT = "Lorg/spongepowered/asm/mixin/injection/Inject;", WRAP_METHOD = "Lcom/llamalad7/mixinextras/injector/wrapmethod/WrapMethod;";

    boolean method_fits(AnnotationNode a, MethodNode h) {
        ClassNode t = cur_class == null ? null : g7.get(cur_class);
        if (t == null || a.values == null) return true;
        List<String> sels = new ArrayList<>();
        for (int i = 0; i < a.values.size(); i += 2) if (a.values.get(i).equals("method") && a.values.get(i + 1) instanceof List) for (Object o : (List<?>) a.values.get(i + 1)) sels.add((String) o);
        if (sels.isEmpty()) return true;
        Type[] ha = Type.getArgumentTypes(h.desc);
        for (String s : sels) {
            String nm = s.contains("(") ? s.substring(0, s.indexOf('(')) : s, ds = s.contains("(") ? s.substring(s.indexOf('(')) : null;
            if (nm.contains("*") || nm.startsWith("<clinit>")) return true;
            for (MethodNode tm : t.methods) {
                if (!tm.name.equals(nm) || ds != null && !tm.desc.equals(ds)) continue;
                Type[] ta = Type.getArgumentTypes(tm.desc);

                if (a.desc.equals(INJECT) && ha.length > 0 && ha[0].getDescriptor().startsWith("Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo") && returns_fit(h, Type.getReturnType(tm.desc))) return true;
                if (ha.length < ta.length) continue;
                boolean ok = true;
                for (int i = 0; i < ta.length && ok; i++) ok = ha[i].equals(ta[i]);
                if (!ok) continue;
                if (a.desc.equals(WRAP_METHOD) && !Type.getReturnType(h.desc).equals(Type.getReturnType(tm.desc))) continue;
                if (a.desc.equals(INJECT) && ha.length > ta.length && !ha[ta.length].getDescriptor().startsWith("Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo")) continue;

                if (a.desc.equals(INJECT) && !returns_fit(h, Type.getReturnType(tm.desc))) continue;
                return true;
            }
        }
        return false;
    }

    static final String CI = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;", CIR = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;";
    static boolean cb_fits(MethodNode h, Type ret) {
        for (Type t : Type.getArgumentTypes(h.desc)) {
            String d = t.getDescriptor();
            if (d.equals(CI)) return ret.getSort() == Type.VOID;
            if (d.equals(CIR)) return ret.getSort() != Type.VOID;
        }
        return true;
    }

    boolean returns_fit(MethodNode h, Type ret) {
        if (!cb_fits(h, ret)) return false;
        if (h.signature == null) return true;
        int at = h.signature.indexOf("Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable<");
        if (at < 0) return true;
        String rest = h.signature.substring(at + "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable<".length());
        if (!rest.startsWith("L")) return true;
        int end = rest.indexOf(';'), lt = rest.indexOf('<');
        String t = rest.substring(1, lt >= 0 && lt < end ? lt : end);
        if (ret.getSort() == Type.VOID) return true;
        if (ret.getSort() != Type.OBJECT && ret.getSort() != Type.ARRAY) return t.equals(boxed(ret));
        return ret.getSort() == Type.ARRAY || t.equals(ret.getInternalName()) || t.equals("java/lang/Object") || assignable(t, ret.getInternalName());
    }

    static String boxed(Type t) {
        switch (t.getSort()) {
            case Type.BOOLEAN: return "java/lang/Boolean"; case Type.BYTE: return "java/lang/Byte"; case Type.CHAR: return "java/lang/Character";
            case Type.SHORT: return "java/lang/Short"; case Type.INT: return "java/lang/Integer"; case Type.LONG: return "java/lang/Long";
            case Type.FLOAT: return "java/lang/Float"; default: return "java/lang/Double";
        }
    }

    @SuppressWarnings("unchecked")
    void pin(AnnotationNode a, MethodNode h) {
        ClassNode t = cur_class == null ? null : g7.get(cur_class);
        if (t == null) return;
        for (int i = 0; i + 1 < a.values.size(); i += 2) {
            if (!a.values.get(i).equals("method") || !(a.values.get(i + 1) instanceof List)) continue;
            List<Object> sels = new ArrayList<>((List<Object>) a.values.get(i + 1));
            for (int k = 0; k < sels.size(); k++) {
                String sel = (String) sels.get(k);
                if (sel.contains("(") || sel.contains("*") || sel.startsWith("<")) continue;
                String fit = null;
                int named = 0, n = 0;
                for (MethodNode tm : t.methods) {
                    if (!tm.name.equals(sel)) continue;
                    named++;
                    AnnotationNode probe = new AnnotationNode(a.desc);
                    probe.values = new ArrayList<>(Arrays.asList("method", new ArrayList<>(Collections.singletonList(sel + tm.desc))));
                    if (method_fits(probe, h)) { fit = sel + tm.desc; n++; }
                }
                if (named > 1 && n == 1) { sels.set(k, fit); final_sels.add(fit); rewired++; }
            }
            a.values.set(i + 1, sels);
        }
    }

    @SuppressWarnings("unchecked")
    void part_anchor(ClassNode c) {
        String tgt = mixin_target(c);
        if (tgt == null || ours) return;
        for (MethodNode m : c.methods) for (List<AnnotationNode> l : Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) {
            if (l == null) continue;
            for (AnnotationNode a : l) {
                if (!a.desc.equals(INJECT) || a.values == null) continue;
                List<String> sels = new ArrayList<>();
                for (int i = 0; i + 1 < a.values.size(); i += 2) if (a.values.get(i).equals("method") && a.values.get(i + 1) instanceof List) for (Object o : (List<?>) a.values.get(i + 1)) sels.add((String) o);
                if (sels.size() != 1) continue;
                String sel = sels.get(0), nm = sel.contains("(") ? sel.substring(0, sel.indexOf('(')) : sel;
                for (int i = 0; i + 1 < a.values.size(); i += 2) {
                    if (!a.values.get(i).equals("at")) continue;
                    Object v = a.values.get(i + 1);
                    for (Object o : v instanceof List ? (List<Object>) v : Collections.singletonList(v)) {
                        if (!(o instanceof AnnotationNode at) || at.values == null) continue;
                        String tg = null;
                        for (int k = 0; k + 1 < at.values.size(); k += 2) if (at.values.get(k).equals("target")) tg = String.valueOf(at.values.get(k + 1));
                        String to = tg == null ? null : Passes.anchor(tgt, nm, tg);
                        if (to == null) continue;
                        at.values = new ArrayList<>(Arrays.asList("value", to));
                        rewired++;
                    }
                }
            }
        }
    }

    void call_hooks(ClassNode c) {
        for (MethodNode m : c.methods) for (List<AnnotationNode> l : Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) {
            if (l == null) continue;
            for (AnnotationNode a : l) {
                boolean whole = a.desc.equals(INJECT) || a.desc.equals(WRAP_METHOD);
                if (!CALL_HOOKS.contains(a.desc) && !whole || a.values == null) continue;
                boolean ok = true;
                if (whole) ok = method_fits(a, m);
                else { at_by_use(a); for (String tg : at_targets(a)) ok &= call_fits(tg, m, a.desc.contains("WrapOperation")); }
                if (ok && whole && BACK) pin(a, m);
                if (ok) continue;
                List<Object> a_was = a.values;
                a.desc = UNIQUE;
                a.values = null;

                m.instructions = new InsnList();
                m.tryCatchBlocks = new ArrayList<>();
                m.localVariables = null;
                dflt(m, Type.getReturnType(m.desc));
                m.maxStack = 2;
                m.maxLocals = Type.getArgumentsAndReturnSizes(m.desc) >> 2;
                DEAD_HOOKS.add(c.name + "." + m.name + ": the call it stands in for isn't the same on 7.3 [" + why_dead(a_was, m) + "]");
                stubbed++;
            }
        }
    }

    String why_dead(List<Object> vals, MethodNode h) {
        StringBuilder b = new StringBuilder(h.desc);
        for (int i = 0; vals != null && i + 1 < vals.size(); i += 2) {
            Object v = vals.get(i + 1);
            if (vals.get(i).equals("method")) b.append(" method=").append(v);
            if (vals.get(i).equals("at")) for (Object o : v instanceof List ? (List<?>) v : Arrays.asList(v)) if (o instanceof AnnotationNode && ((AnnotationNode) o).values != null) {
                List<Object> av = ((AnnotationNode) o).values;
                for (int k = 0; k + 1 < av.size(); k += 2) if (av.get(k).equals("target")) b.append(" target=").append(av.get(k + 1));
            }
            if (vals.get(i).equals("method") && v instanceof List && cur_class != null && g7.get(cur_class) != null) for (Object o : (List<?>) v) {
                String sl = (String) o, nm = sl.contains("(") ? sl.substring(0, sl.indexOf('(')) : sl;
                for (MethodNode tm : g7.get(cur_class).methods) if (tm.name.equals(nm)) b.append(" has=").append(tm.name).append(tm.desc);
            }
        }

        ClassNode cc = cur_class == null ? null : code7(cur_class);
        String tg = b.indexOf(" target=") < 0 ? null : b.substring(b.indexOf(" target=") + 8).split(" ")[0];
        if (cc != null && tg != null && tg.startsWith("L") && tg.contains(";")) {
            String t_own = tg.substring(1, tg.indexOf(';')), t_nm = tg.substring(tg.indexOf(';') + 1).replaceAll("[(:].*", "");
            Set<String> seen = new LinkedHashSet<>();
            for (int i = 0; vals != null && i + 1 < vals.size(); i += 2) if (vals.get(i).equals("method") && vals.get(i + 1) instanceof List) for (Object o : (List<?>) vals.get(i + 1)) {
                String sl = (String) o, nm = sl.contains("(") ? sl.substring(0, sl.indexOf('(')) : sl;
                for (MethodNode tm : cc.methods) if (tm.name.equals(nm)) for (AbstractInsnNode x : tm.instructions) {
                    if (x instanceof MethodInsnNode mi && (mi.owner.equals(t_own) || mi.name.equals(t_nm))) seen.add(mi.owner.substring(mi.owner.lastIndexOf('/') + 1) + "." + mi.name + mi.desc);
                    if (x instanceof FieldInsnNode fi && (fi.owner.equals(t_own) || fi.name.equals(t_nm))) seen.add(fi.owner.substring(fi.owner.lastIndexOf('/') + 1) + "." + fi.name + ":" + fi.desc);
                }
            }
            b.append(" does=").append(seen);
        }
        return b.toString();
    }

    @SuppressWarnings("unchecked")
    void at_by_use(AnnotationNode a) {
        if (cur_class == null || a.values == null || GAME_JARS.isEmpty()) return;
        List<String> sels = new ArrayList<>();
        for (int i = 0; i + 1 < a.values.size(); i += 2) if (a.values.get(i).equals("method") && a.values.get(i + 1) instanceof List) for (Object o : (List<?>) a.values.get(i + 1)) sels.add((String) o);
        if (sels.isEmpty()) return;
        ClassNode code = null;
        for (int i = 0; i + 1 < a.values.size(); i += 2) {
            if (!a.values.get(i).equals("at")) continue;
            Object v = a.values.get(i + 1);
            for (Object o : v instanceof List ? (List<Object>) v : Collections.singletonList(v)) {
                if (!(o instanceof AnnotationNode) || ((AnnotationNode) o).values == null) continue;
                List<Object> av = ((AnnotationNode) o).values;
                for (int k = 0; k + 1 < av.size(); k += 2) {
                    if (!"target".equals(av.get(k)) || !(av.get(k + 1) instanceof String)) continue;
                    String t = (String) av.get(k + 1);
                    if (!t.startsWith("L") || t.indexOf(';') < 0 || t.indexOf('(') < 0) continue;
                    String owner = t.substring(1, t.indexOf(';')), nm = t.substring(t.indexOf(';') + 1, t.indexOf('(')), d = t.substring(t.indexOf('('));
                    if (!game(owner) || !g7.containsKey(owner) || nm.startsWith("<") || find(owner, nm, d) != null) continue;

                    boolean telling = false;
                    for (Type at : Type.getArgumentTypes(d)) if (at.getSort() == Type.OBJECT && game(at.getInternalName())) telling = true;
                    if (!telling) continue;
                    if (code == null) code = code7(cur_class);
                    if (code == null) return;
                    Set<String> names = new HashSet<>();
                    for (MethodNode tm : code.methods) {
                        boolean in = false;
                        for (String sl : sels) { int q = sl.indexOf('('); if (q < 0 ? tm.name.equals(sl) : tm.name.equals(sl.substring(0, q)) && tm.desc.equals(sl.substring(q))) in = true; }
                        if (!in || tm.instructions == null) continue;
                        for (AbstractInsnNode x : tm.instructions) {
                            if (!(x instanceof MethodInsnNode)) continue;
                            MethodInsnNode c = (MethodInsnNode) x;
                            if (c.desc.equals(d) && !c.name.startsWith("<") && (c.owner.equals(owner) || ancestors(c.owner).contains(owner) || ancestors(owner).contains(c.owner))) names.add(c.name);
                        }
                    }
                    if (names.size() != 1) continue;
                    av.set(k + 1, "L" + owner + ";" + names.iterator().next() + d);
                    rewired++;
                }
            }
        }
    }

    static boolean at_ignores_target(AnnotationNode a, String t) {
        for (int i = 0; i + 1 < a.values.size(); i += 2) {
            Object v = a.values.get(i + 1);
            List<?> ats = v instanceof AnnotationNode ? Collections.singletonList(v) : v instanceof List ? (List<?>) v : Collections.emptyList();
            if (!a.values.get(i).equals("at")) continue;
            for (Object o : ats) if (o instanceof AnnotationNode && ((AnnotationNode) o).values != null) {
                List<Object> av = ((AnnotationNode) o).values;
                String val = null, tg = null;
                for (int k = 0; k + 1 < av.size(); k += 2) { if (av.get(k).equals("value")) val = String.valueOf(av.get(k + 1)); if (av.get(k).equals("target")) tg = String.valueOf(av.get(k + 1)); }
                if (t.equals(tg) && val != null && (val.equals("HEAD") || val.equals("TAIL") || val.equals("RETURN"))) return true;
            }
        }
        return false;
    }

    static List<String> at_targets(AnnotationNode a) {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < a.values.size(); i += 2) {
            Object v = a.values.get(i + 1);
            List<?> ats = v instanceof AnnotationNode ? Collections.singletonList(v) : v instanceof List ? (List<?>) v : Collections.emptyList();
            if (!a.values.get(i).equals("at")) continue;
            for (Object o : ats) if (o instanceof AnnotationNode && ((AnnotationNode) o).values != null) {
                List<Object> av = ((AnnotationNode) o).values;
                for (int k = 0; k < av.size(); k += 2) if (av.get(k).equals("target") && av.get(k + 1) instanceof String) out.add((String) av.get(k + 1));
            }
        }
        return out;
    }

    boolean call_fits(String tg, MethodNode h, boolean wrap) {
        if (!tg.startsWith("L") || tg.indexOf(';') < 0 || tg.indexOf('(') < 0) return true;
        String owner = tg.substring(1, tg.indexOf(';')), name = tg.substring(tg.indexOf(';') + 1, tg.indexOf('(')), desc = tg.substring(tg.indexOf('('));
        if (!game(owner)) return true;
        MethodNode t = find(owner, name, desc);
        if (t == null || t == OBJ_ANY) return false;
        List<Type> want = new ArrayList<>();
        if ((t.access & Opcodes.ACC_STATIC) == 0) want.add(Type.getObjectType(owner));
        want.addAll(Arrays.asList(Type.getArgumentTypes(desc)));
        Type[] got = Type.getArgumentTypes(h.desc);
        if (got.length < want.size()) return false;
        for (int i = 0; i < want.size(); i++) if (!got[i].equals(want.get(i)) && !(i == 0 && got[i].getSort() == Type.OBJECT && want.get(i).getSort() == Type.OBJECT && assignable(want.get(i).getInternalName(), got[i].getInternalName()))) return false;
        return Type.getReturnType(h.desc).equals(Type.getReturnType(desc)) || !wrap && Type.getReturnType(desc).getSort() == Type.VOID;
    }

    boolean shadow_standin(ClassNode c, FieldNode f, boolean stat) {
        boolean writes = false;
        for (MethodNode m : c.methods) if (m.instructions != null) for (AbstractInsnNode in : m.instructions)
            if (in instanceof FieldInsnNode fx && fx.owner.equals(c.name) && fx.name.equals(f.name) && (in.getOpcode() == Opcodes.PUTFIELD || in.getOpcode() == Opcodes.PUTSTATIC)) writes = true;
        for (String anc : ancestors(cur_class)) {
            String sh = "openhouse/v7/S" + anc.substring(anc.lastIndexOf('/') + 1);
            ClassNode sc = shim.get(sh);
            if (sc == null) continue;
            String gd = stat ? "()" + f.desc : "(L" + anc + ";)" + f.desc, sd = stat ? "(" + f.desc + ")V" : "(L" + anc + ";" + f.desc + ")V";
            MethodNode g = null, st = null;
            for (MethodNode mn : sc.methods) {
                if ((mn.access & Opcodes.ACC_STATIC) == 0) continue;
                if (mn.name.equals("get_" + f.name) && mn.desc.equals(gd)) g = mn;
                if (mn.name.equals("set_" + f.name) && mn.desc.equals(sd)) st = mn;
            }
            if (g == null || writes && st == null) continue;
            for (MethodNode m : c.methods) if (m.instructions != null) for (AbstractInsnNode in : m.instructions.toArray()) {
                if (!(in instanceof FieldInsnNode fx) || !fx.owner.equals(c.name) || !fx.name.equals(f.name) || !fx.desc.equals(f.desc)) continue;
                boolean put = in.getOpcode() == Opcodes.PUTFIELD || in.getOpcode() == Opcodes.PUTSTATIC;
                MethodNode t = put ? st : g;
                if (!stat && put) {

                    InsnList il = new InsnList();
                    il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, sh, t.name, t.desc, false));
                    m.instructions.insertBefore(in, il);
                    m.instructions.remove(in);
                } else if (!stat) {
                    InsnList il = new InsnList();
                    il.add(new TypeInsnNode(Opcodes.CHECKCAST, anc));
                    il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, sh, t.name, t.desc, false));
                    m.instructions.insertBefore(in, il);
                    m.instructions.remove(in);
                } else m.instructions.set(in, new MethodInsnNode(Opcodes.INVOKESTATIC, sh, t.name, t.desc, false));
            }
            AnnotationNode a = shadow_of(f.visibleAnnotations, f.invisibleAnnotations);
            f.access = f.access & ~(Opcodes.ACC_FINAL | Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED) | Opcodes.ACC_PRIVATE;
            if (a != null) { a.desc = UNIQUE; a.values = null; }
            return true;
        }
        return false;
    }

    MethodNode getter(String owner, String name, String desc, boolean stat, boolean put) {
        String up = Character.toUpperCase(name.charAt(0)) + name.substring(1);
        MethodNode g = find(owner, "get" + up, "()" + desc);
        if (g == null && desc.equals("Z")) g = find(owner, "is" + up, "()Z");
        if (g == null && desc.equals("Z")) g = find(owner, "has" + up, "()Z");
        if (put) g = find(owner, "set" + up, "(" + desc + ")V");

        if (put && g == null) g = find(owner, "set" + up + "Raw", "(" + desc + ")V");
        if (g == null || g == OBJ_ANY || ((g.access & Opcodes.ACC_STATIC) != 0) != stat) return null;
        return g;
    }

    AbstractInsnNode worded_field(FieldInsnNode x) {
        boolean stat = x.getOpcode() == Opcodes.GETSTATIC || x.getOpcode() == Opcodes.PUTSTATIC;
        List<String> want = words(x.name);
        FieldNode hit = null;
        String in = null;
        for (String o = x.owner; o != null && g7.containsKey(o); o = g7.get(o).superName)
            for (FieldNode f : g7.get(o).fields) {
                if (!f.desc.equals(x.desc) || ((f.access & Opcodes.ACC_STATIC) != 0) != stat || f.name.equals(x.name)) continue;
                List<String> have = words(f.name);
                if (have.size() <= want.size() || Collections.indexOfSubList(have, want) < 0) continue;
                if (hit != null) return null;
                hit = f; in = o;
            }
        if (hit == null) return null;
        open_field(hit, in, x.getOpcode() == Opcodes.PUTFIELD || x.getOpcode() == Opcodes.PUTSTATIC);
        rewired++;
        return new FieldInsnNode(x.getOpcode(), in, hit.name, hit.desc);
    }
    static List<String> words(String n) {
        List<String> l = new ArrayList<>();
        for (String w : n.split("_|(?<=[a-z0-9])(?=[A-Z])")) if (!w.isEmpty()) l.add(w.toLowerCase(Locale.ROOT));
        return l;
    }

    AbstractInsnNode field_getter(FieldInsnNode x) {
        boolean put = x.getOpcode() == Opcodes.PUTFIELD || x.getOpcode() == Opcodes.PUTSTATIC, stat = x.getOpcode() == Opcodes.GETSTATIC || x.getOpcode() == Opcodes.PUTSTATIC;
        MethodNode g = getter(x.owner, x.name, x.desc, stat, put);
        if (g == null) return null;
        open_method(g, x.owner, false);
        rewired++;
        boolean itf = is_itf(x.owner);
        return new MethodInsnNode(stat ? Opcodes.INVOKESTATIC : itf ? Opcodes.INVOKEINTERFACE : Opcodes.INVOKEVIRTUAL, x.owner, g.name, g.desc, itf);
    }

    boolean shadow_getter(ClassNode c, FieldNode f, boolean stat) {
        boolean writes = false;
        for (MethodNode m : c.methods) if (m.instructions != null) for (AbstractInsnNode in : m.instructions)
            if (in instanceof FieldInsnNode fx && fx.owner.equals(c.name) && fx.name.equals(f.name) && fx.desc.equals(f.desc) && (in.getOpcode() == Opcodes.PUTFIELD || in.getOpcode() == Opcodes.PUTSTATIC)) writes = true;
        MethodNode g = getter(cur_class, f.name, f.desc, stat, false), sg = writes ? getter(cur_class, f.name, f.desc, stat, true) : null;
        if (g == null || writes && sg == null) return false;
        boolean itf = is_itf(cur_class);
        for (MethodNode m : c.methods) if (m.instructions != null) for (AbstractInsnNode in : m.instructions.toArray()) {
            if (!(in instanceof FieldInsnNode fx) || !fx.owner.equals(c.name) || !fx.name.equals(f.name) || !fx.desc.equals(f.desc)) continue;
            boolean put = in.getOpcode() == Opcodes.PUTFIELD || in.getOpcode() == Opcodes.PUTSTATIC;
            MethodNode t = put ? sg : g;
            m.instructions.set(in, new MethodInsnNode(stat ? Opcodes.INVOKESTATIC : itf ? Opcodes.INVOKEINTERFACE : Opcodes.INVOKEVIRTUAL, cur_class, t.name, t.desc, itf));
        }
        open_method(g, cur_class, false);
        if (sg != null) open_method(sg, cur_class, false);

        AnnotationNode sh = shadow_of(f.visibleAnnotations, f.invisibleAnnotations);
        f.access = f.access & ~(Opcodes.ACC_FINAL | Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED) | Opcodes.ACC_PRIVATE;
        if (sh != null) { sh.desc = UNIQUE; sh.values = null; }
        return true;
    }

    @SafeVarargs
    static AnnotationNode shadow_of(List<AnnotationNode>... ls) {
        for (List<AnnotationNode> l : ls) if (l != null) for (AnnotationNode a : l) if (a.desc.equals(SHADOW)) return a;
        return null;
    }

    static boolean has_own_field(ClassNode t, String name, String desc) {
        for (FieldNode f : t.fields) if (f.name.equals(name) && f.desc.equals(desc)) return true;
        return false;
    }

    static String small(String s) { return s.equals(s.toUpperCase(Locale.ROOT)) ? s : Character.toLowerCase(s.charAt(0)) + s.substring(1); }
    static String accessor_field(String m) {
        for (String p : new String[] { "get", "set", "is" })
            if (m.startsWith(p) && m.length() > p.length()) return small(m.substring(p.length()));
        return m;
    }

    static String accessor_method(String m) {
        for (String p : new String[] { "invoke", "call" })
            if (m.startsWith(p) && m.length() > p.length()) return small(m.substring(p.length()));
        return m;
    }

    static void set(AnnotationNode a, String k, Object v) {
        for (int i = 0; i < a.values.size(); i += 2) if (a.values.get(i).equals(k)) { a.values.set(i + 1, v); return; }
        a.values.add(k);
        a.values.add(v);
    }

    static final Map<String, Integer> NEED = new TreeMap<>();

    static String parent(String stub) {
        if (G8.isEmpty()) load_g8_table();
        ClassNode c = G8.get(stub);
        Set<String> seen = new HashSet<>();
        while (c != null && c.superName != null && seen.add(c.name)) {
            String s = c.superName, m = moved(s);
            if (STUBS.containsKey(s)) return s;

            if (s.startsWith("java/") && !s.equals("java/lang/Object")) return s;

            if (SHIM != null && SHIM.containsKey(s) && (SHIM.get(s).access & (Opcodes.ACC_FINAL | Opcodes.ACC_INTERFACE)) == 0) return s;
            ClassNode k = G7 == null ? null : G7.get(m);

            if (k != null && (k.access & Opcodes.ACC_FINAL) == 0) {

                if ((k.access & Opcodes.ACC_ABSTRACT) != 0) {
                    ClassNode std = G7.get(m + "Standard");
                    if (std != null && m.equals(std.superName) && (std.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_FINAL)) == 0) return std.name;
                }
                for (MethodNode mn : k.methods) if (mn.name.equals("<init>") && (mn.access & Opcodes.ACC_PRIVATE) == 0) return m;
            }
            c = G8.get(s);
        }

        if (stub.endsWith("Exception")) return "java/lang/RuntimeException";
        if (stub.endsWith("Error")) return "java/lang/Error";
        return "java/lang/Object";
    }

    static void load_g8_table() {
        try (InputStream in = table("tree")) { load_tree(in, G8); } catch (IOException ignored) { }
    }

    static void load_tree(InputStream in, Map<String, ClassNode> into) throws IOException {
        if (in == null) return;
        BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        for (String l; (l = r.readLine()) != null; ) {
            String[] t = l.split(" ");
            if (t.length < 2) continue;
            ClassNode c = new ClassNode();
            c.name = t[0];
            c.superName = t[1];
            for (int i = 2; i < t.length; i++) {
                if (t[i].equals("I")) c.access |= Opcodes.ACC_INTERFACE;
                else if (t[i].equals("F")) c.access |= Opcodes.ACC_FINAL;
                else if (t[i].startsWith("+")) c.interfaces.add(t[i].substring(1));
                else if (t[i].startsWith("E=")) {
                    c.access |= Opcodes.ACC_ENUM;
                    for (String n : t[i].substring(2).split(",")) if (!n.isEmpty()) c.fields.add(new FieldNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC | Opcodes.ACC_ENUM, n, "L" + c.name + ";", null, null));
                }
            }
            into.put(c.name, c);
        }
    }

    static void close_stubs() {
        if (G8.isEmpty()) load_g8_table();
        for (boolean grew = true; grew; ) {
            grew = false;
            for (String n : new ArrayList<>(STUBS.keySet())) {
                ClassNode c = G8.get(n);
                if (c == null) continue;
                if ((c.access & Opcodes.ACC_INTERFACE) != 0) STUBS.get(n).itf = true;
                List<String> up = new ArrayList<>(c.interfaces);
                if (c.superName != null) up.add(c.superName);
                for (String u : up) {
                    if (!game(u) || STUBS.containsKey(u) || G7 != null && G7.containsKey(moved(u)) || SHIM != null && SHIM.containsKey(u)) continue;
                    stub(u);
                    grew = true;
                }
            }
        }

        for (boolean grew = true; grew; ) {
            grew = false;
            for (Map.Entry<String, Stub> e : new ArrayList<>(STUBS.entrySet())) {
                if (e.getValue().itf) continue;
                String p = parent(e.getKey());
                Stub ps = STUBS.get(p);
                if (ps == null || ps.itf) continue;
                for (String k : new ArrayList<>(e.getValue().methods.keySet()))
                    if (k.startsWith("<init>") && ps.methods.putIfAbsent(k, Opcodes.INVOKESPECIAL) == null) grew = true;
            }
        }
    }

    static void super_init_call(MethodNode mn, String sup, String desc) {
        mn.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        ClassNode k = G7 == null || STUBS.containsKey(sup) ? null : G7.get(sup);
        if (k == null && SHIM != null && !STUBS.containsKey(sup)) k = SHIM.get(sup);

        String use = STUBS.containsKey(sup) ? desc : "()V";
        if (k != null) {

            MethodNode same = null, none = null, any = null, full = null;
            int full_n = -1;
            Type[] ours = Type.getArgumentTypes(desc);
            for (MethodNode m : k.methods) {

                if (!m.name.equals("<init>") || (m.access & (Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED)) == 0) continue;
                if (m.desc.equals(desc)) same = m;
                if (m.desc.equals("()V")) none = m;
                if (any == null) any = m;
                Type[] p = Type.getArgumentTypes(m.desc);
                boolean[] u = new boolean[ours.length];
                int n = 0;
                for (Type t : p) for (int i = 0; i < ours.length; i++) if (!u[i] && ours[i].equals(t)) { u[i] = true; n++; break; }
                if (n == p.length && n > full_n) { full = m; full_n = n; }
            }
            MethodNode pick = same != null ? same : full != null && full_n > 0 ? full : none != null ? none : any;
            if (pick != null) use = pick.desc;
        }
        Type[] mine = Type.getArgumentTypes(desc);
        int[] at = new int[mine.length];
        for (int i = 0, slot = 1; i < mine.length; i++) { at[i] = slot; slot += mine[i].getSize(); }

        boolean[] used = new boolean[mine.length];
        for (Type t : Type.getArgumentTypes(use)) {
            int pick = -1;
            for (int i = 0; i < mine.length && pick < 0; i++) if (!used[i] && mine[i].equals(t)) pick = i;

            if (pick < 0 && t.getDescriptor().equals("Ljava/lang/Object;")) for (int i = 0; i < mine.length && pick < 0; i++) if (!used[i] && mine[i].getSort() >= Type.ARRAY) pick = i;
            if (pick >= 0) { used[pick] = true; mn.instructions.add(new VarInsnNode(t.getOpcode(Opcodes.ILOAD), at[pick])); }
            else if (t.getSort() == Type.ARRAY) empty_array(mn.instructions, t);
            else mn.instructions.add(dflt_value(t));
        }
        mn.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, sup, "<init>", use, false));
        mn.instructions.add(new InsnNode(Opcodes.RETURN));
    }

    static AbstractInsnNode dflt_value(Type t) {
        switch (t.getSort()) {
            case Type.LONG: return new InsnNode(Opcodes.LCONST_0);
            case Type.FLOAT: return new InsnNode(Opcodes.FCONST_0);
            case Type.DOUBLE: return new InsnNode(Opcodes.DCONST_0);
            case Type.OBJECT: case Type.ARRAY: return new InsnNode(Opcodes.ACONST_NULL);
            default: return new InsnNode(Opcodes.ICONST_0);
        }
    }

    static List<String> enum_names(ClassNode g8) {
        if ((g8.access & Opcodes.ACC_ENUM) == 0) return null;
        List<String> l = new ArrayList<>();
        for (FieldNode f : g8.fields) if ((f.access & Opcodes.ACC_ENUM) != 0) l.add(f.name);
        return l;
    }

    static final Set<String> ENUM_FINALS = new HashSet<>(Arrays.asList("ordinal()I", "name()Ljava/lang/String;", "toString()Ljava/lang/String;",
            "equals(Ljava/lang/Object;)Z", "hashCode()I", "compareTo(Ljava/lang/Enum;)I", "getDeclaringClass()Ljava/lang/Class;", "clone()Ljava/lang/Object;", "finalize()V"));
    static void enum_parts(ClassNode c, List<String> en, Stub st) {
        String t = "L" + c.name + ";", arr = "[" + t;
        c.methods.removeIf(m -> m.name.equals("<clinit>") || ENUM_FINALS.contains(m.name + m.desc)
                || m.desc.equals("()" + arr) && m.name.equals("values") || m.desc.equals("(Ljava/lang/String;)" + t) && m.name.equals("valueOf"));
        c.superName = "java/lang/Enum";
        c.access |= Opcodes.ACC_ENUM;

        for (MethodNode k : c.methods) {
            if (!k.name.equals("<init>")) continue;
            k.instructions = new InsnList();
            k.tryCatchBlocks = new ArrayList<>();
            k.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            k.instructions.add(new LdcInsnNode("?"));
            k.instructions.add(new InsnNode(Opcodes.ICONST_M1));
            k.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "java/lang/Enum", "<init>", "(Ljava/lang/String;I)V", false));
            k.instructions.add(new InsnNode(Opcodes.RETURN));
        }
        MethodNode mk = new MethodNode(Opcodes.ACC_PRIVATE, "<init>", "(Ljava/lang/String;ILjava/lang/Void;)V", null, null);
        mk.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        mk.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        mk.instructions.add(new VarInsnNode(Opcodes.ILOAD, 2));
        mk.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "java/lang/Enum", "<init>", "(Ljava/lang/String;I)V", false));
        mk.instructions.add(new InsnNode(Opcodes.RETURN));
        c.methods.add(mk);
        for (String n : en) st.fields.put(n + " " + t, true);
        c.fields.add(new FieldNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC, "oh$all", arr, null, null));
        MethodNode ci = new MethodNode(Opcodes.ACC_STATIC, "<clinit>", "()V", null, null);
        InsnList il = ci.instructions;
        for (int i = 0; i < en.size(); i++) {
            il.add(new TypeInsnNode(Opcodes.NEW, c.name));
            il.add(new InsnNode(Opcodes.DUP));
            il.add(new LdcInsnNode(en.get(i)));
            il.add(new LdcInsnNode(i));
            il.add(new InsnNode(Opcodes.ACONST_NULL));
            il.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, c.name, "<init>", "(Ljava/lang/String;ILjava/lang/Void;)V", false));
            il.add(new FieldInsnNode(Opcodes.PUTSTATIC, c.name, en.get(i), t));
        }
        il.add(new LdcInsnNode(en.size()));
        il.add(new TypeInsnNode(Opcodes.ANEWARRAY, c.name));
        for (int i = 0; i < en.size(); i++) {
            il.add(new InsnNode(Opcodes.DUP));
            il.add(new LdcInsnNode(i));
            il.add(new FieldInsnNode(Opcodes.GETSTATIC, c.name, en.get(i), t));
            il.add(new InsnNode(Opcodes.AASTORE));
        }
        il.add(new FieldInsnNode(Opcodes.PUTSTATIC, c.name, "oh$all", arr));
        il.add(new InsnNode(Opcodes.RETURN));
        c.methods.add(ci);
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "values", "()" + arr, null, null);
        m.instructions.add(new FieldInsnNode(Opcodes.GETSTATIC, c.name, "oh$all", arr));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, arr, "clone", "()Ljava/lang/Object;", false));
        m.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST, arr));
        m.instructions.add(new InsnNode(Opcodes.ARETURN));
        c.methods.add(m);
        m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "valueOf", "(Ljava/lang/String;)" + t, null, null);
        m.instructions.add(new FieldInsnNode(Opcodes.GETSTATIC, c.name, "oh$all", arr));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Enums", "of", "([Ljava/lang/Object;Ljava/lang/String;)Ljava/lang/Object;", false));
        m.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST, c.name));
        m.instructions.add(new InsnNode(Opcodes.ARETURN));
        c.methods.add(m);
    }

    static void const_parts(ClassNode c, Stub st) {
        InsnList il = new InsnList();
        for (Map.Entry<String, Boolean> f : st.fields.entrySet()) {
            if (!f.getValue()) continue;
            String[] nd = f.getKey().split(" ");
            String how = nd[1].equals("Lnet/minecraft/core/data/tag/Tag;") ? "tag" : nd[1].equals("Lnet/minecraft/core/item/Item;") ? "item" : null;

            String fresh = how != null || !nd[1].startsWith("L") ? null : EMPTY_OF.containsKey(nd[1]) ? EMPTY_OF.get(nd[1]) : plain_new(nd[1].substring(1, nd[1].length() - 1));

            if (how == null && fresh == null && nd[1].startsWith("L")) {
                String t = nd[1].substring(1, nd[1].length() - 1);
                if (STUBS.containsKey(t) && !STUBS.get(t).itf && STUBS.get(t).abstracts.isEmpty()) fresh = t;
            }
            if (how == null && fresh == null) continue;
            if (how != null) {
                il.add(new LdcInsnNode(c.name.substring(c.name.lastIndexOf('/') + 1) + "." + nd[0]));
                il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Missing", how, "(Ljava/lang/String;)" + nd[1], false));
            } else {
                il.add(new TypeInsnNode(Opcodes.NEW, fresh));
                il.add(new InsnNode(Opcodes.DUP));
                il.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, fresh, "<init>", "()V", false));
            }
            il.add(new FieldInsnNode(Opcodes.PUTSTATIC, c.name, nd[0], nd[1]));
        }
        if (il.size() == 0) return;
        MethodNode ci = null;
        for (MethodNode m : c.methods) if (m.name.equals("<clinit>")) ci = m;
        if (ci == null) {
            ci = new MethodNode(Opcodes.ACC_STATIC, "<clinit>", "()V", null, null);
            ci.instructions.add(new InsnNode(Opcodes.RETURN));
            c.methods.add(ci);
        }
        ci.instructions.insertBefore(ci.instructions.getLast(), il);
    }

    static boolean stub_self(String name, String sup, Type r) {
        if (r.getSort() != Type.OBJECT) return false;
        String t = r.getInternalName();
        if (t.equals(name)) return true;
        for (String o = sup; o != null && !o.equals("java/lang/Object"); ) {
            if (o.equals(t)) return true;
            if (G7 != null && G7.containsKey(o)) o = G7.get(o).superName;
            else if (G8.containsKey(o)) o = G8.get(o).superName;
            else break;
        }
        return false;
    }

    static String plain_new(String n) {
        ClassNode k = G7 == null ? null : G7.get(n);
        if (k == null || (k.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_INTERFACE)) != 0) return null;
        for (MethodNode m : k.methods) if (m.name.equals("<init>") && m.desc.equals("()V") && (m.access & Opcodes.ACC_PUBLIC) != 0) return n;
        return null;
    }

    static final Set<String> OBJ_FINALS = new HashSet<>(Arrays.asList("getClass()Ljava/lang/Class;", "notify()V", "notifyAll()V", "wait()V", "wait(J)V", "wait(JI)V"));

    static final Map<String, String> WHOLE = Map.of("net/minecraft/core/util/collection/IntHashMap", "openhouse/v8/IntHashMap7");
    static Set<String> whole_has(String body) {
        if (body == null) return null;
        try (java.io.InputStream in = Vt.class.getClassLoader().getResourceAsStream(body + ".class")) {
            if (in == null) return null;
            ClassNode k = new ClassNode();
            new ClassReader(in.readAllBytes()).accept(k, ClassReader.SKIP_CODE);
            Set<String> s = new HashSet<>();
            for (MethodNode m : k.methods) if (!m.name.startsWith("<") && (m.access & Opcodes.ACC_STATIC) == 0) s.add(m.name + m.desc);
            return s;
        } catch (IOException e) { return null; }
    }

    static void write_stubs(String out) throws IOException {
        close_stubs();
        try (ZipOutputStream z = new ZipOutputStream(new FileOutputStream(out))) {
            for (Map.Entry<String, Stub> e : STUBS.entrySet()) {
                Stub st = e.getValue();
                ClassNode c = new ClassNode();
                c.version = Opcodes.V17;
                c.name = e.getKey();

                String sup = st.itf ? "java/lang/Object" : parent(e.getKey());
                Set<String> real = st.itf ? null : whole_has(WHOLE.get(e.getKey()));
                if (real != null) sup = WHOLE.get(e.getKey());
                c.superName = sup;
                c.access = Opcodes.ACC_PUBLIC | (st.itf ? Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT : 0);
                ClassNode g8 = G8.get(e.getKey());
                if (g8 != null) for (String i : g8.interfaces) {
                    if (STUBS.containsKey(i)) { if (STUBS.get(i).itf) c.interfaces.add(i); continue; }
                    ClassNode k = G7 == null ? null : G7.get(moved(i));
                    if (k != null && (k.access & Opcodes.ACC_INTERFACE) != 0) c.interfaces.add(moved(i));
                }
                boolean has_init = false;
                for (Map.Entry<String, Integer> m : st.methods.entrySet()) {
                    if (st.abstracts.contains(m.getKey())) continue;
                    if (real != null && real.contains(m.getKey())) continue;
                    String name = m.getKey().substring(0, m.getKey().indexOf('(')), desc = m.getKey().substring(name.length());
                    boolean stat = m.getValue() == Opcodes.INVOKESTATIC;

                    if (!stat && OBJ_FINALS.contains(m.getKey())) continue;
                    if (name.equals("<init>")) {
                        if (st.itf) continue;
                        has_init |= desc.equals("()V");
                        MethodNode mn = new MethodNode(Opcodes.ACC_PUBLIC, name, desc, null, null);
                        super_init_call(mn, sup, desc);
                        c.methods.add(mn);
                        continue;
                    }
                    MethodNode mn = new MethodNode(Opcodes.ACC_PUBLIC | (stat ? Opcodes.ACC_STATIC : 0), name, desc, null, null);
                    miss(mn, e.getKey() + "." + name);
                    if (!stat && stub_self(c.name, sup, Type.getReturnType(desc))) {
                        mn.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                        mn.instructions.add(new InsnNode(Opcodes.ARETURN));
                    } else dflt(mn, Type.getReturnType(desc));
                    c.methods.add(mn);
                }
                for (String sam : st.abstracts) {
                    String nm = sam.substring(0, sam.indexOf('('));
                    c.methods.add(new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, nm, sam.substring(nm.length()), null, null));
                }
                if (!st.itf && !has_init) {
                    MethodNode mn = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
                    super_init_call(mn, sup, "()V");
                    c.methods.add(mn);
                }
                List<String> en = g8 == null || st.itf ? null : enum_names(g8);
                if (en != null && !en.isEmpty()) enum_parts(c, en, st);
                if (!st.itf) const_parts(c, st);

                if (!st.itf && G7 != null) {
                    Set<String> have = new HashSet<>();
                    for (MethodNode mn : c.methods) have.add(mn.name + mn.desc);

                    java.util.function.Function<String, ClassNode> node = o -> G7.containsKey(o) ? G7.get(o) : SHIM != null ? SHIM.get(o) : null;
                    List<String> up = new ArrayList<>();
                    for (String o = sup; o != null && node.apply(o) != null; o = node.apply(o).superName) up.add(o);
                    for (String o : up) for (MethodNode mn : node.apply(o).methods) if ((mn.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_STATIC)) == 0) have.add(mn.name + mn.desc);
                    for (String o : up) for (MethodNode am : node.apply(o).methods) {
                        if ((am.access & Opcodes.ACC_ABSTRACT) == 0 || !have.add(am.name + am.desc)) continue;
                        MethodNode d = new MethodNode(Opcodes.ACC_PUBLIC, am.name, am.desc, null, null);
                        miss(d, e.getKey() + "." + am.name);
                        dflt(d, Type.getReturnType(am.desc));
                        c.methods.add(d);
                    }
                }
                for (Map.Entry<String, Boolean> f : st.fields.entrySet()) {
                    String[] nd = f.getKey().split(" ");
                    c.fields.add(new FieldNode(Opcodes.ACC_PUBLIC | (f.getValue() || st.itf ? Opcodes.ACC_STATIC : 0), nd[0], nd[1], null, null));
                }
                ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
                c.accept(w);
                z.putNextEntry(new ZipEntry(c.name + ".class"));
                z.write(w.toByteArray());
                z.closeEntry();
            }
        }
    }

    public static void main(String[] a) throws Exception {
        Map<String, ClassNode> g7 = new HashMap<>();
        g7.putAll(load_all(a[0]));
        Map<String, ClassNode> sh = load(a[1]);
        for (int i = 2; i + 1 < a.length; i += 2) {
            String id = new File(a[i]).getName().replaceAll("[-+].*", "");
            Vt v = new Vt(g7, sh, id);
            v.translate(a[i], a[i + 1]);
            int un = 0;
            for (int n : v.unresolved.values()) un += n;
            System.out.println("== " + new File(a[i]).getName() + ": " + v.adapted + " adapted, " + v.rewired + " to shims, " + v.stubbed + " stubbed, "
                    + v.unresolved.size() + " unresolved (" + un + " uses)");
            if (System.getProperty("v") != null) v.unresolved.forEach((k, n) -> System.out.println("  " + k + " x" + n));
            for (Vt sub : v.nested) {
                int su = 0;
                for (int n : sub.unresolved.values()) su += n;
                System.out.println("   + " + sub.gen_class.replaceAll(".*A_", "") + " (bundled): " + sub.adapted + " adapted, " + sub.unresolved.size() + " unresolved (" + su + " uses)");
                if (System.getProperty("v") != null) sub.unresolved.forEach((k, n) -> System.out.println("     " + k + " x" + n));
            }
        }
        if (System.getProperty("stubs") != null) { write_stubs(System.getProperty("stubs")); System.out.println("stub classes: " + STUBS.size()); }
        if (System.getProperty("need") != null) NEED.forEach((k, n) -> System.out.println("NEED " + k + " x" + n));
        if (System.getProperty("hooks") != null) for (String h : DEAD_HOOKS) System.out.println("DEAD " + h);
        if (System.getProperty("hooks") != null) for (String h : SILENT_HOOKS) System.out.println("SILENT " + h);
    }

    MethodNode tail_unpack(ClassNode c, MethodNode m, Type[] mine, Type[] theirs, String name) {
        Type[] h = Type.getArgumentTypes(m.desc);
        int tail = h.length - mine.length - 1;
        if (tail <= 0 || !h[mine.length].getDescriptor().startsWith("Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo")) return null;

        MethodNode core = new MethodNode(m.access, m.name, Type.getMethodDescriptor(Type.getReturnType(m.desc), Arrays.copyOf(h, mine.length + 1)), null, null);
        core.instructions = m.instructions;
        if (dflt_of.containsKey(m)) dflt_of.put(core, dflt_of.get(m));
        MethodNode ad;
        try { ad = inject_unpack(c, core, mine, theirs, name); } finally { dflt_of.remove(core); }
        if (ad == null) return null;
        MethodInsnNode call = null;
        for (AbstractInsnNode x : ad.instructions) if (x instanceof MethodInsnNode y && y.owner.equals(c.name) && y.name.equals(m.name) && y.desc.equals(core.desc)) call = y;
        if (call == null) return null;
        int slot = ad.maxLocals;
        StringBuilder d = new StringBuilder(ad.desc.substring(0, ad.desc.indexOf(')')));
        for (int i = mine.length + 1; i < h.length; i++) {
            ad.instructions.insertBefore(call, new VarInsnNode(h[i].getOpcode(Opcodes.ILOAD), slot));
            slot += h[i].getSize();
            d.append(h[i].getDescriptor());
        }
        ad.desc = d + ad.desc.substring(ad.desc.indexOf(')'));
        call.desc = m.desc;
        ad.maxStack += slot - ad.maxLocals;
        ad.maxLocals = slot;
        move_sugar(m, ad, tail);

        for (int vis = 0; vis < 2; vis++) {
            List<AnnotationNode> l = vis == 0 ? m.visibleAnnotations : m.invisibleAnnotations;
            if (l == null) continue;
            List<AnnotationNode> go = new ArrayList<>();
            for (AnnotationNode an : l) if (an.desc.startsWith("Lcom/llamalad7/mixinextras/expression/")) go.add(an);
            if (go.isEmpty()) continue;
            l.removeAll(go);
            if (vis == 0) { if (ad.visibleAnnotations == null) ad.visibleAnnotations = new ArrayList<>(); ad.visibleAnnotations.addAll(go); }
            else { if (ad.invisibleAnnotations == null) ad.invisibleAnnotations = new ArrayList<>(); ad.invisibleAnnotations.addAll(go); }
        }
        return ad;
    }

    static final String[][] LOCAL_NAMES = {
        { "net/minecraft/core/block/BlockLogicDoor", "onPoweredBlockChange", "meta", "data" },
    };

    static final String HUD = "net/minecraft/client/gui/hud/HudIngame";
    static final String[][] LOCALS_GONE = {
        { HUD, "renderGameOverlay", "sp", "I", "openhouse/v7/SHudIngame.sp(Ljava/lang/Object;)I" },
        { HUD, "renderGameOverlay", "", "Lnet/minecraft/client/render/font/FontRenderer;", "openhouse/v7/SHudIngame.font(Ljava/lang/Object;)Lnet/minecraft/client/render/font/FontRenderer;" },
    };

    static String local_type(Type t) {
        String d = t.getDescriptor(), ref = "Lcom/llamalad7/mixinextras/sugar/ref/Local";
        if (!d.startsWith(ref)) return d;
        switch (d.substring(ref.length(), d.length() - 1)) {
            case "IntRef": return "I"; case "BooleanRef": return "Z"; case "FloatRef": return "F"; case "DoubleRef": return "D";
            case "LongRef": return "J"; case "ByteRef": return "B"; case "ShortRef": return "S"; case "CharRef": return "C";
            default: return null;
        }
    }

    static List<Integer> at_places(AnnotationNode a, MethodNode tm) {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i + 1 < a.values.size(); i += 2) {
            if (a.values.get(i).equals("slice")) return null;
            if (!a.values.get(i).equals("at")) continue;
            Object v = a.values.get(i + 1);
            for (Object o : v instanceof List ? (List<?>) v : Collections.singletonList(v)) {
                if (!(o instanceof AnnotationNode at) || at.values == null) return null;
                String val = null, t = null;
                int ord = -1;
                boolean after = false;
                for (int k = 0; k + 1 < at.values.size(); k += 2) {
                    Object key = at.values.get(k), x = at.values.get(k + 1);
                    if (key.equals("value")) val = (String) x;
                    else if (key.equals("target")) t = (String) x;
                    else if (key.equals("ordinal")) ord = (Integer) x;
                    else if (key.equals("shift")) after = x instanceof String[] sh && sh[1].equals("AFTER");
                    else if (!key.equals("remap") && !key.equals("opcode")) return null;
                }
                if ("HEAD".equals(val)) { out.add(0); continue; }
                boolean nw = "NEW".equals(val);
                if (t == null || !nw && !"INVOKE".equals(val) && !"FIELD".equals(val)) return null;

                String cls = !nw ? null : t.startsWith("L") && t.indexOf(';') > 0 ? t.substring(1, t.indexOf(';')) : t.indexOf('(') > 0 ? t.substring(0, t.indexOf('(')) : t;
                if (!nw && (!t.startsWith("L") || t.indexOf(';') < 0)) return null;
                String owner = nw ? null : t.substring(1, t.indexOf(';')), rest = nw ? null : t.substring(t.indexOf(';') + 1);
                int n = 0;
                for (AbstractInsnNode x : tm.instructions) {
                    boolean is = nw ? x.getOpcode() == Opcodes.NEW && ((TypeInsnNode) x).desc.equals(cls)
                        : x instanceof MethodInsnNode y ? y.owner.equals(owner) && rest.equals(y.name + y.desc)
                        : x instanceof FieldInsnNode f && f.owner.equals(owner) && rest.equals(f.name + ":" + f.desc);
                    if (!is) continue;
                    if (ord < 0 || ord == n) { int p = tm.instructions.indexOf(x); out.add(p); if (after) out.add(p + 1); }
                    n++;
                }
            }
        }
        return out;
    }

    static LocalVariableNode var_at(MethodNode tm, String name, String desc, List<Integer> places) {
        LocalVariableNode hit = null;
        for (LocalVariableNode lv : tm.localVariables) {
            if (name != null && !lv.name.equals(name) || !lv.desc.equals(desc)) continue;
            boolean live = true;
            if (places != null) { int s = tm.instructions.indexOf(lv.start), e = tm.instructions.indexOf(lv.end); for (int p : places) live &= s <= p && p < e; }
            if (!live) continue;
            if (hit != null && hit.index != lv.index) return null;
            hit = lv;
        }
        return hit;
    }

    @SuppressWarnings("unchecked")
    void locals_fit(ClassNode c) {
        String tgt = mixin_target(c);
        ClassNode tc = tgt == null || GAME_JARS.isEmpty() || ours ? null : code7_vars(tgt);
        if (tc == null) return;
        List<MethodNode> add = new ArrayList<>();
        for (MethodNode m : new ArrayList<>(c.methods)) {
            AnnotationNode a = null;
            for (List<AnnotationNode> l : Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) if (l != null) for (AnnotationNode x : l) if (x.desc.equals(INJECT) && x.values != null) a = x;
            if (a == null) continue;
            String capture = null;
            List<MethodNode> in = new ArrayList<>();
            for (int i = 0; i + 1 < a.values.size(); i += 2) {
                if (a.values.get(i).equals("locals") && a.values.get(i + 1) instanceof String[] lc) capture = lc[1];
                if (a.values.get(i).equals("method") && a.values.get(i + 1) instanceof List) for (Object o : (List<?>) a.values.get(i + 1)) {
                    String s = (String) o, nm = s.contains("(") ? s.substring(0, s.indexOf('(')) : s, ds = s.contains("(") ? s.substring(s.indexOf('(')) : null;
                    for (MethodNode tm : tc.methods) if (tm.name.equals(nm) && (ds == null || tm.desc.equals(ds))) in.add(tm);
                }
            }
            boolean sugar = m.visibleParameterAnnotations != null || m.invisibleParameterAnnotations != null;
            if (capture != null && capture.equals("NO_CAPTURE")) capture = null;
            if (!sugar && capture == null || in.size() != 1 || in.get(0).localVariables == null) continue;
            MethodNode tm = in.get(0);
            List<Integer> places = at_places(a, tm);
            if (places != null && places.isEmpty()) continue;
            Type[] h = Type.getArgumentTypes(m.desc), ta = Type.getArgumentTypes(tm.desc);
            String[] fill = new String[h.length];
            String bad = null;
            if (capture != null && places != null) {

                int cb = 0, first = (tm.access & Opcodes.ACC_STATIC) != 0 ? 0 : 1;
                while (cb < h.length && !h[cb].getDescriptor().startsWith("Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo")) cb++;
                for (Type t : ta) first += t.getSize();
                for (int p : places) {
                    TreeMap<Integer, String> at = new TreeMap<>();
                    for (LocalVariableNode lv : tm.localVariables) if (lv.index >= first && tm.instructions.indexOf(lv.start) <= p && p < tm.instructions.indexOf(lv.end)) at.put(lv.index, lv.desc);
                    List<String> have = new ArrayList<>(at.values());
                    String b = caught(have, h, cb);

                    if (b != null && caught(made_too(tc, tm, p, first, at), h, cb) == null) b = null;
                    if (bad == null) bad = b;
                }
                if (bad == null && !capture.equals("CAPTURE_FAILSOFT") && !capture.equals("PRINT"))
                    set(a, "locals", new String[] { "Lorg/spongepowered/asm/mixin/injection/callback/LocalCapture;", "CAPTURE_FAILSOFT" });
            }
            if (sugar) for (List<AnnotationNode>[] pa : new List[][] { m.visibleParameterAnnotations, m.invisibleParameterAnnotations }) {
                if (pa == null) continue;
                int off = h.length - pa.length;
                for (int i = 0; i < pa.length && bad == null; i++) if (pa[i] != null) for (AnnotationNode an : pa[i]) {
                    if (!an.desc.equals(LOCAL) || bad != null) continue;
                    String name = null, d = local_type(h[i + off]);
                    boolean other = false;
                    int name_at = -1;
                    for (int k = 0; an.values != null && k + 1 < an.values.size(); k += 2) {
                        if (an.values.get(k).equals("name") && an.values.get(k + 1) instanceof List<?> nl && nl.size() == 1) { name = (String) nl.get(0); name_at = k + 1; }
                        else other = true;
                    }
                    if (other || d == null || name == null && places == null) continue;

                    boolean arg = false;
                    if (name == null) for (Type t : ta) arg |= t.getDescriptor().equals(d);
                    if (arg || var_at(tm, name, d, places) != null) continue;
                    String to = null, by = null;
                    if (name != null) for (String[] r : LOCAL_NAMES) if (r[0].equals(tgt) && r[1].equals(tm.name) && r[2].equals(name) && var_at(tm, r[3], d, places) != null) to = r[3];
                    if (to != null) { an.values.set(name_at, new ArrayList<>(Collections.singletonList(to))); rewired++; continue; }

                    for (String[] r : LOCALS_GONE) if (r[0].equals(tgt) && r[1].equals(tm.name) && r[2].equals(name == null ? "" : name) && r[3].equals(d) && d.equals(h[i + off].getDescriptor())) by = r[4];
                    if (by != null) fill[i + off] = by; else bad = name == null ? d : name;
                }
            }
            if (bad != null) {
                List<Object> a_was = a.values;
                a.desc = UNIQUE;
                a.values = null;
                m.instructions = new InsnList();
                m.tryCatchBlocks = new ArrayList<>();
                m.localVariables = null;
                dflt(m, Type.getReturnType(m.desc));
                m.maxStack = 2;
                m.maxLocals = Type.getArgumentsAndReturnSizes(m.desc) >> 2;
                DEAD_HOOKS.add(c.name + "." + m.name + ": takes a variable 8.x's " + tm.name + " hasn't got there (" + bad + ") [" + why_dead(a_was, m) + "]");
                stubbed++;
                continue;
            }
            boolean any = false;
            for (String f : fill) any |= f != null;
            if (any) { add.add(fill_twin(c, m, h, fill)); rewired++; }
        }
        c.methods.addAll(add);
    }

    @SuppressWarnings("unchecked")
    MethodNode fill_twin(ClassNode c, MethodNode m, Type[] h, String[] fill) {
        boolean stat = (m.access & Opcodes.ACC_STATIC) != 0;
        List<Type> nd = new ArrayList<>();
        for (int i = 0; i < h.length; i++) if (fill[i] == null) nd.add(h[i]);
        Type ret = Type.getReturnType(m.desc);
        MethodNode ad = new MethodNode(Opcodes.ACC_PRIVATE | (stat ? Opcodes.ACC_STATIC : 0), m.name + "$l8", Type.getMethodDescriptor(ret, nd.toArray(new Type[0])), null, null);
        InsnList il = ad.instructions;
        int slot = stat ? 0 : 1;
        if (!stat) il.add(new VarInsnNode(Opcodes.ALOAD, 0));
        for (int i = 0; i < h.length; i++) {
            if (fill[i] == null) { il.add(new VarInsnNode(h[i].getOpcode(Opcodes.ILOAD), slot)); slot += h[i].getSize(); continue; }
            int p = fill[i].indexOf('('), dot = fill[i].lastIndexOf('.', p);
            il.add(stat ? new InsnNode(Opcodes.ACONST_NULL) : new VarInsnNode(Opcodes.ALOAD, 0));
            il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, fill[i].substring(0, dot), fill[i].substring(dot + 1, p), fill[i].substring(p), false));
        }
        il.add(new MethodInsnNode(stat ? Opcodes.INVOKESTATIC : Opcodes.INVOKESPECIAL, c.name, m.name, m.desc, false));
        il.add(new InsnNode(ret.getOpcode(Opcodes.IRETURN)));
        ad.maxLocals = slot;
        ad.maxStack = (Type.getArgumentsAndReturnSizes(m.desc) >> 2) + 2;
        for (int vis = 0; vis < 2; vis++) {
            List<AnnotationNode>[] src = vis == 0 ? m.visibleParameterAnnotations : m.invisibleParameterAnnotations;
            if (src == null) continue;
            List<AnnotationNode>[] dst = new List[nd.size()];
            int off = h.length - src.length, j = 0;
            for (int i = 0; i < h.length; i++) {
                if (fill[i] != null) continue;
                if (i - off >= 0 && src[i - off] != null) dst[j] = new ArrayList<>(src[i - off]);
                j++;
            }
            if (vis == 0) { ad.visibleParameterAnnotations = dst; ad.visibleAnnotableParameterCount = nd.size(); }
            else { ad.invisibleParameterAnnotations = dst; ad.invisibleAnnotableParameterCount = nd.size(); }
        }
        ad.visibleAnnotations = m.visibleAnnotations != null ? m.visibleAnnotations : new ArrayList<>();
        ad.invisibleAnnotations = m.invisibleAnnotations;
        m.visibleAnnotations = null;
        m.invisibleAnnotations = null;
        return ad;
    }

    static final String[][] SPLIT_HOOKS = {
        { "net/minecraft/client/Minecraft", "startWorld(Ljava/lang/String;)V", "createAndStartWorld(Lnet/minecraft/core/world/settings/WorldConfiguration;)V" },
    };

    @SuppressWarnings("unchecked")
    void split_hooks(ClassNode c) {
        String tgt = mixin_target(c);
        ClassNode tc = tgt == null || GAME_JARS.isEmpty() || ours ? null : code7_vars(tgt);
        if (tc == null) return;
        List<MethodNode> add = new ArrayList<>();
        for (MethodNode m : new ArrayList<>(c.methods)) for (int vis = 0; vis < 2; vis++) {
            List<AnnotationNode> l = vis == 0 ? m.visibleAnnotations : m.invisibleAnnotations;
            if (l == null) continue;
            for (AnnotationNode a : new ArrayList<>(l)) {
                if (!a.desc.equals(INJECT) || a.values == null) continue;
                List<?> sels = null;
                boolean capture = false;
                for (int i = 0; i + 1 < a.values.size(); i += 2) {
                    if (a.values.get(i).equals("method") && a.values.get(i + 1) instanceof List) sels = (List<?>) a.values.get(i + 1);
                    if (a.values.get(i).equals("locals") && a.values.get(i + 1) instanceof String[] lc) capture = !lc[1].equals("NO_CAPTURE");
                }
                String[] row = null;
                if (sels != null && sels.size() == 1) for (String[] r : SPLIT_HOOKS) if (r[0].equals(tgt) && r[1].equals(sels.get(0))) row = r;
                MethodNode tm = null;
                if (row != null) for (MethodNode x : tc.methods) if ((x.name + x.desc).equals(row[2])) tm = x;
                if (tm == null || tm.localVariables == null) continue;

                MethodNode mod = m;
                if (m.name.endsWith("$v8")) for (AbstractInsnNode x : m.instructions) if (x instanceof MethodInsnNode y && y.owner.equals(c.name)) for (MethodNode q : c.methods) if (q.name.equals(y.name) && q.desc.equals(y.desc)) mod = q;
                Type[] h = Type.getArgumentTypes(mod.desc), mh = Type.getArgumentTypes(m.desc), ta = Type.getArgumentTypes(tm.desc);
                int cb = 0, mcb = 0;
                while (cb < h.length && !h[cb].getDescriptor().startsWith("Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo")) cb++;
                while (mcb < mh.length && !mh[mcb].getDescriptor().startsWith("Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo")) mcb++;
                if (cb == h.length || !h[cb].getDescriptor().equals(CI) || unused_args(mod, cb).size() != cb || Type.getReturnType(tm.desc).getSort() != Type.VOID) continue;
                List<Integer> places = at_places(a, tm);
                if (places == null || places.size() != 1) continue;
                boolean stat = (mod.access & Opcodes.ACC_STATIC) != 0;
                if (stat != ((tm.access & Opcodes.ACC_STATIC) != 0) && !stat) continue;

                int[] from = new int[h.length];
                List<Type> nd = new ArrayList<>(Arrays.asList(ta));
                nd.add(h[cb]);
                boolean ok = true;
                if (capture) {
                    Set<Integer> dead = unused_args(mod, h.length);
                    int first = (tm.access & Opcodes.ACC_STATIC) != 0 ? 0 : 1, p = places.get(0), last = -1;
                    for (Type t : ta) first += t.getSize();
                    TreeMap<Integer, String> at = new TreeMap<>();
                    for (LocalVariableNode lv : tm.localVariables) if (lv.index >= first && tm.instructions.indexOf(lv.start) <= p && p < tm.instructions.indexOf(lv.end)) at.put(lv.index, lv.desc);
                    List<String> have = new ArrayList<>(at.values());
                    for (int q = cb + 1; q < h.length && ok; q++) {
                        from[q] = -1;
                        if (dead.contains(q)) continue;
                        int hit = -1, n = 0;
                        for (int k = 0; k < have.size(); k++) if (have.get(k).equals(h[q].getDescriptor())) { hit = k; n++; }
                        ok = n == 1;
                        from[q] = hit;
                        last = Math.max(last, hit);
                    }
                    for (int k = 0; ok && k <= last; k++) nd.add(Type.getType(have.get(k)));
                } else for (int q = cb + 1; q < h.length; q++) { from[q] = q - cb - 1; nd.add(h[q]); }
                if (!ok) continue;
                MethodNode ad = new MethodNode(Opcodes.ACC_PRIVATE | (stat ? Opcodes.ACC_STATIC : 0), mod.name + "$s8", Type.getMethodDescriptor(Type.VOID_TYPE, nd.toArray(new Type[0])), null, null);
                InsnList il = ad.instructions;
                int slot = stat ? 0 : 1;
                int[] at8 = new int[nd.size()];
                for (int k = 0; k < nd.size(); k++) { at8[k] = slot; slot += nd.get(k).getSize(); }
                if (!stat) il.add(new VarInsnNode(Opcodes.ALOAD, 0));
                for (int q = 0; q < cb; q++) il.add(zero(h[q]));
                il.add(new VarInsnNode(Opcodes.ALOAD, at8[ta.length]));
                for (int q = cb + 1; q < h.length; q++) {
                    if (from[q] < 0) il.add(zero(h[q]));
                    else il.add(new VarInsnNode(h[q].getOpcode(Opcodes.ILOAD), at8[ta.length + 1 + from[q]]));
                }
                il.add(new MethodInsnNode(stat ? Opcodes.INVOKESTATIC : Opcodes.INVOKESPECIAL, c.name, mod.name, mod.desc, false));
                il.add(new InsnNode(Opcodes.RETURN));
                ad.maxLocals = slot;
                ad.maxStack = (Type.getArgumentsAndReturnSizes(mod.desc) >> 2) + 2;
                AnnotationNode a2 = new AnnotationNode(INJECT);
                a2.values = new ArrayList<>();
                for (int i = 0; i + 1 < a.values.size(); i += 2) {
                    Object k = a.values.get(i), v = a.values.get(i + 1);
                    if (k.equals("method")) v = new ArrayList<>(Collections.singletonList(row[2]));
                    else if (k.equals("locals")) v = new String[] { "Lorg/spongepowered/asm/mixin/injection/callback/LocalCapture;", "CAPTURE_FAILSOFT" };
                    else if (v instanceof List) v = new ArrayList<>((List<?>) v);
                    a2.values.add(k);
                    a2.values.add(v);
                }
                final_sels.add(row[2]);
                ad.visibleAnnotations = new ArrayList<>(Collections.singletonList(a2));

                if (!capture && h.length > cb + 1) move_sugar(m, ad, mh.length - mcb - 1);
                add.add(ad);
                rewired++;
            }
        }
        c.methods.addAll(add);
    }

    static final String NSID = "Lnet/minecraft/core/util/collection/NamespaceID;", SHAPES = "openhouse/v7/Shape8";
    static final String[][] CALL_SHAPES = {
        { "net/minecraft/core/entity/Mob", "<init>", NSID + "getPermanent(Ljava/lang/String;Ljava/lang/String;)" + NSID, "", "setTextureIdentifier(Ljava/lang/String;Ljava/lang/String;)V", "1", "tex" },
        { "net/minecraft/core/entity/player/Player", "getCurrentPlayerStrVsBlock", "Lnet/minecraft/core/entity/player/Player;isUnderLiquid(Lnet/minecraft/core/block/material/Material;)Z", "", "isUnderAcidOrWater()Z", "1", "wet" },
        { "net/minecraft/client/render/block/model/BlockModelWireRedstone", "render", "Lnet/minecraft/core/world/WorldSource;isBlockNormalCube(III)Z", "0-3",
            "shouldConnectToSide(Lnet/minecraft/core/world/WorldSource;Lnet/minecraft/core/world/pos/TilePosc;Lnet/minecraft/core/util/helper/Side;)Z", "4", "wire" },
    };

    @SuppressWarnings("unchecked")
    void call_shapes(ClassNode c) {
        String tgt = mixin_target(c);
        ClassNode tc = tgt == null || GAME_JARS.isEmpty() || ours ? null : code7(tgt), sc = shim.get(SHAPES);
        if (tc == null || sc == null) return;
        List<MethodNode> add = new ArrayList<>();
        for (MethodNode m : new ArrayList<>(c.methods)) for (int vis = 0; vis < 2; vis++) {
            List<AnnotationNode> l = vis == 0 ? m.visibleAnnotations : m.invisibleAnnotations;
            if (l == null || m.visibleParameterAnnotations != null || m.invisibleParameterAnnotations != null) continue;
            for (AnnotationNode a : new ArrayList<>(l)) {
                if (!a.desc.equals("Lorg/spongepowered/asm/mixin/injection/Redirect;") || a.values == null) continue;
                List<String> ats = at_targets(a);
                if (ats.size() != 1) continue;
                String t = ats.get(0);
                for (String[] r : CALL_SHAPES) {
                    if (!r[2].equals(t) || !ancestors(tgt).contains(r[0]) && !tgt.equals(r[0])) continue;

                    List<MethodNode> in = new ArrayList<>();
                    int sel_n = 0;
                    for (int i = 0; i + 1 < a.values.size(); i += 2) if (a.values.get(i).equals("method") && a.values.get(i + 1) instanceof List) for (Object o : (List<?>) a.values.get(i + 1)) {
                        String s = (String) o, nm = s.contains("(") ? s.substring(0, s.indexOf('(')) : s, ds = s.contains("(") ? s.substring(s.indexOf('(')) : null;
                        sel_n++;
                        for (MethodNode tm : tc.methods) if (tm.name.equals(nm) && tm.name.equals(r[1]) && (ds == null || tm.desc.equals(ds))) in.add(tm);
                    }
                    if (in.isEmpty() || sel_n != 1) continue;
                    String xo = t.substring(1, t.indexOf(';')), xn = t.substring(t.indexOf(';') + 1, t.indexOf('(')), xd = t.substring(t.indexOf('('));
                    String yn = r[4].substring(0, r[4].indexOf('(')), yd = r[4].substring(r[4].indexOf('('));
                    MethodInsnNode y = null;
                    boolean fits = true;
                    for (MethodNode tm : in) {
                        int n = 0;
                        for (AbstractInsnNode x : tm.instructions) if (x instanceof MethodInsnNode z) {
                            if (z.owner.equals(xo) && z.name.equals(xn) && z.desc.equals(xd)) fits = false;
                            if (!z.name.equals(yn) || !z.desc.equals(yd)) continue;
                            if (y != null && (!y.owner.equals(z.owner) || y.getOpcode() != z.getOpcode())) fits = false;
                            y = z;
                            n++;
                        }
                        fits &= n == Integer.parseInt(r[5]);
                    }
                    if (!fits || y == null || !slice_is(a, t, r[3])) continue;

                    Type[] h = Type.getArgumentTypes(m.desc), xa = Type.getArgumentTypes(xd);
                    Type xr = Type.getReturnType(xd), yr = Type.getReturnType(yd);
                    boolean x_inst = h.length == xa.length + 1, y_stat = y.getOpcode() == Opcodes.INVOKESTATIC, stat = (m.access & Opcodes.ACC_STATIC) != 0;
                    if (!x_inst && h.length != xa.length || !Type.getReturnType(m.desc).equals(xr)) continue;
                    for (int i = 0; i < xa.length; i++) fits &= h[i + (x_inst ? 1 : 0)].equals(xa[i]);
                    List<Type> ya = new ArrayList<>();
                    if (!y_stat) ya.add(Type.getObjectType(y.owner));
                    ya.addAll(Arrays.asList(Type.getArgumentTypes(yd)));

                    MethodNode[] arg = new MethodNode[h.length];
                    MethodNode done = null;
                    for (MethodNode sm : sc.methods) {
                        if ((sm.access & Opcodes.ACC_STATIC) == 0) continue;
                        for (int i = 0; i < h.length; i++) if (sm.name.equals(r[6] + "_a" + i) && Type.getArgumentTypes(sm.desc).length == ya.size() && Type.getReturnType(sm.desc).equals(h[i])) arg[i] = sm;
                        if (sm.name.equals(r[6] + "_done") && Type.getArgumentTypes(sm.desc).length == ya.size() + (xr.getSort() == Type.VOID ? 0 : 1) && Type.getReturnType(sm.desc).equals(yr)) done = sm;
                    }
                    for (MethodNode sm : arg) fits &= sm != null;
                    if (!fits || done == null) continue;
                    MethodNode ad = new MethodNode(Opcodes.ACC_PRIVATE | (stat ? Opcodes.ACC_STATIC : 0), m.name + "$c8", Type.getMethodDescriptor(yr, ya.toArray(new Type[0])), null, null);
                    InsnList il = ad.instructions;
                    int first = stat ? 0 : 1, top = first;
                    for (Type yt : ya) top += yt.getSize();
                    if (!stat) il.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    for (int i = 0; i < h.length; i++) {
                        int s = first;
                        for (Type yt : ya) { il.add(new VarInsnNode(yt.getOpcode(Opcodes.ILOAD), s)); s += yt.getSize(); }
                        il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, SHAPES, arg[i].name, arg[i].desc, false));
                    }
                    il.add(new MethodInsnNode(stat ? Opcodes.INVOKESTATIC : Opcodes.INVOKESPECIAL, c.name, m.name, m.desc, false));
                    int s = first;
                    for (Type yt : ya) { il.add(new VarInsnNode(yt.getOpcode(Opcodes.ILOAD), s)); s += yt.getSize(); }
                    il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, SHAPES, done.name, done.desc, false));
                    il.add(new InsnNode(yr.getOpcode(Opcodes.IRETURN)));
                    ad.maxLocals = top;
                    ad.maxStack = 2 * top + (Type.getArgumentsAndReturnSizes(m.desc) >> 2) + 4;
                    for (int i = a.values.size() - 2; i >= 0; i -= 2) if (a.values.get(i).equals("slice")) { a.values.remove(i + 1); a.values.remove(i); }
                    set_at_target(a, t, "L" + y.owner + ";" + yn + yd);
                    ad.visibleAnnotations = m.visibleAnnotations != null ? m.visibleAnnotations : new ArrayList<>();
                    ad.invisibleAnnotations = m.invisibleAnnotations;
                    m.visibleAnnotations = null;
                    m.invisibleAnnotations = null;
                    add.add(ad);
                    rewired++;
                    break;
                }
                if (m.visibleAnnotations == null && m.invisibleAnnotations == null) break;
            }
            if (m.visibleAnnotations == null && m.invisibleAnnotations == null) break;
        }
        c.methods.addAll(add);
    }

    static boolean slice_is(AnnotationNode a, String t, String which) {
        int from = -1, to = -1;
        boolean sliced = false;
        for (int i = 0; i + 1 < a.values.size(); i += 2) {
            Object k = a.values.get(i), v = a.values.get(i + 1);
            if (k.equals("at")) {
                for (Object o : v instanceof List ? (List<?>) v : Collections.singletonList(v)) if (o instanceof AnnotationNode at && at.values != null)
                    for (int q = 0; q + 1 < at.values.size(); q += 2) if (!at.values.get(q).equals("value") && !at.values.get(q).equals("target") && !at.values.get(q).equals("remap")) return false;
            }
            if (!k.equals("slice")) continue;
            sliced = true;
            for (Object o : v instanceof List ? (List<?>) v : Collections.singletonList(v)) {
                if (!(o instanceof AnnotationNode sl) || sl.values == null) return false;
                for (int q = 0; q + 1 < sl.values.size(); q += 2) {
                    if (!(sl.values.get(q + 1) instanceof AnnotationNode end) || end.values == null) return false;
                    int ord = 0;
                    boolean mine = false, invoke = false;
                    for (int e = 0; e + 1 < end.values.size(); e += 2) {
                        Object ek = end.values.get(e), ev = end.values.get(e + 1);
                        if (ek.equals("target")) mine = t.equals(ev);
                        else if (ek.equals("value")) invoke = "INVOKE".equals(ev);
                        else if (ek.equals("ordinal")) ord = (Integer) ev;
                        else if (!ek.equals("remap")) return false;
                    }
                    if (!mine || !invoke) return false;
                    if (sl.values.get(q).equals("from")) from = ord; else if (sl.values.get(q).equals("to")) to = ord; else return false;
                }
            }
        }
        if (which.isEmpty()) return !sliced;
        return sliced && which.equals(from + "-" + to);
    }

    static boolean on_model(MethodNode tm, MethodInsnNode y) {
        try {
            org.objectweb.asm.tree.analysis.Frame<org.objectweb.asm.tree.analysis.SourceValue> f =
                new org.objectweb.asm.tree.analysis.Analyzer<>(new org.objectweb.asm.tree.analysis.SourceInterpreter()).analyze("x", tm)[tm.instructions.indexOf(y)];
            if (f == null) return false;
            org.objectweb.asm.tree.analysis.SourceValue on = f.getStack(f.getStackSize() - 1 - Type.getArgumentTypes(y.desc).length);
            if (on.insns.size() != 1) return false;
            AbstractInsnNode s = on.insns.iterator().next();
            return s instanceof MethodInsnNode g && g.owner.equals("net/minecraft/client/render/renderer/GLRenderer") && g.name.equals("modelM4f");
        } catch (org.objectweb.asm.tree.analysis.AnalyzerException e) { return false; }
    }

    @SuppressWarnings("unchecked")
    boolean at_spot(AnnotationNode a, String tgt, List<MethodNode> in, String t) {
        for (MethodNode tm : in) if (!tm.name.equals(in.get(0).name)) return false;
        boolean field = t.indexOf('(') < 0;
        for (int i = 0; i + 1 < a.values.size(); i += 2) {
            if (a.values.get(i).equals("slice")) return false;
            if (!a.values.get(i).equals("at")) continue;
            Object v = a.values.get(i + 1);
            List<Object> list = v instanceof List ? (List<Object>) v : null;
            for (Object o : list != null ? new ArrayList<>(list) : Collections.singletonList(v)) if (o instanceof AnnotationNode at && at.values != null) {
                int ord = -1;
                boolean mine = false, kind = false;
                for (int k = 0; k + 1 < at.values.size(); k += 2) {
                    Object key = at.values.get(k), val = at.values.get(k + 1);
                    if (key.equals("target")) mine = t.equals(val);
                    else if (key.equals("value")) kind = (field ? "FIELD" : "INVOKE").equals(val);
                    else if (key.equals("ordinal") && val instanceof Integer n) ord = n;
                    else if (!key.equals("shift") && !key.equals("remap")) return false;
                }
                if (!mine || !kind) continue;
                List<String[]> rows = new ArrayList<>();
                for (String[] r : AT_SPOTS) if (r[0].equals(tgt) && r[1].equals(in.get(0).name) && r[2].equals(t) && (r[3].isEmpty() ? -1 : Integer.parseInt(r[3])) == ord) rows.add(r);
                if (rows.isEmpty()) continue;
                if (rows.size() > 1 && list == null) return false;
                for (String[] r : rows) for (MethodNode tm : in) {
                    boolean all = r[5].equals("*");
                    int n = 0;
                    for (AbstractInsnNode x : tm.instructions) {
                        if (x instanceof MethodInsnNode y && r[4].equals("L" + y.owner + ";" + y.name + y.desc)) n++;
                        if (x instanceof FieldInsnNode y && r[4].equals("L" + y.owner + ";" + y.name + ":" + y.desc)) n++;
                    }
                    if (all ? n < 1 : r[5].isEmpty() ? n != 1 : n <= Integer.parseInt(r[5])) return false;
                }
                List<Object> was = new ArrayList<>(at.values);
                for (int q = 0; q < rows.size(); q++) {
                    String[] r = rows.get(q);
                    AnnotationNode to = at;
                    if (q > 0) { to = new AnnotationNode(at.desc); to.values = new ArrayList<>(was); list.add(to); }
                    boolean f8 = r[4].indexOf('(') < 0;
                    set(to, "target", r[4]);
                    if (f8 != field) set(to, "value", f8 ? "FIELD" : "INVOKE");
                    if (!r[5].isEmpty() && !r[5].equals("*")) set(to, "ordinal", Integer.parseInt(r[5]));
                    if (!r[6].isEmpty()) set(to, "shift", new String[] { "Lorg/spongepowered/asm/mixin/injection/At$Shift;", r[6] });
                }
                return true;
            }
        }
        return false;
    }

    static final String WLD = "net/minecraft/core/world/World", LST = "Lnet/minecraft/core/world/save/LevelStorage;", DIM = "Lnet/minecraft/core/world/Dimension;",
        WTY = "Lnet/minecraft/core/world/type/WorldType;", WCF = "Lnet/minecraft/core/world/settings/WorldConfiguration;";
    static final String[][] CTORS7 = {

        { WLD, "(" + LST + "Ljava/lang/String;" + DIM + WTY + "J)V", "(" + LST + WCF + DIM + ")V", "" },
        { WLD, "(" + LST + "Ljava/lang/String;J" + DIM + WTY + ")V", "(" + LST + WCF + DIM + ")V", "" },

        { WLD, "(L" + WLD + ";" + DIM + ")V", "(L" + WLD + ";" + WCF + DIM + ")V", "+" },
    };
    @SuppressWarnings("unchecked")
    void back_ctors(ClassNode c) {
        String tgt = mixin_target(c);
        ClassNode tc = tgt == null ? null : g7.get(tgt);
        if (tc == null) return;
        for (MethodNode m : c.methods) for (List<AnnotationNode> l : Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) {
            if (l == null) continue;
            for (AnnotationNode a : l) {
                if (!a.desc.equals(INJECT) || a.values == null || plain_ats(a) == null || !m.desc.equals("(" + CI + ")V")) continue;
                for (int i = 0; i + 1 < a.values.size(); i += 2) {
                    if (!a.values.get(i).equals("method") || !(a.values.get(i + 1) instanceof List)) continue;
                    List<Object> out = new ArrayList<>();
                    for (Object o : (List<Object>) a.values.get(i + 1)) {
                        String sel = (String) o;
                        boolean keep = true;
                        if (sel.startsWith("<init>(")) for (String[] r : CTORS7) {
                            if (!r[0].equals(tgt) || !sel.equals("<init>" + r[1])) continue;
                            boolean old = false, now = false;
                            for (MethodNode tm : tc.methods) if (tm.name.equals("<init>")) { old |= tm.desc.equals(r[1]); now |= tm.desc.equals(r[2]); }
                            if (!now || old != r[3].equals("+")) continue;
                            keep = old;

                            if (!out.contains("<init>" + r[2])) { out.add("<init>" + r[2]); final_sels.add("<init>" + r[2]); rewired++; }
                        }
                        if (keep && !out.contains(sel)) out.add(sel);
                    }
                    a.values.set(i + 1, out);
                }
            }
        }
    }

    static final String REDIRECT = "Lorg/spongepowered/asm/mixin/injection/Redirect;";
    void wrap_new_owner(ClassNode c) {
        if (GAME_JARS.isEmpty()) return;
        String tgt = mixin_target(c);
        ClassNode tc = tgt == null ? null : code7(tgt);
        if (tc == null) return;
        for (MethodNode m : c.methods) for (List<AnnotationNode> l : Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) {
            if (l == null) continue;
            for (AnnotationNode a : l) {
                if (!a.desc.equals(WRAP_OP) && !a.desc.equals(REDIRECT) || a.values == null) continue;
                List<String> ats = at_targets(a);
                if (ats.size() != 1 || !ats.get(0).startsWith("L") || ats.get(0).indexOf('(') < 0) continue;
                String t = ats.get(0), owner = t.substring(1, t.indexOf(';')), name = t.substring(t.indexOf(';') + 1, t.indexOf('(')), desc = t.substring(t.indexOf('('));
                String od = "L" + owner + ";";
                if (!game(owner) || name.startsWith("<") || !m.desc.startsWith("(" + od) || (m.access & Opcodes.ACC_STATIC) != 0) continue;
                boolean still = false;
                for (String anc : ancestors(owner)) still |= find(anc, name, desc) != null;
                if (still) continue;
                List<MethodNode> in = new ArrayList<>();
                for (int i = 0; i + 1 < a.values.size(); i += 2) if (a.values.get(i).equals("method") && a.values.get(i + 1) instanceof List) for (Object o : (List<?>) a.values.get(i + 1)) {
                    String s = (String) o, nm = s.contains("(") ? s.substring(0, s.indexOf('(')) : s, ds = s.contains("(") ? s.substring(s.indexOf('(')) : null;
                    for (MethodNode tm : tc.methods) if (tm.name.equals(nm) && (ds == null || tm.desc.equals(ds))) in.add(tm);
                }
                MethodInsnNode like = null;
                boolean one = !in.isEmpty();
                for (MethodNode tm : in) for (AbstractInsnNode x : tm.instructions) if (x instanceof MethodInsnNode y && y.name.equals(name) && y.desc.equals(desc) && x.getOpcode() != Opcodes.INVOKESTATIC) {
                    if (like != null && !like.owner.equals(y.owner)) one = false;
                    like = y;
                }
                if (!one || like == null || !game(like.owner)) continue;

                boolean blind = true;
                for (AbstractInsnNode x : m.instructions) {
                    if (x instanceof FieldInsnNode y && (y.owner.equals(owner) || y.desc.equals(od))) blind = false;
                    if (x instanceof MethodInsnNode y && (y.owner.equals(owner) || y.desc.contains(od))) blind = false;
                    if (x instanceof TypeInsnNode y && y.desc.equals(owner)) blind = false;
                    if (x instanceof InvokeDynamicInsnNode y && y.desc.contains(od)) blind = false;
                    if (x instanceof VarInsnNode y && x.getOpcode() == Opcodes.ASTORE && y.var == 1) blind = false;
                }
                if (!blind) continue;
                m.desc = "(L" + like.owner + ";" + m.desc.substring(od.length() + 1);
                m.signature = null;
                if (m.localVariables != null) for (LocalVariableNode lv : m.localVariables) if (lv.index == 1 && lv.desc.equals(od)) { lv.desc = "L" + like.owner + ";"; lv.signature = null; }
                String t8 = "L" + like.owner + ";" + name + desc;
                set_at_target(a, t, t8);
                final_sels.add(t8);
                rewired++;
            }
        }
    }

    static final String MODIFY_ARG = "Lorg/spongepowered/asm/mixin/injection/ModifyArg;";
    void back_arg(ClassNode c) {
        if (GAME_JARS.isEmpty()) return;
        String tgt = mixin_target(c);
        ClassNode tc = tgt == null ? null : code7(tgt);
        if (tc == null) return;
        List<MethodNode> add = new ArrayList<>();
        for (MethodNode m : new ArrayList<>(c.methods)) for (int vis = 0; vis < 2; vis++) {
            List<AnnotationNode> l = vis == 0 ? m.visibleAnnotations : m.invisibleAnnotations;
            if (l == null || m.visibleParameterAnnotations != null || m.invisibleParameterAnnotations != null) continue;
            for (AnnotationNode a : new ArrayList<>(l)) {
                if (!a.desc.equals(MODIFY_ARG) || a.values == null) continue;
                Type[] h = Type.getArgumentTypes(m.desc);
                Type v7 = Type.getReturnType(m.desc);
                if (h.length != 1 || !h[0].equals(v7)) continue;
                int idx = -1, idx_at = -1;
                List<MethodNode> in = new ArrayList<>();
                for (int i = 0; i + 1 < a.values.size(); i += 2) {
                    if (a.values.get(i).equals("index") && a.values.get(i + 1) instanceof Integer n) { idx = n; idx_at = i + 1; }
                    if (a.values.get(i).equals("method") && a.values.get(i + 1) instanceof List) for (Object o : (List<?>) a.values.get(i + 1)) {
                        String s = (String) o, nm = s.contains("(") ? s.substring(0, s.indexOf('(')) : s, ds = s.contains("(") ? s.substring(s.indexOf('(')) : null;
                        for (MethodNode tm : tc.methods) if (tm.name.equals(nm) && (ds == null || tm.desc.equals(ds))) in.add(tm);
                    }
                }
                List<String> ats = at_targets(a);
                if (idx < 0 || in.isEmpty() || ats.size() != 1 || !ats.get(0).startsWith("L") || ats.get(0).indexOf('(') < 0) continue;
                String t = ats.get(0), owner = t.substring(1, t.indexOf(';')), name = t.substring(t.indexOf(';') + 1, t.indexOf('(')), desc = t.substring(t.indexOf('('));
                Type[] mine = Type.getArgumentTypes(desc);
                if (!game(owner) || name.startsWith("<") || idx >= mine.length || !mine[idx].equals(v7)) continue;
                Set<String> names = names7(name);
                List<String> up = ancestors(owner);
                for (String anc : up) if (g7.containsKey(anc)) for (Map.Entry<String, Fwd> fe : fwd_in(anc).entrySet()) if (fe.getKey().startsWith(name + "(") && !fe.getValue().hook) names.add(fe.getValue().g_name);
                Map<String, MethodInsnNode> seen = new LinkedHashMap<>();
                boolean exact = false;
                for (MethodNode tm : in) for (AbstractInsnNode x : tm.instructions) if (x instanceof MethodInsnNode y && names.contains(y.name)) {
                    if (!(y.owner.equals(owner) || up.contains(y.owner) || ancestors(y.owner).contains(owner))) continue;
                    exact |= y.owner.equals(owner) && y.name.equals(name) && y.desc.equals(desc);
                    seen.put(y.owner + "." + y.name + y.desc, y);
                }
                if (exact || seen.size() != 1) continue;
                MethodInsnNode y = seen.values().iterator().next();
                Type[] theirs = Type.getArgumentTypes(y.desc);
                int[] plan = back_plan(mine, theirs, true);
                if (plan == null) continue;
                int j8 = -1;
                for (int j = 0, i = 0; j < theirs.length; i += plan[j], j++) if (plan[j] == 1 && i == idx) j8 = j;
                if (j8 < 0) continue;
                Type v8 = theirs[j8];
                if (arg_fit(v8, v7) < 0 || arg_fit(v7, v8) < 0) continue;
                String t8 = "L" + y.owner + ";" + y.name + y.desc;
                a.values.set(idx_at, j8);
                set_at_target(a, t, t8);
                final_sels.add(t8);
                rewired++;
                if (v8.equals(v7)) continue;
                boolean stat = (m.access & Opcodes.ACC_STATIC) != 0;
                MethodNode ad = new MethodNode(Opcodes.ACC_PRIVATE | (stat ? Opcodes.ACC_STATIC : 0), m.name + "$v8", "(" + v8.getDescriptor() + ")" + v8.getDescriptor(), null, null);
                InsnList il = ad.instructions;
                if (!stat) il.add(new VarInsnNode(Opcodes.ALOAD, 0));
                il.add(new VarInsnNode(v8.getOpcode(Opcodes.ILOAD), stat ? 0 : 1));
                convert(il, v8, v7);
                il.add(new MethodInsnNode(stat ? Opcodes.INVOKESTATIC : Opcodes.INVOKESPECIAL, c.name, m.name, m.desc, false));
                convert(il, v7, v8);
                il.add(new InsnNode(v8.getOpcode(Opcodes.IRETURN)));
                ad.maxLocals = 1 + v8.getSize();
                ad.maxStack = 6;
                l.remove(a);
                if (vis == 0) ad.visibleAnnotations = new ArrayList<>(Collections.singletonList(a));
                else ad.invisibleAnnotations = new ArrayList<>(Collections.singletonList(a));
                add.add(ad);
            }
        }
        c.methods.addAll(add);
    }

    static final String LAB = "net/minecraft/core/world/generate/feature/WorldFeatureLabyrinth";
    static final String[][] ANSWER_KEPT = {
        { LAB, "pickCheckLootItem", "L" + LAB + ";treasureGenerated:Z", "1", "generateStatue(Lnet/minecraft/core/world/World;IIII)V", "treasureItem", "Lnet/minecraft/core/item/ItemStack;" },
    };
    void back_kept(ClassNode c) {
        String tgt = mixin_target(c);
        ClassNode tc = tgt == null ? null : g7.get(tgt);
        if (tc == null) return;
        String cir = CIR.substring(1, CIR.length() - 1), ci = CI.substring(1, CI.length() - 1);
        List<MethodNode> add = new ArrayList<>();
        for (MethodNode m : new ArrayList<>(c.methods)) for (int vis = 0; vis < 2; vis++) {
            List<AnnotationNode> l = vis == 0 ? m.visibleAnnotations : m.invisibleAnnotations;
            if (l == null || m.visibleParameterAnnotations != null || m.invisibleParameterAnnotations != null || (m.access & Opcodes.ACC_STATIC) != 0) continue;
            for (AnnotationNode a : new ArrayList<>(l)) {
                if (!a.desc.equals(INJECT) || a.values == null || !m.desc.endsWith(CIR + ")V")) continue;
                String sel = null, t = null;
                int ord = -1, n_at = 0;
                for (int i = 0; i + 1 < a.values.size(); i += 2) {
                    if (a.values.get(i).equals("method") && a.values.get(i + 1) instanceof List<?> s && s.size() == 1) sel = (String) s.get(0);
                    if (a.values.get(i).equals("at")) for (Object o : a.values.get(i + 1) instanceof List<?> al ? al : Collections.singletonList(a.values.get(i + 1))) if (o instanceof AnnotationNode at && at.values != null) {
                        n_at++;
                        for (int k = 0; k + 1 < at.values.size(); k += 2) { if (at.values.get(k).equals("target")) t = (String) at.values.get(k + 1); if (at.values.get(k).equals("ordinal") && at.values.get(k + 1) instanceof Integer n) ord = n; }
                    }
                }
                if (sel == null || t == null || n_at != 1) continue;
                String nm = sel.contains("(") ? sel.substring(0, sel.indexOf('(')) : sel;
                for (String[] r : ANSWER_KEPT) {
                    if (!r[0].equals(tgt) || !r[1].equals(nm) || !r[2].equals(t) || Integer.parseInt(r[3]) != ord) continue;

                    boolean gone = true, use = false, kept = false;
                    for (MethodNode tm : tc.methods) use |= (tm.name + tm.desc).equals(r[4]);
                    for (FieldNode f : tc.fields) kept |= f.name.equals(r[5]) && f.desc.equals(r[6]) && (f.access & Opcodes.ACC_STATIC) == 0;
                    ClassNode code = code7(tgt);
                    if (code != null) for (MethodNode tm : code.methods) if (tm.name.equals(nm)) for (AbstractInsnNode x : tm.instructions) gone &= !(x instanceof FieldInsnNode y && t.equals("L" + y.owner + ";" + y.name + ":" + y.desc));
                    Type[] h = Type.getArgumentTypes(m.desc);
                    if (!gone || !use || !kept || unused_args(m, h.length - 1).size() != h.length - 1) continue;

                    boolean has = false;
                    for (FieldNode f : c.fields) has |= f.name.equals(r[5]) && f.desc.equals(r[6]);
                    if (!has) {
                        FieldNode f = new FieldNode(Opcodes.ACC_PUBLIC, r[5], r[6], null, null);
                        f.visibleAnnotations = new ArrayList<>(Collections.singletonList(new AnnotationNode(SHADOW)));
                        c.fields.add(f);
                    }
                    Type[] ua = Type.getArgumentTypes(r[4].substring(r[4].indexOf('(')));
                    List<Type> nd = new ArrayList<>(Arrays.asList(ua));
                    nd.add(Type.getType(CI));
                    MethodNode ad = new MethodNode(Opcodes.ACC_PRIVATE, m.name + "$v8", Type.getMethodDescriptor(Type.VOID_TYPE, nd.toArray(new Type[0])), null, null);
                    int slot = 1;
                    for (Type u : ua) slot += u.getSize();
                    int c7 = slot + 1;
                    InsnList il = ad.instructions;
                    il.add(new TypeInsnNode(Opcodes.NEW, cir));
                    il.add(new InsnNode(Opcodes.DUP));
                    il.add(new LdcInsnNode(nm));
                    il.add(new InsnNode(Opcodes.ICONST_1));
                    il.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, cir, "<init>", "(Ljava/lang/String;Z)V", false));
                    il.add(new VarInsnNode(Opcodes.ASTORE, c7));
                    il.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    for (int q = 0; q < h.length - 1; q++) dflt_value(il, h[q]);
                    il.add(new VarInsnNode(Opcodes.ALOAD, c7));
                    il.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, c.name, m.name, m.desc, false));
                    LabelNode end = new LabelNode();
                    il.add(new VarInsnNode(Opcodes.ALOAD, c7));
                    il.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, ci, "isCancelled", "()Z", false));
                    il.add(new JumpInsnNode(Opcodes.IFEQ, end));
                    il.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    il.add(new VarInsnNode(Opcodes.ALOAD, c7));
                    il.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, cir, "getReturnValue", "()Ljava/lang/Object;", false));
                    il.add(new TypeInsnNode(Opcodes.CHECKCAST, Type.getType(r[6]).getInternalName()));
                    il.add(new FieldInsnNode(Opcodes.PUTFIELD, c.name, r[5], r[6]));
                    il.add(end);
                    il.add(new InsnNode(Opcodes.RETURN));
                    frames_needed = true;
                    ad.maxLocals = c7 + 1;
                    ad.maxStack = 8;
                    AnnotationNode inj = new AnnotationNode(INJECT);
                    inj.values = new ArrayList<>(Arrays.asList("method", new ArrayList<>(Collections.singletonList(r[4])), "at", new ArrayList<>(Collections.singletonList(at_node("HEAD"))), "require", 0));
                    l.remove(a);
                    ad.visibleAnnotations = new ArrayList<>(Collections.singletonList(inj));
                    final_sels.add(r[4]);
                    add.add(ad);
                    rewired++;
                    break;
                }
            }
        }
        c.methods.addAll(add);
    }

    static final String EXPR = "Lcom/llamalad7/mixinextras/expression/Expression;";
    static final String[][] GUARDS = {
        { "net/minecraft/core/item/block/ItemBlock", "onUseItemOnBlock", "?.stackSize <= 0",
            "onUseOnBlock(Lnet/minecraft/core/item/ItemStack;Lnet/minecraft/core/world/World;Lnet/minecraft/core/entity/player/Player;Lnet/minecraft/core/world/pos/TilePosc;Lnet/minecraft/core/util/helper/Side;DD)Z",
            "0", "openhouse/v7/Guards.no_stack", "false" },
    };
    void back_guards(ClassNode c) {
        String tgt = mixin_target(c);
        ClassNode tc = tgt == null ? null : g7.get(tgt);
        if (tc == null) return;
        List<MethodNode> add = new ArrayList<>();
        for (MethodNode m : new ArrayList<>(c.methods)) {
            if (m.visibleAnnotations == null || m.visibleParameterAnnotations != null || m.invisibleParameterAnnotations != null || (m.access & Opcodes.ACC_STATIC) != 0) continue;
            AnnotationNode mev = null;
            String expr = null, sel = null;
            for (List<AnnotationNode> l : Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) if (l != null) for (AnnotationNode a : l) {
                if (a.values == null) continue;
                if (a.desc.equals(MEV)) { mev = a; for (int i = 0; i + 1 < a.values.size(); i += 2) if (a.values.get(i).equals("method") && a.values.get(i + 1) instanceof List<?> s && s.size() == 1) sel = (String) s.get(0); }
                if (a.desc.equals(EXPR)) for (int i = 0; i + 1 < a.values.size(); i += 2) if (a.values.get(i).equals("value") && a.values.get(i + 1) instanceof List<?> s && s.size() == 1) expr = (String) s.get(0);
            }
            Type[] h = Type.getArgumentTypes(m.desc);
            if (mev == null || expr == null || sel == null || h.length < 2 || !m.desc.startsWith("(Z") || !m.desc.endsWith(")Z")) continue;
            for (String[] r : GUARDS) {

                if (!r[0].equals(tgt) || !(r[1].equals(sel) || r[3].equals(sel) || r[3].startsWith(sel + "(")) || !r[2].equals(expr)) continue;
                MethodNode tm = null;
                for (MethodNode x : tc.methods) if ((x.name + x.desc).equals(r[3])) tm = x;
                if (tm == null) continue;
                Type[] mine = Arrays.copyOfRange(h, 1, h.length), theirs = Type.getArgumentTypes(tm.desc);

                Fwd w = fwd_to(tgt, r[1], mine, theirs);
                if (w == null) w = align_fwd(mine, theirs, m);
                if (w == null) continue;
                List<Type> nd = new ArrayList<>(Arrays.asList(theirs));
                nd.add(Type.getType(CIR));
                MethodNode ad = new MethodNode(Opcodes.ACC_PRIVATE, m.name + "$v8", Type.getMethodDescriptor(Type.VOID_TYPE, nd.toArray(new Type[0])), null, null);
                int[] g_at = new int[theirs.length];
                int slot = 1;
                for (int j = 0; j < theirs.length; j++) { g_at[j] = slot; slot += theirs[j].getSize(); }
                int about = Integer.parseInt(r[4]), dot = r[5].lastIndexOf('.');
                InsnList il = ad.instructions;
                il.add(new VarInsnNode(Opcodes.ALOAD, 0));
                il.add(new VarInsnNode(theirs[about].getOpcode(Opcodes.ILOAD), g_at[about]));
                il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, r[5].substring(0, dot), r[5].substring(dot + 1), "(" + theirs[about].getDescriptor() + ")Z", false));
                if (!fwd_args(il, w, mine, theirs, g_at)) continue;
                il.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, c.name, m.name, m.desc, false));
                LabelNode end = new LabelNode();
                il.add(new JumpInsnNode(Opcodes.IFEQ, end));
                il.add(new VarInsnNode(Opcodes.ALOAD, slot));
                il.add(new FieldInsnNode(Opcodes.GETSTATIC, "java/lang/Boolean", r[6].equals("true") ? "TRUE" : "FALSE", "Ljava/lang/Boolean;"));
                il.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, CIR.substring(1, CIR.length() - 1), "setReturnValue", "(Ljava/lang/Object;)V", false));
                il.add(end);
                il.add(new InsnNode(Opcodes.RETURN));
                frames_needed = true;
                ad.maxLocals = slot + 1;
                ad.maxStack = slot + 8;
                AnnotationNode inj = new AnnotationNode(INJECT);
                inj.values = new ArrayList<>(Arrays.asList("method", new ArrayList<>(Collections.singletonList(r[3])), "at", new ArrayList<>(Collections.singletonList(at_node("HEAD"))), "cancellable", Boolean.TRUE, "require", 0));
                ad.visibleAnnotations = new ArrayList<>(Collections.singletonList(inj));

                for (List<AnnotationNode> l : Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) if (l != null) l.removeIf(a -> a.desc.equals(MEV) || a.desc.startsWith("Lcom/llamalad7/mixinextras/expression/"));
                final_sels.add(r[3]);
                add.add(ad);
                rewired++;
                break;
            }
        }
        c.methods.addAll(add);
    }

    final List<Object[]> pulled_inj = new ArrayList<>();

    static AnnotationNode at_method(AnnotationNode a, String sel) {
        AnnotationNode p = new AnnotationNode(a.desc);
        p.values = new ArrayList<>(a.values);
        for (int i = 0; i + 1 < p.values.size(); i += 2) if (p.values.get(i).equals("method")) p.values.set(i + 1, new ArrayList<>(Collections.singletonList(sel)));
        return p;
    }
    void override_copies(ClassNode c) {
        String tgt = mixin_target(c);
        for (Object[] p : pulled_inj) {
            MethodNode m = (MethodNode) p[0];
            AnnotationNode a = (AnnotationNode) p[1];
            String sel = (String) p[2], aim = at_targets(a).get(0);
            String o = aim.substring(1, aim.indexOf(';')), nm = aim.substring(aim.indexOf(';') + 1, aim.indexOf('(')), ds = aim.substring(aim.indexOf('('));
            int sug = Type.getArgumentTypes(m.desc).length - 1;
            if (tgt == null || (m.access & Opcodes.ACC_STATIC) != 0) continue;
            for (String sub : new ArrayList<>(g7.keySet())) {
                if (sub.equals(tgt) || !ancestors(sub).contains(tgt)) continue;
                ClassNode sc = code7(sub);
                MethodNode over = null;
                if (sc != null) for (MethodNode x : sc.methods) if ((x.name + x.desc).equals(sel) && x.instructions != null && (x.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_STATIC)) == 0) over = x;
                if (over == null) continue;
                boolean up = false, does = false;
                for (AbstractInsnNode x : over.instructions) if (x instanceof MethodInsnNode y) {
                    up |= x.getOpcode() == Opcodes.INVOKESPECIAL && (y.name + y.desc).equals(sel);
                    does |= y.owner.equals(o) && y.name.equals(nm) && y.desc.equals(ds);
                }
                AnnotationNode a2 = at_method(a, sel);
                if (up || !does || sug > 0 && sole_locals(m, sc, a2) != sug) continue;
                int n = born_n++;
                String itf = gen_class.replace(GEN + "A_", GEN + "H" + n + "_"), call = "rube$" + itf.substring(itf.lastIndexOf('/') + 1), xn = c.name + "_rube" + n;
                Type[] ca = Type.getArgumentTypes(m.desc);

                ClassNode k = new ClassNode();
                k.version = Opcodes.V1_8;
                k.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT;
                k.name = itf;
                k.superName = "java/lang/Object";
                k.methods.add(new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, call, m.desc, null, null));
                ClassWriter kw = new ClassWriter(0);
                k.accept(kw);
                op_classes.put(itf, kw.toByteArray());
                MethodNode br = new MethodNode(Opcodes.ACC_PUBLIC, call, m.desc, null, null);
                int bs = 1;
                br.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                for (Type t : ca) { br.instructions.add(new VarInsnNode(t.getOpcode(Opcodes.ILOAD), bs)); bs += t.getSize(); }
                br.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, c.name, m.name, m.desc, false));
                br.instructions.add(new InsnNode(Opcodes.RETURN));
                br.maxLocals = bs;
                br.maxStack = bs + 1;
                c.interfaces.add(itf);
                c.methods.add(br);

                ClassNode x = new ClassNode();
                x.version = Opcodes.V1_8;
                x.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT | Opcodes.ACC_SUPER;
                x.name = xn;
                x.superName = "java/lang/Object";
                AnnotationNode mx = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
                mx.values = new ArrayList<>(Arrays.asList("value", new ArrayList<>(Collections.singletonList(Type.getObjectType(sub))), "remap", Boolean.FALSE));
                x.invisibleAnnotations = new ArrayList<>(Collections.singletonList(mx));
                MethodNode init = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
                init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                init.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false));
                init.instructions.add(new InsnNode(Opcodes.RETURN));
                init.maxLocals = 1;
                init.maxStack = 1;
                x.methods.add(init);
                MethodNode hm = new MethodNode(Opcodes.ACC_PRIVATE, "rube$" + m.name + n, m.desc, null, null);
                LabelNode end = new LabelNode();
                InsnList il = hm.instructions;
                il.add(new VarInsnNode(Opcodes.ALOAD, 0));
                il.add(new TypeInsnNode(Opcodes.INSTANCEOF, itf));
                il.add(new JumpInsnNode(Opcodes.IFEQ, end));
                il.add(new VarInsnNode(Opcodes.ALOAD, 0));
                il.add(new TypeInsnNode(Opcodes.CHECKCAST, itf));
                int hs = 1;
                for (Type t : ca) { il.add(new VarInsnNode(t.getOpcode(Opcodes.ILOAD), hs)); hs += t.getSize(); }
                il.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, itf, call, m.desc, true));
                il.add(end);
                il.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
                il.add(new InsnNode(Opcodes.RETURN));
                hm.maxLocals = hs;
                hm.maxStack = hs + 2;
                if (sug > 0) move_sugar(m, hm, sug);
                set(a2, "require", 0);
                hm.visibleAnnotations = new ArrayList<>(Collections.singletonList(a2));
                x.methods.add(hm);
                ClassWriter xw = new ClassWriter(0);
                x.accept(xw);
                op_classes.put(xn, xw.toByteArray());
                born.computeIfAbsent(c.name, q -> new ArrayList<>()).add(xn);
                rewired++;
            }
        }
        pulled_inj.clear();
    }

    final Map<AnnotationNode, String[]> pulled = new LinkedHashMap<>();
    @SuppressWarnings("unchecked")
    void calls_pulled_out(ClassNode c) {
        if (GAME_JARS.isEmpty()) return;
        String tgt = mixin_target(c);
        ClassNode tc = tgt == null ? null : code7(tgt);
        if (tc == null) return;
        for (MethodNode m : c.methods) for (List<AnnotationNode> l : Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) {
            if (l == null) continue;
            for (AnnotationNode a : l) {
                boolean wrap = a.desc.equals(WRAP_OP);
                if (!wrap && !a.desc.equals(REDIRECT) && !a.desc.equals(MODIFY_ARG) || a.values == null) continue;
                List<String> ats = at_targets(a);
                if (ats.size() != 1 || !ats.get(0).startsWith("L") || ats.get(0).indexOf('(') < 0) continue;
                String t = ats.get(0), owner = t.substring(1, t.indexOf(';')), name = t.substring(t.indexOf(';') + 1, t.indexOf('('));
                if (!game(owner) || name.startsWith("<") || (m.access & Opcodes.ACC_STATIC) != 0) continue;
                Type[] h = Type.getArgumentTypes(m.desc);
                boolean[] noted = new boolean[h.length];
                for (List<AnnotationNode>[] pa : new List[][] { m.visibleParameterAnnotations, m.invisibleParameterAnnotations }) if (pa != null)
                    for (int i = 0; i < pa.length; i++) if (pa[i] != null && !pa[i].isEmpty()) noted[i + h.length - pa.length] = true;
                int opi = -1;
                for (int q = 0; wrap && q < h.length && opi < 0; q++) if (h[q].getDescriptor().equals(OPERATION)) opi = q;
                boolean own = !wrap || opi >= 0;

                for (int q = 0; q < h.length; q++) own &= wrap ? q <= opi || noted[q] : !noted[q];
                if (!own) continue;
                MethodNode from = null;
                int sel_at = -1, named = 0;
                for (int i = 0; i + 1 < a.values.size(); i += 2) if (a.values.get(i).equals("method") && a.values.get(i + 1) instanceof List<?> sl && sl.size() == 1) {
                    String s = (String) sl.get(0), nm = s.contains("(") ? s.substring(0, s.indexOf('(')) : s, ds = s.contains("(") ? s.substring(s.indexOf('(')) : null;
                    sel_at = i + 1;
                    for (MethodNode tm : tc.methods) if (tm.name.equals(nm) && (ds == null || tm.desc.equals(ds))) { from = tm; named++; }
                }
                if (named != 1) continue;
                Set<String> names = names7(name);
                List<String> up = ancestors(owner);
                for (String anc : up) if (g7.containsKey(anc)) for (Map.Entry<String, Fwd> fe : fwd_in(anc).entrySet()) if (fe.getKey().startsWith(name + "(") && !fe.getValue().hook) names.add(fe.getValue().g_name);
                if (makes(from, names, owner, up)) continue;
                MethodNode to = null;
                int n = 0;
                for (MethodNode tm : tc.methods) {
                    if (tm == from || tm.name.startsWith("<") || tm.instructions == null || ((tm.access ^ from.access) & Opcodes.ACC_STATIC) != 0) continue;
                    boolean called = false;
                    for (AbstractInsnNode x : from.instructions) called |= x instanceof MethodInsnNode y && y.owner.equals(tc.name) && y.name.equals(tm.name) && y.desc.equals(tm.desc);
                    if (!called || !makes(tm, names, owner, up)) continue;

                    if (shares(m) < 0 && sole_locals(m, tc, at_method(a, tm.name + tm.desc), true) < 0) continue;
                    to = tm; n++;
                }
                sugar_as.clear();
                if (n != 1) continue;

                boolean others = (to.access & Opcodes.ACC_PRIVATE) == 0;
                for (MethodNode tm : tc.methods) if (tm != from && tm.instructions != null) for (AbstractInsnNode x : tm.instructions)
                    others |= x instanceof MethodInsnNode y && y.owner.equals(tc.name) && y.name.equals(to.name) && y.desc.equals(to.desc);
                if (others && !wrap) continue;
                if (others) pulled.put(a, new String[] { from.name + from.desc, to.name, to.desc, (to.access & Opcodes.ACC_STATIC) != 0 ? "s" : "" });
                a.values.set(sel_at, new ArrayList<>(Collections.singletonList(to.name + to.desc)));
                final_sels.add(to.name + to.desc);
                rewired++;
            }
        }
    }

    boolean makes(MethodNode tm, Set<String> names, String owner, List<String> up) {
        for (AbstractInsnNode x : tm.instructions) if (x instanceof MethodInsnNode y && names.contains(y.name) && (y.owner.equals(owner) || up.contains(y.owner) || ancestors(y.owner).contains(owner))) return true;
        return false;
    }

    void gate_pulled(ClassNode c) {
        String tgt = mixin_target(c);
        int k = 0;
        for (Map.Entry<AnnotationNode, String[]> e : pulled.entrySet()) {
            MethodNode h = null;
            for (MethodNode m : c.methods) for (List<AnnotationNode> l : Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) if (l != null && l.contains(e.getKey())) h = m;
            String[] r = e.getValue();
            if (h == null || tgt == null || (h.access & Opcodes.ACC_STATIC) != 0) continue;
            List<Type> ha = Arrays.asList(Type.getArgumentTypes(h.desc));
            int opi = -1, hs = 1, h_op = -1;
            for (int q = 0; q < ha.size() && opi < 0; q++) { if (ha.get(q).getDescriptor().equals(OPERATION)) { opi = q; h_op = hs; } hs += ha.get(q).getSize(); }
            if (opi < 0) continue;
            String flag = h.name.replace('$', '_') + "$in" + k++;
            FieldNode f = new FieldNode(Opcodes.ACC_PRIVATE, flag, "Z", null, null);
            f.visibleAnnotations = new ArrayList<>(Collections.singletonList(new AnnotationNode(UNIQUE)));
            c.fields.add(f);

            List<Type> wa = new ArrayList<>();
            if (!r[3].equals("s")) wa.add(Type.getObjectType(tgt));
            wa.addAll(Arrays.asList(Type.getArgumentTypes(r[2])));
            int n_call = wa.size(), slot = 1;
            Type ret = Type.getReturnType(r[2]);
            wa.add(Type.getType(OPERATION));
            for (int i = 0; i < n_call; i++) slot += wa.get(i).getSize();
            int op_at = slot, was_at = slot + 1;
            MethodNode w = new MethodNode(Opcodes.ACC_PRIVATE, flag + "$set", Type.getMethodDescriptor(ret, wa.toArray(new Type[0])), null, null);
            InsnList il = w.instructions;
            il.add(new VarInsnNode(Opcodes.ALOAD, 0));
            il.add(new FieldInsnNode(Opcodes.GETFIELD, c.name, flag, "Z"));
            il.add(new VarInsnNode(Opcodes.ISTORE, was_at));
            il.add(new VarInsnNode(Opcodes.ALOAD, 0));
            il.add(new InsnNode(Opcodes.ICONST_1));
            il.add(new FieldInsnNode(Opcodes.PUTFIELD, c.name, flag, "Z"));
            pass_on(il, wa, n_call, op_at);
            il.add(new VarInsnNode(Opcodes.ALOAD, 0));
            il.add(new VarInsnNode(Opcodes.ILOAD, was_at));
            il.add(new FieldInsnNode(Opcodes.PUTFIELD, c.name, flag, "Z"));

            if (ret.getSort() == Type.VOID) il.add(new InsnNode(Opcodes.POP)); else unbox(il, ret);
            il.add(new InsnNode(ret.getOpcode(Opcodes.IRETURN)));
            w.maxLocals = was_at + 1;
            w.maxStack = 8;
            AnnotationNode wr = new AnnotationNode(WRAP_OP), at = at_node("INVOKE");
            at.values.add("target"); at.values.add("L" + tgt + ";" + r[1] + r[2]);
            wr.values = new ArrayList<>(Arrays.asList("method", new ArrayList<>(Collections.singletonList(r[0])), "at", new ArrayList<>(Collections.singletonList(at)), "require", 0));
            w.visibleAnnotations = new ArrayList<>(Collections.singletonList(wr));
            c.methods.add(w);

            Type hr = Type.getReturnType(h.desc);
            InsnList g = new InsnList();
            LabelNode go = new LabelNode();
            g.add(new VarInsnNode(Opcodes.ALOAD, 0));
            g.add(new FieldInsnNode(Opcodes.GETFIELD, c.name, flag, "Z"));
            g.add(new JumpInsnNode(Opcodes.IFNE, go));
            pass_on(g, ha, opi, h_op);
            if (hr.getSort() == Type.VOID) g.add(new InsnNode(Opcodes.POP)); else unbox(g, hr);
            g.add(new InsnNode(hr.getOpcode(Opcodes.IRETURN)));
            g.add(go);
            h.instructions.insert(g);
            h.maxStack = Math.max(h.maxStack, 8);
            frames_needed = true;
            rewired++;
        }
        pulled.clear();
    }

    void pass_on(InsnList il, List<Type> args, int n, int op_at) {
        il.add(new VarInsnNode(Opcodes.ALOAD, op_at));
        il.add(new LdcInsnNode(n));
        il.add(new TypeInsnNode(Opcodes.ANEWARRAY, "java/lang/Object"));
        int s = 1;
        for (int j = 0; j < n; j++) {
            il.add(new InsnNode(Opcodes.DUP));
            il.add(new LdcInsnNode(j));
            il.add(new VarInsnNode(args.get(j).getOpcode(Opcodes.ILOAD), s));
            box(il, args.get(j));
            il.add(new InsnNode(Opcodes.AASTORE));
            s += args.get(j).getSize();
        }
        il.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, OP_ITF, "call", OP_CALL, true));
    }
    final Map<Integer, Type> sugar_as = new HashMap<>();
    int sugar_from;

    static int alive(List<MethodNode> in, String call, String on, String desc) {
        int n = -2;
        for (MethodNode tm : in) {
            if (tm.localVariables == null) return -1;
            for (AbstractInsnNode x : tm.instructions) {
                if (!(x instanceof MethodInsnNode y) || !y.name.equals(call) || !y.owner.equals(on)) continue;
                int here = tm.instructions.indexOf(x);
                Set<Integer> slots = new HashSet<>();
                for (LocalVariableNode lv : tm.localVariables) if (lv.desc.equals(desc) && tm.instructions.indexOf(lv.start) <= here && here < tm.instructions.indexOf(lv.end)) slots.add(lv.index);
                if (n != -2 && n != slots.size()) return -1;
                n = slots.size();
            }
        }
        return n == -2 ? -1 : n;
    }

    static final String D_OP = Vt.OPERATION, D_IREF = "Lcom/llamalad7/mixinextras/sugar/ref/LocalIntRef;", D_BREF = "Lcom/llamalad7/mixinextras/sugar/ref/LocalBooleanRef;";
    static final String D_INV = "Lnet/minecraft/core/player/inventory/container/ContainerInventory;", D_STACK = "Lnet/minecraft/core/item/ItemStack;", D_PLAYER = "Lnet/minecraft/core/entity/player/Player;";
    static final String D_WORLD = "Lnet/minecraft/core/world/World;", D_BLOCK = "Lnet/minecraft/core/block/Block;", D_ENT = "Lnet/minecraft/core/entity/Entity;", D_SIDE = "Lnet/minecraft/core/util/helper/Side;";
    static final String D_DMG = "Lnet/minecraft/core/util/helper/DamageType;", D_TG = "Lnet/minecraft/client/render/tessellator/TessellatorGeneral;", D_T7 = "Lnet/minecraft/client/render/tessellator/Tessellator;";
    static final String D_IMS = "Lnet/minecraft/client/render/item/model/ItemModelStandard;", D_BM = "Lnet/minecraft/client/render/block/model/BlockModel;", D_SLOT = "Lnet/minecraft/core/player/inventory/slot/Slot;";
    static final String D_BOX7 = "Lnet/minecraft/core/util/phys/AABB;", D_CAM = "Lnet/minecraft/client/render/camera/ICamera;";
    static final String D_HC = "Lnet/minecraft/client/gui/hud/component/HudComponent;", D_MC = "Lnet/minecraft/client/Minecraft;", D_PIN = "Lnet/minecraft/client/input/PlayerInput;";
    static final String D_PL = "Lnet/minecraft/client/entity/player/PlayerLocal;", D_TREG = "Lnet/minecraft/client/render/texture/stitcher/TextureRegistry;", D_ICON = "Lnet/minecraft/client/render/texture/stitcher/IconCoordinate;";
    static final String D_IM = "Lnet/minecraft/client/render/item/model/ItemModel;", D_FR = "Lnet/minecraft/client/render/font/FontRenderer;", D_TM = "Lnet/minecraft/client/render/TextureManager;";
    static final String D_MAP = "Lnet/minecraft/core/world/saveddata/maps/ItemMapSavedData;";

    static final String[][] SITES = {

        { "net/minecraft/core/player/inventory/menu/MenuInventory", "getTargetSlots", "I", "Ljava/util/List;add(Ljava/lang/Object;)Z", "", "(Lnet/minecraft/core/InventoryAction;" + D_SLOT + "I" + D_PLAYER + Vt.CIR + "Lnet/minecraft/core/item/IArmorItem;Ljava/util/List;)V",
          "getTargetSlots(Lnet/minecraft/core/InventoryAction;" + D_SLOT + "I" + D_PLAYER + ")Lit/unimi/dsi/fastutil/ints/IntList;", "I", "RETURN", "", "1", "", "c",
          "(Lnet/minecraft/core/InventoryAction;" + D_SLOT + "I" + D_PLAYER + Vt.CIR + ")V", "", "Sites.armor_targets" },

        { "net/minecraft/client/gui/container/ScreenInventory", "drawGuiContainerForegroundLayer", "W", "Lnet/minecraft/client/render/font/FontRenderer;drawString(Ljava/lang/String;III)V", "", "(Lnet/minecraft/client/render/font/FontRenderer;Ljava/lang/String;III" + D_OP + ")V",
          "drawGuiContainerForegroundLayer()V", "W", "INVOKE", "Lnet/minecraft/client/gui/container/ScreenInventory;drawStringNoShadow(Lnet/minecraft/client/render/font/FontRenderer;Ljava/lang/CharSequence;III)V", "", "", "",
          "(Lnet/minecraft/client/gui/container/ScreenInventory;Lnet/minecraft/client/render/font/FontRenderer;Ljava/lang/CharSequence;III" + D_OP + ")V", "", "Sites.gui_text" },

        { "net/minecraft/client/render/RenderGlobal", "drawInterpolatedEntityBoundingBox", "W", D_BOX7 + "grow(DDD)" + D_BOX7, "", "(" + D_BOX7 + "DDD" + D_OP + D_ENT + D_CAM + "F)" + D_BOX7,
          "drawInterpolatedEntityBoundingBox(" + D_ENT + "Lorg/joml/primitives/AABBdc;" + D_CAM + "F)V", "W", "INVOKE", "Lnet/minecraft/core/util/helper/MathHelper;aabbGrow(Lorg/joml/primitives/AABBdc;DDDLorg/joml/primitives/AABBd;)Lorg/joml/primitives/AABBd;", "", "", "",
          "(Lorg/joml/primitives/AABBdc;DDDLorg/joml/primitives/AABBd;" + D_OP + D_ENT + "Lorg/joml/primitives/AABBdc;" + D_CAM + "F)Lorg/joml/primitives/AABBd;", "", "Sites.box_grow" },

        { "net/minecraft/client/render/item/model/ItemModelStandard", "renderItem", "W", D_IMS + "renderItemInWorld(" + D_T7 + D_ENT + D_STACK + "FFZ)V", "", "(" + D_IMS + D_T7 + D_ENT + D_STACK + "FFZ" + D_OP + ")V",
          "render(" + D_TG + D_ENT + D_STACK + "Ljava/lang/String;ZIBFZ)V", "W", "INVOKE", D_IMS + "renderSingle(" + D_TG + D_ENT + D_STACK + "ZBIFZ)V", "", "", "",
          "(" + D_IMS + D_TG + D_ENT + D_STACK + "ZBIFZ" + D_OP + ")V", "", "Sites.held_item" },
        { "net/minecraft/client/render/item/model/ItemModelBlock", "renderItem", "W", D_BM + "renderBlockOnInventory(" + D_T7 + "IFLjava/lang/Integer;)V", "", "(" + D_BM + D_T7 + "IFLjava/lang/Integer;" + D_OP + D_T7 + "Lnet/minecraft/client/render/ItemRenderer;" + D_STACK + D_ENT + "FZ)V",
          "renderSingle(" + D_TG + D_ENT + D_STACK + "ZBIFZ)V", "W", "INVOKE", D_BM + "renderStandalone(" + D_TG + "IB)V", "", "", "",
          "(" + D_BM + D_TG + "IB" + D_OP + D_TG + D_ENT + D_STACK + "ZBIFZ)V", "", "Sites.held_block" },

        { "net/minecraft/core/item/ItemBow", "onUseItem|onUse", "W", D_INV + "armorItemInSlot(I)" + D_STACK, "", "(" + D_INV + "I" + D_OP + ")" + D_STACK,
          "onUse(" + D_STACK + D_WORLD + D_PLAYER + ")" + D_STACK, "W", "INVOKE", D_PLAYER + "getItemInArmorSlot(Lnet/minecraft/core/enums/HumanArmorShape;)" + D_STACK, "", "", "",
          "(" + D_PLAYER + "Lnet/minecraft/core/enums/HumanArmorShape;" + D_OP + ")" + D_STACK, "", "Sites.armor_slot" },
        { "net/minecraft/core/entity/player/Player", "getNextArrow", "W", D_INV + "armorItemInSlot(I)" + D_STACK, "", "(" + D_INV + "I" + D_OP + ")" + D_STACK,
          "getNextArrow()Lnet/minecraft/core/item/Item;", "W", "INVOKE", D_PLAYER + "getItemInArmorSlot(Lnet/minecraft/core/enums/HumanArmorShape;)" + D_STACK, "", "", "",
          "(" + D_PLAYER + "Lnet/minecraft/core/enums/HumanArmorShape;" + D_OP + ")" + D_STACK, "", "Sites.armor_slot" },

        { "net/minecraft/core/entity/animal/MobWolf", "damageEntity", "W", "Lnet/minecraft/core/item/material/ArmorMaterial;getProtection(" + D_DMG + ")F", "", "(Lnet/minecraft/core/item/material/ArmorMaterial;" + D_DMG + D_OP + ")F",
          "damageEntity(I" + D_DMG + ")V", "W", "INVOKE", "Lnet/minecraft/core/entity/animal/MobWolf;getTotalProtectionAmount(" + D_DMG + ")F", "", "", "",
          "(Lnet/minecraft/core/entity/animal/MobWolf;" + D_DMG + D_OP + ")F", "", "Sites.wolf_armor" },

        { "net/minecraft/client/player/controller/PlayerController", "destroyBlock", "I", D_BLOCK + "onBlockDestroyedByPlayer(" + D_WORLD + "III" + D_SIDE + "I" + D_PLAYER + "Lnet/minecraft/core/item/Item;)V", "", "(III" + D_SIDE + D_PLAYER + Vt.CIR + ")V",
          "destroyBlock(" + POSC + D_SIDE + ")Z", "I", "INVOKE", D_BLOCK + "onDestroyedByPlayer(" + D_WORLD + POSC + D_SIDE + "I" + D_PLAYER + "Lnet/minecraft/core/item/Item;)V", "", "", "",
          "(" + POSC + D_SIDE + Vt.CIR + ")V", "", "SitesC.destroy_block" },

        { "net/minecraft/core/world/type/WorldType", "getRespawnLocation", "W", "Lnet/minecraft/core/world/save/LevelData;setSpawnX(I)V", "", "(Lnet/minecraft/core/world/save/LevelData;I" + D_OP + D_IREF + ")V",
          "getRespawnLocation(" + D_WORLD + ")V", "W", "INVOKE", POS + "set(III)" + POS, "", "", "",
          "(" + POS + "III" + D_OP + ")" + POS, D_WORLD + "@args", "Sites.spawn_x" },
        { "net/minecraft/core/world/type/WorldType", "getRespawnLocation", "W", "Lnet/minecraft/core/world/save/LevelData;setSpawnZ(I)V", "", "(Lnet/minecraft/core/world/save/LevelData;I" + D_OP + D_IREF + ")V",
          "getRespawnLocation(" + D_WORLD + ")V", "W", "INVOKE", POS + "set(III)" + POS, "", "", "",
          "(" + POS + "III" + D_OP + ")" + POS, D_WORLD + "@args", "Sites.spawn_z" },

        { "net/minecraft/core/item/ItemJar", "onUseItem|onUse", "W", "Lnet/minecraft/core/item/ItemJar;fillJar(" + D_PLAYER + D_STACK + ")Z", "3", "(" + D_PLAYER + D_STACK + D_OP + "Lnet/minecraft/core/entity/animal/MobFireflyCluster$FireflyColor;)Z",
          "tryCaptureEntity(" + D_STACK + D_PLAYER + D_ENT + ")" + D_STACK, "W", "INVOKE", "Lnet/minecraft/core/item/ItemJar;captureFirefly(Lnet/minecraft/core/entity/animal/MobFireflyCluster;)Lnet/minecraft/core/item/Item;", "", "", "",
          "(Lnet/minecraft/core/entity/animal/MobFireflyCluster;" + D_OP + ")Lnet/minecraft/core/item/Item;", D_PLAYER + "@args", "Sites.firefly_jar" },

        { "net/minecraft/client/sound/SoundEngine", "tick", "W", "Lnet/minecraft/client/sound/SoundRepository;getRandomSoundFromCategory(Ljava/lang/String;)Lnet/minecraft/client/sound/SoundEvent;", "", "(Lnet/minecraft/client/sound/SoundRepository;Ljava/lang/String;" + D_OP + ")Lnet/minecraft/client/sound/SoundEvent;",
          "tickBackgroundMusic()V", "W", "INVOKE", "Lnet/minecraft/client/sound/SoundEngine;getMusicTrackFromCategory(Lnet/minecraft/client/sound/MusicCategory;)Lnet/minecraft/client/sound/SoundEvent;", "", "", "",
          "(Lnet/minecraft/client/sound/SoundEngine;Lnet/minecraft/client/sound/MusicCategory;" + D_OP + ")Lnet/minecraft/client/sound/SoundEvent;", "", "SitesC.music_track" },

        { "net/minecraft/client/gui/hud/HudIngame", "renderGameOverlay", "I", "Lorg/lwjgl/opengl/GL11;glDisable(I)V", "5", "(FZII" + Vt.CI + ")V",
          "renderGameOverlay(FZII)V", "I", "INVOKE", "Lnet/minecraft/client/gui/hud/component/HudComponent;renderScaled(Lnet/minecraft/client/gui/hud/HudIngame;IIF)V", "", "AFTER", "",
          "(FZII" + Vt.CI + ")V", "Lnet/minecraft/client/gui/hud/component/HudComponent;@0", "SitesC.hud_armor" },

        { "net/minecraft/core/item/tool/ItemToolShovel", "shovelBlock", "W", D_BLOCK + "id()I", "0", "(" + D_BLOCK + D_OP + "I" + D_BREF + ")I",
          "shovelBlock(" + D_STACK + D_WORLD + D_PLAYER + POSC + D_SIDE + ")Z", "W", "FIELD", "Lnet/minecraft/core/block/Blocks;GRASS:" + D_BLOCK, "", "", "g",
          "(" + D_OP + ")" + D_BLOCK, D_BLOCK + "@0", "Sites.block_id_of" },
        { "net/minecraft/core/item/tool/ItemToolShovel", "shovelBlock", "W", D_BLOCK + "id()I", "4", "(" + D_BLOCK + D_OP + D_BREF + ")I",
          "shovelBlock(" + D_STACK + D_WORLD + D_PLAYER + POSC + D_SIDE + ")Z", "W", "FIELD", "Lnet/minecraft/core/block/Blocks;PATH_DIRT:" + D_BLOCK, "", "", "g",
          "(" + D_OP + ")" + D_BLOCK, "", "Sites.block_id" },

        { "net/minecraft/client/gui/hud/HudIngame", "renderGameOverlay", "R", D_HC + "isVisible(" + D_MC + ")Z", "", "(" + D_HC + D_MC + ")Z",
          "renderGameOverlay(FZII)V", "W", "INVOKE", D_HC + "isVisible()Z", "", "", "",
          "(" + D_HC + D_OP + ")Z", "", "SitesC.hud_visible" },

        { "net/minecraft/client/Minecraft", "runTick", "R", D_PIN + "keyEvent(IZ)V", "", "(" + D_PIN + "IZ)V",
          "runTick()V", "W", "INVOKE", D_PIN + "keyEvent(IIZ)V", "", "", "",
          "(" + D_PIN + "IIZ" + D_OP + ")V", "", "SitesC.key_event" },

        { "net/minecraft/client/Minecraft", "runTick", "R", D_PL + "noPhysics:Z", "", "(" + D_PL + ")Z",
          "runTick()V", "W", "INVOKE", D_PL + "hasNoPhysics()Z", "", "", "",
          "(" + D_PL + D_OP + ")Z", "", "Sites.sole" },

        { "net/minecraft/client/gui/HeldItemTooltipElement", "updateAndRender", "R", D_MC + "thePlayer:" + D_PL, "", "(" + D_MC + ")" + D_PL,
          "runChecksAndUpdate(" + D_MC + ")V", "W", "FIELD", D_MC + "thePlayer:" + D_PL, "", "", "f",
          "(" + D_MC + D_OP + ")" + D_PL, "", "Sites.sole" },

        { "net/minecraft/client/gui/hud/component/HudComponentHotbar", "render", "A", D_TREG + "getTexture(Ljava/lang/String;)" + D_ICON, "", "(Ljava/lang/String;)Ljava/lang/String;",
          "drawOrientedBackgrounds(Lnet/minecraft/client/gui/Gui;IIIIZZ)V", "W", "INVOKE", D_TREG + "getTexture(Ljava/lang/String;)" + D_ICON, "", "", "",
          "(Ljava/lang/String;" + D_OP + ")" + D_ICON, "", "Sites.arg0" },

        { "net/minecraft/client/gui/hud/component/HudComponentHotbar", "renderInventorySlot", "R", D_IM + "renderItemIntoGui(" + D_T7 + D_FR + D_TM + D_STACK + "IIF)V", "", "(" + D_IM + D_T7 + D_FR + D_TM + D_STACK + "IIF)V",
          "renderInventorySlot(" + D_MC + "IIIF)V", "W", "INVOKE", D_IM + "renderGui(" + D_TG + D_ENT + D_STACK + "IIBF)V", "", "", "",
          "(" + D_IM + D_TG + D_ENT + D_STACK + "IIBF" + D_OP + ")V", "", "SitesC.gui_item" },
        { "net/minecraft/client/gui/ItemElement", "render", "R", D_IM + "renderItemIntoGui(" + D_T7 + D_FR + D_TM + D_STACK + "IIFF)V", "", "(" + D_IM + D_T7 + D_FR + D_TM + D_STACK + "IIFF" + D_SLOT + ")V",
          "render(" + D_STACK + "IIZ" + D_SLOT + ")V", "W", "INVOKE", D_IM + "renderGui(" + D_TG + D_ENT + D_STACK + "IIBF)V", "", "", "",
          "(" + D_IM + D_TG + D_ENT + D_STACK + "IIBF" + D_OP + ")V", D_SLOT + "@args", "SitesC.gui_item_lit" },

        { "net/minecraft/client/gui/hud/component/HudComponentHotbar", "renderInventorySlot", "R", D_IM + "renderItemOverlayIntoGUI(" + D_T7 + D_FR + D_TM + D_STACK + "IIF)V", "", "(" + D_IM + D_T7 + D_FR + D_TM + D_STACK + "IIF)V",
          "renderInventorySlot(" + D_MC + "IIIF)V", "W", "INVOKE", D_IM + "renderItemOverlayIntoGUI(" + D_TG + D_FR + D_TM + D_STACK + "IILjava/lang/String;F)V", "", "", "",
          "(" + D_IM + D_TG + D_FR + D_TM + D_STACK + "IILjava/lang/String;F" + D_OP + ")V", "", "SitesC.gui_overlay" },
        { "net/minecraft/client/gui/ItemElement", "render", "R", D_IM + "renderItemOverlayIntoGUI(" + D_T7 + D_FR + D_TM + D_STACK + "IILjava/lang/String;F)V", "", "(" + D_IM + D_T7 + D_FR + D_TM + D_STACK + "IILjava/lang/String;FZ" + D_SLOT + ")V",
          "render(" + D_STACK + "IIZ" + D_SLOT + ")V", "W", "INVOKE", D_IM + "renderItemOverlayIntoGUI(" + D_TG + D_FR + D_TM + D_STACK + "IILjava/lang/String;F)V", "", "", "",
          "(" + D_IM + D_TG + D_FR + D_TM + D_STACK + "IILjava/lang/String;F" + D_OP + ")V", "Z@discovered," + D_SLOT + "@args", "SitesC.slot_text" },

        { "net/minecraft/client/render/MapItemRenderer", "renderMap", "I", "TAIL", "", "(" + D_TM + D_MAP + "F" + Vt.CI + ")V",
          "renderMap(" + D_TG + D_MAP + ")V", "I", "TAIL", "", "", "", "",
          "(" + D_TG + D_MAP + Vt.CI + ")V", "", "SitesC.map_drawn" },

        { "net/minecraft/client/gui/MainMenuBackground", "drawImage", "R", "Lorg/lwjgl/opengl/GL11;glColor4d(DDDD)V", "", "(DDDD)V",
          "drawImage(Lnet/minecraft/client/gui/MainMenuBackground$Background;F)V", "W", "INVOKE", "Lnet/minecraft/client/render/renderer/GLRenderer;setColor4f(FFFF)V", "", "", "",
          "(FFFF" + D_OP + ")V", "", "SitesC.gl_color" },

        { "net/minecraft/core/player/gamemode/GamemodeSurvival", "getContainer|getInventoryMenu", "I", "RETURN", "", "(" + D_INV + "Z" + Vt.CIR + ")V",
          "getInventoryMenu(" + D_INV + ")Lnet/minecraft/core/player/inventory/menu/MenuInventory;", "I", "RETURN", "", "", "", "ct",
          "(" + D_INV + Vt.CIR + ")V", "", "Sites.survival_menu" },
        { "net/minecraft/core/player/gamemode/GamemodeCreative", "getContainer|getInventoryMenu", "I", "RETURN", "", "(" + D_INV + "Z" + Vt.CIR + ")V",
          "getInventoryMenu(" + D_INV + ")Lnet/minecraft/core/player/inventory/menu/MenuInventory;", "I", "RETURN", "", "", "", "ct",
          "(" + D_INV + Vt.CIR + ")V", "", "Sites.creative_menu" },

        { "net/minecraft/client/player/controller/PlayerControllerSP", "destroyBlock", "I", "Lnet/minecraft/core/player/gamemode/Gamemode;dropBlockOnBreak()Z", "",
          "(" + POSC + D_SIDE + Vt.CIR + "IILnet/minecraft/core/block/entity/TileEntity;Z" + D_STACK + ")V",
          "destroyBlock(" + POSC + D_SIDE + ")Z", "I", "INVOKE", "Lnet/minecraft/core/player/gamemode/Gamemode;hasItemDrops()Z", "", "", "",
          "(" + POSC + D_SIDE + Vt.CIR + ")V", D_BLOCK + "@block,I@data,Lnet/minecraft/core/block/entity/TileEntity;@tileEntity,Z@removed," + D_STACK + "@item", "SitesC.break_locals" },
    };

    @SuppressWarnings("unchecked")
    void back_sites(ClassNode c) {
        if (GAME_JARS.isEmpty() || ours) return;
        String tgt = mixin_target(c);
        ClassNode tc = tgt == null ? null : code7(tgt);
        if (tc == null) return;
        List<MethodNode> add = new ArrayList<>();
        for (MethodNode m : new ArrayList<>(c.methods)) for (int vis = 0; vis < 2; vis++) {
            List<AnnotationNode> l = vis == 0 ? m.visibleAnnotations : m.invisibleAnnotations;
            if (l == null) continue;
            for (AnnotationNode a : new ArrayList<>(l)) {
                String[] r = site_row(homed.getOrDefault(c.name, tgt), tc, m, a);
                if (r == null && homed.containsKey(c.name)) r = site_row(tgt, tc, m, a);
                if (r == null) continue;

                l.remove(a);
                if (l.isEmpty()) { if (vis == 0) m.visibleAnnotations = null; else m.invisibleAnnotations = null; }
                add.add(site_twin(c, m, r));
                guess("hook's place", tgt + "." + r[1] + " " + r[3], r[6] + " " + r[8] + " " + r[9], 1.0);
                rewired++;
                break;
            }
        }
        c.methods.addAll(add);
    }

    String[] site_row(String cls, ClassNode tc, MethodNode m, AnnotationNode a) {
        String kind = a.desc.equals(INJECT) ? "I" : a.desc.equals(WRAP_OP) ? "W" : a.desc.equals(MEV) ? "V" : a.desc.equals(REDIRECT) ? "R" : a.desc.equals(MODIFY_ARG) ? "A" : null;
        if (kind == null || a.values == null) return null;
        List<?> sels = null;
        AnnotationNode at = null;
        int ats = 0;
        for (int i = 0; i + 1 < a.values.size(); i += 2) {
            Object v = a.values.get(i + 1);
            if (a.values.get(i).equals("slice")) return null;
            if (a.values.get(i).equals("method") && v instanceof List) sels = (List<?>) v;
            if (a.values.get(i).equals("at")) for (Object o : v instanceof List ? (List<?>) v : Collections.singletonList(v)) if (o instanceof AnnotationNode) { at = (AnnotationNode) o; ats++; }
        }
        if (sels == null || sels.isEmpty() || ats != 1 || at.values == null) return null;
        String sel = (String) sels.get(0), nm = sel.contains("(") ? sel.substring(0, sel.indexOf('(')) : sel;

        for (Object o : sels) if (!o.equals(nm) && !((String) o).startsWith(nm + "(")) return null;
        String val = "", t7 = "", ord = "";
        for (int k = 0; k + 1 < at.values.size(); k += 2) {
            Object key = at.values.get(k), v = at.values.get(k + 1);
            if (key.equals("value")) val = String.valueOf(v);
            else if (key.equals("target")) t7 = String.valueOf(v);
            else if (key.equals("ordinal")) ord = String.valueOf(v);
        }
        if (val.equals("MIXINEXTRAS:EXPRESSION")) {
            t7 = null;
            for (List<AnnotationNode> el : Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) if (el != null) for (AnnotationNode e : el) {
                if (!e.desc.equals("Lcom/llamalad7/mixinextras/expression/Expression;") || e.values == null) continue;
                for (int k = 0; k + 1 < e.values.size(); k += 2) if (e.values.get(k).equals("value") && e.values.get(k + 1) instanceof List && ((List<?>) e.values.get(k + 1)).size() == 1) t7 = "EXPR:" + ((List<?>) e.values.get(k + 1)).get(0);
            }
            if (t7 == null) return null;
        }

        if (t7.isEmpty()) t7 = val;
        for (String[] r : SITES) {
            if (!r[0].equals(cls) || !r[2].equals(kind) || !r[3].equals(t7) || !r[4].equals(ord) || !r[5].equals(m.desc)) continue;
            if (!Arrays.asList(r[1].split("\\|")).contains(nm)) continue;
            if (r[12].contains("t") && (m.access & Opcodes.ACC_STATIC) != 0) continue;
            if (site_there(tc, r)) return r;
        }
        return null;
    }

    static boolean site_there(ClassNode tc, String[] r) {
        for (MethodNode tm : tc.methods) {
            if (!(tm.name + tm.desc).equals(r[6]) || tm.instructions == null) continue;
            if (r[8].equals("HEAD") || r[8].equals("TAIL")) return true;
            int want = r[10].isEmpty() ? 1 : Integer.parseInt(r[10]) + 1, n = 0;
            for (AbstractInsnNode x : tm.instructions) {
                if (r[8].equals("RETURN")) { if (x.getOpcode() >= Opcodes.IRETURN && x.getOpcode() <= Opcodes.RETURN) n++; }
                else if (x instanceof MethodInsnNode y) { if (r[9].equals("L" + y.owner + ";" + y.name + y.desc)) n++; }
                else if (x instanceof FieldInsnNode y) { if (r[9].equals("L" + y.owner + ";" + y.name + ":" + y.desc)) n++; }
            }

            return n >= want;
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    static int share_tail(MethodNode m) {
        int n = Type.getArgumentTypes(m.desc).length, cnt = 0;
        for (int i = n - 1; i >= 0; i--) {
            boolean sh = false;
            for (List<AnnotationNode>[] pa : new List[][] { m.visibleParameterAnnotations, m.invisibleParameterAnnotations }) {
                if (pa == null) continue;
                int k = i - (n - pa.length);
                if (k >= 0 && pa[k] != null) for (AnnotationNode an : pa[k]) sh |= an.desc.equals(SHARE);
            }
            if (!sh) break;
            cnt++;
        }
        return cnt;
    }

    @SuppressWarnings("unchecked")
    MethodNode site_twin(ClassNode c, MethodNode m, String[] r) {
        Type[] h = Type.getArgumentTypes(m.desc);
        Type r7 = Type.getReturnType(m.desc), r8 = Type.getReturnType(r[13]);
        int n7 = h.length - share_tail(m);
        String[] ex = r[14].isEmpty() ? new String[0] : r[14].split(",");
        List<Type> nd = new ArrayList<>(Arrays.asList(Type.getArgumentTypes(r[13])));
        int core = nd.size();
        for (String e : ex) nd.add(Type.getType(e.substring(0, e.indexOf('@'))));
        int n8 = nd.size();
        for (int i = n7; i < h.length; i++) nd.add(h[i]);
        boolean stat = (m.access & Opcodes.ACC_STATIC) != 0;
        MethodNode ad = new MethodNode(Opcodes.ACC_PRIVATE | (stat ? Opcodes.ACC_STATIC : 0), m.name + "$p8", Type.getMethodDescriptor(r8, nd.toArray(new Type[0])), null, null);
        InsnList il = ad.instructions;
        int slot = stat ? 0 : 1;
        int[] at = new int[nd.size()];
        for (int i = 0; i < nd.size(); i++) { at[i] = slot; slot += nd.get(i).getSize(); }
        int a8 = slot, a7 = slot + 1, rv = slot + 2;
        String own = "openhouse/v7/" + r[15].substring(0, r[15].indexOf('.')), fn = r[15].substring(r[15].indexOf('.') + 1);
        boolean self = r[12].contains("t");
        il.add(new LdcInsnNode(n8 + (self ? 1 : 0)));
        il.add(new TypeInsnNode(Opcodes.ANEWARRAY, "java/lang/Object"));
        for (int i = 0; i < n8; i++) {
            il.add(new InsnNode(Opcodes.DUP));
            il.add(new LdcInsnNode(i));
            il.add(new VarInsnNode(nd.get(i).getOpcode(Opcodes.ILOAD), at[i]));
            box(il, nd.get(i));
            il.add(new InsnNode(Opcodes.AASTORE));
        }
        if (self) {
            il.add(new InsnNode(Opcodes.DUP));
            il.add(new LdcInsnNode(n8));
            il.add(new VarInsnNode(Opcodes.ALOAD, 0));
            il.add(new InsnNode(Opcodes.AASTORE));
        }
        il.add(new VarInsnNode(Opcodes.ASTORE, a8));
        il.add(new VarInsnNode(Opcodes.ALOAD, a8));
        il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, own, fn, "([Ljava/lang/Object;)[Ljava/lang/Object;", false));
        il.add(new VarInsnNode(Opcodes.ASTORE, a7));
        il.add(new InsnNode(Opcodes.ACONST_NULL));
        il.add(new VarInsnNode(Opcodes.ASTORE, rv));
        LabelNode skip = new LabelNode();
        il.add(new VarInsnNode(Opcodes.ALOAD, a7));
        il.add(new JumpInsnNode(Opcodes.IFNULL, skip));
        if (!stat) il.add(new VarInsnNode(Opcodes.ALOAD, 0));
        for (int i = 0; i < n7; i++) {
            il.add(new VarInsnNode(Opcodes.ALOAD, a7));
            il.add(new LdcInsnNode(i));
            il.add(new InsnNode(Opcodes.AALOAD));
            unbox(il, h[i]);
        }
        for (int i = n7; i < h.length; i++) il.add(new VarInsnNode(Opcodes.ALOAD, at[n8 + i - n7]));
        il.add(new MethodInsnNode(stat ? Opcodes.INVOKESTATIC : Opcodes.INVOKESPECIAL, c.name, m.name, m.desc, false));
        box(il, r7);
        il.add(new VarInsnNode(Opcodes.ASTORE, rv));
        il.add(skip);
        il.add(new VarInsnNode(Opcodes.ALOAD, a8));
        il.add(new VarInsnNode(Opcodes.ALOAD, a7));
        il.add(new VarInsnNode(Opcodes.ALOAD, rv));
        il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, own, fn + "_out", "([Ljava/lang/Object;[Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", false));
        unbox(il, r8);
        il.add(new InsnNode(r8.getOpcode(Opcodes.IRETURN)));
        ad.maxLocals = rv + 1;
        ad.maxStack = Math.max(n7 * 2, 6) + 6;

        AnnotationNode at8 = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at8.values = new ArrayList<>(Arrays.asList("value", r[8]));
        if (!r[9].isEmpty()) { at8.values.add("target"); at8.values.add(r[9]); final_sels.add(r[9]); }
        if (!r[10].isEmpty()) { at8.values.add("ordinal"); at8.values.add(Integer.parseInt(r[10])); }
        if (!r[11].isEmpty()) { at8.values.add("shift"); at8.values.add(new String[] { "Lorg/spongepowered/asm/mixin/injection/At$Shift;", r[11] }); }
        if (r[12].contains("g")) { at8.values.add("opcode"); at8.values.add(Opcodes.GETSTATIC); }
        if (r[12].contains("f")) { at8.values.add("opcode"); at8.values.add(Opcodes.GETFIELD); }
        AnnotationNode hk = new AnnotationNode(r[7].equals("I") ? INJECT : WRAP_OP);
        hk.values = new ArrayList<>(Arrays.asList("method", new ArrayList<>(Collections.singletonList(r[6])), "at", new ArrayList<>(Collections.singletonList(at8))));
        if (r[12].contains("c")) { hk.values.add("cancellable"); hk.values.add(Boolean.TRUE); }
        final_sels.add(r[6]);
        ad.visibleAnnotations = new ArrayList<>(Collections.singletonList(hk));

        List<AnnotationNode>[] pa = new List[nd.size()];
        for (int i = 0; i < ex.length; i++) {
            String how = ex[i].substring(ex[i].indexOf('@') + 1);
            AnnotationNode lo = new AnnotationNode(LOCAL);
            lo.values = how.equals("args") ? new ArrayList<>(Arrays.asList("argsOnly", Boolean.TRUE)) : how.matches("[0-9]+") ? new ArrayList<>(Arrays.asList("ordinal", Integer.parseInt(how)))
                : new ArrayList<>(Arrays.asList("name", new ArrayList<>(Collections.singletonList(how))));
            pa[core + i] = new ArrayList<>(Collections.singletonList(lo));
        }
        int n = h.length;
        for (int i = n7; i < n; i++) for (List<AnnotationNode>[] src : new List[][] { m.visibleParameterAnnotations, m.invisibleParameterAnnotations }) {
            if (src == null) continue;
            int k = i - (n - src.length);
            if (k < 0 || src[k] == null) continue;
            if (pa[n8 + i - n7] == null) pa[n8 + i - n7] = new ArrayList<>();
            pa[n8 + i - n7].addAll(src[k]);
        }
        ad.invisibleParameterAnnotations = pa;
        ad.invisibleAnnotableParameterCount = nd.size();
        return ad;
    }
}
