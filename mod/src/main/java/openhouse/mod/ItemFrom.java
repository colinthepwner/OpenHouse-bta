package openhouse.mod;

import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.item.ItemStack;

public final class ItemFrom {
    private ItemFrom() { }

    static final ConcurrentHashMap<String, String> names = new ConcurrentHashMap<>();

    public static String desc(ItemStack s) {
        String p = Patches.desc(s);
        if (!p.isEmpty()) return p;
        String n = name(s);
        if (n.isEmpty()) return n;
        String d = ItemDesc.of(s);
        return d.isEmpty() ? n : d;
    }

    public static String name(ItemStack s) {
        String n = "";
        try { n = of(s.getItem().namespaceID.namespace()); } catch (Throwable ignored) { }
        if (!n.isEmpty()) return n;
        try {
            String[] k = s.getItemKey().split("\\.");
            return k.length > 2 ? of(k[1]) : "";
        } catch (Throwable t) { return ""; }
    }

    static String of(String id) {
        if (id == null || id.isEmpty() || id.equals("minecraft")) return "";
        return names.computeIfAbsent(id, k -> {
            try { return FabricLoader.getInstance().getModContainer(k).map(c -> c.getMetadata().getName().replace(" (beta 1.7.3)", "")).orElse(""); }
            catch (Throwable t) { return ""; }
        });
    }
}
