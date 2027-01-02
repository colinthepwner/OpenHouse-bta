package openhouse.vt;

import org.objectweb.asm.Label;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.IincInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.LineNumberNode;
import org.objectweb.asm.tree.LookupSwitchInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TableSwitchInsnNode;
import org.objectweb.asm.tree.TryCatchBlockNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.BasicInterpreter;
import org.objectweb.asm.tree.analysis.BasicValue;
import org.objectweb.asm.tree.analysis.Frame;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

final class BetaJarCode {
    final BetaJar j; final BetaIn b; final ClassNode c; final MethodNode n; final BetaJar.V v; final String heir, nice;
    final boolean stat, ctor;
    List<BetaShape.Stmt> ns, hs;
    AbstractInsnNode[] ni, hi;
    MethodNode h;
    int[] p, owner;
    boolean[] kept;
    BetaJar.Wrap wrap;

    BetaJarCode(BetaJar j, ClassNode c, MethodNode n, BetaJar.V v, String heir) {
        this.j = j; b = j.b; this.c = c; this.n = n; this.v = v; this.heir = heir;
        stat = (n.access & Opcodes.ACC_STATIC) != 0; ctor = n.name.equals("<init>");
        nice = BetaJar.mcp(c.name) + "." + BetaIn.M.getOrDefault(c.name + " " + n.name + " " + n.desc, n.name);
    }

    static final class Unit { int a, b; int[] hunk; Unit next; String at, name; int over = -1; boolean inside; final List<Integer> outs = new ArrayList<>(); }

    static boolean dull(BetaShape.Stmt s) {
        for (String w : s.words) if (!w.equals("ret") && !w.equals("C 0.0") && !w.equals("C 1.0")) return false;
        return true;
    }
    static final Set<Integer> DULL = new HashSet<>();
    static {
        for (String[] w : new String[][] { {}, { "ret" }, { "C 0.0" }, { "C 1.0" }, { "C 0.0", "ret" }, { "C 1.0", "ret" } }) { BetaShape.Stmt s = new BetaShape.Stmt(0, 0); s.words.addAll(Arrays.asList(w)); DULL.add(BetaShape.key(s)); }
    }
    static final int EMPTY = BetaShape.key(new BetaShape.Stmt(0, 0));

    void line_up(int[] nk) {

        int[] fv = new int[v.key.length], fn = new int[nk.length]; int cv = 0, cn = 0;
        for (int i = 0; i < v.key.length; i++) if (v.key[i] != EMPTY) fv[cv++] = i;
        for (int i = 0; i < nk.length; i++) if (nk[i] != EMPTY) fn[cn++] = i;
        int[] a = new int[cv], z = new int[cn];
        for (int i = 0; i < cv; i++) a[i] = v.key[fv[i]];
        for (int i = 0; i < cn; i++) z[i] = nk[fn[i]];
        int[] q = BetaShape.lcs(a, z);
        p = new int[nk.length]; Arrays.fill(p, -1);
        for (int i = 0; i < cn; i++) if (q[i] >= 0) p[fn[i]] = fv[q[i]];
        for (int i = 0; i < nk.length; i++) if (nk[i] == EMPTY) { int s = i == 0 ? 0 : p[i - 1] >= 0 ? p[i - 1] + 1 : -1; if (s >= 0 && s < v.key.length && v.key[s] == EMPTY) p[i] = s; }
        kept = new boolean[v.key.length];
        for (int x : p) if (x >= 0) kept[x] = true;
        for (int i = 0; i < kept.length; i++) if (v.key[i] == EMPTY) kept[i] = true;

        Set<Integer> more = new HashSet<>(), less = new HashSet<>();
        for (int k = 0; k < v.more.size(); k++) {
            boolean all = !v.more.get(k).isEmpty();
            for (int x : v.more.get(k)) { boolean f = false; for (int y : nk) f |= y == x; all &= f; }
            if (all) { more.addAll(v.more.get(k)); less.addAll(v.less.get(k)); }
        }
        more.removeAll(DULL);
        for (int i = 0; i < nk.length; i++) if (p[i] == -1 && more.contains(nk[i])) p[i] = -2;
        for (int i = 0; i < kept.length; i++) if (less.contains(v.key[i])) kept[i] = true;

        for (int i = 0; i < nk.length; i++) if (p[i] == -1 && !DULL.contains(nk[i])) {
            int near = 0;
            for (int k = i; k >= 0; k--) if (p[k] >= 0) { near = p[k]; break; }
            for (int k = Math.max(0, near - 8); k < Math.min(kept.length, near + 9); k++) if (!kept[k] && v.key[k] == nk[i]) { kept[k] = true; p[i] = -2; break; }
        }
    }

