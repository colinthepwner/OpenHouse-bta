package openhouse.mod.beta.game;

public class MathHelper {
    public static final float[] SIN = new float[65536];
    static { for (int i = 0; i < 65536; i++) SIN[i] = (float) Math.sin(i * Math.PI * 2.0 / 65536.0); }
    public static final float sin(float f) { return SIN[(int) (f * 10430.378F) & 65535]; }
    public static final float cos(float f) { return SIN[(int) (f * 10430.378F + 16384.0F) & 65535]; }
    public static final float sqrt_float(float f) { return (float) Math.sqrt(f); }
    public static final float sqrt_double(double d) { return (float) Math.sqrt(d); }
    public static int floor_float(float f) { int i = (int) f; return f < i ? i - 1 : i; }
    public static int floor_double(double d) { int i = (int) d; return d < i ? i - 1 : i; }
    public static float abs(float f) { return f >= 0 ? f : -f; }
    public static double abs_max(double a, double b) { if (a < 0) a = -a; if (b < 0) b = -b; return a > b ? a : b; }
    public static int bucketInt(int a, int b) { return a < 0 ? -((-a - 1) / b) - 1 : a / b; }
    public static boolean stringNullOrLengthZero(String s) { return s == null || s.length() == 0; }
}
