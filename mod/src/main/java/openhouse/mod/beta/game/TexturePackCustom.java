package openhouse.mod.beta.game;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public class TexturePackCustom extends TexturePackBase {
    public ZipFile texturePackZipFile;
    public File texturePackFile;
    public TexturePackCustom(File f) { texturePackFile = f; texturePackFileName = f.getName(); }
    @Override public void method_975() { if (texturePackZipFile == null) try { texturePackZipFile = new ZipFile(texturePackFile); } catch (IOException ignored) { } }
    @Override public void closeTexturePackFile() { try { if (texturePackZipFile != null) texturePackZipFile.close(); } catch (IOException ignored) { } texturePackZipFile = null; }
    @Override public InputStream getResourceAsStream(String s) {
        try {
            ZipEntry e = texturePackZipFile == null ? null : texturePackZipFile.getEntry(s.startsWith("/") ? s.substring(1) : s);
            if (e != null) return texturePackZipFile.getInputStream(e);
        } catch (IOException ignored) { }
        return super.getResourceAsStream(s);
    }
}
