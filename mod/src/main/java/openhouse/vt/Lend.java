package openhouse.vt;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Handle;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.MultiANewArrayInsnNode;
import org.objectweb.asm.tree.TryCatchBlockNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.BasicVerifier;

import java.io.Closeable;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

public final class Lend {
    static final int MAX = 24, DEEP = 4;

    static final class Jar implements Closeable {
        final File f;
        ZipFile z;
        final Set<String> names = new HashSet<>();
        final Map<String, ClassNode> skel = new HashMap<>(), full = new HashMap<>();
        Jar(File f) throws IOException {
            this.f = f;
            z = new ZipFile(f);
            for (Enumeration<? extends ZipEntry> en = z.entries(); en.hasMoreElements(); ) {
                String n = en.nextElement().getName();
                if (n.endsWith(".class") && !n.startsWith("META-INF/")) names.add(n.substring(0, n.length() - 6));
            }
        }
        byte[] raw(String n) throws IOException {
            try (InputStream in = z.getInputStream(z.getEntry(n + ".class"))) { return in.readAllBytes(); }
        }
        ClassNode skel(String n) {
            if (!names.contains(n)) return null;
            if (skel.containsKey(n)) return skel.get(n);
            ClassNode c = new ClassNode();
            try { new ClassReader(raw(n)).accept(c, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG); } catch (IOException | RuntimeException bad) { c = null; }
            skel.put(n, c);
            return c;
        }
        ClassNode full(String n) {
            if (!names.contains(n)) return null;
            if (full.containsKey(n)) return full.get(n);
            ClassNode c = new ClassNode();
            try { new ClassReader(raw(n)).accept(c, 0); } catch (IOException | RuntimeException bad) { c = null; }
            full.put(n, c);
            return c;
        }

        void again() throws IOException { close(); skel.clear(); full.clear(); z = new ZipFile(f); }
        @Override public void close() { try { if (z != null) z.close(); } catch (IOException ignored) { } z = null; }
    }

    final List<Jar> parts = new ArrayList<>();
    final Map<String, Integer> home = new HashMap<>();
    final List<ZipFile> game = new ArrayList<>();
    final Map<String, ClassNode> out = new HashMap<>();

    ClassNode node(String n) {
        Integer h = home.get(n);
        if (h != null) return parts.get(h).skel(n);
        if (out.containsKey(n)) return out.get(n);
        ClassNode c = null;
        try {
            byte[] b = null;
            for (ZipFile z : game) {
                ZipEntry e = z.getEntry(n + ".class");
                if (e == null) continue;
                try (InputStream in = z.getInputStream(e)) { b = in.readAllBytes(); }
                break;
            }
            if (b == null) try (InputStream in = ClassLoader.getSystemResourceAsStream(n + ".class")) { if (in != null) b = in.readAllBytes(); }
            if (b != null) { c = new ClassNode(); new ClassReader(b).accept(c, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG); }
        } catch (IOException | RuntimeException bad) { c = null; }
        out.put(n, c);
        return c;
    }

    static final Object[] GONE = new Object[0];
    Object[] find(String owner, String name, String desc, boolean field, int depth) {
        ClassNode c = node(owner);
        if (c == null || depth > 16) return null;
        if (field) { for (FieldNode f : c.fields) if (f.name.equals(name) && f.desc.equals(desc)) return new Object[] { f.access, owner }; }
        else for (MethodNode m : c.methods) if (m.name.equals(name) && m.desc.equals(desc)) return new Object[] { m.access, owner };
        if (name.equals("<init>")) return GONE;
        List<String> up = new ArrayList<>(c.interfaces);
        if (c.superName != null) up.add(c.superName);
        boolean all = true;
        for (String u : up) {
            Object[] r = find(u, name, desc, field, depth + 1);
            if (r == null) all = false;
            else if (r != GONE) return r;
        }
        return all ? GONE : null;
    }
    boolean under(String n, String top, int depth) {
        if (n.equals(top)) return true;
        ClassNode c = node(n);
        if (c == null || depth > 16) return false;
        if (c.superName != null && under(c.superName, top, depth + 1)) return true;
        for (String i : c.interfaces) if (under(i, top, depth + 1)) return true;
        return false;
    }

    static MethodNode method(ClassNode c, String name, String desc) {
        if (c != null) for (MethodNode m : c.methods) if (m.name.equals(name) && m.desc.equals(desc)) return m;
        return null;
    }

