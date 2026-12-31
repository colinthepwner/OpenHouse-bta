package openhouse.mod;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ConstantDynamic;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

final class JavaFit {
    private JavaFit() { }

    static final int HERE = Runtime.version().feature();
    private static final Map<String, Integer> WAS = new ConcurrentHashMap<>();

    static int needs(File jar) {
        try { return look(jar); } catch (IOException | RuntimeException e) { return 0; }
    }
    private static int look(File jar) throws IOException {
        String k = jar.getPath() + "|" + jar.length() + "|" + jar.lastModified();
        Integer was = WAS.get(k);
        if (was == null) WAS.put(k, was = needs(Files.readAllBytes(jar.toPath())));
        return was;
    }
    static int needs(byte[] jar) throws IOException {
        if (!asks_inner(jar, 0)) return 0;
        Look l = new Look();
        l.read(jar, 0);
        return l.needs();
    }

    private static java.util.Properties kept;
    static synchronized int sits(File jar) {
        File f = new File(OpenHouseMod.dataDir(), "java-fit.properties");
        if (kept == null) kept = SortPre.load(f);
        String k = HERE + "|" + openhouse.Version.VERSION + "|" + jar.getName() + "|" + jar.length() + "|" + jar.lastModified(), was = kept.getProperty(k);
        if (was != null) try { return Integer.parseInt(was); } catch (NumberFormatException ignored) { }
        int n;
        try { n = look(jar); } catch (IOException | RuntimeException e) { return 0; }
        kept.keySet().removeIf(o -> !String.valueOf(o).startsWith(HERE + "|" + openhouse.Version.VERSION + "|"));
        kept.setProperty(k, String.valueOf(n));
        SortPre.save(f, kept);
        return n;
    }

