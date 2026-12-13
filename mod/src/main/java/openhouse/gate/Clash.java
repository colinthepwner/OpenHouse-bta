package openhouse.gate;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

public final class Clash {
    static final Set<String> RENDER = new HashSet<>(Arrays.asList("dirtyfast", "nospin", "cavecull", "frustumfast", "threadmesh", "lod"));

    static final Set<String> RENDER_MODS = new HashSet<>(Arrays.asList("chandlersoptimizations", "smoothbeta"));
    static final String[] RENDER_PKGS = { "net.minecraft.client.render.terrain.", "net.minecraft.client.render.culling.", "net.minecraft.client.render.RenderGlobal", "net.minecraft.client.render.EntityRenderer", "net.minecraft.client.render.WorldRenderer" };
    static final Set<String> SKIP = new HashSet<>(Arrays.asList("openhouse", "minecraft", "java", "fabricloader", "mixinextras"));
    static final Set<String> CALL_KINDS = new HashSet<>(Arrays.asList("Redirect", "WrapOperation", "ModifyArg", "ModifyArgs", "WrapWithCondition",
            "ModifyExpressionValue", "ModifyReceiver", "ModifyConstant", "ModifyVariable"));

    static final int MESH_PRIO = 1100;
    public static final List<Hook> replay = new ArrayList<>(), stand_in = new ArrayList<>();

    public static final class Hook {
        String cls, m, kind, at, mod; boolean cancel;
        public String spot, hname, hdesc, mixin; public int prio = 1000;
        public String toString() { return kind + " " + cls.substring(cls.lastIndexOf('.') + 1) + "." + m + (at == null ? "" : " @" + at); }
    }

    static Map<String, String> check(Map<String, Boolean> want) throws Exception {
        Map<String, String> out = new LinkedHashMap<>();
        List<Hook> theirs = new ArrayList<>();
        for (ModContainer mc : FabricLoader.getInstance().getAllMods()) {
            String id = mc.getMetadata().getId();
            if (SKIP.contains(id) || mc.getMetadata().getType().equals("builtin")) continue;
            if (RENDER_MODS.contains(id)) for (String k : RENDER) if (want.get(k)) out.putIfAbsent(k, id + " replaces the terrain renderer");
            try { theirs.addAll(hooks_of(mc)); } catch (Throwable t) { System.out.println("[openhouse] couldn't read " + id + "'s mixins: " + t); }
        }
        for (Hook t : theirs) {
            if (!"Overwrite".equals(t.kind)) continue;
            for (String p : RENDER_PKGS) if (t.cls.startsWith(p)) { for (String k : RENDER) if (want.get(k)) out.putIfAbsent(k, t.mod + " overwrites " + t); break; }
        }
        Map<String, List<Hook>> by = new HashMap<>();
        for (Hook t : theirs) by.computeIfAbsent(t.cls, x -> new ArrayList<>()).add(t);
        for (Map.Entry<String, List<Hook>> e : ours().entrySet()) {
            String k = e.getKey();
            if (!want.get(k) || out.containsKey(k)) continue;
            outer:
            for (Hook o : e.getValue()) {
                List<Hook> l = by.get(o.cls);
                if (l == null) continue;
                for (Hook t : l) {
                    if (k.equals("threadmesh") && rebuild_hook(o, t)) {
                        if (!stand_in.contains(t)) { stand_in.add(t); if (!"HEAD".equals(t.spot)) replay.add(t); }
                        continue;
                    }
                    String w = clash(o, t);
                    if (w != null) { out.put(k, t.mod + " " + w + " (" + t + ")"); break outer; }
                }
            }
        }
        return out;
    }

    static final String CIR = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;";

    static boolean rebuild_hook(Hook o, Hook t) {
        return o.cancel && o.m.equals("rebuild") && o.cls.equals("net.minecraft.client.render.terrain.ChunkRendererMultiDraw") && t.m.equals("rebuild")
            && "Inject".equals(t.kind) && !t.cancel && t.at == null && t.prio < MESH_PRIO && t.mixin != null
            && ("HEAD".equals(t.spot) || "RETURN".equals(t.spot) || "TAIL".equals(t.spot))
            && (("(Z" + CIR + ")V").equals(t.hdesc) || ("(" + CIR + ")V").equals(t.hdesc));
    }

    public static boolean stood_in(String mixin, String handler) {
        for (Hook h : stand_in) if (h.mixin.equals(mixin) && (handler.equals(h.hname) || handler.endsWith("$" + h.hname))) return true;
        return false;
    }

