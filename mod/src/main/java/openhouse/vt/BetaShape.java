package openhouse.vt;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.IincInsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.BasicInterpreter;
import org.objectweb.asm.tree.analysis.BasicValue;
import org.objectweb.asm.tree.analysis.Frame;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class BetaShape {
    public static final class Stmt {
        public final int at, end;
        public final List<String> words = new ArrayList<>();
        public int key;
        Stmt(int at, int end) { this.at = at; this.end = end; }
        @Override public String toString() { return words.toString(); }
    }

    public static List<Stmt> of(ClassNode c, MethodNode m) {
        AbstractInsnNode[] l = m.instructions.toArray();
        if (l.length == 0) return null;
        int[] deep = depth(c, m, l.length);
        if (deep == null) return null;
        List<Stmt> r = new ArrayList<>();
        int from = -1;
        for (int i = 0; i <= l.length; i++) {
            if (i < l.length && (l[i].getOpcode() < 0 || deep[i] > 0)) continue;
            boolean dead = i < l.length && deep[i] < 0;
            if (from >= 0) {
                int to = i;
                while (to > from && l[to - 1].getOpcode() < 0) to--;
                r.add(words(c, l, from, to));
            }
            from = dead ? -1 : i;
        }
        return r;
    }

    static int[] depth(ClassNode c, MethodNode m, int n) {
        int[] d = new int[n];
        Arrays.fill(d, -1);
        try {
            Frame<BasicValue>[] f = new Analyzer<>(new BasicInterpreter()).analyze(c.name, m);
            for (int i = 0; i < n; i++) if (f[i] != null) d[i] = f[i].getStackSize();
        } catch (AnalyzerException e) { return null; }
        return d;
    }

    static Stmt words(ClassNode c, AbstractInsnNode[] l, int from, int to) {
        Stmt s = new Stmt(from, to);
        List<String> w = s.words;
        for (int i = from; i < to; i++) {
            int op = l[i].getOpcode();
            if (op < 0 || op == Opcodes.NOP || op == Opcodes.GOTO || op == Opcodes.DUP || op == Opcodes.CHECKCAST) continue;
            if (l[i] instanceof FieldInsnNode) { FieldInsnNode f = (FieldInsnNode) l[i]; w.add((op == Opcodes.GETFIELD || op == Opcodes.GETSTATIC ? "F " : "P ") + f.owner + "." + f.name); }
            else if (l[i] instanceof MethodInsnNode) { MethodInsnNode f = (MethodInsnNode) l[i]; w.add((op == Opcodes.INVOKESPECIAL && !f.name.equals("<init>") && !f.owner.equals(c.name) ? "U " : "M ") + f.owner + "." + f.name + f.desc); }
            else if (l[i] instanceof LdcInsnNode) { Object o = ((LdcInsnNode) l[i]).cst; w.add(o instanceof Number ? "C " + ((Number) o).doubleValue() : o instanceof Type ? "T " + ((Type) o).getInternalName() : "\"" + o); }
            else if (l[i] instanceof IntInsnNode && op != Opcodes.NEWARRAY) w.add("C " + (double) ((IntInsnNode) l[i]).operand);
            else if (l[i] instanceof TypeInsnNode) w.add((op == Opcodes.NEW ? "N " : op == Opcodes.INSTANCEOF ? "I " : "[ ") + ((TypeInsnNode) l[i]).desc);
            else if (l[i] instanceof IincInsnNode) { int n = ((IincInsnNode) l[i]).incr; w.add("L"); w.add("C " + (double) Math.abs(n)); w.add(n < 0 ? "-" : "+"); w.add("S"); }
            else if (op >= Opcodes.ICONST_M1 && op <= Opcodes.ICONST_5) w.add("C " + (double) (op - Opcodes.ICONST_0));
            else if (op == Opcodes.LCONST_0 || op == Opcodes.LCONST_1) w.add("C " + (double) (op - Opcodes.LCONST_0));
            else if (op >= Opcodes.FCONST_0 && op <= Opcodes.FCONST_2) w.add("C " + (double) (op - Opcodes.FCONST_0));
            else if (op == Opcodes.DCONST_0 || op == Opcodes.DCONST_1) w.add("C " + (double) (op - Opcodes.DCONST_0));
            else if (op == Opcodes.ACONST_NULL) w.add("null");

            else if (op >= Opcodes.ILOAD && op <= Opcodes.ALOAD) { if (op != Opcodes.ALOAD) w.add("L"); }
            else if (op >= Opcodes.ISTORE && op <= Opcodes.ASTORE) w.add("S");
            else if (op >= Opcodes.IADD && op <= Opcodes.LXOR) w.add(MATH[op < Opcodes.ISHL ? (op - Opcodes.IADD) / 4 : 6 + (op - Opcodes.ISHL) / 2]);
            else if (op >= Opcodes.I2L && op <= Opcodes.I2S) { if (op == Opcodes.F2I || op == Opcodes.D2I || op >= Opcodes.I2B) w.add("int"); }
            else if (op == Opcodes.LCMP || op >= Opcodes.FCMPL && op <= Opcodes.DCMPG) w.add("cmp");
            else if (op == Opcodes.IFNULL || op == Opcodes.IFNONNULL) w.add("?null");
            else if (op == Opcodes.IFEQ || op == Opcodes.IFNE) w.add("?0");
            else if (op >= Opcodes.IFLT && op <= Opcodes.IFLE) w.add(op == Opcodes.IFLT || op == Opcodes.IFGE ? "?<" : "?>");
            else if (op >= Opcodes.IF_ICMPEQ && op <= Opcodes.IF_ICMPNE || op == Opcodes.IF_ACMPEQ || op == Opcodes.IF_ACMPNE) w.add("?=");
            else if (op >= Opcodes.IF_ICMPLT && op <= Opcodes.IF_ICMPLE) w.add(op == Opcodes.IF_ICMPLT || op == Opcodes.IF_ICMPGE ? "?i<" : "?i>");
            else if (op >= Opcodes.IRETURN && op <= Opcodes.RETURN) w.add("ret");
            else if (op >= Opcodes.IALOAD && op <= Opcodes.SALOAD) w.add("a[");
            else if (op >= Opcodes.IASTORE && op <= Opcodes.SASTORE) w.add("a[=");
            else w.add("o" + op);
        }
        return s;
    }
    static final String[] MATH = { "+", "-", "*", "/", "%", "neg", "<<", ">>", ">>>", "&", "|", "^" };

    public static int[] lcs(int[] a, int[] b) {
        int n = a.length, m = b.length;
        int[][] d = new int[n + 1][m + 1];
        for (int i = n - 1; i >= 0; i--) for (int j = m - 1; j >= 0; j--) d[i][j] = a[i] == b[j] ? d[i + 1][j + 1] + 1 : Math.max(d[i + 1][j], d[i][j + 1]);
        int[] r = new int[m];
        Arrays.fill(r, -1);
        for (int i = 0, j = 0; i < n && j < m; ) { if (a[i] == b[j]) r[j++] = i++; else if (d[i + 1][j] >= d[i][j + 1]) i++; else j++; }
        return r;
    }

    static int key(Stmt s) {
        if (s.key != 0) return s.key;
        StringBuilder b = new StringBuilder();
        for (String w : s.words) b.append(plain(w)).append('\n');
        int h = 0x811c9dc5;
        for (int i = 0; i < b.length(); i++) h = (h ^ b.charAt(i)) * 0x01000193;
        return s.key = h == 0 ? 1 : h;
    }
    static String plain(String w) {
        if (w.length() < 3 || "FPMU".indexOf(w.charAt(0)) < 0 || w.charAt(1) != ' ') return w;
        int dot = w.indexOf('.');
        String o = w.substring(2, dot), r = w.substring(dot + 1);
        int p = r.indexOf('(');
        String k = p < 0 ? " " + r : " " + r.substring(0, p) + " " + r.substring(p);
        for (String u = o; u != null; u = BetaIn.P_SUPER.get(u)) if ((p < 0 ? BetaIn.F_ALL : BetaIn.M_ALL).contains(u + k)) return w.substring(0, 2) + u + "." + r;
        return w;
    }
}
