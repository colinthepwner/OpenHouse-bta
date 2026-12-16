package openhouse.mod.beta.game;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.util.phys.HitResult;
import net.minecraft.core.util.phys.Vec3;

public class MovingObjectPosition {
    public EnumMovingObjectType typeOfHit;
    public int blockX, blockY, blockZ, sideHit, subHit = -1;
    public Vec3 hitVec;
    public Entity entityHit;

    public MovingObjectPosition(int x, int y, int z, int side, Vec3 v) {
        typeOfHit = EnumMovingObjectType.TILE; blockX = x; blockY = y; blockZ = z; sideHit = side;
        hitVec = Vec3.getPermanentVec3(v.x, v.y, v.z);
    }
    public MovingObjectPosition(Entity e) {
        typeOfHit = EnumMovingObjectType.ENTITY; entityHit = e;
        hitVec = Vec3.getPermanentVec3(e.x, e.y, e.z);
    }

    public static MovingObjectPosition of(HitResult h) {
        if (h == null) return null;
        Vec3 v = Vec3.getPermanentVec3(h.location.x(), h.location.y(), h.location.z());
        if (h instanceof HitResult.Entity) { MovingObjectPosition m = new MovingObjectPosition(((HitResult.Entity) h).entity); m.hitVec = v; return m; }
        if (h instanceof HitResult.Tile) { HitResult.Tile t = (HitResult.Tile) h; return new MovingObjectPosition(t.tilePos.x(), t.tilePos.y(), t.tilePos.z(), t.side == null ? -1 : t.side.id, v); }
        if (h instanceof HitResult.Clip) { HitResult.Clip c = (HitResult.Clip) h; return new MovingObjectPosition(0, 0, 0, c.side == null ? -1 : c.side.id, v); }
        return new MovingObjectPosition(0, 0, 0, -1, v);
    }
}
