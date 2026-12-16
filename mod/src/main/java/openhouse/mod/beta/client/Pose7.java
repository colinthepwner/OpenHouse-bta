package openhouse.mod.beta.client;

import net.minecraft.client.render.item.model.ItemModelStandard;
import openhouse.mod.beta.Beta;

final class Pose7 {
    private Pose7() { }
    static void tool(ItemModelStandard m) {
        try { ItemModelStandard.class.getMethod("setFull3D").invoke(m); } catch (Throwable t) { Beta.log_once("held like a tool: " + t); }
    }
    static boolean like_tool(ItemModelStandard m) {
        try { java.lang.reflect.Field f = ItemModelStandard.class.getDeclaredField("bFull3D"); f.setAccessible(true); return f.getBoolean(m); } catch (Throwable t) { return false; }
    }
}