    void go() {
        ns = BetaShape.of(c, n);
        if (ns == null) return;
        int[] nk = new int[ns.size()];
        for (int i = 0; i < nk.length; i++) nk[i] = BetaShape.key(ns.get(i));
        if (Arrays.equals(nk, v.key)) return;
        line_up(nk);
        ni = n.instructions.toArray();
        owner = new int[ni.length]; Arrays.fill(owner, -1);
        for (int i = 0; i < ns.size(); i++) for (int k = ns.get(i).at; k < ns.get(i).end; k++) owner[k] = i;
        ClassNode hc = v.cls == null ? null : BetaJar.code(v.cls);
        if (hc != null) for (MethodNode x : hc.methods) if (x.name.equals(v.name) && x.desc.equals(v.desc)) h = x;
        hs = h == null ? null : BetaShape.of(hc, h);

        List<int[]> hunks = new ArrayList<>();
        for (int i = 0, k = 0; i <= ns.size(); ) {
            int a = i; boolean real = false;
            while (i < ns.size() && p[i] == -1) { real |= !dull(ns.get(i)); i++; }

            if (i < ns.size() && p[i] == -2) { if (real) hunks.add(new int[]{ a, i, k, k, 1 }); i++; continue; }
            int to = i == ns.size() ? kept.length : p[i];
            boolean cut = false;
            for (int q = k; q < to; q++) cut |= !kept[q];
            if (real || cut && cuts(k, to)) hunks.add(new int[]{ a, i, k, to, real ? 1 : 0 });
            if (i == ns.size()) break;
            k = to + 1; i++;
        }
        if (hunks.isEmpty()) return;
        j.want += hunks.size();
        String no = v.name == null ? "bta has no method like it" : hs == null || hs.size() != v.n ? "this bta's isn't the one it was lined up with" : null;
        if (v.name == null && (j.ours(c, n, heir, nice) || j.drops(c, n, heir))) { j.done += hunks.size(); return; }
        if (no == null && !v.cls.equals(heir)) {

            if (!stat && !ctor && (v.key.length <= 6 || hunks.get(0)[2] == 0 && hunks.get(0)[3] == v.key.length) && BetaIn.sub(heir, v.cls)) { if (j.override(c, j.mirror.get(c.name), n, heir, c.name)) { j.want--; j.done += hunks.size() - 1; } else j.want += -1; return; }
            no = "it's " + BetaJar.simple(v.cls) + "'s there, for more than this one";
        }
        if (no != null) { for (int[] x : hunks) j.fail(say(x), no); return; }
        hi = h.instructions.toArray();
        wrap = j.new Wrap(c, heir, stat, v.desc, n.desc);
        List<Unit> all = split(hunks);
        Map<int[], List<Unit>> by = new java.util.LinkedHashMap<>();
        for (Unit u : all) by.computeIfAbsent(u.hunk, x -> new ArrayList<>()).add(u);
        if (ctor) {

            for (int[] x : hunks) { String bad = null; for (Unit u : by.getOrDefault(x, new ArrayList<>())) if ((bad = place(u, all)) != null) break; if (bad != null) j.fail(say(x), bad); else put(by.getOrDefault(x, new ArrayList<>()), all, x); }
            return;
        }
        int[] was = { j.edits.size(), j.done, j.want };
        java.util.Set<String> aims = new HashSet<>(j.targets);
        ClassNode mi = j.mirror.get(c.name), side = j.hooks(mi);
        int[] had = { mi.methods.size(), side.methods.size(), side.fields.size() };
        lost = new ArrayList<>();
        for (int[] x : hunks) {
            List<Unit> l = by.getOrDefault(x, new ArrayList<>());
            String bad = null;
            if (x[4] == 0) bad = skip(x);
            else for (Unit u : l) if ((bad = place(u, all)) != null) break;
            if (bad != null) { for (Unit u : l) u.at = null; lost.add(new String[]{ say(x), bad }); x[4] = -1; }
        }
        for (int[] x : hunks) if (x[4] == 1) put(by.getOrDefault(x, new ArrayList<>()), all, x); else if (x[4] == 0) j.done++;
        List<String[]> out = lost;
        lost = null;
        if (out.isEmpty()) return;
        if (!stat && same_job()) {
            List<String> e = new ArrayList<>(j.edits).subList(0, was[0]);
            int done = j.done;
            List<String> keep = new ArrayList<>(j.edits);
            List<MethodNode> m0 = new ArrayList<>(mi.methods), m1 = new ArrayList<>(side.methods);
            List<org.objectweb.asm.tree.FieldNode> f1 = new ArrayList<>(side.fields);
            j.edits.retainAll(new HashSet<>(e));
            cut(mi.methods, had[0]); if (side != mi) cut(side.methods, had[1]); cut(side.fields, had[2]);
            j.done = was[1]; j.want = was[2] - 1;
            if (j.override(c, mi, n, heir, c.name)) { j.done += hunks.size() - 1; return; }
            j.edits.clear(); j.edits.addAll(keep); j.targets.addAll(aims);
            mi.methods.clear(); mi.methods.addAll(m0); if (side != mi) { side.methods.clear(); side.methods.addAll(m1); } side.fields.clear(); side.fields.addAll(f1);
            j.done = done; j.want = was[2];
        }
        for (String[] f : out) j.fail(f[0], f[1]);
    }
    List<String[]> lost;
    static void cut(List<?> l, int n) { while (l.size() > n) l.remove(l.size() - 1); }

    boolean same_job() {
        Set<Integer> known = new HashSet<>();
        for (int q : v.at) known.add(q);
        int n = 0;
        for (int i = 0; i < hs.size(); i++) if (!known.contains(i)) for (String w : hs.get(i).words) if (w.startsWith("M ") || w.startsWith("P ") || w.startsWith("U ")) return false;
        for (int q : v.at) if (q >= 0) n++;
        return n > 1;
    }
    void put(List<Unit> l, List<Unit> all, int[] x) {
        int from = j.edits.size();
        List<String> made = new ArrayList<>();
        String bad = null;
        for (Unit u : l) { try { bad = hook(u, all, made); } catch (AnalyzerException e) { bad = "its code doesn't add up (" + e.getMessage() + ")"; } if (bad != null) break; }
        if (bad != null) { if (lost != null) lost.add(new String[]{ say(x), bad }); else j.fail(say(x), bad); return; }
        j.targets.add(heir);
        j.edits.addAll(made);
        j.done++;
    }

    boolean cuts(int from, int to) {
        if (hs == null || hs.size() != v.n) return false;
        for (int i = from; i < to; i++) if (!kept[i] && v.at[i] >= 0) for (String w : hs.get(v.at[i]).words) if (w.startsWith("M ") || w.startsWith("P ") || w.startsWith("U ")) return true;
        return false;
    }
    String say(int[] x) {
        StringBuilder s = new StringBuilder(nice);
        if (x[0] == x[1] || x[4] == 0) return s + " (something taken out)";
        int k = 0;
        for (int i = x[0]; i < x[1]; i++) for (String w : ns.get(i).words) if (w.startsWith("M ") && k++ < 2) {
            int q = w.indexOf('('), d = w.lastIndexOf('.', q < 0 ? w.length() : q);
            String o = w.substring(2, d), m = w.substring(d + 1, q < 0 ? w.length() : q);
            s.append(k == 1 ? " (" : ", ").append(BetaJar.simple(BetaJar.mcp(o))).append('.').append(q < 0 ? m : BetaIn.M.getOrDefault(o + " " + m + " " + w.substring(q), m));
        }
        return k == 0 ? s.toString() : s + ")";
    }

    List<Unit> split(List<int[]> hunks) {
        int[] start = new int[ns.size() + 1];
        int[] in = new int[ns.size()]; Arrays.fill(in, -1);
        for (int k = 0; k < hunks.size(); k++) { int[] x = hunks.get(k); if (x[1] > x[0]) start[x[0]] = 1; for (int i = x[0]; i < x[1]; i++) in[i] = k; }
        for (boolean more = true; more; ) {
            more = false;
            for (int i = 0; i < ni.length; i++) for (LabelNode l : jumps(ni[i])) {
                int t = stmt_at(l);
                if (t < 0 || t >= ns.size() || in[t] < 0 || start[t] == 1 || owner[i] < 0) continue;
                int a = t; while (start[a] == 0) a--;
                int z = t; while (z < ns.size() && in[z] == in[t] && (z == t || start[z] == 0)) z++;
                if (owner[i] < a || owner[i] >= z) { start[t] = 1; more = true; }
            }
        }
        List<Unit> r = new ArrayList<>();
        for (int[] x : hunks) for (int i = x[0]; i < x[1]; ) {
            Unit u = new Unit(); u.a = i; u.hunk = x; u.inside = i != x[0];
            for (i++; i < x[1] && start[i] == 0; i++) { }
            u.b = i; u.name = "u" + hunks.indexOf(x) + "_" + (seq++);
            if (u.inside) r.get(r.size() - 1).next = u;
            r.add(u);
        }
        return r;
    }
    int seq;
    static List<LabelNode> jumps(AbstractInsnNode i) {
        List<LabelNode> r = new ArrayList<>();
        if (i instanceof JumpInsnNode) r.add(((JumpInsnNode) i).label);
        else if (i instanceof TableSwitchInsnNode) { r.addAll(((TableSwitchInsnNode) i).labels); r.add(((TableSwitchInsnNode) i).dflt); }
        else if (i instanceof LookupSwitchInsnNode) { r.addAll(((LookupSwitchInsnNode) i).labels); r.add(((LookupSwitchInsnNode) i).dflt); }
        return r;
    }

