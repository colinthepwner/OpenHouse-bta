package openhouse.lite;

import java.io.PrintStream;
import java.text.SimpleDateFormat;
import java.util.Date;

public final class LoggerFactory {
    private LoggerFactory() { }

    public static Logger getLogger(String name) { return new Lite(name); }
    public static Logger getLogger(Class<?> c) { return new Lite(c.getSimpleName()); }

    static String fill(String fmt, Object[] args) {
        if (fmt == null) return "null";
        if (args == null || args.length == 0) return fmt;
        StringBuilder b = new StringBuilder();
        int a = 0, i = 0;
        for (int at; (at = fmt.indexOf("{}", i)) >= 0 && a < args.length; i = at + 2) {
            b.append(fmt, i, at).append(args[a++]);
        }
        return b.append(fmt.substring(i)).toString();
    }

    static final class Lite implements Logger {
        final String name;
        Lite(String n) { name = n; }

        void out(String lvl, String fmt, Object... args) {
            Throwable t = args != null && args.length > 0 && args[args.length - 1] instanceof Throwable ? (Throwable) args[args.length - 1] : null;

            int holes = 0;
            for (int i = fmt == null ? -1 : fmt.indexOf("{}"); i >= 0; i = fmt.indexOf("{}", i + 2)) holes++;
            if (t != null && holes >= args.length) t = null;
            PrintStream o = lvl.equals("WARN") || lvl.equals("ERROR") ? System.err : System.out;
            o.println("[" + new SimpleDateFormat("HH:mm:ss").format(new Date()) + "] [" + Thread.currentThread().getName() + "/" + lvl + "] (" + name + ") " + fill(fmt, args));
            if (t != null) t.printStackTrace(o);
        }

        public void trace(String m) { }
        public void trace(String f, Object a) { }
        public void trace(String f, Object a, Object b) { }
        public void trace(String f, Object... x) { }
        public void debug(String m) { }
        public void debug(String f, Object a) { }
        public void debug(String f, Object a, Object b) { }
        public void debug(String f, Object... x) { }
        public void debug(String m, Throwable t) { }
        public void info(String m) { out("INFO", m); }
        public void info(String f, Object a) { out("INFO", f, a); }
        public void info(String f, Object a, Object b) { out("INFO", f, a, b); }
        public void info(String f, Object... x) { out("INFO", f, x); }
        public void info(String m, Throwable t) { out("INFO", m, t); }
        public void warn(String m) { out("WARN", m); }
        public void warn(String f, Object a) { out("WARN", f, a); }
        public void warn(String f, Object a, Object b) { out("WARN", f, a, b); }
        public void warn(String f, Object... x) { out("WARN", f, x); }
        public void warn(String m, Throwable t) { out("WARN", m, t); }
        public void error(String m) { out("ERROR", m); }
        public void error(String f, Object a) { out("ERROR", f, a); }
        public void error(String f, Object a, Object b) { out("ERROR", f, a, b); }
        public void error(String f, Object... x) { out("ERROR", f, x); }
        public void error(String m, Throwable t) { out("ERROR", m, t); }
        public boolean isTraceEnabled() { return false; }
        public boolean isDebugEnabled() { return false; }
        public boolean isInfoEnabled() { return true; }
        public boolean isWarnEnabled() { return true; }
        public boolean isErrorEnabled() { return true; }
        public String getName() { return name; }
    }
}
