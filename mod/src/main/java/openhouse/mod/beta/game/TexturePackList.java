package openhouse.mod.beta.game;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

@SuppressWarnings({"rawtypes", "unchecked"})
public class TexturePackList {
    public List availableTexturePacks = new ArrayList();
    public TexturePackBase defaultTexturePack = new TexturePackDefault();
    public TexturePackBase selectedTexturePack = defaultTexturePack;
    public Minecraft mc;
    public File texturePackDir;
    public String currentTexturePack = "Default";
    public TexturePackList(Minecraft mc, File dir) { this.mc = mc; texturePackDir = new File(dir, "texturepacks"); availableTexturePacks.add(defaultTexturePack); }
    public boolean setTexturePack(TexturePackBase p) { if (p == null || p == selectedTexturePack) return false; selectedTexturePack = p; return true; }
    public void updateAvaliableTexturePacks() { }
    public List availableTexturePacks() { return new ArrayList(availableTexturePacks); }
}