    static String clash(Hook o, Hook t) {
        if (!(o.m.equals(t.m) || o.m.equals("*") || t.m.equals("*"))) return null;
        if ("Overwrite".equals(t.kind)) return "overwrites " + o.m;
        if (o.cancel || "Overwrite".equals(o.kind)) return "hooks " + o.m;
        if (o.at != null && o.at.equals(t.at) && (CALL_KINDS.contains(o.kind) || CALL_KINDS.contains(t.kind))) return "changes the same call in " + o.m;
        return null;
    }

    static Map<String, List<Hook>> ours() throws Exception {
        ModContainer me = FabricLoader.getInstance().getModContainer("openhouse").orElseThrow(() -> new IllegalStateException("no openhouse"));
        String c = Gate.copy();
        Map<String, List<Hook>> r = new HashMap<>();
        for (Map.Entry<String, String> e : Speed.MIXIN.entrySet()) {
            Path p = find(me, "openhouse/mod" + c + "/mixin/" + e.getKey() + ".class");
            if (p != null) r.computeIfAbsent(e.getValue(), x -> new ArrayList<>()).addAll(read(Files.readAllBytes(p), "openhouse"));
        }

        String[][] cfgs = { { c.isEmpty() ? "openhouse.mesh.mixins.json" : "openhouse" + c + "mesh.mixins.json", "threadmesh" }, { "openhouse.lod.mixins.json", "lod" } };
        for (String[] cf : cfgs) {
            Path p = find(me, cf[0]);
            if (p == null) continue;
            for (String cls : classes(new String(Files.readAllBytes(p), "UTF-8"))) {
                Path q = find(me, cls.replace('.', '/') + ".class");
                if (q != null) r.computeIfAbsent(cf[1], x -> new ArrayList<>()).addAll(read(Files.readAllBytes(q), "openhouse"));
            }
        }
        return r;
    }

    static List<Hook> hooks_of(ModContainer mc) throws Exception {
        List<Hook> r = new ArrayList<>();
        for (String cfg : configs(mc)) {
            Path p = find(mc, cfg);
            if (p == null) continue;
            String js = new String(Files.readAllBytes(p), "UTF-8");
            Matcher mp = Pattern.compile("\"mixinPriority\"\\s*:\\s*(-?\\d+)").matcher(js);
            int prio = mp.find() ? Integer.parseInt(mp.group(1)) : 1000;
            for (String cls : classes(js)) {
                Path q = find(mc, cls.replace('.', '/') + ".class");
                if (q != null) for (Hook h : read(Files.readAllBytes(q), mc.getMetadata().getId())) { if (h.prio == Integer.MIN_VALUE) h.prio = prio; h.mixin = cls; r.add(h); }
            }
        }
        return r;
    }

    @SuppressWarnings("unchecked")
    static Collection<String> configs(ModContainer mc) throws Exception {

        try {
            Object md = mc.getMetadata();
            Object env = FabricLoader.getInstance().getEnvironmentType();
            Class<?> lm = Class.forName("net.fabricmc.loader.impl.metadata.LoaderModMetadata");
            if (lm.isInstance(md)) return (Collection<String>) lm.getMethod("getMixinConfigs", env.getClass()).invoke(md, env);
        } catch (Throwable e) { }
        Path p = find(mc, "fabric.mod.json");
        List<String> l = new ArrayList<>();
        if (p == null) return l;
        String s = new String(Files.readAllBytes(p), "UTF-8");
        Matcher a = Pattern.compile("\"mixins\"\\s*:\\s*\\[(.*?)\\]", Pattern.DOTALL).matcher(s);
        if (a.find()) { Matcher q = Pattern.compile("\"([^\"]+\\.json)\"").matcher(a.group(1)); while (q.find()) l.add(q.group(1)); }
        return l;
    }

    static List<String> classes(String json) {
        List<String> l = new ArrayList<>();
        Matcher pk = Pattern.compile("\"package\"\\s*:\\s*\"([^\"]*)\"").matcher(json);
        String pkg = pk.find() ? pk.group(1) : "";
        Matcher a = Pattern.compile("\"(mixins|client|server)\"\\s*:\\s*\\[(.*?)\\]", Pattern.DOTALL).matcher(json);
        while (a.find()) { Matcher q = Pattern.compile("\"([^\"]+)\"").matcher(a.group(2)); while (q.find()) l.add(pkg.isEmpty() ? q.group(1) : pkg + "." + q.group(1)); }
        return l;
    }