    static String decl(Jar d, String owner, String name, String desc, int depth) {
        ClassNode c = d.skel(owner);
        if (c == null || depth > 16) return null;
        if (method(c, name, desc) != null) return owner;
        if (c.superName != null) { String r = decl(d, c.superName, name, desc, depth + 1); if (r != null) return r; }
        for (String i : c.interfaces) { String r = decl(d, i, name, desc, depth + 1); if (r != null) return r; }
        return null;
    }
    static boolean under(Jar d, String n, String top, int depth) {
        if (n.equals(top)) return true;
        ClassNode c = d.skel(n);
        if (c == null || depth > 16) return false;
        if (c.superName != null && under(d, c.superName, top, depth + 1)) return true;
        for (String i : c.interfaces) if (under(d, i, top, depth + 1)) return true;
        return false;
    }

    static final class Add {
        final String cls, name;
        final MethodNode m;
        final int ver;
        final Map<String, String> ren = new HashMap<>();
        final Set<String> gone = new HashSet<>();
        Add(String cls, MethodNode m, String name, int ver) { this.cls = cls; this.m = m; this.name = name; this.ver = ver; }
    }

    final class Plan {
        final Jar lib;
        Map<String, Add> adds = new LinkedHashMap<>();
        String why;
        Plan(Jar lib) { this.lib = lib; }

        boolean no(String s) { if (why == null) why = s; return false; }

        boolean want(Jar d, String owner, String name, String desc) {
            Map<String, Add> t = new LinkedHashMap<>(adds);
            if (!close(d, owner, name, desc, 0, t)) return false;
            adds = t;
            return true;
        }

        boolean close(Jar d, String owner, String name, String desc, int depth, Map<String, Add> t) {
            if (depth > DEEP || t.size() >= MAX || name.startsWith("<")) return no("too much hangs on " + name);
            String dc = decl(d, owner, name, desc, 0);
            if (dc == null) return no(name + " isn't in it");
            String key = dc + " " + name + desc;
            if (t.containsKey(key)) return true;
            ClassNode mine = lib.skel(dc), theirs = d.full(dc);

            if (mine == null || theirs == null || ((mine.access ^ theirs.access) & Opcodes.ACC_INTERFACE) != 0 || !under(owner, dc, 0) || method(mine, name, desc) != null) return no(dc + " isn't what it was");
            MethodNode m = method(theirs, name, desc);
            if ((m.access & Opcodes.ACC_NATIVE) != 0) return no(name + " is native");
            Add a = new Add(dc, m, name, theirs.version);
            t.put(key, a);
            if (m.instructions.size() > 0) return refs(d, a, depth, t);

            for (String n : d.names) {
                if (n.equals(dc)) continue;
                MethodNode im = method(d.skel(n), name, desc);
                if (im == null || (im.access & Opcodes.ACC_ABSTRACT) != 0 || !under(d, n, dc, 0)) continue;
                ClassNode xm = lib.skel(n);
                if (xm == null) return false;
                String k2 = n + " " + name + desc;
                if (method(xm, name, desc) != null || t.containsKey(k2)) continue;
                if (t.size() >= MAX) return false;
                ClassNode xf = d.full(n);
                Add b = new Add(n, method(xf, name, desc), name, xf.version);
                t.put(k2, b);
                if (!refs(d, b, depth + 1, t)) return false;
            }
            return true;
        }

