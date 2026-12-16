package openhouse.mod.beta.client;

import openhouse.mod.beta.Cursor;
import org.lwjgl.BufferUtils;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWImage;
import org.lwjgl.opengl.Display;

import java.nio.ByteBuffer;

public final class Cursors {
    private Cursors() { }
    static Cursor on;

    public static Cursor show(Cursor c) {
        Cursor was = on;
        if (c == was) return was;
        if (c != null && c.at == 0) {
            ByteBuffer b = BufferUtils.createByteBuffer(c.px.length * 4);
            for (int p : c.px) b.put((byte) (p >> 16)).put((byte) (p >> 8)).put((byte) p).put((byte) (p >>> 24));
            b.flip();
            try (GLFWImage i = GLFWImage.malloc()) { c.at = GLFW.glfwCreateCursor(i.set(c.w, c.h, b), c.hot_x, c.hot_y); }
        }
        GLFW.glfwSetCursor(Display.getHandle(), c == null ? 0 : c.at);
        on = c;
        return was;
    }
    public static void drop(Cursor c) {
        if (on == c) show(null);
        GLFW.glfwDestroyCursor(c.at);
        c.at = 0;
    }
}
