package openhouse.vt;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.ClassNode;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public final class HostPrep {
    private HostPrep() { }

    public interface Sealer {
        String ext();
        String install(File data) throws IOException;
        void seal(File out, File plain, String name, File orig, File data) throws IOException;
    }

    static final Sealer NONE = new Sealer() {
        public String ext() { return ""; }
        public String install(File data) { return ""; }
        public void seal(File out, File plain, String name, File orig, File data) throws IOException {
            Files.move(plain.toPath(), new File(out, name).toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }
    };
    static Sealer seal = NONE;

    public static void main(String[] a) { main(a, NONE); }

    public static void main(String[] a, Sealer s) {
        seal = s;
        int rc = 0;
        try { run(a); }
        catch (Throwable t) { System.out.println("@fail " + t); t.printStackTrace(System.out); rc = 1; }
        System.out.flush();
        System.exit(rc);
    }

    static void run(String[] a) throws Exception {
        File out = new File(a[0]), cache = new File(a[1]);
        List<File> game = new ArrayList<>(), mods = new ArrayList<>();
        for (String p : a[3].split(File.pathSeparator)) if (!p.isEmpty()) game.add(new File(p));
        for (int i = 4; i < a.length; i++) mods.add(new File(a[i]));
        out.mkdirs();

        String dd = System.getProperty("openhouse.dataDir", "");
        File data = dd.isEmpty() ? out.getAbsoluteFile().getParentFile() : new File(dd);
        File[] plain = seal == NONE ? null : out.listFiles((d, n) -> n.endsWith(".jar") || n.endsWith(".part"));
        if (plain != null) for (File f : plain) f.delete();

        StringBuilder k = new StringBuilder(a[2]).append('|').append(seal.install(data)).append("|j").append(Runtime.version().feature());
        for (File f : game) k.append('|').append(f.getName()).append(':').append(f.length());
        for (File f : mods) k.append('|').append(f.getName()).append(':').append(f.length()).append(':').append(f.lastModified());
        String key = k.toString();
        File state = new File(out, "state.txt");
        if (state.isFile()) {
            List<String> was = Files.readAllLines(state.toPath(), StandardCharsets.UTF_8);
            boolean same = !was.isEmpty() && was.get(0).equals(key);
            for (String l : was) if (l.startsWith("@use ")) same &= new File(l.substring(5)).isFile();
            if (same) { for (int i = 1; i < was.size(); i++) System.out.println(was.get(i)); return; }
        }
        List<String> said = new ArrayList<>();
        boolean no_keep = false;
        Live.NO_CLIENT = true;

        String game8 = System.getProperty("openhouse.game8", "");
        boolean seven = !game8.isEmpty();
        Live.copy(seven ? "7" : "8");

        List<File> g = new ArrayList<>(game), old = new ArrayList<>(), fits = new ArrayList<>();
        if (seven) BetaIn.game8(new File(game8));
        else {
            for (File m : Live.own_libs(mods, new File(cache, "libs"))) if (Live.why_foreign(m, game) == null) g.add(m);
            BetaIn.jars(g);
        }
        java.util.Set<File> libs = BetaSet.lib_files(mods);
        for (File m : mods) {
            if (g.contains(m)) continue;
            if (libs.contains(m)) { System.out.println(m.getName() + " is a library a Beta 1.7.3 mod here needs"); old.add(m); continue; }
            if (beta(m)) { System.out.println(m.getName() + " is a Beta 1.7.3 mod"); old.add(m); continue; }
            String why = seven ? null : Live.why_foreign(m, g);
            if (why == null) { fits.add(m); continue; }

            if (Live.is_lib(m) && !Live.is_kept_lib(m)) { said.add("@drop " + m.getAbsolutePath()); said.add("@say mods/" + m.getName() + " is a library for an older BTA. This one has its own, so it's left out of this run."); continue; }
            System.out.println(m.getName() + " is an older BTA's mod (it uses " + why + ")");
            old.add(m);
        }

        List<File> both = new ArrayList<>();
        for (File m : mods) if (g.contains(m) || fits.contains(m) || old.contains(m)) both.add(m);
        Set<File> was_old = new HashSet<>(old);
        for (java.util.Map.Entry<File, File> e : Twice.losers(both, m -> !was_old.contains(m), m -> false).entrySet()) {
            File m = e.getKey(), by = e.getValue();
            fits.remove(m); old.remove(m);
            said.add("@drop " + m.getAbsolutePath());
            said.add("@bench " + m.getAbsolutePath());
            said.add("@say mods/" + m.getName() + " and mods/" + by.getName() + " are the same mod. " + by.getName() + " is the " + (was_old.contains(m) && !was_old.contains(by) ? "one made for this BTA" : "newer one") + ", so the other is left out of this run.");
        }
        built_on(fits, old);
        File[] stale = out.listFiles((d, n) -> n.endsWith(".jar") || n.endsWith(".part") || (!seal.ext().isEmpty() && n.endsWith(seal.ext())));
        if (stale != null) for (File f : stale) f.delete();
        if (!old.isEmpty()) {
            Live.begin(old);
            File stubs = new File(out, Live.PACK_STUBS), libs7 = new File(out, Live.PACK_LIBS7);
            try {
                List<File> made = new ArrayList<>(), parts = new ArrayList<>();
                List<Live.Result> res = new ArrayList<>();
                for (File m : old) {
                    File tmp = new File(out, m.getName() + ".part");
                    try {
                        res.add(Live.mod(m, tmp, g, System.out::println));
                        made.add(m);
                        parts.add(tmp);
                    } catch (Throwable t) {
                        tmp.delete();
                        t.printStackTrace(System.out);

                        if (t instanceof OutOfMemoryError) no_keep = true;
                        said.add("@drop " + m.getAbsolutePath());
                        said.add("@say mods/" + m.getName() + " is for an older BTA and couldn't be made to fit this one (" + t + "), so it's left out of this run.");
                    }
                }

                Lend.pack(parts, made, g, cache, System.out::println);
                for (int i = 0; i < made.size(); i++) {
                    File m = made.get(i), to = new File(out, m.getName() + seal.ext()), tmp = parts.get(i);
                    Live.Result r = res.get(i);
                    try {
                        seal.seal(out, tmp, m.getName(), m, data);
                        tmp.delete();
                        said.add("@from " + m.getAbsolutePath());
                        said.add("@use " + to.getAbsolutePath());
                        said.add("@say mods/" + m.getName() + " is for an older BTA: the server runs a copy made for this one. Players get the file as it is.");
                        System.out.println("translated " + m.getName() + " (" + r.id + "): " + r.adapted + " adapted, " + r.rewired + " to stand-ins, " + r.stubbed + " missing");
                    } catch (Throwable t) {
                        tmp.delete();
                        t.printStackTrace(System.out);

                        if (t instanceof OutOfMemoryError) no_keep = true;
                        said.add("@drop " + m.getAbsolutePath());
                        said.add("@say mods/" + m.getName() + " is for an older BTA and couldn't be made to fit this one (" + t + "), so it's left out of this run.");
                    }
                }
                if (!seven) try { Live.libs7(Live.libs7_plan(), cache, libs7, s -> { }); }
                catch (IOException e) { said.add("@say (the older BTA's own libraries couldn't be downloaded: " + e.getMessage() + ". Mods that need them may not start.)"); }
            } finally {
                Live.end(stubs);
            }

            for (File x : new File[] { stubs, libs7 }) {
                if (!x.isFile()) continue;
                File tmp = new File(out, x.getName() + ".part");
                Files.move(x.toPath(), tmp.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                try { seal.seal(out, tmp, x.getName(), null, data); }
                finally { tmp.delete(); }
                said.add("@use " + new File(out, x.getName() + seal.ext()).getAbsolutePath());
            }
        }
        for (String l : said) System.out.println(l);
        List<String> keep = new ArrayList<>();
        keep.add(key);
        keep.addAll(said);
        if (no_keep) state.delete();
        else Files.write(state.toPath(), keep, StandardCharsets.UTF_8);
    }

    static boolean beta(File m) throws IOException { return m.length() < 64L << 20 && BetaIn.is_beta(Files.readAllBytes(m.toPath())); }

    static void built_on(List<File> fits, List<File> old) {
        if (fits.isEmpty() || old.isEmpty()) return;
        Set<String> theirs = new HashSet<>();
        int seen = 0;
        for (boolean more = true; more; ) {
            more = false;
            for (; seen < old.size(); seen++) names(old.get(seen), theirs);
            for (java.util.Iterator<File> it = fits.iterator(); it.hasNext(); ) {
                File m = it.next();
                String on = names_one(m, theirs);
                if (on == null) continue;
                System.out.println(m.getName() + " is built on an older BTA's mod (it uses " + on + ")");
                it.remove(); old.add(m); more = true;
            }
        }
    }
    static void names(File jar, Set<String> into) {
        try (ZipFile z = new ZipFile(jar)) {
            for (Enumeration<? extends ZipEntry> en = z.entries(); en.hasMoreElements(); ) {
                String n = en.nextElement().getName();
                if (n.endsWith(".class") && !n.startsWith("META-INF/")) into.add(n.substring(0, n.length() - 6));
            }
        } catch (IOException ignored) { }
    }
    static String names_one(File jar, Set<String> of) {
        String[] hit = { null };
        Remapper look = new Remapper() {
            @Override public String map(String n) { if (hit[0] == null && of.contains(n)) hit[0] = n; return n; }
        };
        try (ZipFile z = new ZipFile(jar)) {
            for (Enumeration<? extends ZipEntry> en = z.entries(); en.hasMoreElements() && hit[0] == null; ) {
                ZipEntry e = en.nextElement();
                if (!e.getName().endsWith(".class") || e.getName().startsWith("META-INF/")) continue;
                if (of.contains(e.getName().substring(0, e.getName().length() - 6))) continue;
                try (InputStream in = z.getInputStream(e)) {
                    new ClassReader(in.readAllBytes()).accept(new ClassRemapper(new ClassNode(), look), ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                }
            }
        } catch (IOException | RuntimeException ignored) { }
        return hit[0];
    }
}
