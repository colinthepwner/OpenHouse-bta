package openhouse.mod.beta.mp;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.block.Block;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.item.Item;
import openhouse.mod.beta.Beta;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class Numbers {
    private Numbers() { }

    public static Map<String, int[]> table() {
        Map<String, int[]> t = new java.util.TreeMap<>();
        for (Block<?> b : Blocks.blocksList) if (b != null && ours(b.namespaceId())) t.put(b.namespaceId().toString(), new int[] { b.id(), Beta.to_beta(b.id()) });

        for (Item i : Item.itemsList) if (i != null && ours(i.namespaceID)) t.putIfAbsent(i.namespaceID.toString(), new int[] { i.id, i instanceof openhouse.mod.beta.game.Item && ((openhouse.mod.beta.game.Item) i).lost > 0 ? ((openhouse.mod.beta.game.Item) i).lost : Beta.item_to_beta(i.id) });
        return t;
    }
    static boolean ours(Object key) { return key != null && key.toString().startsWith("beta_"); }
    public static String mod(String key) { return key.substring(0, Math.max(0, key.indexOf(':'))); }

    public static void write(DataOutputStream o) throws IOException {
        Map<String, int[]> t = table();
        o.writeInt(t.size());
        for (Map.Entry<String, int[]> e : t.entrySet()) { o.writeUTF(e.getKey()); o.writeInt(e.getValue()[0]); o.writeInt(e.getValue()[1]); }
    }
    public static Map<String, int[]> read(DataInputStream in) throws IOException {
        Map<String, int[]> t = new java.util.TreeMap<>();
        for (int n = in.readInt(); n > 0; n--) t.put(in.readUTF(), new int[] { in.readInt(), in.readInt() });
        return t;
    }

    public static List<String> off(Map<String, int[]> theirs, Map<String, int[]> mine) {
        Set<String> mods = new HashSet<>();
        for (String k : mine.keySet()) mods.add(mod(k));
        List<String> l = new ArrayList<>();
        for (Map.Entry<String, int[]> e : theirs.entrySet()) {
            if (!mods.contains(mod(e.getKey()))) continue;
            int[] t = e.getValue(), m = mine.get(e.getKey());
            if (m == null || m[0] != t[0] || m[1] != t[1]) l.add(e.getKey() + " " + t[0] + "/" + t[1] + " there, " + (m == null ? "nothing" : m[0] + "/" + m[1]) + " here");
        }
        return l;
    }

    public static final String IDS = "openhouse-beta-ids.properties";
    static final int BIG = 3 << 20;
    public static void files(DataOutputStream o) throws IOException {
        String ids = openhouse.mod.ShareIds.list();
        blob(o, ids == null ? new byte[0] : ids.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        File tmp = File.createTempFile("oh-beta", ".zip");
        try {
            File z = openhouse.ModShare.zipConfigs(FabricLoader.getInstance().getConfigDir().toFile(), tmp, n -> !part(n));
            byte[] b = z == null ? new byte[0] : Files.readAllBytes(z.toPath());
            if (b.length > BIG) throw new IOException("the beta mods' settings are " + b.length + " bytes, too many to send");
            blob(o, b);
        } finally { tmp.delete(); }
    }
    public static boolean part(String name) { return name.equals(IDS) || name.startsWith("beta/") || openhouse.mod.beta.Where.opened(name); }
    static void blob(DataOutputStream o, byte[] b) throws IOException { o.writeInt(b.length); o.write(b); }
    public static byte[] blob(DataInputStream in) throws IOException {
        int n = in.readInt();
        if (n < 0 || n > in.available()) throw new IOException("cut short");
        byte[] b = new byte[n];
        in.readFully(b);
        return b;
    }
}
