package openhouse.mod;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.SecureRandom;

public final class PackSeal {
    private PackSeal() { }

    public static final String EXT = ".ohc";
    static final byte[] MAGIC = { 'O', 'H', 'C', '1' };
    static final SecureRandom RNG = new SecureRandom();

    static File key_file(File data) { return new File(data, "seal.key"); }

    static final java.util.Map<String, byte[]> SECRETS = new java.util.concurrent.ConcurrentHashMap<>();
    public static byte[] secret(File data) throws IOException {
        String k = data.getAbsolutePath();
        byte[] s = SECRETS.get(k);
        if (s != null) return s;
        File f = key_file(data);
        for (int i = 0; i < 20 && !f.isFile(); i++) {
            data.mkdirs();
            byte[] n = new byte[32];
            RNG.nextBytes(n);
            File part = new File(data, "seal.key." + ProcessHandle.current().pid() + ".part");
            Files.write(part.toPath(), n);
            try { Files.move(part.toPath(), f.toPath(), StandardCopyOption.ATOMIC_MOVE); }
            catch (IOException e) { Files.deleteIfExists(part.toPath()); }
        }
        s = Files.readAllBytes(f.toPath());
        if (s.length != 32) throw new IOException("openhouse/seal.key is damaged: delete it and the translated mods get made again");
        SECRETS.put(k, s);
        return s;
    }

    public static byte[] mac(byte[] key, String... parts) {
        try {
            javax.crypto.Mac m = javax.crypto.Mac.getInstance("HmacSHA256");
            m.init(new javax.crypto.spec.SecretKeySpec(key, "HmacSHA256"));
            for (String p : parts) { m.update(p.getBytes(StandardCharsets.UTF_8)); m.update((byte) 0); }
            return m.doFinal();
        } catch (Exception e) { throw new IllegalStateException(e); }
    }

    public static String hex(byte[] b) {
        StringBuilder s = new StringBuilder();
        for (byte x : b) s.append(Character.forDigit(x >> 4 & 15, 16)).append(Character.forDigit(x & 15, 16));
        return s.toString();
    }

    public static String install(File data) throws IOException { return hex(mac(secret(data), "install")).substring(0, 32); }
    public static String sign(File data, String... parts) throws IOException { return hex(mac(secret(data), parts)); }

    static String stamp_mac(File data, java.util.Properties p) throws IOException {
        return sign(data, "stamp", p.getProperty("v", ""), p.getProperty("install", ""), p.getProperty("file", ""), p.getProperty("sha1", ""),
                p.getProperty("sha256", ""), p.getProperty("sha512", ""), p.getProperty("kind", ""), p.getProperty("boot", ""));
    }

    static javax.crypto.Cipher ctr(byte[] secret, byte[] iv) throws IOException {
        try {
            javax.crypto.Cipher c = javax.crypto.Cipher.getInstance("AES/CTR/NoPadding");
            c.init(javax.crypto.Cipher.ENCRYPT_MODE, new javax.crypto.spec.SecretKeySpec(mac(secret, "seal enc"), "AES"), new javax.crypto.spec.IvParameterSpec(iv));
            return c;
        } catch (java.security.GeneralSecurityException e) { throw new IOException(e); }
    }
    static javax.crypto.Mac hmac(byte[] secret) throws IOException {
        try {
            javax.crypto.Mac m = javax.crypto.Mac.getInstance("HmacSHA256");
            m.init(new javax.crypto.spec.SecretKeySpec(mac(secret, "seal mac"), "HmacSHA256"));
            return m;
        } catch (java.security.GeneralSecurityException e) { throw new IOException(e); }
    }

    public static void seal(File data, File in, File out) throws IOException {
        byte[] sec = secret(data), iv = new byte[16];
        RNG.nextBytes(iv);
        javax.crypto.Cipher c = ctr(sec, iv);
        javax.crypto.Mac m = hmac(sec);
        File part = new File(out.getPath() + ".part");
        try (InputStream i = Files.newInputStream(in.toPath()); OutputStream o = Files.newOutputStream(part.toPath())) {
            o.write(MAGIC); o.write(iv); m.update(MAGIC); m.update(iv);
            byte[] buf = new byte[1 << 16];
            for (int n; (n = i.read(buf)) > 0; ) {
                byte[] x = c.update(buf, 0, n);
                if (x != null) { o.write(x); m.update(x); }
            }
            o.write(m.doFinal());
        }
        Files.move(part.toPath(), out.toPath(), StandardCopyOption.REPLACE_EXISTING);
    }

    public static void unseal(File data, File in, File out) throws IOException {
        byte[] sec = secret(data);
        long len = in.length();
        if (len < MAGIC.length + 16 + 32 || !is_sealed(in)) throw new IOException(in.getName() + " isn't a sealed jar");
        byte[] iv = new byte[16], tag = new byte[32];
        javax.crypto.Mac m = hmac(sec);
        try (InputStream i = Files.newInputStream(in.toPath())) {
            long left = len - 32;
            byte[] buf = new byte[1 << 16];
            while (left > 0) {
                int n = i.read(buf, 0, (int) Math.min(buf.length, left));
                if (n < 0) throw new IOException("short read");
                m.update(buf, 0, n);
                left -= n;
            }
            if (i.readNBytes(tag, 0, 32) != 32) throw new IOException("short read");
        }
        if (!MessageDigest.isEqual(m.doFinal(), tag)) throw new IOException(in.getName() + " wasn't sealed by this install (or got damaged)");
        File part = new File(out.getPath() + ".part");
        try (InputStream i = Files.newInputStream(in.toPath()); OutputStream o = Files.newOutputStream(part.toPath(), StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
            i.readNBytes(new byte[MAGIC.length], 0, MAGIC.length);
            i.readNBytes(iv, 0, 16);
            javax.crypto.Cipher c = ctr(sec, iv);
            long left = len - MAGIC.length - 16 - 32;
            byte[] buf = new byte[1 << 16];
            while (left > 0) {
                int n = i.read(buf, 0, (int) Math.min(buf.length, left));
                if (n < 0) throw new IOException("short read");
                byte[] x = c.update(buf, 0, n);
                if (x != null) o.write(x);
                left -= n;
            }
        }
        Files.move(part.toPath(), out.toPath(), StandardCopyOption.REPLACE_EXISTING);
    }

    public static boolean is_sealed(File f) {
        byte[] h = new byte[4];
        try (InputStream i = Files.newInputStream(f.toPath())) { return i.readNBytes(h, 0, 4) == 4 && java.util.Arrays.equals(h, MAGIC); }
        catch (IOException e) { return false; }
    }
}
