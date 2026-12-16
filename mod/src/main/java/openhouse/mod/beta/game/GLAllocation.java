package openhouse.mod.beta.game;

import openhouse.mod.beta.client.GL11;
import openhouse.mod.beta.client.Pages;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;

@SuppressWarnings({"rawtypes", "unchecked"})
public class GLAllocation {
    public static List displayLists = new ArrayList(), textureNames = new ArrayList();

    public static synchronized int generateDisplayLists(int n) {
        int id = GL11.glGenLists(n);
        displayLists.add(id); displayLists.add(n);
        return id;
    }
    public static synchronized void method_743(int id) {
        int i = displayLists.indexOf(id);
        if (i < 0) return;
        GL11.glDeleteLists(id, (Integer) displayLists.get(i + 1));
        displayLists.remove(i); displayLists.remove(i);
    }
    public static synchronized void generateTextureNames(IntBuffer b) {
        for (int i = b.position(); i < b.limit(); i++) { b.put(i, Pages.make()); textureNames.add(b.get(i)); }
    }
    public static synchronized void deleteTexturesAndDisplayLists() { }

    public static synchronized ByteBuffer createDirectByteBuffer(int n) { return ByteBuffer.allocateDirect(n).order(ByteOrder.nativeOrder()); }
    public static IntBuffer createDirectIntBuffer(int n) { return createDirectByteBuffer(n << 2).asIntBuffer(); }
    public static FloatBuffer createDirectFloatBuffer(int n) { return createDirectByteBuffer(n << 2).asFloatBuffer(); }
}
