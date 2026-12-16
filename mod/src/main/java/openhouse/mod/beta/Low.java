package openhouse.mod.beta;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.CustomValue;
import net.minecraft.core.lang.I18n;
import net.minecraft.core.world.World;
import net.minecraft.core.world.type.WorldType;
import net.minecraft.core.world.type.WorldTypes;

import java.util.ArrayList;
import java.util.List;

public final class Low {
    private static List<String> names;

    public static synchronized List<String> names() {
        if (names != null) return names;
        List<String> l = new ArrayList<>();
        for (ModContainer m : FabricLoader.getInstance().getAllMods()) {
            CustomValue v = m.getMetadata().getCustomValue("rubeb");
            if (v == null || v.getType() != CustomValue.CvType.OBJECT) continue;
            CustomValue low = v.getAsObject().get("low");
            if (low != null && low.getType() == CustomValue.CvType.BOOLEAN && low.getAsBoolean()) l.add(m.getMetadata().getName().replace(" (beta 1.7.3)", ""));
        }
        return names = l;
    }
    static String list() {
        List<String> l = names();
        return l.size() == 1 ? l.get(0) : String.join(", ", l.subList(0, l.size() - 1)) + " and " + l.get(l.size() - 1);
    }
    public static boolean fits(WorldType t) { return t == null || t.getMaxY(null) < 128; }

    public static String[] note(WorldType t) {
        if (names().isEmpty() || fits(t)) return null;
        boolean one = names().size() == 1;
        return new String[]{ list() + (one ? " only works" : " only work") + " in worlds 128 blocks high.", "Pick the " + type() + " world type if you want to play with " + (one ? "it." : "them.") };
    }
    static String type() {
        String k = WorldTypes.OVERWORLD_RETRO.getLanguageKey() + ".name", s = I18n.getInstance() == null ? k : I18n.getInstance().translateKey(k);
        return s.equals(k) ? "Retro" : s;
    }

    private static boolean said;

    public static void say(World w) {
        if (said || w == null) return;
        said = true;
        String[] n = note(w.getWorldType());
        if (n != null) Beta.log("!! " + n[0] + " This world is " + (w.getWorldType().getMaxY(w) + 1) + " high. To use " + (names().size() == 1 ? "it" : "them") + ", make a new world with the " + type() + " type (world-type=minecraft:overworld.retro in server.properties).");
    }
}