    int stmt_at(LabelNode l) {
        for (int i = n.instructions.indexOf(l); i < ni.length; i++) if (ni[i].getOpcode() >= 0) return owner[i];
        return ns.size();
    }
    boolean jumped(int s, int a, int z) {
        for (int i = 0; i < ni.length; i++) if (owner[i] >= 0 && (owner[i] < a || owner[i] >= z)) for (LabelNode l : jumps(ni[i])) if (stmt_at(l) == s) return true;
        return false;
    }

    int h_of(int vi) { return vi >= 0 && vi < v.at.length ? v.at[vi] : -1; }
    boolean ends(int s) { int op = hi[hs.get(s).end - 1].getOpcode(); return op == Opcodes.GOTO || op == Opcodes.ATHROW || op >= Opcodes.IRETURN && op <= Opcodes.RETURN; }

    int[] gone(int[] x) {
        int lo = Integer.MAX_VALUE, hi_ = -1, n = 0; boolean lost = false;
        for (int i = x[2]; i < x[3]; i++) if (!kept[i]) { int q = v.at[i]; if (q < 0) lost |= !DULL.contains(v.key[i]); else { lo = Math.min(lo, q); hi_ = Math.max(hi_, q); n++; } }
        if (n == 0) return lost ? new int[]{ -1 } : null;
        int more = 0;
        for (int q = lo; q <= hi_; q++) {
            int mine = -1;
            for (int i = 0; i < v.at.length; i++) if (v.at[i] == q) mine = i;
            if (mine >= 0 && kept[mine] && !DULL.contains(v.key[mine])) return new int[]{ -1 };
            if (mine < 0 && !dull(hs.get(q))) more++;
        }
        if (more > n + 1) return new int[]{ -1 };

        for (int i = 0; i < hi.length; i++) for (LabelNode l : jumps(hi[i])) {
            int t = h.instructions.indexOf(l), s = -1;
            while (t < hi.length && hi[t].getOpcode() < 0) t++;
            for (int q = 0; q < hs.size(); q++) if (t >= hs.get(q).at && t < hs.get(q).end) s = q;
            if (s > lo && s <= hi_ && (i < hs.get(lo).at || i >= hs.get(hi_).end)) return new int[]{ -1 };
        }
        return new int[]{ lo, hi_ };
    }
    String skip(int[] x) {
        int[] g = gone(x);
        if (g == null) return null;
        if (g[0] < 0) return "what it takes out isn't in one piece in bta's";
        j.edit(heir, "G", v.name, v.desc, "" + v.n, "B" + g[0], "-", "a" + g[1]);
        return null;
    }
    String place(Unit u, List<Unit> all) {
        int[] x = u.hunk;

        if (!ctor && u.a == 0 && u.b == ns.size()) { u.at = "H"; return null; }
        int[] g = ctor ? null : gone(x);
        if (g != null && g[0] < 0) return "bta's has nothing like what it replaces";
        if (g != null) { u.at = "B" + g[0]; u.over = g[1]; return null; }
        int before = x[2] - 1, after = x[3], ha = h_of(before), hb = h_of(after);
        if (ha >= 0 && ends(ha)) ha = -1;
        boolean join = u.inside || x[0] < ns.size() && jumped(u.a, u.a, u.b);
        if (!ctor && x[2] == 0 && x[0] == 0 && !u.inside) { u.at = "H"; return null; }
        if (!join && ha >= 0) { u.at = "A" + ha; return null; }
        if (hb >= 0) { u.at = "B" + hb; return null; }
        if (ha >= 0) { u.at = "A" + ha; return null; }
        if (ctor) { u.at = before < 1 || x[2] < v.key.length / 2 ? "S" : "T"; return null; }

        boolean out = u.b < ns.size() && jumped_out(u);

        boolean always = ifs(ni, ns.get(u.a).at, ns.get(u.b - 1).end, n) == 0;
        for (boolean any : always ? new boolean[]{ false, true } : new boolean[]{ true }) for (int d = 1; d <= (out ? 4 : v.key.length); d++) {
            if (d == 5 && x[2] <= 2) { u.at = "H"; return null; }
            int y = h_of(before - d), z = h_of(after + d);
            if (y >= 0 && !ends(y) && !join && (any || ifs(hi, hs.get(y).end, hs.get(y).end, h) == 0)) { u.at = "A" + y; return null; }
            if (z >= 0 && (any || ifs(hi, hs.get(z).at, real(hi, hs.get(z).at) + 1, h) == 0)) { u.at = "B" + z; return null; }
        }
        if (x[2] <= 2) { u.at = "H"; return null; }
        if (after >= v.key.length - 1 && Type.getReturnType(n.desc).getSort() == Type.VOID) { u.at = "T"; return null; }
        return "the spot it sits at isn't in bta's";
    }
    static int real(AbstractInsnNode[] c, int i) { while (i < c.length - 1 && c[i].getOpcode() < 0) i++; return i; }

    static int ifs(AbstractInsnNode[] c, int from, int to, MethodNode m) {
        int k = 0;
        for (int i = 0; i < from; i++) for (LabelNode l : jumps(c[i])) if (m.instructions.indexOf(l) >= to) k++;
        return k;
    }
    boolean jumped_out(Unit u) {
        for (int i = ns.get(u.a).at; i < ns.get(u.b - 1).end; i++) for (LabelNode l : jumps(ni[i])) { int t = stmt_at(l); if (t < u.a || t > u.b) return true; }
        return false;
    }

    String spot(int s, List<Unit> all) {
        for (Unit u : all) if (u.a == s) return u.at == null ? null : u.name;
        for (int k = s; k < Math.min(ns.size(), s + 4); k++) if (p[k] >= 0) { int q = v.at[p[k]]; if (q >= 0) return "b" + q; if (k > s && !dull(ns.get(k))) break; }
        return null;
    }

