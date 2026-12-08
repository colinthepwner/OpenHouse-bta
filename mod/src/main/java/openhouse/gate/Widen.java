package openhouse.gate;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

final class Widen {
    private Widen() { }

    private static Map<String, List<String[]>> lines;

    static synchronized Map<String, List<String[]>> lines() {
        if (lines != null) return lines;
        lines = new HashMap<>();
        try (InputStream in = Widen.class.getResourceAsStream("/openhouse-aw/" + Gate.copy() + ".txt")) {
            if (in == null) return lines;
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String l; (l = r.readLine()) != null; ) {
                String[] t = l.trim().split(" ");
                if (t.length >= 3) lines.computeIfAbsent(t[2], k -> new ArrayList<>()).add(t);
            }
        } catch (Exception ignored) { }
        return lines;
    }

    static void apply(ClassNode c) {
        List<String[]> ls = lines().get(c.name);
        if (ls == null) return;
        for (String[] t : ls) {
            if (t.length < 5) { c.access = open(c.access); continue; }
            if (t[1].equals("field")) {
                for (FieldNode f : c.fields) if (f.name.equals(t[3]) && f.desc.equals(t[4])) f.access = open(f.access);
            } else if (t[1].equals("method")) {
                for (MethodNode m : c.methods) if (m.name.equals(t[3]) && m.desc.equals(t[4])) {

                    boolean was_private = (m.access & Opcodes.ACC_PRIVATE) != 0;
                    m.access = open(m.access);
                    if (was_private && (m.access & Opcodes.ACC_STATIC) == 0 && !m.name.equals("<init>")) m.access |= Opcodes.ACC_FINAL;
                }
            }
        }
    }

    static int open(int a) { return (a & ~(Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED)) | Opcodes.ACC_PUBLIC; }
}