    static Path find(ModContainer mc, String rel) {
        for (Path root : mc.getRootPaths()) { Path p = root.resolve(rel); if (Files.isRegularFile(p)) return p; }
        return null;
    }

    static List<Hook> read(byte[] b, String mod) {
        ClassNode cn = new ClassNode();
        new ClassReader(b).accept(cn, ClassReader.SKIP_CODE);
        List<String> tg = new ArrayList<>();
        int prio = Integer.MIN_VALUE;
        for (AnnotationNode n : anns(cn.invisibleAnnotations, cn.visibleAnnotations)) {
            if (!n.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;") || n.values == null) continue;
            for (int i = 0; i < n.values.size(); i += 2) {
                Object v = n.values.get(i + 1);
                if (n.values.get(i).equals("priority")) prio = (Integer) v;
                if (n.values.get(i).equals("value")) for (Object o : (List<?>) v) tg.add(((Type) o).getClassName());
                if (n.values.get(i).equals("targets")) for (Object o : (List<?>) v) tg.add(String.valueOf(o).replace('/', '.'));
            }
        }
        List<Hook> r = new ArrayList<>();
        if (tg.isEmpty()) return r;
        for (MethodNode m : cn.methods) {
            for (AnnotationNode n : anns(m.invisibleAnnotations, m.visibleAnnotations)) {
                String k = n.desc.substring(n.desc.lastIndexOf('/') + 1, n.desc.length() - 1);
                if (!k.equals("Overwrite") && !k.equals("Inject") && !CALL_KINDS.contains(k) && !k.equals("ModifyReturnValue") && !k.equals("WrapMethod")) continue;
                List<String> ms = new ArrayList<>();
                String at = null, spot = null; boolean cancel = k.equals("WrapMethod");
                if (k.equals("Overwrite")) ms.add(m.name);
                for (int i = 0; n.values != null && i < n.values.size(); i += 2) {
                    String key = (String) n.values.get(i); Object v = n.values.get(i + 1);
                    if (key.equals("method")) for (Object o : (List<?>) v) ms.add(mname(String.valueOf(o)));
                    if (key.equals("at")) { at = at(v); spot = spot(v); }
                    if (key.equals("cancellable") && Boolean.TRUE.equals(v)) cancel = true;
                }
                for (String t : tg) for (String mm : ms) {
                    Hook h = new Hook(); h.cls = t; h.m = mm; h.kind = k; h.at = at; h.mod = mod; h.cancel = cancel;
                    h.spot = spot; h.hname = m.name; h.hdesc = m.desc; h.prio = prio; r.add(h);
                }
            }
        }
        return r;
    }

    static List<AnnotationNode> anns(List<AnnotationNode> a, List<AnnotationNode> b) {
        List<AnnotationNode> l = new ArrayList<>();
        if (a != null) l.addAll(a);
        if (b != null) l.addAll(b);
        return l;
    }

    static String mname(String s) {
        int semi = s.indexOf(';'), par = s.indexOf('(');
        if (semi >= 0 && (par < 0 || semi < par)) s = s.substring(semi + 1);
        par = s.indexOf('(');
        if (par >= 0) s = s.substring(0, par);
        int colon = s.indexOf(':');
        return colon >= 0 ? s.substring(0, colon) : s;
    }

    static String spot(Object v) {
        Object o = v instanceof List ? (((List<?>) v).isEmpty() ? null : ((List<?>) v).get(0)) : v;
        if (!(o instanceof AnnotationNode)) return null;
        AnnotationNode n = (AnnotationNode) o;
        for (int i = 0; n.values != null && i < n.values.size(); i += 2) if (n.values.get(i).equals("value")) return String.valueOf(n.values.get(i + 1));
        return null;
    }

    static String at(Object v) {
        Object o = v instanceof List ? (((List<?>) v).isEmpty() ? null : ((List<?>) v).get(0)) : v;
        if (!(o instanceof AnnotationNode)) return null;
        AnnotationNode n = (AnnotationNode) o;
        String t = null;
        for (int i = 0; n.values != null && i < n.values.size(); i += 2) if (n.values.get(i).equals("target")) t = String.valueOf(n.values.get(i + 1));
        if (t == null) return null;
        int par = t.indexOf('('), colon = t.indexOf(':');
        int cut = par >= 0 ? par : colon >= 0 ? colon : t.length();
        return t.substring(0, cut);
    }
}
