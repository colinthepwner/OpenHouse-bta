package openhouse.mod.beta.game;

public class SoundSystemConfig {
    private static Object to(String name, Object... a) {
        try { return SoundSystem.call(Class.forName("paulscode.sound.SoundSystemConfig"), null, name, a); }
        catch (ClassNotFoundException e) { return null; }
    }
    private static int num(String name, int none) { Object o = to(name); return o == null ? none : (Integer) o; }

    public static void setNumberNormalChannels(int n) { to("setNumberNormalChannels", n); }
    public static int getNumberNormalChannels() { return num("getNumberNormalChannels", 28); }
    public static void setNumberStreamingChannels(int n) { to("setNumberStreamingChannels", n); }
    public static int getNumberStreamingChannels() { return num("getNumberStreamingChannels", 4); }
    public static void setCodec(String ext, Class<?> codec) { to("setCodec", ext, codec); }
    public static int getStreamingBufferSize() { return num("getStreamingBufferSize", 131072); }
    public static int getMaxFileSize() { return num("getMaxFileSize", 268435456); }
    public static int getFileChunkSize() { return num("getFileChunkSize", 1048576); }
}
