package openhouse.mod.beta.game;

import net.minecraft.core.util.phys.Vec3;

public class PositionTextureVertex {
    public Vec3 vector3D;
    public float texturePositionX, texturePositionY;
    public PositionTextureVertex(float x, float y, float z, float u, float v) { this(Vec3.getPermanentVec3(x, y, z), u, v); }
    public PositionTextureVertex(PositionTextureVertex o, float u, float v) { this(o.vector3D, u, v); }
    public PositionTextureVertex(Vec3 p, float u, float v) { vector3D = p; texturePositionX = u; texturePositionY = v; }
    public PositionTextureVertex setTexturePosition(float u, float v) { return new PositionTextureVertex(this, u, v); }
}
