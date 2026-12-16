package openhouse.mod.beta;

import net.minecraft.core.util.phys.Vec3;
import openhouse.mod.beta.game.MathHelper;

public final class SVec3 {
    private SVec3() { }
    public static Vec3 make(double x, double y, double z) { return Vec3.getPermanentVec3(x, y, z); }
    public static Vec3 createVector(double x, double y, double z) { return Vec3.getPermanentVec3(x, y, z); }
    public static Vec3 createVectorHelper(double x, double y, double z) { return Vec3.getPermanentVec3(x, y, z); }
    public static Vec3 of(org.joml.Vector3dc v) { return v == null ? null : Vec3.getPermanentVec3(v.x(), v.y(), v.z()); }
    public static org.joml.Vector3d joml(Vec3 v) { return v == null ? null : new org.joml.Vector3d(v.x, v.y, v.z); }
    public static void initialize() { }
    public static void method_1305() { }
    public static double get_xCoord(Vec3 v) { return v.x; }
    public static double get_yCoord(Vec3 v) { return v.y; }
    public static double get_zCoord(Vec3 v) { return v.z; }
    public static void set_xCoord(Vec3 v, double d) { v.x = d; }
    public static void set_yCoord(Vec3 v, double d) { v.y = d; }
    public static void set_zCoord(Vec3 v, double d) { v.z = d; }
    public static Vec3 setComponents(Vec3 v, double x, double y, double z) { v.x = x; v.y = y; v.z = z; return v; }
    public static Vec3 subtract(Vec3 v, Vec3 o) { return Vec3.getPermanentVec3(o.x - v.x, o.y - v.y, o.z - v.z); }
    public static Vec3 normalize(Vec3 v) {
        double d = MathHelper.sqrt_double(v.x * v.x + v.y * v.y + v.z * v.z);
        return d < 1.0E-4 ? Vec3.getPermanentVec3(0, 0, 0) : Vec3.getPermanentVec3(v.x / d, v.y / d, v.z / d);
    }
    public static Vec3 crossProduct(Vec3 v, Vec3 o) { return Vec3.getPermanentVec3(v.y * o.z - v.z * o.y, v.z * o.x - v.x * o.z, v.x * o.y - v.y * o.x); }
    public static Vec3 addVector(Vec3 v, double x, double y, double z) { return Vec3.getPermanentVec3(v.x + x, v.y + y, v.z + z); }
    public static double distanceTo(Vec3 v, Vec3 o) { return MathHelper.sqrt_double(squareDistanceTo(v, o)); }
    public static double squareDistanceTo(Vec3 v, Vec3 o) { double x = o.x - v.x, y = o.y - v.y, z = o.z - v.z; return x * x + y * y + z * z; }
    public static double squareDistanceTo(Vec3 v, double x, double y, double z) { x -= v.x; y -= v.y; z -= v.z; return x * x + y * y + z * z; }
    public static double lengthVector(Vec3 v) { return MathHelper.sqrt_double(v.x * v.x + v.y * v.y + v.z * v.z); }
    public static Vec3 getIntermediateWithXValue(Vec3 v, Vec3 o, double at) {
        double dx = o.x - v.x, dy = o.y - v.y, dz = o.z - v.z;
        if (dx * dx < 1.0E-7F) return null;
        double t = (at - v.x) / dx;
        return t < 0 || t > 1 ? null : Vec3.getPermanentVec3(v.x + dx * t, v.y + dy * t, v.z + dz * t);
    }
    public static Vec3 getIntermediateWithYValue(Vec3 v, Vec3 o, double at) {
        double dx = o.x - v.x, dy = o.y - v.y, dz = o.z - v.z;
        if (dy * dy < 1.0E-7F) return null;
        double t = (at - v.y) / dy;
        return t < 0 || t > 1 ? null : Vec3.getPermanentVec3(v.x + dx * t, v.y + dy * t, v.z + dz * t);
    }
    public static Vec3 getIntermediateWithZValue(Vec3 v, Vec3 o, double at) {
        double dx = o.x - v.x, dy = o.y - v.y, dz = o.z - v.z;
        if (dz * dz < 1.0E-7F) return null;
        double t = (at - v.z) / dz;
        return t < 0 || t > 1 ? null : Vec3.getPermanentVec3(v.x + dx * t, v.y + dy * t, v.z + dz * t);
    }
    public static void rotateAroundX(Vec3 v, float a) {
        float c = MathHelper.cos(a), s = MathHelper.sin(a);
        double y = v.y * c + v.z * s, z = v.z * c - v.y * s;
        v.y = y; v.z = z;
    }
    public static void rotateAroundY(Vec3 v, float a) {
        float c = MathHelper.cos(a), s = MathHelper.sin(a);
        double x = v.x * c + v.z * s, z = v.z * c - v.x * s;
        v.x = x; v.z = z;
    }
}
