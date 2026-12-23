package openhouse.mod.beta.game;

import openhouse.mod.beta.Beta;
import openhouse.mod.beta.client.Pages;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@SuppressWarnings("rawtypes")
public class RenderEngine {
    public static boolean useMipmaps = false;
    public HashMap textureMap = new HashMap(), field_1247 = new HashMap(), textureNameToImageMap = new HashMap();
    public IntBuffer singleIntBuffer = GLAllocation.createDirectIntBuffer(1);
    public ByteBuffer imageData = GLAllocation.createDirectByteBuffer(1024);
    public List textureList = new ArrayList();
    public Map urlToImageDataMap = new HashMap();
    public boolean clampTexture, blurTexture;
    public BufferedImage missingTextureImage = new BufferedImage(64, 64, 2);

    public RenderEngine() { }
    static boolean gl() { return !Beta.server() && Pages.gl(); }

    public int getTexture(String path) { return gl() ? Pages.texture(path) : 0; }
    public void bindTexture(int id) { if (id >= 0 && gl()) { Pages.bind(id); ModelRenderer.square = false; } }
    public int getTextureForDownloadableImage(String url, String path) {
        if (!gl()) return 0;
        int id = url == null ? 0 : Pages.downloaded(url);
        return id > 0 ? id : path == null ? -1 : getTexture(path);
    }
    public void registerTextureFX(TextureFX fx) { openhouse.mod.beta.ml.ModLoader.addAnimation(fx); }

    public int allocateAndSetupTexture(BufferedImage im) {
        if (!gl()) return 0;
        int id = Pages.make();
        setupTexture(im, id);
        textureNameToImageMap.put(id, im);
        return id;
    }

    public void setupTexture(BufferedImage im, int id) { if (gl()) Pages.fill(id, method_1099(im), im.getWidth(), im.getHeight(), blurTexture, clampTexture, true); bindTexture(id); }
    public void method_1095(int[] px, int w, int h, int id) { if (gl()) Pages.fill(id, px, w, h, blurTexture, clampTexture, false); bindTexture(id); }
    public void deleteTexture(int id) { textureNameToImageMap.remove(id); if (gl()) Pages.drop(id); }

    public int[] method_1092(String path) {
        try { BufferedImage im = Beta.server() ? null : Pages.image(path); if (im != null) return method_1099(im); } catch (IOException ignored) { }
        return method_1099(missingTextureImage);
    }
    public int[] method_1099(BufferedImage im) { return method_1090(im, new int[im.getWidth() * im.getHeight()]); }
    public int[] method_1090(BufferedImage im, int[] px) { im.getRGB(0, 0, im.getWidth(), im.getHeight(), px, 0, im.getWidth()); return px; }
    public BufferedImage readTextureImage(InputStream in) throws IOException { try { return javax.imageio.ImageIO.read(in); } finally { in.close(); } }

    public BufferedImage unwrapImageByColumns(BufferedImage im) {
        int n = im.getWidth() / 16;
        BufferedImage o = new BufferedImage(16, im.getHeight() * n, 2);
        for (int i = 0; i < n; i++) o.createGraphics().drawImage(im, -i * 16, i * im.getHeight(), null);
        return o;
    }

    public int averageColor(int a, int b) {
        return ((a >>> 24) + (b >>> 24) >> 1) << 24 | ((a >> 16 & 255) + (b >> 16 & 255) >> 1) << 16 | ((a >> 8 & 255) + (b >> 8 & 255) >> 1) << 8 | (a & 255) + (b & 255) >> 1;
    }
    public int weightedAverageColor(int a, int b) {
        int x = a >>> 24, y = b >>> 24, al = x + y == 0 ? 0 : 255;
        if (al == 0) { x = y = 1; }
        int r = ((a >> 16 & 255) * x + (b >> 16 & 255) * y) / (x + y), g = ((a >> 8 & 255) * x + (b >> 8 & 255) * y) / (x + y), c = ((a & 255) * x + (b & 255) * y) / (x + y);
        return al << 24 | r << 16 | g << 8 | c;
    }

    public void updateDynamicTextures() { }
    public void refreshTextures() { }
}
