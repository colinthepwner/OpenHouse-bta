package openhouse.lite;

public interface Logger {
    void trace(String msg);
    void trace(String fmt, Object a);
    void trace(String fmt, Object a, Object b);
    void trace(String fmt, Object... args);
    void debug(String msg);
    void debug(String fmt, Object a);
    void debug(String fmt, Object a, Object b);
    void debug(String fmt, Object... args);
    void debug(String msg, Throwable t);
    void info(String msg);
    void info(String fmt, Object a);
    void info(String fmt, Object a, Object b);
    void info(String fmt, Object... args);
    void info(String msg, Throwable t);
    void warn(String msg);
    void warn(String fmt, Object a);
    void warn(String fmt, Object a, Object b);
    void warn(String fmt, Object... args);
    void warn(String msg, Throwable t);
    void error(String msg);
    void error(String fmt, Object a);
    void error(String fmt, Object a, Object b);
    void error(String fmt, Object... args);
    void error(String msg, Throwable t);
    boolean isTraceEnabled();
    boolean isDebugEnabled();
    boolean isInfoEnabled();
    boolean isWarnEnabled();
    boolean isErrorEnabled();
    String getName();
}
