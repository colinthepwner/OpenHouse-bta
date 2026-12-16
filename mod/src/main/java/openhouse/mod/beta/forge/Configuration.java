package openhouse.mod.beta.forge;

import openhouse.mod.beta.Beta;
import openhouse.mod.beta.game.Block;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.StringReader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.DateFormat;
import java.util.Collection;
import java.util.Date;
import java.util.TreeMap;

public class Configuration {
    public static final int GENERAL_PROPERTY = 0, BLOCK_PROPERTY = 1, ITEM_PROPERTY = 2;
    boolean[] taken;
    File file;
    public TreeMap<String, Property> blockProperties = new TreeMap<>(), itemProperties = new TreeMap<>(), generalProperties = new TreeMap<>();

    public Configuration(File f) { file = f; }

    public Property getOrCreateBlockIdProperty(String key, int def) {
        if (taken == null) taken = new boolean[Block.blocksList.length];
        if (blockProperties.containsKey(key)) {
            Property p = getOrCreateIntProperty(key, BLOCK_PROPERTY, def);
            int id = Integer.parseInt(p.value.trim());
            if (id >= 0 && id < taken.length) taken[id] = true;
            return p;
        }
        Property p = new Property();
        p.name = key;
        blockProperties.put(key, p);
        if (def > 0 && def < taken.length && free(def)) { taken[def] = true; p.value = Integer.toString(def); return p; }
        int i = Beta.next_to(def, this::free);
        if (i > 0) { taken[i] = true; p.value = Integer.toString(i); return p; }
        throw new RuntimeException("No more block ids available for " + key);
    }

    boolean free(int id) { return !taken[id] && Block.blocksList[id] == null && Beta.beta_block_free(id); }

    public Property getOrCreateIntProperty(String key, int kind, int def) {
        Property p = getOrCreateProperty(key, kind, Integer.toString(def));
        try { p.value = p.value.trim(); Integer.parseInt(p.value); } catch (NumberFormatException e) { p.value = Integer.toString(def); }
        return p;
    }
    public Property getOrCreateBooleanProperty(String key, int kind, boolean def) {
        Property p = getOrCreateProperty(key, kind, Boolean.toString(def));
        if (!"true".equalsIgnoreCase(p.value) && !"false".equalsIgnoreCase(p.value)) p.value = Boolean.toString(def);
        return p;
    }
    public Property getOrCreateProperty(String key, int kind, String def) {
        TreeMap<String, Property> m = kind == GENERAL_PROPERTY ? generalProperties : kind == BLOCK_PROPERTY ? blockProperties : itemProperties;
        Property p = m.get(key);
        if (p != null || def == null) return p;
        p = new Property();
        p.name = key; p.value = def;
        m.put(key, p);
        return p;
    }

    public void load() {
        if (!file.isFile()) return;
        try (BufferedReader r = new BufferedReader(new StringReader(new String(Files.readAllBytes(file.toPath()), StandardCharsets.ISO_8859_1)))) {
            TreeMap<String, Property> at = null;
            for (String l; (l = r.readLine()) != null; ) {
                int eq = l.indexOf('=');
                String t = l.trim();
                if (t.isEmpty() || t.startsWith("#")) continue;
                if (t.startsWith("}")) { at = null; continue; }
                if (eq < 0 && t.endsWith("{")) {
                    String s = t.substring(0, t.length() - 1).trim();
                    at = s.equals("general") ? generalProperties : s.equals("block") ? blockProperties : s.equals("item") ? itemProperties : null;
                    if (at == null) throw new RuntimeException("unknown section " + s);
                    continue;
                }
                if (eq < 0) throw new RuntimeException("can't read \"" + t + "\" in " + file.getName());
                if (at == null) throw new RuntimeException("property " + l.substring(0, eq).trim() + " has no scope");
                Property p = new Property();
                p.name = l.substring(0, eq).trim(); p.value = l.substring(eq + 1);
                at.put(p.name, p);
            }
        } catch (IOException e) { Beta.log("couldn't read " + file + ": " + e); }
    }

    public void save() {
        if (file.getParentFile() != null) file.getParentFile().mkdirs();
        try (Writer w = Files.newBufferedWriter(file.toPath(), StandardCharsets.ISO_8859_1)) {
            w.write("# Configuration file\r\n# Generated on " + DateFormat.getInstance().format(new Date()).replace('\u202f', ' ') + "\r\n\r\n");
            section(w, "General", "general", generalProperties.values());
            section(w, "Block", "block", blockProperties.values());
            section(w, "Item", "item", itemProperties.values());
        } catch (IOException e) { Beta.log("couldn't write " + file + ": " + e); }
    }
    static void section(Writer w, String title, String name, Collection<Property> ps) throws IOException {
        String bar = "#".repeat(title.length() + 4);
        w.write(bar + "\r\n# " + title + " #\r\n" + bar + "\r\n\r\n" + name + " {\r\n");
        for (Property p : ps) w.write((p.comment != null ? "   # " + p.comment + "\r\n" : "") + "   " + p.name + "=" + p.value + "\r\n");
        w.write("}\r\n\r\n");
    }
}
