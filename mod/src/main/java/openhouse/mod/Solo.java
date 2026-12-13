package openhouse.mod;

public final class Solo {
    private Solo() { }
    public static final String CMD = "openhouse-solo";

    public static final boolean SERVER = System.getProperty("openhouse.solo") != null;

    public static volatile int port;

    public static volatile boolean paused, open_req;

    public static boolean client() { return port != 0; }
}