    static class Types extends BasicInterpreter {
        final java.util.function.BiPredicate<String, String> sub;
        Types(java.util.function.BiPredicate<String, String> sub) { super(Opcodes.ASM9); this.sub = sub; }
        @Override public BasicValue newValue(Type t) { return t != null && t.getSort() >= Type.ARRAY && t.getSort() <= Type.OBJECT ? new BasicValue(t) : super.newValue(t); }
        @Override public BasicValue binaryOperation(AbstractInsnNode i, BasicValue a, BasicValue z) throws AnalyzerException {
            if (i.getOpcode() == Opcodes.AALOAD) { Type t = a.getType(); return newValue(t != null && t.getSort() == Type.ARRAY ? Type.getType(t.getDescriptor().substring(1)) : Type.getObjectType(BetaJar.OBJ)); }
            return super.binaryOperation(i, a, z);
        }
        @Override public BasicValue merge(BasicValue a, BasicValue z) {
            if (a.equals(z)) return a;
            if (!a.isReference() || !z.isReference()) return BasicValue.UNINITIALIZED_VALUE;
            String x = a.getType().getInternalName(), y = z.getType().getInternalName();
            if (x.equals("null")) return z;
            if (y.equals("null")) return a;
            if (sub.test(x, y)) return z;
            return sub.test(y, x) ? a : newValue(Type.getObjectType(BetaJar.OBJ));
        }
    }
    boolean beta_sub(String a, String z) {
        for (String k = a; k != null; k = b.has(k) ? b.sup(b.node(k)) : BetaIn.P_SUPER.get(k)) if (k.equals(z)) return true;
        return z.equals(BetaJar.OBJ);
    }
    private Frame<BasicValue>[] nf, hf;
    private BitSet[] live;
    void flow() throws AnalyzerException {
        if (nf != null) return;
        nf = new Analyzer<>(new Types(this::beta_sub)).analyze(c.name, n);
        hf = new Analyzer<>(new Types(BetaIn::sub)).analyze(v.cls, h);
        live = new BitSet[ni.length + 1];
        for (int i = 0; i <= ni.length; i++) live[i] = new BitSet();
        for (boolean more = true; more; ) {
            more = false;
            for (int i = ni.length - 1; i >= 0; i--) {
                BitSet r = new BitSet();
                int op = ni[i].getOpcode();
                if (op != Opcodes.GOTO && op != Opcodes.ATHROW && op != Opcodes.TABLESWITCH && op != Opcodes.LOOKUPSWITCH && !(op >= Opcodes.IRETURN && op <= Opcodes.RETURN)) r.or(live[i + 1]);
                for (LabelNode l : jumps(ni[i])) r.or(live[n.instructions.indexOf(l)]);
                for (TryCatchBlockNode t : n.tryCatchBlocks) if (i >= n.instructions.indexOf(t.start) && i < n.instructions.indexOf(t.end)) r.or(live[n.instructions.indexOf(t.handler)]);
                if (ni[i] instanceof VarInsnNode) { if (op >= Opcodes.ISTORE && op <= Opcodes.ASTORE) r.clear(((VarInsnNode) ni[i]).var); else r.set(((VarInsnNode) ni[i]).var); }
                else if (ni[i] instanceof IincInsnNode) r.set(((IincInsnNode) ni[i]).var);
                if (!r.equals(live[i])) { live[i] = r; more = true; }
            }
        }
    }

    static int[] vars(AbstractInsnNode[] l, BetaShape.Stmt s, boolean stat, boolean stores) {
        List<Integer> r = new ArrayList<>();
        for (int i = s.at; i < s.end; i++) {
            int op = l[i].getOpcode();
            if (l[i] instanceof IincInsnNode) { if (!stores) { r.add(0); r.add(((IincInsnNode) l[i]).var); } r.add(5); r.add(((IincInsnNode) l[i]).var); }
            else if (l[i] instanceof VarInsnNode && (stat || ((VarInsnNode) l[i]).var != 0)) {
                boolean st = op >= Opcodes.ISTORE;
                if (!stores || st) { r.add(st ? op - Opcodes.ISTORE + 5 : op - Opcodes.ILOAD); r.add(((VarInsnNode) l[i]).var); }
            }
        }
        int[] a = new int[r.size()];
        for (int i = 0; i < a.length; i++) a[i] = r.get(i);
        return a;
    }

    int slot(int var, int at) {
        boolean mod = false;
        for (int s = at - 1; s >= 0; s--) {
            int r = pair(var, s);
            if (r >= 0) return r;
            if (p[s] < 0) { int[] q = vars(ni, ns.get(s), stat, true); for (int k = 1; k < q.length; k += 2) mod |= q[k] == var; if (mod) return -1; }
        }
        for (int s = at; s < ns.size(); s++) { int r = pair(var, s); if (r >= 0) return r; }

        for (int s = 0; s < ns.size(); s++) if (p[s] >= 0) { int[] q = vars(ni, ns.get(s), stat, true); for (int k = 1; k < q.length; k += 2) if (q[k] == var) return -2; }
        return -1;
    }
    int pair(int var, int s) {
        if (p[s] < 0 || v.at[p[s]] < 0) return -1;
        for (boolean st : new boolean[] { false, true }) {
            int[] a = vars(ni, ns.get(s), stat, st), z = vars(hi, hs.get(v.at[p[s]]), stat, st);
            if (a.length != z.length) continue;
            boolean same = true;
            for (int k = 0; k < a.length; k += 2) same &= a[k] == z[k];
            if (same) for (int k = 1; k < a.length; k += 2) if (a[k] == var) return z[k];
        }
        return -1;
    }

    java.util.SortedSet<Integer> again(int var, int at, int args) {
        int s = -1;
        for (int i = 0; i < ns.size(); i++) { int[] q = vars(ni, ns.get(i), stat, true); for (int k = 1; k < q.length; k += 2) if (q[k] == var) { if (i >= at) continue; if (s >= 0) return null; s = i; } }
        if (s < 0) return null;
        java.util.SortedSet<Integer> r = new TreeSet<>();
        for (int i = ns.get(s).at; i < ns.get(s).end; i++) {
            AbstractInsnNode q = ni[i];
            int op = q.getOpcode();
            if (!jumps(q).isEmpty() || q instanceof IincInsnNode || op == Opcodes.PUTFIELD || op == Opcodes.PUTSTATIC || op >= Opcodes.IASTORE && op <= Opcodes.SASTORE) return null;
            if (q instanceof MethodInsnNode && !asks((MethodInsnNode) q)) return null;
            if (q instanceof VarInsnNode && op <= Opcodes.ALOAD && ((VarInsnNode) q).var >= args) { java.util.SortedSet<Integer> m = again(((VarInsnNode) q).var, s, args); if (m == null) return null; r.addAll(m); }
        }
        r.add(s);
        return r;
    }
    static boolean asks(MethodInsnNode q) {
        if (q.name.equals("<init>")) return true;
        for (String k = q.owner; k != null; k = BetaIn.P_SUPER.get(k)) { String n = BetaIn.M.get(k + " " + q.name + " " + q.desc); if (n != null) return n.matches("(get|is|floor|sqrt|sin|cos|abs|has|can).*") && !n.startsWith("getNext"); }
        return q.owner.startsWith("java/") && !q.name.startsWith("next") && !q.desc.endsWith("V");
    }

