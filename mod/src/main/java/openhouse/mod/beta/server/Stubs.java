package openhouse.mod.beta.server;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.impl.launch.FabricLauncherBase;
import openhouse.mod.beta.Beta;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public final class Stubs {
    private Stubs() { }
    private static final String CLIENT = "net/minecraft/client/";

    public static void put() {
        try {
            Map<String, Set<String>> want = new TreeMap<>();
            Map<String, String> up = new HashMap<>();
            try (InputStream in = Stubs.class.getResourceAsStream("/openhouse/beta/client-types.txt")) {
                for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                    String[] t = l.split(" ");
                    if (t[0].equals("I")) up.put(CLIENT + t[1], "");
                    else if (t[0].equals("C")) up.put(CLIENT + t[1], t[2].startsWith("/") ? t[2].substring(1) : CLIENT + t[2]);
                }
            }
            for (Path root : FabricLoader.getInstance().getModContainer("openhouse").orElseThrow().getRootPaths()) {
                Path dir = root.resolve(Beta.GAME.replace('.', '/'));
                if (!Files.isDirectory(dir)) continue;
                List<Path> l = new ArrayList<>();
                try (Stream<Path> s = Files.walk(dir)) { s.filter(p -> p.toString().endsWith(".class")).forEach(l::add); }
                for (Path p : l) look(Files.readAllBytes(p), want);
            }
            for (String n : new ArrayList<>(want.keySet())) for (String k = up.get(n); k != null && !k.isEmpty() && add(k, want); k = up.get(k)) { }
            want.keySet().removeIf(n -> Stubs.class.getClassLoader().getResource(n + ".class") != null);
            Map<String, Map<String, Boolean>> lwjgl = lwjgl();
            if (want.isEmpty() && lwjgl.isEmpty()) return;
            Path jar = Files.createTempFile("ohbeta", ".jar");
            jar.toFile().deleteOnExit();
            try (OutputStream o = Files.newOutputStream(jar); ZipOutputStream z = new ZipOutputStream(o)) {
                for (Map.Entry<String, Set<String>> e : want.entrySet()) {
                    z.putNextEntry(new ZipEntry(e.getKey() + ".class"));
                    z.write(empty(e.getKey(), e.getValue(), up.getOrDefault(e.getKey(), "java/lang/Object")));
                    z.closeEntry();
                }
                for (Map.Entry<String, Map<String, Boolean>> e : lwjgl.entrySet()) {
                    z.putNextEntry(new ZipEntry(e.getKey() + ".class"));
                    z.write(quiet(e.getKey(), e.getValue()));
                    z.closeEntry();
                }
            }
            FabricLauncherBase.getLauncher().addToClassPath(jar);
        } catch (Throwable t) { Beta.log("no empty client classes for this server: " + t); }
    }

    private static final String LWJGL = "org/lwjgl/";
    static Map<String, Map<String, Boolean>> lwjgl() throws java.io.IOException {
        Map<String, Map<String, Boolean>> want = new TreeMap<>();
        for (net.fabricmc.loader.api.ModContainer m : FabricLoader.getInstance().getAllMods()) {
            if (!m.getMetadata().containsCustomValue("rubeb")) continue;
            for (Path root : m.getRootPaths()) {
                List<Path> l = new ArrayList<>();
                try (Stream<Path> s = Files.walk(root)) { s.filter(p -> p.toString().endsWith(".class")).forEach(l::add); }
                for (Path p : l) calls(Files.readAllBytes(p), want);
            }
        }
        try (InputStream in = Stubs.class.getResourceAsStream("/openhouse/mod/beta/client/AL.class")) { calls(in.readAllBytes(), want); }
        want.keySet().removeIf(n -> Stubs.class.getClassLoader().getResource(n + ".class") != null);
        return want;
    }
    static void calls(byte[] b, Map<String, Map<String, Boolean>> want) {
        if (!new String(b, StandardCharsets.ISO_8859_1).contains(LWJGL)) return;
        ClassNode c = new ClassNode();
        new ClassReader(b).accept(c, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        for (FieldNode f : c.fields) named(Type.getType(f.desc), want);
        for (MethodNode m : c.methods) {
            named(Type.getMethodType(m.desc), want);
            for (AbstractInsnNode i : m.instructions) {
                if (i instanceof MethodInsnNode) used(((MethodInsnNode) i).owner, ((MethodInsnNode) i).name, ((MethodInsnNode) i).desc, i, want);
                else if (i instanceof FieldInsnNode) used(((FieldInsnNode) i).owner, ((FieldInsnNode) i).name, ((FieldInsnNode) i).desc, i, want);
                else if (i instanceof TypeInsnNode) named(Type.getObjectType(((TypeInsnNode) i).desc), want);
            }
        }
    }
    static void used(String o, String n, String d, AbstractInsnNode i, Map<String, Map<String, Boolean>> want) {
        named(Type.getType(d), want);
        if (o.startsWith(LWJGL)) want.computeIfAbsent(o, k -> new TreeMap<>()).put(n + " " + d, i.getOpcode() == Opcodes.INVOKESTATIC || i.getOpcode() == Opcodes.GETSTATIC || i.getOpcode() == Opcodes.PUTSTATIC);
    }
    static void named(Type t, Map<String, Map<String, Boolean>> want) {
        if (t.getSort() == Type.METHOD) { for (Type a : t.getArgumentTypes()) named(a, want); t = t.getReturnType(); }
        if (t.getSort() == Type.ARRAY) t = t.getElementType();
        if (t.getSort() == Type.OBJECT && t.getInternalName().startsWith(LWJGL)) want.computeIfAbsent(t.getInternalName(), k -> new TreeMap<>());
    }
    static byte[] quiet(String n, Map<String, Boolean> used) {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC | Opcodes.ACC_SUPER, n, null, n.endsWith("Exception") ? "java/lang/RuntimeException" : "java/lang/Object", null);
        for (Map.Entry<String, Boolean> e : used.entrySet()) {
            String nm = e.getKey().substring(0, e.getKey().indexOf(' ')), d = e.getKey().substring(nm.length() + 1);
            int acc = Opcodes.ACC_PUBLIC | (e.getValue() ? Opcodes.ACC_STATIC : 0);
            if (!d.startsWith("(")) { w.visitField(acc, nm, d, null, null).visitEnd(); continue; }
            MethodVisitor m = w.visitMethod(acc, nm, d, null, null);
            m.visitCode();
            if (nm.equals("<init>")) { m.visitVarInsn(Opcodes.ALOAD, 0); m.visitMethodInsn(Opcodes.INVOKESPECIAL, n.endsWith("Exception") ? "java/lang/RuntimeException" : "java/lang/Object", "<init>", "()V", false); }
            Type r = Type.getReturnType(d);
            int s = r.getSort();
            if (s != Type.VOID) m.visitInsn(s >= Type.ARRAY ? Opcodes.ACONST_NULL : s == Type.LONG ? Opcodes.LCONST_0 : s == Type.FLOAT ? Opcodes.FCONST_0 : s == Type.DOUBLE ? Opcodes.DCONST_0 : Opcodes.ICONST_0);
            m.visitInsn(r.getOpcode(Opcodes.IRETURN));
            m.visitMaxs(0, 0);
            m.visitEnd();
        }
        w.visitEnd();
        return w.toByteArray();
    }

    static void look(byte[] b, Map<String, Set<String>> want) {
        ClassReader r = new ClassReader(b);
        ClassNode c = new ClassNode();
        r.accept(c, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        boolean sits = add(c.superName, want);
        for (FieldNode f : c.fields) type(Type.getType(f.desc), want);
        for (MethodNode m : c.methods) {
            type(Type.getMethodType(m.desc), want);

            for (AbstractInsnNode i : m.instructions) {
                if (i instanceof MethodInsnNode) { type(Type.getObjectType(((MethodInsnNode) i).owner), want); type(Type.getMethodType(((MethodInsnNode) i).desc), want); }
                else if (i instanceof FieldInsnNode) { type(Type.getObjectType(((FieldInsnNode) i).owner), want); type(Type.getType(((FieldInsnNode) i).desc), want); }
                else if (i instanceof TypeInsnNode) type(Type.getObjectType(((TypeInsnNode) i).desc), want);
                if (sits && m.name.equals("<init>") && i instanceof MethodInsnNode && ((MethodInsnNode) i).name.equals("<init>") && ((MethodInsnNode) i).owner.equals(c.superName)) want.get(c.superName).add(((MethodInsnNode) i).desc);
            }
        }
        for (String i : c.interfaces) add(i, want);
    }
    static void type(Type t, Map<String, Set<String>> want) {
        if (t.getSort() == Type.METHOD) { for (Type a : t.getArgumentTypes()) type(a, want); t = t.getReturnType(); }
        if (t.getSort() == Type.ARRAY) t = t.getElementType();
        if (t.getSort() == Type.OBJECT) add(t.getInternalName(), want);
    }
    static boolean add(String n, Map<String, Set<String>> want) {
        if (n == null || !n.startsWith(CLIENT) || n.equals(CLIENT + "Minecraft")) return false;
        want.computeIfAbsent(n, k -> new TreeSet<>());
        return true;
    }

    static byte[] empty(String n, Set<String> makes, String up) {
        boolean itf = up.isEmpty();
        if (itf) up = "java/lang/Object"; else makes.add("()V");
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC | (itf ? Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT : Opcodes.ACC_SUPER), n, null, up, null);
        for (String d : makes) {
            MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC, "<init>", d, null, null);
            m.visitCode();
            m.visitVarInsn(Opcodes.ALOAD, 0);
            m.visitMethodInsn(Opcodes.INVOKESPECIAL, up, "<init>", "()V", false);
            m.visitInsn(Opcodes.RETURN);
            m.visitMaxs(0, 0);
            m.visitEnd();
        }
        w.visitEnd();
        return w.toByteArray();
    }
}
