package openhouse.mod.beta.client;

import org.lwjgl.openal.ALC;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.ALCCapabilities;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;

public final class AL {
    private AL() { }
    private static long dev, ctx;
    public static boolean isCreated() {
        try { return org.lwjgl.openal.AL.getCapabilities() != null; } catch (IllegalStateException e) { return false; }
    }
    public static void create() {
        if (isCreated()) return;
        dev = ALC10.alcOpenDevice((ByteBuffer) null);
        if (dev == 0) throw new IllegalStateException("no sound device");
        ALCCapabilities caps = ALC.createCapabilities(dev);
        ctx = ALC10.alcCreateContext(dev, (IntBuffer) null);
        ALC10.alcMakeContextCurrent(ctx);
        org.lwjgl.openal.AL.createCapabilities(caps);
    }

    public static void destroy() {
        if (ctx == 0) return;
        org.lwjgl.openal.AL.setCurrentProcess(null);
        ALC10.alcMakeContextCurrent(0);
        ALC10.alcDestroyContext(ctx);
        ALC10.alcCloseDevice(dev);
        ctx = dev = 0;
    }
}
