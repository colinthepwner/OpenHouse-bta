package openhouse.mod.beta.client;

import net.minecraft.client.render.EntityRendererDispatcher;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import openhouse.mod.beta.Beta;
import openhouse.mod.beta.game.Render;
import openhouse.mod.beta.game.RenderManager;
import openhouse.mod.beta.ml.BaseMod;
import openhouse.mod.beta.ml.ModLoader;

import java.util.HashMap;
import java.util.Map;

public final class BetaRenderers {
    private BetaRenderers() { }

    public interface Table { Map openhouse$renderers(); }

    public static Render players(EntityRenderer<?> r) { return r instanceof BetaPlayer ? ((BetaPlayer) r).r : null; }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void add(EntityRendererDispatcher d) {
        for (BaseMod b : ModLoader.getLoadedMods()) {
            Map m = new HashMap();
            try { b.AddRenderer(m); } catch (Throwable t) { Beta.log(b + " AddRenderer: " + t); continue; }
            put(d, m);
        }
        put(d, RenderManager.instance.put_in());
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void put(EntityRendererDispatcher d, Map m) {
        for (Object o : m.entrySet()) {
            Map.Entry e = (Map.Entry) o;
            if (!(e.getKey() instanceof Class) || !Entity.class.isAssignableFrom((Class) e.getKey())) continue;
            if (!(e.getValue() instanceof EntityRenderer)) { Beta.log_once("renderer for " + e.getKey() + " isn't one bta can use (" + e.getValue() + ")"); continue; }
            Class c = (Class) e.getKey();
            EntityRenderer r = (EntityRenderer) e.getValue();
            if (r instanceof Render) {
                ((Render) r).setRenderManager(RenderManager.instance);
                if (Player.class.isAssignableFrom(c)) r = new BetaPlayer((Render) r);
            }
            try {
                EntityRenderer was = d.getRenderer(c);
                d.assignRenderer(c, r);

                for (Map.Entry k : (java.util.Set<Map.Entry>) ((Table) (Object) d).openhouse$renderers().entrySet()) if (k.getValue() == was && c.isAssignableFrom((Class) k.getKey())) k.setValue(r);
            } catch (Throwable t) { Beta.log("renderer for " + c + ": " + t); }
        }
    }
}
