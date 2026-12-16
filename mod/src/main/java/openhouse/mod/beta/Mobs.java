package openhouse.mod.beta;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.EntityDispatcher;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.util.collection.NamespaceID;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class Mobs {
    private Mobs() { }
    private static final Map<Class<?>, String> all = new LinkedHashMap<>();

    public static void load(String id, ClassLoader cl) {
        try (InputStream in = cl.getResourceAsStream("rubeb/" + id + "/mobs.txt")) {
            if (in == null) return;
            for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) try {
                Class<?> c = Class.forName(l.trim(), false, cl);
                if (Mob.class.isAssignableFrom(c) && !Player.class.isAssignableFrom(c)) all.put(c, id);
            } catch (Throwable ignored) { }
        } catch (java.io.IOException e) { Beta.log(id + " mobs: " + e); }
    }

    public static void rest() {
        EntityDispatcher d = EntityDispatcher.getInstance();
        all.forEach((c, id) -> { if (d.entryForClass(c.asSubclass(Entity.class)) == null) put(d, c.asSubclass(Entity.class), id); });
        all.clear();
    }
    private static <T extends Entity> void put(EntityDispatcher d, Class<T> c, String id) {
        String key = "class_" + c.getSimpleName().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "_"), lang = "entity.beta_" + id + "." + key + ".name";
        openhouse.mod.beta.ml.ModLoader.AddLocalization(lang, c.getSimpleName());

        d.addMapping(c, NamespaceID.getPermanent("beta_" + id, key), w -> w.isClientSide ? c.cast(BetaNet.make(c, w, 0, 0, 0)) : null, lang);
    }
}