    static boolean asks(File jar) {
        try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(jar)) {
            for (java.util.Enumeration<? extends ZipEntry> en = z.entries(); en.hasMoreElements(); ) {
                ZipEntry e = en.nextElement();
                String n = e.getName();
                boolean in = nested(n);
                if (!in && !code(n) && !json(n)) continue;
                try (java.io.InputStream i = z.getInputStream(e)) {
                    if (in ? asks_inner(i.readAllBytes(), 1) : code(n) ? major(i.readNBytes(8)) > HERE + 44 : json_asks(n, i.readAllBytes())) return true;
                }
            }
        } catch (IOException e) { return false; }
        return false;
    }
    private static boolean asks_inner(byte[] jar, int depth) throws IOException {
        try (ZipInputStream z = new ZipInputStream(new ByteArrayInputStream(jar))) {
            for (ZipEntry e; (e = z.getNextEntry()) != null; ) {
                String n = e.getName();
                if (nested(n) ? depth < 4 && asks_inner(z.readAllBytes(), depth + 1) : code(n) ? major(z.readNBytes(8)) > HERE + 44 : json(n) && json_asks(n, z.readAllBytes())) return true;
            }
        }
        return false;
    }

    static void fit(File jar) throws IOException {
        if (!asks(jar) || needs(jar) != 0) return;
        Files.write(jar.toPath(), down(Files.readAllBytes(jar.toPath()), 0));
    }

    private static boolean nested(String n) { return n.startsWith("META-INF/jars/") && n.endsWith(".jar"); }

    private static boolean code(String n) { return n.endsWith(".class") && !n.startsWith("META-INF/") && !n.equals("module-info.class"); }
    private static boolean json(String n) { return n.endsWith(".json") && !n.contains("/"); }
    private static boolean json_asks(String n, byte[] b) {
        if (n.equals("fabric.mod.json")) return wants(b) > HERE;
        Matcher m = LEVEL.matcher(new String(b, StandardCharsets.UTF_8));
        return m.find() && Integer.parseInt(m.group(2)) > HERE;
    }
    private static int major(byte[] b) { return b.length < 8 ? 0 : (b[6] & 255) << 8 | b[7] & 255; }

    private static final Pattern PART = Pattern.compile("(>=|>|=|\\^|~|<=|<)?\\s*(\\d+)[\\d.x*]*");
    static int wants(byte[] json) {
        Object w;
        try {
            Map<String, Object> d = openhouse.Json.obj(openhouse.Json.obj(openhouse.Json.parse(new String(json, StandardCharsets.UTF_8))).get("depends"));
            w = d == null ? null : d.get("java");
        } catch (RuntimeException e) { return 0; }
        if (w == null) return 0;
        int low = Integer.MAX_VALUE;
        for (Object o : w instanceof List ? (List<?>) w : List.of(w)) {
            int at = 0;
            for (Matcher m = PART.matcher(String.valueOf(o)); m.find(); ) {
                String op = m.group(1);
                if (op != null && op.startsWith("<")) continue;
                at = Math.max(at, Integer.parseInt(m.group(2)) + (">".equals(op) ? 1 : 0));
            }
            low = Math.min(low, at);
        }
        return low == Integer.MAX_VALUE ? 0 : low;
    }

    private static final Pattern LEVEL = Pattern.compile("(\"compatibilityLevel\"\\s*:\\s*\"JAVA_)(\\d+)\"");
    private static byte[] down(byte[] jar, int depth) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream(jar.length);
        try (ZipInputStream z = new ZipInputStream(new ByteArrayInputStream(jar)); ZipOutputStream o = new ZipOutputStream(out)) {
            java.util.Set<String> in = new java.util.HashSet<>();
            for (ZipEntry e; (e = z.getNextEntry()) != null; ) {
                String n = e.getName();
                if (!in.add(n)) continue;
                byte[] b = z.readAllBytes();
                if (nested(n) && depth < 4) b = down(b, depth + 1);
                else if (code(n) && major(b) > HERE + 44) { b = plain_match(b); b[6] = (byte) (HERE + 44 >> 8); b[7] = (byte) (HERE + 44); }
                else if (n.equals("fabric.mod.json") && wants(b) > HERE) {
                    Map<String, Object> j = openhouse.Json.obj(openhouse.Json.parse(new String(b, StandardCharsets.UTF_8)));
                    openhouse.Json.obj(j.get("depends")).put("java", "*");
                    b = openhouse.Json.write(j).getBytes(StandardCharsets.UTF_8);
                } else if (json(n)) {

                    String s = new String(b, StandardCharsets.UTF_8);
                    Matcher m = LEVEL.matcher(s);
                    if (m.find() && Integer.parseInt(m.group(2)) > HERE) b = m.replaceFirst("$1" + (HERE >= 21 ? 21 : 17) + "\"").getBytes(StandardCharsets.UTF_8);
                }
                o.putNextEntry(new ZipEntry(n));
                o.write(b);
                o.closeEntry();
            }
        }
        return out.toByteArray();
    }

    private static final String MATCH = "java/lang/MatchException";
    private static byte[] plain_match(byte[] b) {
        if (!new String(b, StandardCharsets.ISO_8859_1).contains(MATCH) || jdk_class(MATCH) != null) return b;
        org.objectweb.asm.ClassWriter w = new org.objectweb.asm.ClassWriter(0);
        new ClassReader(b).accept(new ClassRemapper(w, new org.objectweb.asm.commons.SimpleRemapper(MATCH, "java/lang/RuntimeException")), 0);
        return w.toByteArray();
    }

    private static final class Look {
        final Map<String, ClassNode> own = new HashMap<>();
        int most, says;
        boolean preview;
        void read(byte[] jar, int depth) throws IOException {
            try (ZipInputStream z = new ZipInputStream(new ByteArrayInputStream(jar))) {
                for (ZipEntry e; (e = z.getNextEntry()) != null; ) {
                    String n = e.getName();
                    if (nested(n) && depth < 4) read(z.readAllBytes(), depth + 1);
                    else if (n.equals("fabric.mod.json")) says = Math.max(says, wants(z.readAllBytes()));
                    if (!code(n)) continue;
                    byte[] b = z.readAllBytes();
                    if (major(b) > HERE + 44) { most = Math.max(most, major(b) - 44); preview |= (b[4] | b[5]) != 0; }
                    ClassNode c = new ClassNode();
                    new ClassReader(plain_match(b)).accept(c, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                    own.put(c.name, c);
                }
            }
        }
        int needs() {
            if (!preview) {
                boolean[] gone = new boolean[1];
                Remapper all = new Remapper() { @Override public String map(String n) { gone[0] |= jdk(n) && jdk_class(n) == null; return n; } };
                for (ClassNode c : own.values()) {
                    c.accept(new ClassRemapper(new ClassNode(), all));
                    for (MethodNode m : c.methods) for (AbstractInsnNode i : m.instructions) {
                        if (i instanceof MethodInsnNode x) gone[0] |= missing(x.owner, x.name, x.desc);
                        else if (i instanceof FieldInsnNode x) gone[0] |= missing(x.owner, x.name, x.desc);
                        else if (i instanceof LdcInsnNode x) gone[0] |= missing(x.cst);
                        else if (i instanceof InvokeDynamicInsnNode x) { gone[0] |= missing(x.bsm); for (Object a : x.bsmArgs) gone[0] |= missing(a); }
                    }
                    if (gone[0]) break;
                }
                if (!gone[0]) return 0;
            }
            return Math.max(most, says);
        }
        boolean missing(Object k) {
            if (k instanceof Handle h) return missing(h.getOwner(), h.getName(), h.getDesc());
            if (!(k instanceof ConstantDynamic d)) return false;
            boolean g = missing(d.getBootstrapMethod());
            for (int i = 0; i < d.getBootstrapMethodArgumentCount(); i++) g |= missing(d.getBootstrapMethodArgument(i));
            return g;
        }
        boolean missing(String owner, String name, String desc) { return has(owner, name, desc) == NO; }

        static final int THEIRS = -1, NO = 0, DUNNO = 1, YES = 2;

        int deep;
        int has(String owner, String name, String desc) {
            if (deep > 50) return DUNNO;
            deep++;
            try { return find(owner, name, desc); } finally { deep--; }
        }
        private int find(String owner, String name, String desc) {
            if (owner == null) return NO;
            if (owner.startsWith("[")) return YES;
            ClassNode c = own.get(owner);
            if (c == null && jdk(owner)) return jdk_has(jdk_class(owner), name, desc) ? YES : NO;
            if (name.equals("<init>")) return DUNNO;
            if (c == null) c = lib(owner);
            if (c == null) return DUNNO;
            for (MethodNode m : c.methods) if (m.name.equals(name) && m.desc.equals(desc)) return YES;
            for (FieldNode f : c.fields) if (f.name.equals(name) && f.desc.equals(desc)) return YES;
            int r = has(c.superName, name, desc);
            if (r == NO && "java/lang/Object".equals(c.superName)) r = THEIRS;
            for (String i : c.interfaces) if (r != YES) r = Math.max(r, has(i, name, desc));
            return r;
        }
    }

    private static final Map<String, java.util.Optional<ClassNode>> LIB = new ConcurrentHashMap<>();
    private static String in_jar(java.net.URL u) { String s = u.toString(); int i = s.lastIndexOf("!/"); return i < 0 ? s : s.substring(0, i); }
    private static ClassNode lib(String n) {
        if (n.startsWith("net/minecraft/") || n.startsWith("com/mojang/")) return null;
        return LIB.computeIfAbsent(n, k -> {

            java.net.URL at = JavaFit.class.getClassLoader().getResource(k + ".class"), game = JavaFit.class.getClassLoader().getResource("net/minecraft/core/block/Block.class");
            if (at == null || game == null || !in_jar(at).equals(in_jar(game))) return java.util.Optional.empty();
            try (java.io.InputStream in = at.openStream()) {
                ClassNode c = new ClassNode();
                new ClassReader(in.readAllBytes()).accept(c, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG);
                return java.util.Optional.of(c);
            } catch (IOException | RuntimeException e) { return java.util.Optional.empty(); }
        }).orElse(null);
    }

    private static boolean jdk(String n) { return n.startsWith("java/") || n.startsWith("jdk/"); }
    private static Class<?> jdk_class(String n) {
        try {
            Class<?> c = Class.forName(n.replace('/', '.'), false, ClassLoader.getPlatformClassLoader());
            return c.isArray() || !soon(c).contains("") ? c : null;
        } catch (ClassNotFoundException | LinkageError e) { return null; }
    }

    private static final Map<Class<?>, java.util.Set<String>> SOON = new ConcurrentHashMap<>();
    private static java.util.Set<String> soon(Class<?> k) {
        return SOON.computeIfAbsent(k, c -> {
            java.util.Set<String> s = new java.util.HashSet<>();
            try (java.io.InputStream in = c.getResourceAsStream("/" + c.getName().replace('.', '/') + ".class")) {
                if (in == null) return s;
                ClassNode n = new ClassNode();
                new ClassReader(in.readAllBytes()).accept(n, ClassReader.SKIP_CODE);
                if (marked(n.invisibleAnnotations)) s.add("");
                for (MethodNode m : n.methods) if (marked(m.invisibleAnnotations)) s.add(m.name + m.desc);
                for (FieldNode f : n.fields) if (marked(f.invisibleAnnotations)) s.add(f.name + f.desc);
            } catch (IOException | RuntimeException ignored) { }
            return s;
        });
    }
    private static boolean marked(List<org.objectweb.asm.tree.AnnotationNode> l) { return l != null && l.stream().anyMatch(a -> a.desc.endsWith("/PreviewFeature;")); }

    private static boolean open(java.lang.reflect.Member m) { return (m.getModifiers() & (java.lang.reflect.Modifier.PUBLIC | java.lang.reflect.Modifier.PROTECTED)) != 0; }
    private static boolean jdk_has(Class<?> c, String name, String desc) {
        if (c == null || soon(c).contains(name + desc)) return false;

        if (c == java.lang.invoke.MethodHandle.class || c == java.lang.invoke.VarHandle.class) { for (Method m : c.getDeclaredMethods()) if (m.getName().equals(name) && open(m)) return true; }
        if (name.equals("<init>")) { for (Constructor<?> k : c.getDeclaredConstructors()) if (open(k) && Type.getConstructorDescriptor(k).equals(desc)) return true; return false; }
        for (Method m : c.getDeclaredMethods()) if (m.getName().equals(name) && open(m) && Type.getMethodDescriptor(m).equals(desc)) return true;
        for (Field f : c.getDeclaredFields()) if (f.getName().equals(name) && open(f) && Type.getDescriptor(f.getType()).equals(desc)) return true;
        if (c.isInterface() && jdk_has(Object.class, name, desc)) return true;
        if (c.getSuperclass() != null && jdk_has(c.getSuperclass(), name, desc)) return true;
        for (Class<?> i : c.getInterfaces()) if (jdk_has(i, name, desc)) return true;
        return false;
    }

    static String said() {
        Map<File, Integer> l = new LinkedHashMap<>();
        File[] f = DropIn.folder().listFiles((d, n) -> n.toLowerCase(java.util.Locale.ROOT).endsWith(".jar"));
        if (f != null) for (File x : f) if (x.isFile() && !BetaFab.is(x) && sits(x) != 0) l.put(x, sits(x));
        if (l.isEmpty()) return null;
        List<File> j = new ArrayList<>(l.keySet());
        String n = DropIn.mod_name(j.get(0));
        if (n == null) n = j.get(0).getName();
        return n + (j.size() == 1 ? " needs Java " + l.get(j.get(0)) : " and " + (j.size() - 1) + " more need a newer Java") + ", this game runs on Java " + HERE;
    }
}
