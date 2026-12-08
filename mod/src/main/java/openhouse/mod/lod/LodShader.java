package openhouse.mod.lod;

public final class LodShader {
    private LodShader() { }

    static final String DECL =
        "uniform int ohLodPass;\n" +
        "uniform float ohLodNear;\n" +
        "uniform float ohLodFar;\n" +
        "float ohBayer(vec2 fc) {\n" +
        "    ivec2 q = ivec2(fc) & 7;\n" +
        "    int x = q.x, y = q.y ^ q.x;\n" +
        "    int v = ((y & 1) << 5) | ((x & 1) << 4) | ((y & 2) << 2) | ((x & 2) << 1) | ((y & 4) >> 1) | ((x & 4) >> 2);\n" +
        "    return (float(v) + 0.5) / 64.0;\n" +
        "}\n";
    static final String BODY =
        "    if (ohLodPass != 0) {\n" +
        "        float ohF = clamp((distance() - ohLodNear) / max(ohLodFar - ohLodNear, 0.001), 0.0, 1.0);\n" +
        "        float ohT = ohBayer(gl_FragCoord.xy);\n" +
        "        if (ohLodPass == 1 ? (ohF > ohT) : (ohF <= ohT)) discard;\n" +
        "    }\n";

    public static String patch(String path, String src) {
        if (src == null || path == null || !path.endsWith("terrain.fsh") || src.contains("ohLodPass")) return src;
        String main = "void main() {";
        int i = src.indexOf(main);
        if (i < 0 || !src.contains("float distance()")) return src;
        return src.substring(0, i) + DECL + main + "\n" + BODY + src.substring(i + main.length());
    }
}
