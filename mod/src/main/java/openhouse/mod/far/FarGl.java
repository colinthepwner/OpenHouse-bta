package openhouse.mod.far;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import org.lwjgl.opengl.GL41;

final class FarGl {
    static final String VS = "#version 150\n"
            + "in vec3 p;\nin vec4 c;\nin uvec4 k;\nin uvec2 k2;\n"
            + "uniform mat4 pv;\nuniform vec3 off;\nuniform float pull;\n"
            + "out vec4 col;\nout vec3 rel;\nout vec3 lp;\nflat out uvec4 kk;\nflat out uvec2 kd;\n"

            + "void main() { rel = p + off; lp = p; col = c; kk = k; kd = k2; float l = length(rel); vec3 q = l > 2.0 ? rel * (1.0 - pull / l) : rel; gl_Position = pv * vec4(q, 1.0); }\n";

    static final String FS = "#version 150\n"
            + "in vec4 col;\nin vec3 rel;\nin vec3 lp;\nflat in uvec4 kk;\nflat in uvec2 kd;\nout vec4 o;\n"
            + "uniform sampler2D mask;\nuniform sampler2D light;\nuniform sampler2D atlas;\nuniform sampler2D amask;\nuniform sampler2D icons;\n"
            + "uniform vec2 moff;\nuniform int msz;\n"
            + "uniform vec4 fogc;\nuniform int fogm;\nuniform vec3 fogp;\nuniform vec2 dith;\nuniform int ov;\n"
            + "const float BY[16] = float[16](0., 8., 2., 10., 12., 4., 14., 6., 3., 11., 1., 9., 15., 7., 13., 5.);\n"
            + "void main() {\n"

            + "  if (dith.x < 1.0 || dith.y > 0.5) { ivec2 bi = ivec2(gl_FragCoord.xy) & 3; float b = (BY[bi.y * 4 + bi.x] + 0.5) / 16.0; if (dith.y > 0.5 ? b < dith.x : b >= dith.x) discard; }\n"
            + "  ivec2 q = ivec2(floor((rel.xz + moff) / 16.0));\n"

            + "  int mk = q.x >= 0 && q.y >= 0 && q.x < msz && q.y < msz ? int(texelFetch(mask, q, 0).r * 255.0 + 0.5) : 0;\n"
            + "  if (mk == 255 || (ov > 0 && mk < 128)) discard;\n"
            + "  if (mk >= 128) { ivec2 hi = ivec2(gl_FragCoord.xy) & 3; if ((BY[hi.y * 4 + hi.x] + 0.5) / 16.0 < float(mk - 128) / 100.0) discard; }\n"
            + "  if (mk == 96 && kd.y == 1u && (kk.z & 3u) == 0u) discard;\n"
            + "  vec3 sky = texture(light, vec2(0.5 / 16.0, 15.5 / 16.0)).rgb;\n"
            + "  vec3 c3 = col.rgb * col.a * sky;\n"
            + "  if (kk.x != 0u) {\n"
            + "    uint face = kk.z & 3u;\n"
            + "    vec2 t2 = face == 0u ? lp.xz : face == 1u ? vec2(lp.z, -lp.y) : vec2(lp.x, -lp.y);\n"
            + "    uint key = kk.x; bool tinted = true;\n"

            + "    float dep = float(kk.w) / 16.0 - lp.y;\n"
            + "    if (face != 0u && kd.x != 0u && dep > float(kd.y)) { key = kd.x; }\n"
            + "    else if (face != 0u && kk.y != 0u && dep > 1.0) { key = kk.y; }\n"
            + "    ivec2 at = ivec2(int(key & 127u) * 3, int(key >> 7u));\n"
            + "    vec4 ic = texelFetch(icons, at, 0);\n"
            + "    vec3 tn = tinted ? col.rgb : vec3(1.0);\n"
            + "    vec2 uv = ic.xy + fract(t2) * ic.zw;\n"
            + "    vec2 gx = dFdx(t2) * ic.zw, gy = dFdy(t2) * ic.zw;\n"
            + "    vec4 tx = textureGrad(atlas, uv, gx, gy);\n"
            + "    float m = textureGrad(amask, uv, gx, gy).r;\n"
            + "    vec3 top = tx.rgb * mix(vec3(1.0), tn, m);\n"
            + "    if (face == 0u && kk.y != 0u) {\n"

            + "      vec4 fi = texelFetch(icons, ivec2(int(kk.y & 127u) * 3, int(kk.y >> 7u)), 0);\n"
            + "      vec2 fuv = fi.xy + fract(t2) * fi.zw;\n"
            + "      vec3 fc = textureGrad(atlas, fuv, dFdx(t2) * fi.zw, dFdy(t2) * fi.zw).rgb;\n"
            + "      float fl = float(kk.z >> 2u);\n"
            + "      vec3 flit = fc * texture(light, vec2(0.5 / 16.0, (fl + 0.5) / 16.0)).rgb;\n"
            + "      c3 = mix(flit, top * sky, tx.a) * col.a;\n"
            + "    } else {\n"

