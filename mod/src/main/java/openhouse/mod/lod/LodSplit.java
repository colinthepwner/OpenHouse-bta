package openhouse.mod.lod;

import net.minecraft.client.render.renderer.DrawMode;
import net.minecraft.client.render.tessellator.RenderBuffer;
import net.minecraft.client.render.tessellator.TessellatorGeneral;
import net.minecraft.client.render.tessellator.TessellatorTerrainImpl;

public final class LodSplit implements TessellatorGeneral {
    final TessellatorTerrainImpl outer, deep;
    TessellatorTerrainImpl to;
    int corners;
    boolean next_deep;

    LodSplit(TessellatorTerrainImpl outer, TessellatorTerrainImpl deep) { this.outer = outer; this.deep = deep; this.to = outer; }

    public void face(boolean is_deep) { next_deep = is_deep; }

    @Override public void addVertex(double x, double y, double z) {
        if ((corners & 3) == 0) {
            to = next_deep ? deep : outer;
            if (to == deep) LodMesh.culled_any = true;
            next_deep = false;
        }
        to.addVertex(x, y, z);
        corners++;
    }

    @Override public void setShade1i(int v) { outer.setShade1i(v); deep.setShade1i(v); }
    @Override public void setColor1i(int v) { outer.setColor1i(v); deep.setColor1i(v); }
    @Override public void lockColor() { outer.lockColor(); deep.lockColor(); }
    @Override public void setTextureUV(double u, double v) { outer.setTextureUV(u, v); deep.setTextureUV(u, v); }
    @Override public void setLightmapCoord1i(int v) { outer.setLightmapCoord1i(v); deep.setLightmapCoord1i(v); }
    @Override public void setNormal(float x, float y, float z) { outer.setNormal(x, y, z); deep.setNormal(x, y, z); }
    @Override public void setTranslation(double x, double y, double z) { outer.setTranslation(x, y, z); deep.setTranslation(x, y, z); }
    @Override public void offsetTranslation(double x, double y, double z) { outer.offsetTranslation(x, y, z); deep.offsetTranslation(x, y, z); }

    @Override public void startDrawing(DrawMode m) { outer.startDrawing(m); }
    @Override public void draw() { outer.draw(); }
    @Override public RenderBuffer record(int a, int b) { return outer.record(a, b); }
}
