package openhouse.mod;

import openhouse.OhCrash;

import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

public final class GapReport {
    private GapReport() { }

    static final String[] HIT = { "not on 7.3 (skipped): ", "failed on 7.3 (skipped from now on): ", "failed here (skipped from now on): " };
    static final String MIGHT = "not on this BTA: ";
    static final String GUESS = "guessed on this BTA: ";

    static synchronized void flush(File game, boolean wait) {
        try {

            if (!OhCrash.enabled(game)) return;
            File log = new File(game, "logs/latest.log");
            if (!log.isFile()) return;
            List<String> lines;
            try { lines = Files.readAllLines(log.toPath(), StandardCharsets.UTF_8); }
            catch (Exception e) { lines = java.util.Arrays.asList(new String(Files.readAllBytes(log.toPath()), StandardCharsets.ISO_8859_1).split("\r?\n")); }
            Map<String, String> hit = new LinkedHashMap<>(), might = new LinkedHashMap<>(), guess = new LinkedHashMap<>(), raw = new java.util.HashMap<>();
            String translating = null;
            for (String l : lines) {
                int t = l.indexOf("translated ");
                if (t >= 0 && l.indexOf(" for this BTA:", t) > 0) {
                    int a = l.indexOf('(', t), b = a < 0 ? -1 : l.indexOf(')', a);
                    translating = a > 0 && b > a ? l.substring(a + 1, b) : null;
                }
                for (String h : HIT) {
                    int i = l.indexOf(h);
                    if (i < 0) continue;

                    int from = h.startsWith("failed") ? Math.max(0, l.lastIndexOf("] ", i) + 2) : i + h.length();
                    String g = l.substring(from).trim().replace(" failed on 7.3 (skipped from now on): ", " failed: ").replace(" failed here (skipped from now on): ", " failed: ");
                    if (g.length() > 220) g = g.substring(0, 220) + "...";
                    String mod = null;
                    int f = g.lastIndexOf(" [from ");
                    if (f > 0) { mod = mod_of_class(g.substring(f + 7, g.length() - 1)); g = g.substring(0, f); }
                    else if (h.startsWith("failed")) { int dot = g.indexOf('.'); if (dot > 0) mod = mod_of_class(g.substring(0, dot)); }
                    raw.putIfAbsent(key(g), g);
                    hit.putIfAbsent(key(g), "- " + pretty(g) + (mod == null ? "" : "   [mod: " + mod + "]"));
                }
                int gz = l.indexOf(GUESS);
                if (gz >= 0) {
                    String g = l.substring(gz + GUESS.length()).trim();
                    guess.putIfAbsent("guess|" + g, "- " + g + (translating == null ? "" : "   [mod: " + mod_version(translating) + "]"));
                }
                int m = l.indexOf(MIGHT);
                if (m >= 0) {
                    String g = l.substring(m + MIGHT.length()).trim().replaceAll(" x\\d+$", "");
                    raw.putIfAbsent(key(g), g);
                    might.putIfAbsent(key(g), "- " + pretty(g) + (translating == null ? "" : "   [mod: " + mod_version(translating) + "]"));
                }
            }
            if (hit.isEmpty() && might.isEmpty() && guess.isEmpty()) return;
            File cd = new File(new File(game, "openhouse"), "crash");
            cd.mkdirs();
            File sent = new File(cd, "gaps-sent.properties");
            Properties p = new Properties();
            if (sent.isFile()) try (InputStream in = Files.newInputStream(sent.toPath())) { p.load(in); } catch (Exception ignored) { }
            String copy = openhouse.gate.Gate.copy().isEmpty() ? "8.x" : openhouse.gate.Gate.copy();
            String tag = CrashReports.bta() + "/" + copy;
            List<String> new_hit = new ArrayList<>(), new_might = new ArrayList<>(), new_guess = new ArrayList<>(), new_raw = new ArrayList<>();
            for (Map.Entry<String, String> e : hit.entrySet()) if (p.putIfAbsent(tag + "|" + e.getKey(), "1") == null) { new_hit.add(e.getValue()); new_raw.add(raw.get(e.getKey())); }
            for (Map.Entry<String, String> e : might.entrySet()) if (p.putIfAbsent(tag + "|" + e.getKey(), "1") == null) { new_might.add(e.getValue()); new_raw.add(raw.get(e.getKey())); }
            for (Map.Entry<String, String> e : guess.entrySet()) if (p.putIfAbsent(tag + "|" + e.getKey(), "1") == null) new_guess.add(e.getValue());
            if (new_hit.isEmpty() && new_might.isEmpty() && new_guess.isEmpty()) return;
            try (OutputStream o = Files.newOutputStream(sent.toPath())) { p.store(o, "translation gaps already reported (GapReport)"); }

            List<String> body = new ArrayList<>();
            body.add("OpenHouse translation gaps: please fill these in (generic fixes only: stand-ins, renames, shims - never one mod's own content)");
            body.add("BTA " + CrashReports.bta() + " · OpenHouse copy " + copy + " · OH " + openhouse.Version.VERSION);
            int room = 200;
            if (!new_hit.isEmpty()) { body.add("Hit in game (these broke something):"); for (String s : new_hit) if (room-- > 0) body.add(s); }
            if (!new_might.isEmpty() && room > 0) { body.add("A mod might reach (not hit yet):"); for (String s : new_might) if (room-- > 0) body.add(s); }
            if (!new_guess.isEmpty() && room > 0) { body.add("Matched by guess (check each: right -> make it a proper rename, wrong -> say what it should be):"); for (String s : new_guess) if (room-- > 0) body.add(s); }
            if (room < 0) body.add("... and " + (-room) + " more next time");
            OhCrash.Report r = new OhCrash.Report("Game", "Translation gaps: " + new_hit.size() + " hit in game, " + new_might.size() + " a mod might reach, " + new_guess.size() + " matched by guess")
                    .bta(CrashReports.bta()).mods(CrashReports.mods()).info("Copy", copy)
                    .trace(body).extra_section("How to fill them in: where each is called + what this BTA has instead", details(new_raw)).mine().sig("g" + Integer.toHexString(String.join("|", body).hashCode()));
            OhCrash.send(game, r, wait);
        } catch (Throwable ignored) { }
    }

