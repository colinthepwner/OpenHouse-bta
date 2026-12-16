package openhouse.mod.beta.game;

import openhouse.mod.beta.Res;

import java.io.InputStream;

public abstract class TexturePackBase {
    public String texturePackFileName, firstDescriptionLine, secondDescriptionLine, field_1140;

    public void method_975() { }
    public void closeTexturePackFile() { }

    public void method_977(Minecraft mc) throws java.io.IOException { }
    public void method_979(Minecraft mc) { }
    public void bindThumbnailTexture(Minecraft mc) { }
    public InputStream getResourceAsStream(String s) { return Res.in(TexturePackBase.class, s); }
}
