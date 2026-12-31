package openhouse.vt;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Enumeration;
import java.util.zip.Deflater;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

final class Bulk {
    static final long BIG = 48L << 20;
    static final int MIN = 64 << 10;
    static final String NOTE = "OHBULK1:";

    static boolean sound(String n) {
        n = n.toLowerCase(java.util.Locale.ROOT);
        for (String x : new String[] { ".ogg", ".wav", ".mp3", ".flac", ".mid", ".midi", ".mp4" }) if (n.endsWith(x)) return true;
        return false;
    }

    static byte[] read(File f) throws IOException {
        if (f.length() < BIG) return Files.readAllBytes(f.toPath());
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        java.util.Set<String> had = new java.util.HashSet<>();
        try (ZipFile z = new ZipFile(f); ZipOutputStream o = new ZipOutputStream(b)) {
            for (Enumeration<? extends ZipEntry> en = z.entries(); en.hasMoreElements(); ) {
                ZipEntry e = en.nextElement();
                if (e.isDirectory() || !had.add(e.getName())) continue;
                o.putNextEntry(new ZipEntry(e.getName()));
                if (sound(e.getName()) && e.getSize() >= MIN) o.write((NOTE + e.getName()).getBytes(StandardCharsets.UTF_8));
                else try (InputStream in = z.getInputStream(e)) { in.transferTo(o); }
                o.closeEntry();
            }
        }
        return b.toByteArray();
    }

    static File slim(File f) throws IOException {
        if (f.length() < BIG) return null;
        File to = new File(Files.createTempDirectory("ohbulk").toFile(), f.getName());
        Files.write(to.toPath(), read(f));
        return to;
    }
    static void drop(File slim) {
        if (slim == null) return;
        slim.delete();
        slim.getParentFile().delete();
    }

    static void fill(File out, File orig) throws IOException {
        if (!out.isFile()) return;
        File to = new File(out.getPath() + ".bulk");
        boolean any = false;
        byte[] head = NOTE.getBytes(StandardCharsets.UTF_8);
        try (ZipFile z = new ZipFile(out); ZipFile from = new ZipFile(orig); ZipOutputStream o = new ZipOutputStream(Files.newOutputStream(to.toPath()))) {
            for (Enumeration<? extends ZipEntry> en = z.entries(); en.hasMoreElements(); ) {
                ZipEntry e = en.nextElement();

                if (e.isDirectory()) { o.putNextEntry(new ZipEntry(e.getName())); o.closeEntry(); continue; }
                ZipEntry real = null;
                if (e.getSize() >= head.length && e.getSize() < 1024) {
                    byte[] b;
                    try (InputStream in = z.getInputStream(e)) { b = in.readAllBytes(); }
                    if (java.util.Arrays.equals(java.util.Arrays.copyOf(b, head.length), head)) real = from.getEntry(new String(b, head.length, b.length - head.length, StandardCharsets.UTF_8));
                    if (real == null) { o.setLevel(Deflater.DEFAULT_COMPRESSION); o.putNextEntry(new ZipEntry(e.getName())); o.write(b); o.closeEntry(); continue; }
                }

                o.setLevel(real != null ? Deflater.NO_COMPRESSION : Deflater.DEFAULT_COMPRESSION);
                o.putNextEntry(new ZipEntry(e.getName()));
                try (InputStream in = real != null ? from.getInputStream(real) : z.getInputStream(e)) { in.transferTo(o); }
                o.closeEntry();
                any |= real != null;
            }
        } catch (IOException | RuntimeException bad) { to.delete(); throw bad; }
        if (any) Files.move(to.toPath(), out.toPath(), StandardCopyOption.REPLACE_EXISTING);
        else to.delete();
    }
}