    static String pretty(String g) {
        try {
            int open = g.indexOf('(');
            if (open > 0 && g.indexOf(')', open) > 0 && !g.substring(0, open).contains(" ")) {
                org.objectweb.asm.Type mt = org.objectweb.asm.Type.getMethodType(g.substring(open, g.indexOf(' ', open) > 0 ? g.indexOf(' ', open) : g.length()));
                StringBuilder s = new StringBuilder(g.substring(0, open)).append('(');
                org.objectweb.asm.Type[] as = mt.getArgumentTypes();
                for (int i = 0; i < as.length; i++) s.append(i > 0 ? ", " : "").append(simple(as[i]));
                s.append(')');
                if (mt.getReturnType().getSort() != org.objectweb.asm.Type.VOID) s.append(" -> ").append(simple(mt.getReturnType()));
                return s.toString();
            }
            int sp = g.indexOf(' ');
            if (sp > 0 && g.length() > sp + 1 && "L[BCDFIJSZ".indexOf(g.charAt(sp + 1)) >= 0 && !g.contains("(")) {
                return g.substring(0, sp) + " : " + simple(org.objectweb.asm.Type.getType(g.substring(sp + 1).trim()));
            }
        } catch (Throwable ignored) { }
        return g;
    }
    static String simple(org.objectweb.asm.Type t) {
        String n = t.getClassName();
        return n.substring(n.lastIndexOf('.') + 1).replace('$', '.');
    }