            + "      if (tx.a < 0.5) top = (texelFetch(icons, at + ivec2(1, 0), 0).rgb + texelFetch(icons, at + ivec2(2, 0), 0).rgb * tn) * 0.55;\n"
            + "      c3 = top * col.a * sky;\n"
            + "    }\n"
            + "  }\n"
            + "  float d = length(rel), f = 0.0;\n"
            + "  if (fogm == 0) f = 1.0 - clamp((fogp.y - d) / (fogp.y - fogp.x), 0.0, 1.0);\n"
            + "  else if (fogm == 1) f = 1.0 - clamp(exp(-fogp.z * d), 0.0, 1.0);\n"
            + "  else if (fogm == 2) { float e = fogp.z * d; f = 1.0 - clamp(exp2(e * e * -1.442695), 0.0, 1.0); }\n"
            + "  o = vec4(mix(c3, fogc.rgb, f), 1.0);\n"
            + "  if (ov == 2) o.rgb = vec3(1.0, 0.0, 0.0);\n"
            + "}\n";

    int prog, ibo, ibo_quads, mask_tex, mask_w, icon_tex;
    FarColors icons_of;
    int u_pv, u_off, u_mask, u_light, u_atlas, u_amask, u_icons, u_moff, u_msz, u_fogc, u_fogm, u_fogp, u_dith, u_ov, u_pull;
    final FloatBuffer mat = ByteBuffer.allocateDirect(64).order(ByteOrder.nativeOrder()).asFloatBuffer();
    ByteBuffer mask_buf;

    static int sh(int type, String src) {
        int s = GL41.glCreateShader(type);
        GL41.glShaderSource(s, src);
        GL41.glCompileShader(s);
        if (GL41.glGetShaderi(s, GL41.GL_COMPILE_STATUS) == 0) { String l = GL41.glGetShaderInfoLog(s); GL41.glDeleteShader(s); throw new IllegalStateException(l); }
        return s;
    }

    void init() {
        int v = sh(GL41.GL_VERTEX_SHADER, VS), f;
        try { f = sh(GL41.GL_FRAGMENT_SHADER, FS); } catch (RuntimeException e) { GL41.glDeleteShader(v); throw e; }
        prog = GL41.glCreateProgram();
        GL41.glAttachShader(prog, v); GL41.glAttachShader(prog, f);
        GL41.glBindAttribLocation(prog, 0, "p"); GL41.glBindAttribLocation(prog, 1, "c"); GL41.glBindAttribLocation(prog, 2, "k"); GL41.glBindAttribLocation(prog, 3, "k2");
        GL41.glBindFragDataLocation(prog, 0, "o");
        GL41.glLinkProgram(prog);
        GL41.glDeleteShader(v); GL41.glDeleteShader(f);
        if (GL41.glGetProgrami(prog, GL41.GL_LINK_STATUS) == 0) { String l = GL41.glGetProgramInfoLog(prog); GL41.glDeleteProgram(prog); prog = 0; throw new IllegalStateException(l); }
        u_pv = GL41.glGetUniformLocation(prog, "pv"); u_off = GL41.glGetUniformLocation(prog, "off");
        u_mask = GL41.glGetUniformLocation(prog, "mask"); u_light = GL41.glGetUniformLocation(prog, "light");
        u_atlas = GL41.glGetUniformLocation(prog, "atlas"); u_amask = GL41.glGetUniformLocation(prog, "amask"); u_icons = GL41.glGetUniformLocation(prog, "icons");
        u_moff = GL41.glGetUniformLocation(prog, "moff"); u_msz = GL41.glGetUniformLocation(prog, "msz");
        u_fogc = GL41.glGetUniformLocation(prog, "fogc"); u_fogm = GL41.glGetUniformLocation(prog, "fogm"); u_fogp = GL41.glGetUniformLocation(prog, "fogp"); u_dith = GL41.glGetUniformLocation(prog, "dith");
        u_ov = GL41.glGetUniformLocation(prog, "ov"); u_pull = GL41.glGetUniformLocation(prog, "pull");
        mask_tex = GL41.glGenTextures();
        icon_tex = GL41.glGenTextures();
    }

