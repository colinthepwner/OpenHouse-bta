package openhouse.mod.beta.game;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.URL;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import openhouse.mod.beta.Beta;
import openhouse.mod.beta.mp.SoundSync;

public class SoundSystem {
    public static final Map<String, Method> M = new ConcurrentHashMap<>();

    static Object real() {
        try { return Class.forName("net.minecraft.client.sound.SoundEngine").getMethod("getSoundSystem").invoke(null); }
        catch (ReflectiveOperationException | LinkageError e) { return null; }
    }
    static Object call(Class<?> k, Object on, String name, Object... a) {
        try {
            Method m = M.computeIfAbsent(k.getName() + name + a.length, q -> {
                for (Method x : k.getMethods()) if (x.getName().equals(name) && x.getParameterCount() == a.length) return x;
                throw new IllegalStateException("no such method");
            });
            return m.invoke(on, a);
        } catch (InvocationTargetException | IllegalAccessException | RuntimeException e) {
            Beta.log_once("SoundSystem." + name + ": " + (e.getCause() != null ? e.getCause() : e));
            return null;
        }
    }
    private Object to(String name, Object... a) {
        Object was = SoundSync.call(name, a);
        return Beta.server() ? was : card(name, a);
    }
    public static Object card(String name, Object... a) {
        Object s = real();
        return s == null ? null : call(s.getClass(), s, name, a);
    }

    public void play(String src) { to("play", src); }
    public void pause(String src) { to("pause", src); }
    public void stop(String src) { to("stop", src); }
    public void rewind(String src) { to("rewind", src); }
    public void flush(String src) { to("flush", src); }
    public void cull(String src) { to("cull", src); }
    public void activate(String src) { to("activate", src); }
    public void removeSource(String src) { to("removeSource", src); }
    public boolean playing() { return Boolean.TRUE.equals(to("playing")); }
    public boolean playing(String src) { return Boolean.TRUE.equals(to("playing", src)); }

    public void setVolume(String src, float v) { to("setVolume", src, v); }
    public float getVolume(String src) { Object v = to("getVolume", src); return v == null ? 0f : (Float) v; }
    public void setPitch(String src, float v) { to("setPitch", src, v); }
    public float getPitch(String src) { Object v = to("getPitch", src); return v == null ? 1f : (Float) v; }
    public void setMasterVolume(float v) { to("setMasterVolume", v); }
    public float getMasterVolume() { Object v = to("getMasterVolume"); return v == null ? 0f : (Float) v; }
    public void setPosition(String src, float x, float y, float z) { to("setPosition", src, x, y, z); }
    public void setVelocity(String src, float x, float y, float z) { to("setVelocity", src, x, y, z); }
    public void setPriority(String src, boolean b) { to("setPriority", src, b); }
    public void setLooping(String src, boolean b) { to("setLooping", src, b); }
    public void setAttenuation(String src, int model) { to("setAttenuation", src, model); }
    public void setDistOrRoll(String src, float d) { to("setDistOrRoll", src, d); }

    public void newSource(boolean first, String src, URL u, String id, boolean loop, float x, float y, float z, int model, float dist) { to("newSource", first, src, u, id, loop, x, y, z, model, dist); }
    public void newSource(boolean first, String src, String file, boolean loop, float x, float y, float z, int model, float dist) { to("newSource", first, src, file, loop, x, y, z, model, dist); }
    public void newStreamingSource(boolean first, String src, URL u, String id, boolean loop, float x, float y, float z, int model, float dist) { to("newStreamingSource", first, src, u, id, loop, x, y, z, model, dist); }
    public void newStreamingSource(boolean first, String src, String file, boolean loop, float x, float y, float z, int model, float dist) { to("newStreamingSource", first, src, file, loop, x, y, z, model, dist); }
    public String quickPlay(boolean first, URL u, String id, boolean loop, float x, float y, float z, int model, float dist) { return (String) to("quickPlay", first, u, id, loop, x, y, z, model, dist); }
    public String quickPlay(boolean first, String file, boolean loop, float x, float y, float z, int model, float dist) { return (String) to("quickPlay", first, file, loop, x, y, z, model, dist); }
    public void backgroundMusic(String src, URL u, String id, boolean loop) { to("backgroundMusic", src, u, id, loop); }
    public void backgroundMusic(String src, String file, boolean loop) { to("backgroundMusic", src, file, loop); }
    public void loadSound(URL u, String id) { to("loadSound", u, id); }
    public void loadSound(String file) { to("loadSound", file); }
    public void unloadSound(String file) { to("unloadSound", file); }
}