    static final Map<String, String> MOD_OF = new java.util.HashMap<>();
    static boolean noted(File j) { return new File(j.getPath() + ".oh7").isFile() || new File(j.getPath() + ".oh8").isFile(); }
    static String mod_of_class(String cls) {
        if (cls == null || cls.isEmpty()) return null;
        if (MOD_OF.containsKey(cls)) return MOD_OF.get(cls);
        String path = cls.replace('.', '/') + ".class", tail = "/" + cls + ".class";
        String found = null;
        File[] js = CrashReports.mods().listFiles((d, n) -> n.toLowerCase(java.util.Locale.ROOT).endsWith(".jar"));

        boolean notes = js != null && java.util.Arrays.stream(js).anyMatch(GapReport::noted);
        if (js != null) for (File j : js) {
            if (notes && !noted(j)) continue;
            try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(j)) {
                boolean exact = z.getEntry(path) != null;
                if (!exact && (cls.contains(".") || z.stream().noneMatch(e -> e.getName().endsWith(tail)))) continue;
                found = found == null || exact ? mod_version_of(z, j) : found + " or " + mod_version_of(z, j);
                if (exact || !notes) break;
            } catch (Exception ignored) { }
        }
        MOD_OF.put(cls, found);
        return found;
    }

    static String mod_version_of(java.util.zip.ZipFile z, File j) {
        try {
            java.util.zip.ZipEntry e = z.getEntry("fabric.mod.json");
            if (e != null) try (InputStream in = z.getInputStream(e)) {
                com.google.gson.JsonObject m = com.google.gson.JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
                return m.get("id").getAsString() + (m.has("version") ? " " + m.get("version").getAsString() : "");
            }
        } catch (Exception ignored) { }
        return j.getName();
    }

    static String mod_version(String id) {
        File[] js = CrashReports.mods().listFiles((d, n) -> n.toLowerCase(java.util.Locale.ROOT).endsWith(".jar"));
        if (js != null) for (File j : js) {
            try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(j)) {
                String v = mod_version_of(z, j);
                if (v.equals(id) || v.startsWith(id + " ")) return v;
            } catch (Exception ignored) { }
        }
        return id;
    }

    static String key(String g) {
        return g.replaceAll("@[0-9a-f]+", "").replaceAll("\\d+", "#");
    }

    static final java.util.regex.Pattern MEMBER = java.util.regex.Pattern.compile("^([\\w/$]+)\\.([\\w$<>]+)(\\([^)]*\\)\\S*| \\S+)?");
    static String details(List<String> raws) {
        StringBuilder b = new StringBuilder();
        int n = 0;
        for (String raw : raws) {
            if (n++ >= 40) { b.append("... the rest next time\n"); break; }
            b.append("## ").append(pretty(raw)).append('\n');
            java.util.regex.Matcher m = MEMBER.matcher(raw);
            if (!m.find()) { b.append("   (not a member: see the line above)\n\n"); continue; }
            String owner = m.group(1), name = m.group(2), desc = m.group(3) == null ? "" : m.group(3).trim();
            b.append("   raw: ").append(owner).append('.').append(name).append(desc.isEmpty() ? "" : (desc.startsWith("(") ? desc : " " + desc)).append('\n');
            for (String site : call_sites(owner, name, 2)) b.append(site);
            String have = candidates(owner, name, desc);
            b.append(have.isEmpty() ? "   this BTA's " + simple_name(owner) + ": nothing close (or the class itself is missing)\n" : have);
            b.append('\n');
        }
        return b.toString();
    }

    static String simple_name(String owner) { return owner.substring(owner.lastIndexOf('/') + 1); }

    static Map<Integer, String> OPS;
    static String op(int code) {
        if (OPS == null) {
            Map<Integer, String> m = new java.util.HashMap<>();
            for (java.lang.reflect.Field f : org.objectweb.asm.Opcodes.class.getFields()) {
                if (f.getType() != int.class) continue;
                String fn = f.getName();
                if (fn.startsWith("ASM") || fn.startsWith("V") && Character.isDigit(fn.length() > 1 ? fn.charAt(1) : 'x') || fn.startsWith("ACC_") || fn.startsWith("T_") || fn.startsWith("H_") || fn.startsWith("F_") || fn.equals("SOURCE_DEPRECATED") || fn.equals("SOURCE_MASK")) continue;
                try { m.putIfAbsent(f.getInt(null), fn); } catch (Exception ignored) { }
            }
            OPS = m;
        }
        return OPS.getOrDefault(code, "op" + code);
    }
    static String insn(org.objectweb.asm.tree.AbstractInsnNode x) {
        if (x instanceof org.objectweb.asm.tree.MethodInsnNode) { org.objectweb.asm.tree.MethodInsnNode c = (org.objectweb.asm.tree.MethodInsnNode) x; return op(x.getOpcode()) + " " + c.owner + "." + c.name + c.desc; }
        if (x instanceof org.objectweb.asm.tree.FieldInsnNode) { org.objectweb.asm.tree.FieldInsnNode c = (org.objectweb.asm.tree.FieldInsnNode) x; return op(x.getOpcode()) + " " + c.owner + "." + c.name + " " + c.desc; }
        if (x instanceof org.objectweb.asm.tree.TypeInsnNode) return op(x.getOpcode()) + " " + ((org.objectweb.asm.tree.TypeInsnNode) x).desc;
        if (x instanceof org.objectweb.asm.tree.LdcInsnNode) return "LDC " + ((org.objectweb.asm.tree.LdcInsnNode) x).cst;
        if (x instanceof org.objectweb.asm.tree.VarInsnNode) return op(x.getOpcode()) + " " + ((org.objectweb.asm.tree.VarInsnNode) x).var;
        if (x instanceof org.objectweb.asm.tree.IntInsnNode) return op(x.getOpcode()) + " " + ((org.objectweb.asm.tree.IntInsnNode) x).operand;
        if (x instanceof org.objectweb.asm.tree.LineNumberNode) return "// line " + ((org.objectweb.asm.tree.LineNumberNode) x).line;
        if (x instanceof org.objectweb.asm.tree.LabelNode || x instanceof org.objectweb.asm.tree.FrameNode) return null;
        return x.getOpcode() < 0 ? null : op(x.getOpcode());
    }

    static List<String> call_sites(String owner, String name, int max) { return call_sites(CrashReports.mods(), owner, name, max); }
    static List<String> call_sites(File dir, String owner, String name, int max) {
        List<String> out = new ArrayList<>();
        String simple = simple_name(owner);
        File[] js = dir.listFiles((d, f) -> { String l = f.toLowerCase(java.util.Locale.ROOT); return l.endsWith(".jar") || l.endsWith(".oh8"); });
        if (js == null) return out;

        java.util.Arrays.sort(js, (a, c) -> Boolean.compare(!a.getName().endsWith(".oh8"), !c.getName().endsWith(".oh8")));
        for (File j : js) {
            if (out.size() >= max || j.getName().startsWith("openhouse")) continue;
            try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(j)) {
                java.util.Enumeration<? extends java.util.zip.ZipEntry> en = z.entries();
                while (en.hasMoreElements() && out.size() < max) {
                    java.util.zip.ZipEntry e = en.nextElement();
                    if (!e.getName().endsWith(".class")) continue;
                    org.objectweb.asm.tree.ClassNode cn = new org.objectweb.asm.tree.ClassNode();
                    try (InputStream in = z.getInputStream(e)) { new org.objectweb.asm.ClassReader(in.readAllBytes()).accept(cn, 0); } catch (Exception ex) { continue; }
                    for (org.objectweb.asm.tree.MethodNode mn : cn.methods) {
                        if (mn.instructions == null || out.size() >= max) continue;
                        org.objectweb.asm.tree.AbstractInsnNode[] all = mn.instructions.toArray();
                        for (int i = 0; i < all.length; i++) {
                            String o = null, nm = null;
                            if (all[i] instanceof org.objectweb.asm.tree.MethodInsnNode) { o = ((org.objectweb.asm.tree.MethodInsnNode) all[i]).owner; nm = ((org.objectweb.asm.tree.MethodInsnNode) all[i]).name; }
                            else if (all[i] instanceof org.objectweb.asm.tree.FieldInsnNode) { o = ((org.objectweb.asm.tree.FieldInsnNode) all[i]).owner; nm = ((org.objectweb.asm.tree.FieldInsnNode) all[i]).name; }

                            boolean adapter = nm != null && nm.matches("s\\d+_" + java.util.regex.Pattern.quote(name));
                            if (nm == null || !(adapter || nm.equals(name) && (o.equals(owner) || simple_name(o).equals(simple)))) continue;
                            StringBuilder s = new StringBuilder("   called from ").append(cn.name).append('.').append(mn.name).append(mn.desc).append("  (").append(j.getName()).append(")\n");
                            int shown = 0;
                            for (int k = Math.max(0, i - 12); k < all.length && shown < 14; k++) {
                                String t = insn(all[k]);
                                if (t == null) continue;
                                s.append(k == i ? "   >> " : "      ").append(t).append('\n');
                                shown++;
                                if (k > i + 4) break;
                            }
                            out.add(s.toString());
                            break;
                        }
                    }
                }
            } catch (Exception ignored) { }
        }
        return out;
    }

    static String candidates(String owner, String name, String desc) {
        Class<?> c = null;
        for (String n : new String[] { owner.replace('/', '.'), owner.replace('/', '.').replace(".core.", ".core.") }) {
            try { c = Class.forName(n, false, GapReport.class.getClassLoader()); break; } catch (Throwable ignored) { }
        }
        if (c == null) return "";
        String low = name.toLowerCase(java.util.Locale.ROOT).replaceFirst("^(get|set|is)", "");
        List<String> same = new ArrayList<>(), close = new ArrayList<>();
        for (Class<?> k = c; k != null && k != Object.class; k = k.getSuperclass()) {
            for (java.lang.reflect.Method m : k.getDeclaredMethods()) {
                String sig = (java.lang.reflect.Modifier.isStatic(m.getModifiers()) ? "static " : "") + k.getSimpleName() + "." + m.getName() + "(" + params(m.getParameterTypes()) + ") -> " + m.getReturnType().getSimpleName();
                String ml = m.getName().toLowerCase(java.util.Locale.ROOT).replaceFirst("^(get|set|is)", "");
                if (m.getName().equals(name)) same.add(sig);
                else if (low.length() >= 4 && (ml.contains(low) || low.contains(ml) && ml.length() >= 4)) close.add(sig);
            }
            for (java.lang.reflect.Field f : k.getDeclaredFields()) {
                String fl = f.getName().toLowerCase(java.util.Locale.ROOT);
                String sig = (java.lang.reflect.Modifier.isStatic(f.getModifiers()) ? "static " : "") + k.getSimpleName() + "." + f.getName() + " : " + f.getType().getSimpleName();
                if (f.getName().equals(name)) same.add(sig);
                else if (low.length() >= 4 && (fl.contains(low) || low.contains(fl) && fl.length() >= 4)) close.add(sig);
            }
        }
        StringBuilder b = new StringBuilder();
        if (!same.isEmpty()) b.append("   this BTA has the same name: ").append(String.join("; ", same.subList(0, Math.min(6, same.size())))).append('\n');
        if (!close.isEmpty()) b.append("   this BTA has close: ").append(String.join("; ", close.subList(0, Math.min(8, close.size())))).append('\n');
        return b.toString();
    }
    static String params(Class<?>[] ps) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < ps.length; i++) b.append(i > 0 ? ", " : "").append(ps[i].getSimpleName());
        return b.toString();
    }
}