        boolean refs(Jar d, Add a, int depth, Map<String, Add> t) {
            MethodNode m = a.m;
            if (!types(d, Type.getMethodType(m.desc))) return false;
            for (TryCatchBlockNode c : m.tryCatchBlocks) if (c.type != null && !type(d, c.type)) return false;
            for (AbstractInsnNode x : m.instructions) {
                if (x instanceof MethodInsnNode) {
                    MethodInsnNode y = (MethodInsnNode) x;
                    if (!call(d, a, y.owner, y.name, y.desc, y.getOpcode() == Opcodes.INVOKESTATIC, depth, t)) return false;
                } else if (x instanceof FieldInsnNode) {
                    FieldInsnNode y = (FieldInsnNode) x;
                    if (!type(d, y.owner)) return false;
                    if (!d.names.contains(y.owner)) continue;
                    FieldNode of = null;
                    for (FieldNode f : d.skel(y.owner).fields) if (f.name.equals(y.name) && f.desc.equals(y.desc)) of = f;

                    if (of != null && (of.access & Opcodes.ACC_SYNTHETIC) != 0) return no(a.name + " needs " + y.owner + "." + y.name);
                    Object[] h = find(y.owner, y.name, y.desc, true, 0);
                    boolean st = y.getOpcode() == Opcodes.GETSTATIC || y.getOpcode() == Opcodes.PUTSTATIC;

                    ClassNode lc = lib.skel(y.owner);
                    boolean left = lc != null;
                    if (left) for (FieldNode f : lc.fields) if (f.name.equals(y.name)) left = false;
                    int konst = Opcodes.ACC_STATIC | Opcodes.ACC_FINAL;
                    if (left && of != null && (of.access & konst) == konst && of.desc.equals("L" + y.owner + ";") && y.getOpcode() == Opcodes.GETSTATIC && compared(y)) { a.gone.add(y.owner + "." + y.name); continue; }
                    if (h == null || h == GONE || !fits(h, st, a.cls)) return no(a.name + " needs the field " + y.owner + "." + y.name + (h == null ? ", can't tell if it's there" : ""));
                } else if (x instanceof TypeInsnNode) {
                    if (!type(d, ((TypeInsnNode) x).desc)) return false;
                } else if (x instanceof MultiANewArrayInsnNode) {
                    if (!types(d, Type.getType(((MultiANewArrayInsnNode) x).desc))) return false;
                } else if (x instanceof LdcInsnNode) {
                    Object c = ((LdcInsnNode) x).cst;
                    if (c instanceof Type) { if (!types(d, (Type) c)) return false; }
                    else if (!(c instanceof Number) && !(c instanceof String)) return false;
                } else if (x instanceof InvokeDynamicInsnNode) {
                    InvokeDynamicInsnNode y = (InvokeDynamicInsnNode) x;
                    if (!types(d, Type.getMethodType(y.desc))) return false;
                    for (Object o : y.bsmArgs) {
                        if (o instanceof Handle) {
                            Handle h = (Handle) o;
                            if (!h.getDesc().startsWith("(")) return false;
                            if (!call(d, a, h.getOwner(), h.getName(), h.getDesc(), h.getTag() == Opcodes.H_INVOKESTATIC, depth, t)) return false;
                        } else if (o instanceof Type) { if (!types(d, (Type) o)) return false; }
                    }
                } else if (x instanceof FrameNode) {
                    FrameNode y = (FrameNode) x;
                    for (List<Object> l : java.util.Arrays.asList(y.local, y.stack)) if (l != null) for (Object o : l) if (o instanceof String && !type(d, (String) o)) return false;
                }
            }
            return true;
        }

        boolean compared(AbstractInsnNode x) {
            for (x = x.getNext(); x != null && x.getOpcode() < 0; ) x = x.getNext();
            return x != null && (x.getOpcode() == Opcodes.IF_ACMPEQ || x.getOpcode() == Opcodes.IF_ACMPNE);
        }

        boolean fits(Object[] h, boolean st, String from) {
            int acc = (Integer) h[0];
            return ((acc & Opcodes.ACC_STATIC) != 0) == st && ((acc & Opcodes.ACC_PRIVATE) == 0 || h[1].equals(from));
        }

        boolean call(Jar d, Add a, String owner, String name, String desc, boolean st, int depth, Map<String, Add> t) {
            if (owner.startsWith("[")) return true;
            if (!d.names.contains(owner)) return true;
            if (!lib.names.contains(owner)) return no(a.name + " needs the class " + owner);
            MethodNode own = method(d.skel(owner), name, desc);

            if (own != null && !name.startsWith("<") && ((own.access & Opcodes.ACC_SYNTHETIC) != 0 || name.startsWith("lambda$"))) {
                if (!owner.equals(a.cls)) return no(a.name + " needs " + owner + "." + name);
                String nn = name + "$lent", key = owner + " " + nn + desc;
                if (method(lib.skel(owner), nn, desc) != null) return false;
                a.ren.put(name + desc, nn);
                if (t.containsKey(key)) return true;
                if (t.size() >= MAX || depth >= DEEP) return false;
                ClassNode of = d.full(owner);
                Add b = new Add(owner, method(of, name, desc), nn, of.version);
                t.put(key, b);
                return refs(d, b, depth + 1, t);
            }
            Object[] h = find(owner, name, desc, false, 0);
            if (h == null) return no(a.name + " needs " + owner + "." + name + ", can't tell if it's there");
            if (h != GONE) return fits(h, st, a.cls) || no(a.name + " needs " + owner + "." + name + ", not the same any more");

            String dc = decl(d, owner, name, desc, 0);
            if (dc != null && t.containsKey(dc + " " + name + desc)) return true;
            return close(d, owner, name, desc, depth + 1, t);
        }

        boolean types(Jar d, Type t) {
            if (t.getSort() == Type.METHOD) {
                for (Type x : t.getArgumentTypes()) if (!types(d, x)) return false;
                return types(d, t.getReturnType());
            }
            if (t.getSort() == Type.ARRAY) t = t.getElementType();
            return t.getSort() != Type.OBJECT || type(d, t.getInternalName());
        }