    boolean need_ibo(int quads) {
        if (quads <= ibo_quads) return false;
        int n = Math.max(quads, Math.max(4096, ibo_quads * 2));
        IntBuffer ib = ByteBuffer.allocateDirect(n * 24).order(ByteOrder.nativeOrder()).asIntBuffer();
        for (int i = 0; i < n; i++) { int b = i * 4; ib.put(b).put(b + 1).put(b + 2).put(b).put(b + 2).put(b + 3); }
        ib.flip();
        if (ibo == 0) ibo = GL41.glGenBuffers();
        GL41.glBindBuffer(GL41.GL_ELEMENT_ARRAY_BUFFER, ibo);
        GL41.glBufferData(GL41.GL_ELEMENT_ARRAY_BUFFER, ib, GL41.GL_STATIC_DRAW);
        ibo_quads = n;
        return true;
    }

    void attribs(int vbo) {
        GL41.glBindBuffer(GL41.GL_ARRAY_BUFFER, vbo);
        GL41.glEnableVertexAttribArray(0);
        GL41.glVertexAttribPointer(0, 3, GL41.GL_FLOAT, false, FarMesh.STRIDE, 0L);
        GL41.glEnableVertexAttribArray(1);
        GL41.glVertexAttribPointer(1, 4, GL41.GL_UNSIGNED_BYTE, true, FarMesh.STRIDE, 12L);
        GL41.glEnableVertexAttribArray(2);
        GL41.glVertexAttribIPointer(2, 4, GL41.GL_UNSIGNED_SHORT, FarMesh.STRIDE, 16L);
        GL41.glEnableVertexAttribArray(3);
        GL41.glVertexAttribIPointer(3, 2, GL41.GL_UNSIGNED_SHORT, FarMesh.STRIDE, 24L);
        GL41.glBindBuffer(GL41.GL_ELEMENT_ARRAY_BUFFER, ibo);
    }

    void mask(byte[] m, int w) {
        int pw = (w + 3) & ~3;
        if (mask_buf == null || mask_buf.capacity() < pw * w) mask_buf = ByteBuffer.allocateDirect(Math.max(pw * w, 4096));
        mask_buf.clear();
        for (int z = 0; z < w; z++) { for (int x = 0; x < w; x++) mask_buf.put(m[z * w + x]); for (int x = w; x < pw; x++) mask_buf.put((byte) 0); }
        mask_buf.flip();
        GL41.glBindTexture(GL41.GL_TEXTURE_2D, mask_tex);
        if (mask_w != pw * 1000 + w) {
            GL41.glTexImage2D(GL41.GL_TEXTURE_2D, 0, GL41.GL_R8, pw, w, 0, GL41.GL_RED, GL41.GL_UNSIGNED_BYTE, mask_buf);
            GL41.glTexParameteri(GL41.GL_TEXTURE_2D, GL41.GL_TEXTURE_MIN_FILTER, GL41.GL_NEAREST);
            GL41.glTexParameteri(GL41.GL_TEXTURE_2D, GL41.GL_TEXTURE_MAG_FILTER, GL41.GL_NEAREST);
            GL41.glTexParameteri(GL41.GL_TEXTURE_2D, GL41.GL_TEXTURE_MAX_LEVEL, 0);
            mask_w = pw * 1000 + w;
        } else GL41.glTexSubImage2D(GL41.GL_TEXTURE_2D, 0, 0, 0, pw, w, GL41.GL_RED, GL41.GL_UNSIGNED_BYTE, mask_buf);
    }

    void icons(FarColors fc) {
        GL41.glBindTexture(GL41.GL_TEXTURE_2D, icon_tex);
        if (icons_of == fc) return;
        icons_of = fc;
        int n = fc.slots.size() + 1, rows = Math.max(1, (n + 127) / 128);
        FloatBuffer fb = ByteBuffer.allocateDirect(384 * rows * 16).order(ByteOrder.nativeOrder()).asFloatBuffer();
        fb.put(fc.uv, 0, Math.min(fc.uv.length, n * 12));
        fb.position(0);
        GL41.glTexImage2D(GL41.GL_TEXTURE_2D, 0, GL41.GL_RGBA32F, 384, rows, 0, GL41.GL_RGBA, GL41.GL_FLOAT, fb);
        GL41.glTexParameteri(GL41.GL_TEXTURE_2D, GL41.GL_TEXTURE_MIN_FILTER, GL41.GL_NEAREST);
        GL41.glTexParameteri(GL41.GL_TEXTURE_2D, GL41.GL_TEXTURE_MAG_FILTER, GL41.GL_NEAREST);
        GL41.glTexParameteri(GL41.GL_TEXTURE_2D, GL41.GL_TEXTURE_MAX_LEVEL, 0);
    }

    void free() {
        if (prog != 0) GL41.glDeleteProgram(prog);
        if (ibo != 0) GL41.glDeleteBuffers(ibo);
        if (mask_tex != 0) GL41.glDeleteTextures(mask_tex);
        if (icon_tex != 0) GL41.glDeleteTextures(icon_tex);
        icons_of = null;
        prog = ibo = mask_tex = icon_tex = 0; ibo_quads = 0; mask_w = 0;
    }
}