    static char kind(Type t) { return t.getSort() >= Type.ARRAY ? 'A' : BetaJar.ints(t) ? 'I' : t.getDescriptor().charAt(0); }
    static Type kind(char k) { return k == 'A' ? Type.getObjectType(BetaJar.OBJ) : Type.getType("" + k); }

    String hook(Unit u, List<Unit> all, List<String> made) throws AnalyzerException {
        flow();
        int from = ns.get(u.a).at, to = ns.get(u.b - 1).end;

        if (from == to - 1 && ni[from].getOpcode() == Opcodes.GOTO) {
            int t = stmt_at(((JumpInsnNode) ni[from]).label);
            String w = t == u.b ? null : spot(t, all);
            if (t == u.b) return null;
            if (w == null) return "it goes on at a spot that isn't in bta's";
            made.add(String.join("\t", "G", heir, v.name, v.desc, "" + v.n, u.at, u.name, w));
            return null;
        }
        int args = wrap.stat ? 0 : 1;
        for (Type t : wrap.bt) args += t.getSize();

        BitSet reads = new BitSet(), writes = new BitSet();
        Map<Integer, Integer> exits = new TreeMap<>();
        boolean falls = true;
        int fresh = 0;
        for (int i = from; i < to; i++) {
            int op = ni[i].getOpcode();
            if (ni[i] instanceof VarInsnNode) { if (op <= Opcodes.ALOAD) reads.set(((VarInsnNode) ni[i]).var); else if (op <= Opcodes.ASTORE) writes.set(((VarInsnNode) ni[i]).var); }
            if (ni[i] instanceof IincInsnNode) { reads.set(((IincInsnNode) ni[i]).var); writes.set(((IincInsnNode) ni[i]).var); }
            for (LabelNode l : jumps(ni[i])) { int t = stmt_at(l); if (t >= u.a && t < u.b) continue; Frame<BasicValue> f = nf[n.instructions.indexOf(l)]; if (f != null && f.getStackSize() > 0) return "it stops halfway an expression"; if (t != u.b) exits.putIfAbsent(t, exits.size() + 2); }
            if (op == Opcodes.NEW) fresh++;
            if (op == Opcodes.INVOKESPECIAL && ctor && ((MethodInsnNode) ni[i]).name.equals("<init>") && (--fresh < 0 || b_super((MethodInsnNode) ni[i], i))) return "it changes what the parent gets made with";
        }

        if (held(u.a)) return "it starts halfway an expression";
        int last = ni[to - 1].getOpcode();
        falls = last != Opcodes.GOTO && last != Opcodes.ATHROW && last != Opcodes.TABLESWITCH && last != Opcodes.LOOKUPSWITCH && !(last >= Opcodes.IRETURN && last <= Opcodes.RETURN);
        BitSet after = new BitSet();
        if (falls || jumped_from(u, u.b)) after.or(live[Math.min(ni.length, u.b < ns.size() ? ns.get(u.b).at : ni.length)]);
        if ((falls || jumped_from(u, u.b)) && held(u.b)) return "it stops halfway an expression";
        for (int e : exits.keySet()) if (held(e)) return "it stops halfway an expression";
        StringBuilder ex = new StringBuilder();
        for (Map.Entry<Integer, Integer> e : exits.entrySet()) {
            String w = e.getKey() >= ns.size() ? null : spot(e.getKey(), all);
            if (w == null) return "it goes on at a spot that isn't in bta's";
            ex.append(ex.length() == 0 ? "" : " ").append(e.getValue()).append('=').append(w);
            after.or(live[ns.get(e.getKey()).at]);
        }
        BitSet ins = (BitSet) live[from].clone();
        ins.and(reads);
        String bad = wrap.missing(ins);
        if (bad != null) return bad;

        BitSet outs = (BitSet) writes.clone();
        outs.and(after);
        ins.clear(0, args);
        BitSet extra = (BitSet) ins.clone();
        for (int k = outs.nextSetBit(0); k >= 0; k = outs.nextSetBit(k + 1)) if (k >= args) extra.set(k);
        int h_at = hook_at(u);
        java.util.SortedSet<Integer> redo = new TreeSet<>();
        Map<Integer, String> where = new HashMap<>(), lands = new HashMap<>(); Map<Integer, Type> type = new HashMap<>();
        for (int k = extra.nextSetBit(0); k >= 0; k = extra.nextSetBit(k + 1)) {
            Type t = type_of(k, from, to, u);
            if (t == null) return "one of its locals makes no sense";
            type.put(k, t);
            int s = slot(k, u.a);
            if (u.over >= 0 && outs.get(k) && !ins.get(k) && (s == -1 || s >= 0 && unset(s, h_at)) && instead(k, t, u, outs, args) >= 0) {
                s = instead(k, t, u, outs, args);
                where.put(k, "n" + j.b.id.hashCode() % 1000 + "_" + k + kind(t)); lands.put(k, kind(t) + "" + s);
                if (kind(t) == 'A') h_type.put(u.name + " " + k, hf[hs.get(u.over).end].getLocal(s).getType());
                continue;
            }
            String lost = s == -2 ? "it uses a local bta's hasn't got" : s == -1 ? null : misfit(s, h_at, t, ins.get(k), outs.get(k));
            if (lost != null) {
                java.util.SortedSet<Integer> m = ins.get(k) ? again(k, u.a, args) : null;
                if (m == null && (ins.get(k) || s == -2 && !lone(k))) return lost;
                if (m != null) redo.addAll(m);
                where.put(k, m == null ? "n" + j.b.id.hashCode() % 1000 + "_" + k + kind(t) : "");
                continue;
            }
            if (s == -1) { where.put(k, "n" + j.b.id.hashCode() % 1000 + "_" + k + kind(t)); continue; }
            BasicValue ht = hf[h_at].getLocal(s);
            if (ht.getType() == null) { where.put(k, "n" + j.b.id.hashCode() % 1000 + "_" + k + kind(t)); continue; }
            where.put(k, kind(t) + "" + s);
            if (kind(t) == 'A') h_type.put(u.name + " " + k, ht.getType());
        }
        for (int k = outs.nextSetBit(0); k >= 0 && k < args; k = outs.nextSetBit(k + 1)) {
            int q = -1;
            for (int i = 0; i < wrap.bt.length; i++) if (wrap.bslot[i] == k) q = i;
            if (q < 0 || wrap.from[q] < 0 || wrap.part[q] >= 0 || !j.gives(wrap.bt[q], wrap.ht[wrap.from[q]])) return "it changes an argument bta's keeps another way";
            where.put(k, kind(wrap.ht[wrap.from[q]]) + "" + wrap.hslot[wrap.from[q]]); type.put(k, wrap.bt[q]);
            if (kind(wrap.bt[q]) == 'A') h_type.put(u.name + " " + k, wrap.ht[wrap.from[q]]);
        }
        if (!stat && wrap.self == null) for (int i = from; i < to; i++) if (ni[i].getOpcode() == Opcodes.ALOAD && ((VarInsnNode) ni[i]).var == 0) return "bta's " + BetaJar.simple(heir) + " can't be passed for the mod's";

        for (int s : redo) {
            int[] q = vars(ni, ns.get(s), stat, false);
            BitSet r = new BitSet();
            for (int k = 1; k < q.length; k += 2) if (q[k - 1] < 5) r.set(q[k]);
            if (!stat) r.set(0);
            if ((bad = wrap.missing(r)) != null) return bad;
            for (int k = r.nextSetBit(args); k >= 0; k = r.nextSetBit(k + 1)) where.put(k, "");
        }
        for (Map.Entry<Integer, String> e : where.entrySet()) if (e.getValue().isEmpty()) { extra.clear(e.getKey()); outs.clear(e.getKey()); }
        Type nr = Type.getReturnType(n.desc), hr = Type.getReturnType(v.desc);
        boolean rets = false;
        for (int i = from; i < to; i++) rets |= ni[i].getOpcode() >= Opcodes.IRETURN && ni[i].getOpcode() <= Opcodes.RETURN;
        if (rets && !j.gives(nr, hr)) return "bta's gives back something else";
        boolean bag = outs.cardinality() > 0 || rets && nr.getSort() != Type.VOID;

        String name = "h" + j.edits.size() + "_" + made.size() + "$" + (ctor ? "init" : n.name);
        StringBuilder d = new StringBuilder("(");
        if (!stat) d.append("L").append(c.name).append(";");
        for (Type t : wrap.bt) d.append(t.getDescriptor());
        StringBuilder more = new StringBuilder(), hmore = new StringBuilder(), take = new StringBuilder();
        Map<Integer, Integer> to_slot = new HashMap<>();
        for (int k = 0; k < args; k++) to_slot.put(k, k);
        int next = args;
        List<Integer> xs = new ArrayList<>();
        for (int k = extra.nextSetBit(0); k >= 0; k = extra.nextSetBit(k + 1)) {
            Type t = type.get(k);
            xs.add(k); to_slot.put(k, next); next += t.getSize();
            more.append(t.getDescriptor()); hmore.append(kind(kind(t)).getDescriptor()); take.append(take.length() == 0 ? "" : " ").append(where.get(k));
        }
        int bag_at = next;
        if (bag) { next++; more.append("[Ljava/lang/Object;"); hmore.append("[Ljava/lang/Object;"); }
        MethodNode body = new MethodNode(Opcodes.ASM9, Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, name + "$b", d + more.toString() + ")I", null, null);
        InsnList l = body.instructions;
        Map<LabelNode, LabelNode> lm = new HashMap<>();
        Map<Integer, LabelNode> out = new TreeMap<>();
        for (AbstractInsnNode i : ni) if (i instanceof LabelNode) {
            int t = n.instructions.indexOf(i), s = stmt_at((LabelNode) i);
            boolean mine = t >= from && t < to || s >= u.a && s < u.b && t >= (from == 0 ? 0 : back(from));
            lm.put((LabelNode) i, mine ? new LabelNode(new Label()) : out.computeIfAbsent(s == u.b ? 0 : exits.getOrDefault(s, -9), x -> new LabelNode(new Label())));
        }
        List<Integer> os = new ArrayList<>();
        for (int k = outs.nextSetBit(0); k >= 0; k = outs.nextSetBit(k + 1)) os.add(k);
        List<Integer> code = new ArrayList<>();
        for (int s : redo) for (int i = ns.get(s).at; i < ns.get(s).end; i++) if (ni[i].getOpcode() >= 0) code.add(i);
        for (int i = back(from); i < to; i++) code.add(i);
        for (int i : code) {
            AbstractInsnNode q = ni[i];
            if (q instanceof FrameNode || q instanceof LineNumberNode) continue;
            int op = q.getOpcode();
            if (op >= Opcodes.IRETURN && op <= Opcodes.RETURN) {
                if (nr.getSort() != Type.VOID) {
                    Type k = hr.getSort() >= Type.ARRAY ? nr : hr;
                    j.give(l, nr, hr);
                    BetaJar.box(l, k);
                    l.add(new VarInsnNode(Opcodes.ALOAD, bag_at)); l.add(new InsnNode(Opcodes.SWAP)); l.add(new InsnNode(Opcodes.ICONST_0)); l.add(new InsnNode(Opcodes.SWAP)); l.add(new InsnNode(Opcodes.AASTORE));
                }
                l.add(new InsnNode(Opcodes.ICONST_1)); l.add(new InsnNode(Opcodes.IRETURN));
                continue;
            }
            AbstractInsnNode z = q.clone(lm);
            if (z instanceof VarInsnNode) { VarInsnNode y = (VarInsnNode) z; Integer s = to_slot.get(y.var); if (s == null) { s = next; to_slot.put(y.var, s); next += 2; } y.var = s; }
            else if (z instanceof IincInsnNode) { IincInsnNode y = (IincInsnNode) z; Integer s = to_slot.get(y.var); if (s == null) { s = next; to_slot.put(y.var, s); next += 2; } y.var = s; }
            l.add(z);
        }
        if (falls) l.add(new JumpInsnNode(Opcodes.GOTO, out.computeIfAbsent(0, x -> new LabelNode(new Label()))));
        for (Map.Entry<Integer, LabelNode> e : out.entrySet()) {
            if (e.getKey() < 0) continue;
            l.add(e.getValue());
            for (int k = 0; k < os.size(); k++) {
                Type t = type.get(os.get(k));
                l.add(new VarInsnNode(Opcodes.ALOAD, bag_at)); l.add(new IntInsnNode(Opcodes.BIPUSH, k + 1));
                l.add(new VarInsnNode(t.getOpcode(Opcodes.ILOAD), to_slot.get(os.get(k)))); Type ht = h_type.get(u.name + " " + os.get(k)); if (ht != null) j.give(l, t, ht); BetaJar.box(l, t); l.add(new InsnNode(Opcodes.AASTORE));
            }
            l.add(new IntInsnNode(Opcodes.BIPUSH, e.getKey())); l.add(new InsnNode(Opcodes.IRETURN));
        }
        for (TryCatchBlockNode t : n.tryCatchBlocks) {
            int a = n.instructions.indexOf(t.start), z = n.instructions.indexOf(t.end), y = n.instructions.indexOf(t.handler);
            if (z <= from || a >= to || a <= from && z >= to && (y < from || y >= to)) continue;
            if (a < back(from) || z > to + 3 || y < from || y >= to) return "its try/catch goes around bta's code";
            body.tryCatchBlocks.add(new TryCatchBlockNode(lm.get(t.start), lm.get(t.end), lm.get(t.handler), t.type));
        }
        LabelNode end = new LabelNode(new Label()); l.add(end);
        for (TryCatchBlockNode t : body.tryCatchBlocks) if (l.indexOf(t.end) < 0) t.end = end;
        j.clean(c, l, null);
        body.maxStack = n.maxStack + 8; body.maxLocals = next + 2;
        ClassNode mi = j.mirror.get(c.name), m = j.hooks(mi);
        mi.methods.add(body);

        MethodNode w = BetaJar.stat(name, BetaJar.bta_mc(wrap.desc(hmore.toString(), Type.INT_TYPE)));
        InsnList wl = w.instructions;
        String off = "off" + m.fields.size();
        m.fields.add(new org.objectweb.asm.tree.FieldNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, off, "Z", null, null));
        LabelNode s = new LabelNode(new Label()), e = new LabelNode(new Label()), k = new LabelNode(new Label()), no = new LabelNode(new Label());
        wl.add(new org.objectweb.asm.tree.FieldInsnNode(Opcodes.GETSTATIC, m.name, off, "Z"));
        wl.add(new JumpInsnNode(Opcodes.IFEQ, s)); wl.add(new InsnNode(Opcodes.ICONST_M1)); wl.add(new InsnNode(Opcodes.IRETURN));
        wl.add(s);