        boolean type(Jar d, String n) {
            if (n.startsWith("[")) return types(d, Type.getType(n));
            if (!d.names.contains(n)) return true;

            ClassNode c = d.skel(n);
            if (c == null || (c.access & Opcodes.ACC_SYNTHETIC) != 0 || n.matches(".*\\$\\d.*")) return no("needs the class " + n);
            return lib.names.contains(n) || no("needs the class " + n);
        }

        List<String> apply() throws IOException {
            List<String> said = new ArrayList<>();
            Map<String, List<Add>> by = new LinkedHashMap<>();
            for (Add a : adds.values()) by.computeIfAbsent(a.cls, k -> new ArrayList<>()).add(a);
            Map<String, byte[]> changed = new HashMap<>();
            for (Map.Entry<String, List<Add>> e : by.entrySet()) {
                ClassNode c = new ClassNode();
                new ClassReader(lib.raw(e.getKey())).accept(c, 0);
                for (Add a : e.getValue()) {
                    MethodNode n = new MethodNode(Opcodes.ASM9, a.m.access, a.name, a.m.desc, a.m.signature, a.m.exceptions == null ? null : a.m.exceptions.toArray(new String[0]));
                    a.m.accept(n);
                    boolean grew = false;
                    for (AbstractInsnNode x : n.instructions.toArray()) {
                        if (x instanceof FieldInsnNode && x.getOpcode() == Opcodes.GETSTATIC && a.gone.contains(((FieldInsnNode) x).owner + "." + ((FieldInsnNode) x).name)) {

                            InsnList il = new InsnList();
                            il.add(new TypeInsnNode(Opcodes.NEW, "java/lang/Object"));
                            il.add(new InsnNode(Opcodes.DUP));
                            il.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false));
                            n.instructions.insertBefore(x, il);
                            n.instructions.remove(x);
                            grew = true;
                        } else if (x instanceof MethodInsnNode) {
                            MethodInsnNode y = (MethodInsnNode) x;
                            String r = y.owner.equals(a.cls) ? a.ren.get(y.name + y.desc) : null;
                            if (r != null) y.name = r;
                        } else if (x instanceof InvokeDynamicInsnNode) {
                            Object[] b = ((InvokeDynamicInsnNode) x).bsmArgs;
                            for (int i = 0; i < b.length; i++) if (b[i] instanceof Handle) {
                                Handle h = (Handle) b[i];
                                String r = h.getOwner().equals(a.cls) ? a.ren.get(h.getName() + h.getDesc()) : null;
                                if (r != null) b[i] = new Handle(h.getTag(), h.getOwner(), r, h.getDesc(), h.isInterface());
                            }
                        }
                    }
                    if (grew) n.maxStack++;
                    if (n.instructions.size() > 0) try { new Analyzer<>(new BasicVerifier()).analyze(c.name, n); }
                    catch (AnalyzerException | RuntimeException bad) { throw new IOException(a.cls + "." + a.name + " doesn't check out: " + bad.getMessage()); }
                    c.methods.add(n);
                    if ((a.ver & 0xffff) > (c.version & 0xffff)) c.version = a.ver;
                    if (!a.name.endsWith("$lent")) said.add(a.cls.substring(a.cls.lastIndexOf('/') + 1) + "." + a.name);
                }
                ClassWriter w = new ClassWriter(0);
                c.accept(w);
                changed.put(e.getKey() + ".class", w.toByteArray());
            }
            if (changed.isEmpty()) return said;
            File to = new File(lib.f.getPath() + ".lend");
            try (ZipOutputStream o = new ZipOutputStream(Files.newOutputStream(to.toPath()))) {
                for (Enumeration<? extends ZipEntry> en = lib.z.entries(); en.hasMoreElements(); ) {
                    ZipEntry e = en.nextElement(), n = new ZipEntry(e.getName());
                    byte[] b = changed.get(e.getName());

                    if (b == null && e.getMethod() == ZipEntry.STORED) { n.setMethod(ZipEntry.STORED); n.setSize(e.getSize()); n.setCompressedSize(e.getSize()); n.setCrc(e.getCrc()); }
                    o.putNextEntry(n);
                    if (b != null) o.write(b);
                    else if (!e.isDirectory()) try (InputStream in = lib.z.getInputStream(e)) { in.transferTo(o); }
                    o.closeEntry();
                }
            } catch (IOException | RuntimeException bad) { to.delete(); throw bad; }
            lib.close();
            try { Files.move(to.toPath(), lib.f.toPath(), StandardCopyOption.REPLACE_EXISTING); }
            finally { to.delete(); lib.again(); }
            return said;
        }
    }

    void scan(int a, Map<Integer, List<String[]>> asks, Set<String> seen) {
        Jar j = parts.get(a);
        for (String cn : j.names) {
            try {
                new ClassReader(j.raw(cn)).accept(new ClassVisitor(Opcodes.ASM9) {
                    @Override public MethodVisitor visitMethod(int acc, String name, String desc, String sig, String[] ex) {
                        return new MethodVisitor(Opcodes.ASM9) {
                            @Override public void visitMethodInsn(int op, String owner, String n, String d, boolean itf) {
                                Integer b = home.get(owner);
                                if (b == null || b == a || n.startsWith("<") || !seen.add(owner + " " + n + d)) return;
                                if (find(owner, n, d, false, 0) == GONE) asks.computeIfAbsent(b, k -> new ArrayList<>()).add(new String[] { owner, n, d });
                            }
                        };
                    }
                }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            } catch (IOException | RuntimeException ignored) { }
        }
    }

    public static int run(List<File> files, List<File> game_jars, BiFunction<Integer, List<String[]>, List<Supplier<File>>> donors, Consumer<String> log) throws IOException {
        Lend l = new Lend();
        int lent = 0;
        try {
            for (File f : game_jars) try { l.game.add(new ZipFile(f)); } catch (IOException ignored) { }
            for (File f : files) {
                Jar j = new Jar(f);
                for (String n : j.names) l.home.putIfAbsent(n, l.parts.size());
                l.parts.add(j);
            }
            Map<Integer, List<String[]>> asks = new LinkedHashMap<>();
            Set<String> seen = new HashSet<>();
            for (int a = 0; a < l.parts.size(); a++) l.scan(a, asks, seen);
            for (Map.Entry<Integer, List<String[]>> e : asks.entrySet()) {
                Jar lib = l.parts.get(e.getKey());
                String who = lib.f.getName().replace(".part", "");
                List<Supplier<File>> ds = donors.apply(e.getKey(), e.getValue());
                boolean done = false;
                List<String> why = new ArrayList<>();
                if (ds != null) for (Supplier<File> sp : ds) {
                    File df = sp.get();
                    if (df == null) continue;
                    String from = df.getName().replace(".lend.part", "");
                    try (Jar d = new Jar(df)) {
                        Plan p = l.new Plan(lib);
                        int got = 0;
                        for (String[] k : e.getValue()) if (p.want(d, k[0], k[1], k[2])) got++;
                        if (got == 0) { why.add(from + ": " + p.why); continue; }
                        List<String> said = p.apply();
                        lent += said.size();
                        log.accept(who + ": another mod here asks it for what this version dropped. Lent from its older " + from + ": " + String.join(", ", said));
                        done = true;
                    } catch (IOException | RuntimeException bad) { log.accept(who + ": nothing lent from " + from + " (" + bad.getMessage() + ")"); }
                    break;
                }
                if (!done) for (String[] k : e.getValue()) log.accept(who + ": another mod asks " + k[0].substring(k[0].lastIndexOf('/') + 1) + " for " + k[1] + ", which this version hasn't got, and no older one could lend it (" + (why.isEmpty() ? "none found" : String.join("; ", why)) + ")");
            }
        } finally {
            for (Jar j : l.parts) j.close();
            for (ZipFile z : l.game) try { z.close(); } catch (IOException ignored) { }
        }
        return lent;
    }

    public static void pack(List<File> parts, List<File> origs, List<File> game, File cache, Consumer<String> log) {
        List<File> made = new ArrayList<>();
        File dir = null;
        try {
            File tmp = dir = Files.createTempDirectory("ohlend").toFile();
            run(parts, game, (b, asks) -> {
                List<Supplier<File>> got = new ArrayList<>();
                for (File d : Donor.find(origs.get(b), cache, asks, log)) got.add(() -> {
                    File t = new File(tmp, d.getName() + ".lend.part");
                    made.add(t);
                    try { Live.mod(d, t, game, s -> { }); return t; }
                    catch (IOException | RuntimeException | LinkageError bad) { log.accept("an older " + d.getName() + " couldn't be read for lending: " + bad); return null; }
                });
                return got;
            }, log);
        } catch (Throwable t) {
            log.accept("older library versions couldn't be looked at: " + t);
        } finally {
            for (File f : made) f.delete();
            if (dir != null) dir.delete();
        }
    }
}
