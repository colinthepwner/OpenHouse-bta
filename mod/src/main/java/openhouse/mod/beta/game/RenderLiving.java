package openhouse.mod.beta.game;

import net.minecraft.client.render.renderer.CompareFunc;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.client.render.renderer.Shaders;
import net.minecraft.client.render.renderer.State;
import net.minecraft.client.render.shader.Shader;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.Mob;
import org.joml.Matrix4f;

public class RenderLiving extends Render {
    public ModelBase mainModel, renderPassModel;

    public RenderLiving(ModelBase m, float shadow) { mainModel = m; modelBase = m; shadowSize = shadow; }
    public void setRenderPassModel(ModelBase m) { renderPassModel = m; }

    @Override public void doRender(Entity e, double x, double y, double z, float yaw, float pt) {
        if (e instanceof Mob) doRenderLiving((Mob) e, x, y, z, yaw, pt);
    }

    static float lerp(float a, float b, float t) { return a + (b - a) * t; }
    static float lerp_rot(float a, float b, float t) {
        float d = b - a;
        while (d < -180) d += 360;
        while (d >= 180) d -= 360;
        return a + d * t;
    }

    public void doRenderLiving(Mob e, double x, double y, double z, float yaw, float pt) {
        Matrix4f m = GLRenderer.modelM4f();
        Matrix4f keep = new Matrix4f(m);
        GLRenderer.disableState(State.CULL_FACE);
        mainModel.onGround = method_820(e, pt);
        if (renderPassModel != null) renderPassModel.onGround = mainModel.onGround;
        mainModel.isRiding = e.isPassenger();
        if (renderPassModel != null) renderPassModel.isRiding = mainModel.isRiding;
        float body = lerp_rot(e.yBodyRotO, e.yBodyRot, pt);
        float head = lerp_rot(e.yRotO, e.yRot, pt);
        float pitch = lerp(e.xRotO, e.xRot, pt);
        method_826(e, x, y, z);
        float age = method_828(e, pt);
        rotateCorpse(e, age, body, pt);
        float s = 0.0625f;
        m.scale(-1f, -1f, 1f);
        preRenderCallback(e, pt);
        m.translate(0f, -24f * s - 0.0078125f, 0f);
        float amt = e.walkAnimSpeedO + (e.walkAnimSpeed - e.walkAnimSpeedO) * pt;
        float swing = e.walkAnimPos - e.walkAnimSpeed * (1f - pt);
        if (amt > 1f) amt = 1f;
        skin(e);
        mainModel.setLivingAnimations(e, swing, amt, pt);
        mainModel.render(swing, amt, age, head - body, pitch, s);
        for (int pass = 0; pass < 4; pass++) {
            if (!shouldRenderPass(e, pass, pt) || renderPassModel == null) continue;
            renderPassModel.render(swing, amt, age, head - body, pitch, s);
            GLRenderer.disableState(State.BLEND);
            GLRenderer.setColor4f(1f, 1f, 1f, 1f);
        }
        renderEquippedItems(e, pt);

        float bright = e.getBrightness(pt);
        int mul = getColorMultiplier(e, bright, pt);
        if (((mul >>> 24) & 255) > 0 || e.hurtTime > 0 || e.deathTime > 0) {
            Shader old = GLRenderer.getShader();
            GLRenderer.setShader(Shaders.COLOR_WORLD);
            GLRenderer.enableState(State.BLEND);
            GLRenderer.setDepthFunc(CompareFunc.EQUAL);
            if (e.hurtTime > 0 || e.deathTime > 0) {
                GLRenderer.setColor4f(bright, 0f, 0f, 0.4f);
                mainModel.render(swing, amt, age, head - body, pitch, s);
                for (int pass = 0; pass < 4; pass++) if (method_819(e, pass, pt) && renderPassModel != null) renderPassModel.render(swing, amt, age, head - body, pitch, s);
            }
            if (((mul >>> 24) & 255) > 0) {
                GLRenderer.setColor4f(((mul >> 16) & 255) / 255f, ((mul >> 8) & 255) / 255f, (mul & 255) / 255f, ((mul >>> 24) & 255) / 255f);
                mainModel.render(swing, amt, age, head - body, pitch, s);
                for (int pass = 0; pass < 4; pass++) if (method_819(e, pass, pt) && renderPassModel != null) renderPassModel.render(swing, amt, age, head - body, pitch, s);
            }
            GLRenderer.setDepthFunc(CompareFunc.LESS_EQUAL);
            GLRenderer.disableState(State.BLEND);
            GLRenderer.setShader(old);
        }
        GLRenderer.setColor4f(1f, 1f, 1f, 1f);
        GLRenderer.enableState(State.CULL_FACE);
        m.set(keep);
        passSpecialRender(e, x, y, z);
    }

    public void skin(Mob e) { loadDownloadableImageTexture(openhouse.mod.beta.SEntity.get_skinUrl(e), e.getEntityTexture()); }

    public void method_826(Mob e, double x, double y, double z) { GLRenderer.modelM4f().translate((float) x, (float) y, (float) z); }
    public void rotateCorpse(Mob e, float age, float body, float pt) {
        Matrix4f m = GLRenderer.modelM4f();
        m.rotateY((float) Math.toRadians(180f - body));
        if (e.deathTime > 0) {
            float f = (e.deathTime + pt - 1f) / 20f * 1.6f;
            f = (float) Math.sqrt(f);
            if (f > 1f) f = 1f;
            m.rotateZ((float) Math.toRadians(f * getDeathMaxRotation(e)));
        }
    }

    public float method_820(Mob e, float pt) { return e.getSwingProgress(pt); }
    public float method_828(Mob e, float pt) { return e.tickCount + pt; }
    public void renderEquippedItems(Mob e, float pt) { }
    public boolean method_819(Mob e, int pass, float pt) { return shouldRenderPass(e, pass, pt); }
    public boolean shouldRenderPass(Mob e, int pass, float pt) { return false; }
    public float getDeathMaxRotation(Mob e) { return 90f; }
    public int getColorMultiplier(Mob e, float bright, float pt) { return 0; }
    public void preRenderCallback(Mob e, float pt) { }
    public void passSpecialRender(Mob e, double x, double y, double z) { }
    public void renderLivingLabel(Mob e, String s, double x, double y, double z, int dist) { renderLivingLabel(GLRenderer.getTessellator(), e, s, x, y, z, dist, false); }
}