        LabelNode live = new LabelNode(new Label());
        wl.add(new org.objectweb.asm.tree.FieldInsnNode(Opcodes.GETSTATIC, BetaJar.RUN, "gone_any", "Z")); wl.add(new JumpInsnNode(Opcodes.IFEQ, live));
        wl.add(new LdcInsnNode(b.id)); wl.add(new MethodInsnNode(Opcodes.INVOKESTATIC, BetaJar.RUN, "gone", "(Ljava/lang/String;)Z", false)); wl.add(new JumpInsnNode(Opcodes.IFEQ, live));
        wl.add(new InsnNode(Opcodes.ICONST_M1)); wl.add(new InsnNode(Opcodes.IRETURN));
        wl.add(live);

        if (xs.isEmpty() && !bag && !rets && ex.length() == 0 && (BetaIn.sub(heir, "net/minecraft/core/block/BlockLogic") || BetaIn.sub(heir, "net/minecraft/core/item/Item"))) {
            LabelNode up = new LabelNode(new Label());
            wl.add(new org.objectweb.asm.tree.FieldInsnNode(Opcodes.GETSTATIC, BetaJar.RUN, "up", "Z")); wl.add(new JumpInsnNode(Opcodes.IFNE, up));
            wl.add(new LdcInsnNode(Type.getObjectType(m.name))); wl.add(new LdcInsnNode(name));
            wl.add(new IntInsnNode(Opcodes.BIPUSH, wrap.ht.length + 1)); wl.add(new TypeInsnNode(Opcodes.ANEWARRAY, "java/lang/Object"));
            wl.add(new InsnNode(Opcodes.DUP)); wl.add(new InsnNode(Opcodes.ICONST_0)); wl.add(new VarInsnNode(Opcodes.ALOAD, 0)); wl.add(new InsnNode(Opcodes.AASTORE));
            for (int q = 0; q < wrap.ht.length; q++) {
                wl.add(new InsnNode(Opcodes.DUP)); wl.add(new IntInsnNode(Opcodes.BIPUSH, q + 1));
                wl.add(new VarInsnNode(wrap.ht[q].getOpcode(Opcodes.ILOAD), wrap.hslot[q])); BetaJar.box(wl, wrap.ht[q]); wl.add(new InsnNode(Opcodes.AASTORE));
            }
            wl.add(new MethodInsnNode(Opcodes.INVOKESTATIC, BetaJar.RUN, "later", "(Ljava/lang/Class;Ljava/lang/String;[Ljava/lang/Object;)V", false));
            wl.add(new InsnNode(Opcodes.ICONST_0)); wl.add(new InsnNode(Opcodes.IRETURN));
            wl.add(up);
        } else if (m != mi) {
            wl.add(new org.objectweb.asm.tree.FieldInsnNode(Opcodes.GETSTATIC, BetaJar.RUN, "up", "Z")); wl.add(new JumpInsnNode(Opcodes.IFEQ, no));
        }
        wrap.load(wl);
        int at = wrap.size();
        for (int q : xs) {
            Type t = type.get(q);
            wl.add(new VarInsnNode(kind(kind(t)).getOpcode(Opcodes.ILOAD), at)); at += t.getSize();
            if (kind(t) == 'A') { Type ht = h_type.get(u.name + " " + q); String way = ht == null ? "cast" : j.way(ht, t); if (way == null || way.isEmpty()) way = "cast"; if (way.indexOf('(') > 0) wl.add(new TypeInsnNode(Opcodes.CHECKCAST, ht.getInternalName().equals(BetaJar.MC) ? BetaJar.MC_BTA : ht.getInternalName())); BetaJar.cross(wl, way, kind('A'), t); }
        }
        if (bag) wl.add(new VarInsnNode(Opcodes.ALOAD, at));
        wl.add(new MethodInsnNode(Opcodes.INVOKESTATIC, mi.name, body.name, body.desc, false));
        wl.add(e);
        wl.add(new InsnNode(Opcodes.IRETURN));
        wl.add(k);
        wl.add(new LdcInsnNode(b.id + ": " + say(u.hunk)));
        wl.add(new MethodInsnNode(Opcodes.INVOKESTATIC, BetaJar.RUN, "oops", "(Ljava/lang/Throwable;Ljava/lang/String;)Z", false));
        wl.add(new org.objectweb.asm.tree.FieldInsnNode(Opcodes.PUTSTATIC, m.name, off, "Z"));
        wl.add(no);
        wl.add(new InsnNode(Opcodes.ICONST_M1)); wl.add(new InsnNode(Opcodes.IRETURN));
        w.tryCatchBlocks.add(new TryCatchBlockNode(s, e, k, "java/lang/Throwable"));
        m.methods.add(w);

