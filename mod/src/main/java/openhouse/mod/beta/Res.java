package openhouse.mod.beta;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;

public final class Res {
    private Res() { }

    public static URL res(Class<?> c, String n) {
        URL u = c.getResource(n);
        if (u != null || n == null) return u;
        if (!n.startsWith("/")) u = c.getResource("/" + n);
        return u != null ? u : beta(n);
    }
    public static URL res(ClassLoader c, String n) { URL u = c.getResource(n); return u != null || n == null ? u : beta(n); }
    public static InputStream in(Class<?> c, String n) { return open(res(c, n)); }
    public static InputStream in(ClassLoader c, String n) { return open(res(c, n)); }
    static InputStream open(URL u) { try { return u == null ? null : u.openStream(); } catch (IOException e) { return null; } }

    public static URL url(URL by, String n) throws java.net.MalformedURLException {
        URL u = new URL(by, n);
        String p = u.getPath();
        int i = p.indexOf("!/");
        if (!u.getProtocol().equals("jar") || i < 0) return u;
        try (InputStream in = u.openStream()) { return u; }
        catch (IOException e) { URL b = beta(p.substring(i + 2)); return b == null ? u : b; }
    }
    static URL beta(String n) {
        if (Beta.server()) return null;
        try { return openhouse.mod.beta.client.Pages.url(n.startsWith("/") ? n : "/" + n); }
        catch (Throwable t) { Beta.log_once("beta's " + n + ": " + t); return null; }
    }
}
