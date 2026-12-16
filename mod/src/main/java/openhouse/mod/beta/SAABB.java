package openhouse.mod.beta;

import net.minecraft.core.util.phys.AABB;
import net.minecraft.core.util.phys.Vec3;
import openhouse.mod.beta.game.MovingObjectPosition;

public final class SAABB {
    private SAABB() { }
    static AABB box(double a, double b, double c, double d, double e, double f) { return AABB.getPermanentBB(a, b, c, d, e, f); }
    public static AABB make(double a, double b, double c, double d, double e, double f) { return box(a, b, c, d, e, f); }
    public static AABB getBoundingBox(double a, double b, double c, double d, double e, double f) { return box(a, b, c, d, e, f); }
    public static AABB getBoundingBoxFromPool(double a, double b, double c, double d, double e, double f) { return box(a, b, c, d, e, f); }
    public static void clearBoundingBoxPool() { }
    public static void method_105() { }
    public static AABB setBounds(AABB b, double x0, double y0, double z0, double x1, double y1, double z1) { b.minX = x0; b.minY = y0; b.minZ = z0; b.maxX = x1; b.maxY = y1; b.maxZ = z1; SEntity.box_moved(b); return b; }

    public static void set_minX(AABB b, double v) { b.minX = v; SEntity.box_moved(b); }
    public static void set_minY(AABB b, double v) { b.minY = v; SEntity.box_moved(b); }
    public static void set_minZ(AABB b, double v) { b.minZ = v; SEntity.box_moved(b); }
    public static void set_maxX(AABB b, double v) { b.maxX = v; SEntity.box_moved(b); }
    public static void set_maxY(AABB b, double v) { b.maxY = v; SEntity.box_moved(b); }
    public static void set_maxZ(AABB b, double v) { b.maxZ = v; SEntity.box_moved(b); }
    public static AABB addCoord(AABB b, double x, double y, double z) {
        return box(b.minX + Math.min(x, 0), b.minY + Math.min(y, 0), b.minZ + Math.min(z, 0), b.maxX + Math.max(x, 0), b.maxY + Math.max(y, 0), b.maxZ + Math.max(z, 0));
    }
    public static AABB expand(AABB b, double x, double y, double z) { return box(b.minX - x, b.minY - y, b.minZ - z, b.maxX + x, b.maxY + y, b.maxZ + z); }
    public static AABB method_104(AABB b, double x, double y, double z) { return box(b.minX + x, b.minY + y, b.minZ + z, b.maxX - x, b.maxY - y, b.maxZ - z); }
    public static AABB getOffsetBoundingBox(AABB b, double x, double y, double z) { return box(b.minX + x, b.minY + y, b.minZ + z, b.maxX + x, b.maxY + y, b.maxZ + z); }
    public static AABB offset(AABB b, double x, double y, double z) { b.minX += x; b.minY += y; b.minZ += z; b.maxX += x; b.maxY += y; b.maxZ += z; SEntity.box_moved(b); return b; }
    public static AABB copy(AABB b) { return box(b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ); }
    public static void setBB(AABB b, AABB o) { setBounds(b, o.minX, o.minY, o.minZ, o.maxX, o.maxY, o.maxZ); }
    public static double getAverageEdgeLength(AABB b) { return (b.maxX - b.minX + b.maxY - b.minY + b.maxZ - b.minZ) / 3.0; }
    public static boolean intersectsWith(AABB b, AABB o) {
        return o.maxX > b.minX && o.minX < b.maxX && o.maxY > b.minY && o.minY < b.maxY && o.maxZ > b.minZ && o.minZ < b.maxZ;
    }
    public static boolean isVecInside(AABB b, Vec3 v) { return v.x > b.minX && v.x < b.maxX && v.y > b.minY && v.y < b.maxY && v.z > b.minZ && v.z < b.maxZ; }
    public static double calculateXOffset(AABB b, AABB o, double d) {
        if (o.maxY <= b.minY || o.minY >= b.maxY || o.maxZ <= b.minZ || o.minZ >= b.maxZ) return d;
        if (d > 0 && o.maxX <= b.minX) d = Math.min(d, b.minX - o.maxX);
        if (d < 0 && o.minX >= b.maxX) d = Math.max(d, b.maxX - o.minX);
        return d;
    }
    public static double calculateYOffset(AABB b, AABB o, double d) {
        if (o.maxX <= b.minX || o.minX >= b.maxX || o.maxZ <= b.minZ || o.minZ >= b.maxZ) return d;
        if (d > 0 && o.maxY <= b.minY) d = Math.min(d, b.minY - o.maxY);
        if (d < 0 && o.minY >= b.maxY) d = Math.max(d, b.maxY - o.minY);
        return d;
    }
    public static double calculateZOffset(AABB b, AABB o, double d) {
        if (o.maxX <= b.minX || o.minX >= b.maxX || o.maxY <= b.minY || o.minY >= b.maxY) return d;
        if (d > 0 && o.maxZ <= b.minZ) d = Math.min(d, b.minZ - o.maxZ);
        if (d < 0 && o.minZ >= b.maxZ) d = Math.max(d, b.maxZ - o.minZ);
        return d;
    }

    public static MovingObjectPosition method_89(AABB b, Vec3 a, Vec3 o) {
        Vec3[] hit = {
            SVec3.getIntermediateWithYValue(a, o, b.minY), SVec3.getIntermediateWithYValue(a, o, b.maxY),
            SVec3.getIntermediateWithZValue(a, o, b.minZ), SVec3.getIntermediateWithZValue(a, o, b.maxZ),
            SVec3.getIntermediateWithXValue(a, o, b.minX), SVec3.getIntermediateWithXValue(a, o, b.maxX) };
        Vec3 best = null; int side = -1;

        int[] order = { 4, 5, 0, 1, 2, 3 };
        for (int s : order) {
            Vec3 v = hit[s];
            if (v == null) continue;
            boolean in = s < 2 ? v.x >= b.minX && v.x <= b.maxX && v.z >= b.minZ && v.z <= b.maxZ
                : s < 4 ? v.x >= b.minX && v.x <= b.maxX && v.y >= b.minY && v.y <= b.maxY
                : v.y >= b.minY && v.y <= b.maxY && v.z >= b.minZ && v.z <= b.maxZ;
            if (in && (best == null || SVec3.squareDistanceTo(a, v) < SVec3.squareDistanceTo(a, best))) { best = v; side = s; }
        }
        return best == null ? null : new MovingObjectPosition(0, 0, 0, side, best);
    }
}