        StringBuilder give = new StringBuilder();
        for (int q : os) { Type t = type.get(q); give.append(give.length() == 0 ? "" : " ").append(lands.getOrDefault(q, where.get(q))); if (kind(t) == 'A') { Type ht = h_type.get(u.name + " " + q); give.append(':').append(ht != null && BetaJar.pair(Type.getType(b.map_desc(t.getDescriptor())).getInternalName(), ht.getInternalName()) ? ht.getInternalName() : Type.getType(b.map_desc(t.getDescriptor())).getInternalName()); } }
        String back = !rets ? "-" : nr.getSort() == Type.VOID ? "V" : kind(hr) == 'A' ? "A:" + hr.getInternalName() : "" + kind(hr);
        made.add(String.join("\t", "C", heir, v.name, v.desc, "" + v.n, u.at, u.name, b.cls(m.name), name, wrap.desc(hmore.toString(), Type.INT_TYPE), take.length() == 0 ? "-" : take.toString(),
            bag ? give.length() == 0 ? "." : give.toString() : "-", ex.length() == 0 ? "-" : ex.toString(), back, u.over < 0 ? "-" : u.next != null ? u.next.name : "" + u.over));
        return null;
    }

    boolean unset(int s, int at) { Frame<BasicValue> f = at < hf.length ? hf[at] : null; return f == null || s >= f.getLocals() || f.getLocal(s).getType() == null; }
    int instead(int var, Type t, Unit u, BitSet outs, int args) {
        int a = hs.get(Integer.parseInt(u.at.substring(1))).at, z = hs.get(u.over).end, s = -1;
        for (int i = a; i < z; i++) if (hi[i] instanceof VarInsnNode && hi[i].getOpcode() == t.getOpcode(Opcodes.ISTORE)) { int q = ((VarInsnNode) hi[i]).var; if (s >= 0 && s != q) return -1; s = q; }
        if (s < 0) return -1;
        boolean read = false;
        for (int i = 0; i < hi.length; i++) read |= (i < a || i >= z) && (hi[i] instanceof VarInsnNode && hi[i].getOpcode() == t.getOpcode(Opcodes.ILOAD) && ((VarInsnNode) hi[i]).var == s || hi[i] instanceof IincInsnNode && ((IincInsnNode) hi[i]).var == s);
        if (!read) return -1;
        for (int k = outs.nextSetBit(args); k >= 0; k = outs.nextSetBit(k + 1)) if (k != var) { Type o = type_of(k, ns.get(u.a).at, ns.get(u.b - 1).end, u); if (o != null && kind(o) == kind(t)) return -1; }
        Frame<BasicValue> f = z < hf.length ? hf[z] : null;
        BasicValue v = f == null || s >= f.getLocals() ? null : f.getLocal(s);
        return v == null || v.getType() == null || kind(v.getType()) != kind(t) || kind(t) == 'A' && !j.gives(t, v.getType()) ? -1 : s;
    }

    String misfit(int s, int h_at, Type t, boolean in, boolean out) {
        Frame<BasicValue> f = h_at < hf.length ? hf[h_at] : null;
        BasicValue ht = f == null || s >= f.getLocals() ? null : f.getLocal(s);
        if (f == null || s >= f.getLocals()) return "a local it uses isn't set yet in bta's";
        if (ht == null || ht == BasicValue.UNINITIALIZED_VALUE || ht.getType() == null) return in ? "a local it uses isn't set yet in bta's" : null;
        if (kind(ht.getType()) != kind(t)) return "a local it uses is something else in bta's";

        if (out) for (AbstractInsnNode q : hi) if (q instanceof IincInsnNode && ((IincInsnNode) q).var == s) return "it sets what one of bta's loops counts with";
        if (kind(t) == 'A' && !ht.getType().getInternalName().equals("null") && (in && j.way(ht.getType(), t) == null || out && !j.gives(t, ht.getType()))) return "a local it uses (" + BetaJar.mcp(t.getInternalName()) + ") is something else in bta's (" + BetaJar.simple(ht.getType().getInternalName()) + ")";
        return null;
    }

    boolean lone(int var) {
        for (int s = 0; s < ns.size(); s++) if (p[s] >= 0 && v.at[p[s]] >= 0) { int[] q = vars(ni, ns.get(s), stat, false); for (int k = 1; k < q.length; k += 2) if (q[k] == var && q[k - 1] < 5) return false; }
        return true;
    }
    final Map<String, Type> h_type = new HashMap<>();
    boolean held(int s) { Frame<BasicValue> f = s < ns.size() ? nf[ns.get(s).at] : null; return f != null && f.getStackSize() > 0; }

    int back(int i) { while (i > 0 && ni[i - 1].getOpcode() < 0) i--; return i; }
    boolean jumped_from(Unit u, int t) {
        for (int i = ns.get(u.a).at; i < ns.get(u.b - 1).end; i++) for (LabelNode l : jumps(ni[i])) if (stmt_at(l) == t) return true;
        return false;
    }
    boolean b_super(MethodInsnNode q, int at) { return ns.get(owner[at]).words.size() > 0 && (q.owner.equals(BetaIn.P_SUPER.get(c.name)) || q.owner.equals(c.name)) && owner[at] == 0; }

    int hook_at(Unit u) {
        char k = u.at.charAt(0);
        int s = u.at.length() > 1 ? Integer.parseInt(u.at.substring(1)) : 0;
        if (k == 'H') return 0;
        if (k == 'A') return Math.min(hi.length - 1, hs.get(s).end);
        if (k == 'B') return hs.get(s).at;
        if (k == 'S') { for (int i = 0; i < hi.length; i++) if (hi[i].getOpcode() == Opcodes.INVOKESPECIAL && ((MethodInsnNode) hi[i]).name.equals("<init>") && hf[i] != null && hf[i].getStackSize() > 0) return Math.min(hi.length - 1, i + 1); return 0; }
        for (int i = hi.length - 1; i > 0; i--) if (hi[i].getOpcode() == Opcodes.RETURN) return i;
        return hi.length - 1;
    }
    Type type_of(int var, int from, int to, Unit u) {
        Frame<BasicValue> f = nf[from];
        BasicValue x = f == null || var >= f.getLocals() ? null : f.getLocal(var);
        if (live[from].get(var) && x != null && x.getType() != null && !x.getType().getInternalName().equals("null")) return x.getType();

        for (int i = to - 1; i >= from; i--) if (ni[i] instanceof VarInsnNode && ni[i].getOpcode() >= Opcodes.ISTORE && ((VarInsnNode) ni[i]).var == var && nf[i] != null) {
            Type t = nf[i].getStack(nf[i].getStackSize() - 1).getType();
            if (t != null && t.getSort() >= Type.ARRAY && t.getInternalName().equals("null")) continue;
            return t;
        }
        return x == null || x.getType() == null ? null : x.getType().getInternalName().equals("null") ? Type.getObjectType(BetaJar.OBJ) : x.getType();
    }
}
