package openhouse.mod.beta.game;

import net.minecraft.client.render.EntityRendererDispatcher;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.world.World;

import java.util.HashMap;
import java.util.Map;

@SuppressWarnings({"rawtypes", "unchecked"})
public class RenderManager {
    public static RenderManager instance = new RenderManager();
    public Map entityRenderMap = new Drawn();
    public FontRenderer fontRenderer;
    public static double renderPosX, renderPosY, renderPosZ;
    public RenderEngine renderEngine = new RenderEngine();
    public ItemRenderer itemRenderer = new ItemRenderer(null);
    public World worldObj;
    public Mob livingPlayer;
    public GameSettings options;
    public float playerViewY, playerViewX;
    public double field_2500, field_2501, field_2502;

    public void look() {
        EntityRendererDispatcher d = EntityRendererDispatcher.instance;
        Minecraft mc = Minecraft.theMinecraft;
        worldObj = mc.field_2804; livingPlayer = mc.field_2806; renderEngine = mc.field_2814; fontRenderer = mc.field_2815; options = mc.field_2824;
        playerViewY = d.viewLerpYaw; playerViewX = d.viewLerpPitch; field_2500 = d.viewLerpPosX; field_2501 = d.viewLerpPosY; field_2502 = d.viewLerpPosZ;
        renderPosX = EntityRendererDispatcher.renderPosX; renderPosY = EntityRendererDispatcher.renderPosY; renderPosZ = EntityRendererDispatcher.renderPosZ;
    }

    public static final class Drawn extends HashMap {
        @Override public Object put(Object c, Object r) {
            Object was = super.put(c, r);
            if (EntityRendererDispatcher.instance != null) openhouse.mod.beta.client.BetaRenderers.put(EntityRendererDispatcher.instance, java.util.Collections.singletonMap(c, r));
            return was;
        }
        @Override public Object get(Object c) { Object r = super.get(c); return r != null || !(c instanceof Class) ? r : instance.getEntityClassRenderObject((Class) c); }
    }
    public Map put_in() { return entityRenderMap; }
    public final Map ours = new HashMap();

    public Render getEntityClassRenderObject(Class c) {
        Render r = (Render) ours.get(c);
        EntityRenderer b = EntityRendererDispatcher.instance.getRenderer(c);
        if (b == null) return null;
        if (b instanceof Render) return (Render) b;
        if (openhouse.mod.beta.client.BetaRenderers.players(b) != null) return openhouse.mod.beta.client.BetaRenderers.players(b);

        if (r == null) { r = Player.class.isAssignableFrom(c) ? new RenderPlayer() : new Other(c); r.init(c, EntityRendererDispatcher.instance); ours.put(c, r); }
        return r;
    }
    public Render getEntityRenderObject(Entity e) { return getEntityClassRenderObject(e.getClass()); }
    public void renderEntity(Entity e, float pt) { EntityRendererDispatcher.instance.renderEntity(GLRenderer.getTessellator(), e, pt); }
    public void renderEntityWithPosYaw(Entity e, double x, double y, double z, float yaw, float pt) {
        if (!openhouse.mod.beta.SEye.OLD && e instanceof net.minecraft.core.entity.player.Player) y -= openhouse.mod.beta.SEntity.get_yOffset(e);
        if (e != null) EntityRendererDispatcher.instance.renderEntityWithPosYaw(GLRenderer.getTessellator(), e, x, y, z, yaw, pt);
    }
    public void method_1916(World w) { worldObj = w; }
    public double method_1915(double x, double y, double z) { x -= field_2500; y -= field_2501; z -= field_2502; return x * x + y * y + z * z; }
    public FontRenderer getFontRenderer() { return fontRenderer != null ? fontRenderer : Minecraft.theMinecraft.field_2815; }

    static final class Other extends Render {
        final Class c;
        Other(Class c) { this.c = c; }
        @Override public void doRender(Entity e, double x, double y, double z, float yaw, float pt) {
            EntityRenderer b = EntityRendererDispatcher.instance.getRenderer(c);
            if (b != null && b != this) b.render(GLRenderer.getTessellator(), e, x, y, z, yaw, pt);
        }
    }
}
