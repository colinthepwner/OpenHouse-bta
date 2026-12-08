package openhouse.mod.server;

import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class LogFeed {
    private LogFeed() { }
    private static boolean done;

    static synchronized void install() {
        if (done) return;
        done = true;
        try {
            if (has_log4j()) { L4j.install(); return; }
            System.setOut(tee(System.out));
            System.setErr(tee(System.err));
        } catch (Throwable t) {
            ServerRoom.LOG.warn("couldn't show the log in the OpenHost window: {}", t.toString());
        }
    }

    static boolean has_log4j() {
        try { Class.forName("org.apache.logging.log4j.core.appender.AbstractAppender", false, LogFeed.class.getClassLoader()); return true; }
        catch (Throwable no) { return false; }
    }

    static final java.util.concurrent.ConcurrentLinkedQueue<HostWindow.Line> early = new java.util.concurrent.ConcurrentLinkedQueue<>();
    static final java.util.concurrent.atomic.AtomicInteger early_n = new java.util.concurrent.atomic.AtomicInteger();
    static void add(HostWindow.Line l) {
        HostWindow w = HostWindow.current;
        if (w == null) {
            if (early_n.incrementAndGet() > 2000) { early.poll(); early_n.decrementAndGet(); }
            early.add(l);
            return;
        }
        for (HostWindow.Line e; (e = early.poll()) != null; ) { early_n.decrementAndGet(); w.incoming.add(e); }
        w.incoming.add(l);
    }

    static final class L4j {
        static void install() {
            org.apache.logging.log4j.core.LoggerContext ctx = (org.apache.logging.log4j.core.LoggerContext) org.apache.logging.log4j.LogManager.getContext(false);
            org.apache.logging.log4j.core.config.Configuration cfg = ctx.getConfiguration();
            org.apache.logging.log4j.core.appender.AbstractAppender a = new org.apache.logging.log4j.core.appender.AbstractAppender("OpenHostWindow", null, null, true, org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
                @Override public void append(org.apache.logging.log4j.core.LogEvent e) {
                    if (!e.getLevel().isMoreSpecificThan(org.apache.logging.log4j.Level.INFO)) return;
                    String text = e.getMessage().getFormattedMessage();
                    if (e.getThrown() != null) {
                        java.io.StringWriter w = new java.io.StringWriter();
                        e.getThrown().printStackTrace(new java.io.PrintWriter(w));
                        text += "\n" + w.toString().trim();
                    }
                    String logger = e.getLoggerName();
                    if (logger != null && !logger.isEmpty() && !logger.equals("LogUtils") && !logger.contains(".")) text = "[" + logger + "] " + text;
                    add(new HostWindow.Line(e.getTimeMillis(), e.getLevel().name(), text));
                }
            };
            a.start();
            cfg.addAppender(a);
            cfg.getRootLogger().addAppender(a, null, null);
            ctx.updateLoggers();
        }
    }

    static final Pattern JUL = Pattern.compile("^\\d{4}-\\d\\d-\\d\\d \\d\\d:\\d\\d:\\d\\d \\[(\\w+)\\] (.*)$");
    static final Pattern OURS = Pattern.compile("^\\[\\d\\d:\\d\\d:\\d\\d\\] \\[[^\\]]*?/(\\w+)\\] (?:\\(([^)]+)\\) )?(?:\\[[^\\]]*\\]: )?(.*)$");
    static HostWindow.Line line(String s) {
        long now = System.currentTimeMillis();
        Matcher m = JUL.matcher(s);
        if (m.matches()) return new HostWindow.Line(now, lvl(m.group(1)), m.group(2));
        m = OURS.matcher(s);
        if (m.matches()) return new HostWindow.Line(now, lvl(m.group(1)), (m.group(2) == null || m.group(2).contains(".") ? "" : "[" + m.group(2) + "] ") + m.group(3));
        return new HostWindow.Line(now, "INFO", s);
    }
    static String lvl(String l) {
        switch (l.toUpperCase(java.util.Locale.ROOT)) {
            case "SEVERE": case "ERROR": return "ERROR";
            case "FATAL": return "FATAL";
            case "WARNING": case "WARN": return "WARN";
            default: return "INFO";
        }
    }

    static PrintStream tee(PrintStream to) {
        return new PrintStream(new OutputStream() {
            final ByteArrayOutputStream buf = new ByteArrayOutputStream();
            boolean skip_cause;
            @Override public synchronized void write(int b) {
                to.write(b);
                if (b == '\n') flush_line(); else if (b != '\r') buf.write(b);
            }
            @Override public synchronized void write(byte[] b, int off, int len) {
                to.write(b, off, len);
                for (int i = off; i < off + len; i++) { if (b[i] == '\n') flush_line(); else if (b[i] != '\r') buf.write(b[i]); }
            }
            @Override public void flush() { to.flush(); }
            void flush_line() {
                String s = buf.toString();
                buf.reset();

                if (s.startsWith("[openhouse 8.0-on-7.3]")) { skip_cause = true; return; }
                if (skip_cause && s.startsWith("  caused by")) return;
                skip_cause = false;
                if (!s.isEmpty()) add(line(s));
            }
        }, true);
    }
}
