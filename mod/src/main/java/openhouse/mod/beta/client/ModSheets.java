package openhouse.mod.beta.client;

import net.minecraft.client.render.texture.stitcher.IconCoordinate;
import net.minecraft.client.render.texture.stitcher.TextureRegistry;
import net.minecraft.core.item.Item;
import openhouse.mod.beta.forge.ITextureProvider;
import openhouse.mod.beta.game.Block;
import openhouse.mod.beta.ml.Boot;
import openhouse.vt.BetaTex;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class ModSheets {
    private ModSheets() { }
    private static final Map<String, String> whose = new ConcurrentHashMap<>();
    private static final Map<String, IconCoordinate[]> found = new ConcurrentHashMap<>();
    private static int gen = -1;

    static String file(Object o) { return o instanceof ITextureProvider ? ((ITextureProvider) o).getTextureFile() : null; }

    static IconCoordinate icon(Object o, int slot) {
        String f = file(o);
        if (f == null) return jar(o, slot);
        if (gen != TextureRegistry.reloadGeneration) { found.clear(); gen = TextureRegistry.reloadGeneration; }
        IconCoordinate[] got = slot < 0 || slot > 255 ? null : found.computeIfAbsent(f, k -> new IconCoordinate[256]);
        if (got == null) return find(f, slot);
        return got[slot] != null ? got[slot] : (got[slot] = find(f, slot));
    }

    private static final Map<String, Object[]> jars = new ConcurrentHashMap<>();
    private static int jar_gen = -1;
    private static IconCoordinate jar(Object o, int slot) {
        boolean block = o instanceof Block;
        if (slot < 0 || slot > 255 || block && ((Block) o).view || !block && !(o instanceof Item)) return null;
        Object ns = block ? ((Block) o).block.namespaceId() : ((Item) o).namespaceID;
        String k = String.valueOf(ns);
        if (!k.startsWith("beta_")) return null;
        if (jar_gen != TextureRegistry.reloadGeneration) { jars.clear(); jar_gen = TextureRegistry.reloadGeneration; }
        k = k.substring(0, k.indexOf(':')) + ":block/";
        String sheet = block ? "/terrain.png" : "/gui/items.png";
        Object[] l = jars.computeIfAbsent(k + sheet, x -> new Object[256]);
        if (l[slot] == null) { String t = k + BetaTex.cell(sheet, slot); l[slot] = TextureRegistry.hasTexture(t) ? TextureRegistry.getTexture(t) : jars; }
        return l[slot] == jars ? null : (IconCoordinate) l[slot];
    }
    private static IconCoordinate find(String f, int slot) {
        String cell = BetaTex.cell(f, slot), ns = whose.get(f);
        if (ns == null) {

            for (String id : Boot.ids()) if (TextureRegistry.hasTexture(BetaTex.ns(id) + ":block/" + cell)) { whose.put(f, ns = BetaTex.ns(id)); break; }
            if (ns == null) return null;
        }
        String k = ns + ":block/" + cell;
        return TextureRegistry.hasTexture(k) ? TextureRegistry.getTexture(k) : null;
    }
}
