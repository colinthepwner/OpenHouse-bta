package openhouse.mod.beta;

import net.minecraft.core.achievement.Achievement;
import net.minecraft.core.achievement.stat.Stat;
import net.minecraft.core.achievement.stat.StatBasic;
import net.minecraft.core.achievement.stat.StatList;
import net.minecraft.core.achievement.stat.StatValueFormatter;
import net.minecraft.core.achievement.stat.StatsCounter;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.util.collection.NamespaceID;
import openhouse.mod.beta.game.Block;
import openhouse.mod.beta.ml.ModLoader;
import openhouse.vt.BetaTex;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public final class SStat {
    private SStat() { }

    static final Map<Stat, Integer> ids = new IdentityHashMap<>();

    public static final List<Object[]> placed = new ArrayList<>();
    public static final StatValueFormatter plain = Stat.statTypeSimple, time = Stat.statTypeTime, dist = Stat.statTypeDistance;

    static NamespaceID id(String name, int n) {
        String v = name.replaceAll("[^A-Za-z0-9_]+", "_").toLowerCase(java.util.Locale.ROOT) + "_" + n;
        return new NamespaceID(BetaTex.ns(Beta.mod), v);
    }
    private static <S extends Stat> S numbered(S s, int n) { ids.put(s, n); return s; }
    private static Achievement ach(int n, String name, int x, int y, ItemStack icon, Achievement parent) {
        Achievement a = new Achievement(id(name, n), name, icon == null ? net.minecraft.core.block.Blocks.STONE.getDefaultStack() : icon, parent);
        placed.add(new Object[] { Beta.mod, a, x, y });
        return numbered(a, 5242880 + n);
    }
    public static Achievement make(int n, String name, int x, int y, Item icon, Achievement parent) { return ach(n, name, x, y, SItemStack.make(icon), parent); }
    public static Achievement make(int n, String name, int x, int y, Block icon, Achievement parent) { return ach(n, name, x, y, SItemStack.make(icon), parent); }
    public static Achievement make(int n, String name, int x, int y, ItemStack icon, Achievement parent) { return ach(n, name, x, y, icon, parent); }
    public static StatBasic make(int n, String name) { return make(n, name, plain); }
    public static StatBasic make(int n, String name, StatValueFormatter f) { return numbered(new StatBasic(id(name, n), name, f), n); }

    public static int get_statId(Stat s) { Integer n = ids.get(s); return n != null ? n : 0x40000000 | s.statId.toString().hashCode() & 0xFFFFFF; }
    public static String get_statName(Stat s) { return s.getStatName(); }
    public static boolean get_field_2027(Stat s) { return s.clientside; }
    public static void set_field_2027(Stat s, boolean b) { s.clientside = b; }
    public static String get_statGuid(Stat s) { return s.statId.toString(); }
    public static StatValueFormatter get_field_2029() { return plain; }
    public static StatValueFormatter get_field_2030() { return time; }
    public static StatValueFormatter get_field_2031() { return dist; }
    public static Achievement get_parentAchievement(Achievement a) { return a.parent; }
    public static ItemStack get_theItemStack(Achievement a) { return a.iconStack; }
    public static int get_displayColumn(Achievement a) { return at(a, 2); }
    public static int get_displayRow(Achievement a) { return at(a, 3); }
    private static int at(Achievement a, int i) { for (Object[] p : placed) if (p[1] == a) return (Integer) p[i]; return 0; }

    public static Stat registerStat(Stat s) {
        if (StatList.getStat(s.statId) == null) return s.registerStat();
        Beta.log("stat " + s.statId + " is there twice");
        return s;
    }
    public static Achievement registerAchievement(Achievement a) { registerStat(a); return a; }
    public static Stat method_1677(Stat s) { return s.setClientside(); }
    public static Achievement method_1039(Achievement a) { return a.setClientsideAchievement(); }
    public static Achievement setSpecial(Achievement a) { return a.setType(Achievement.TYPE_SPECIAL); }
    public static boolean getSpecial(Achievement a) { return a.getType() == Achievement.TYPE_SPECIAL; }
    public static String getDescription(Achievement a) { return a.getDescription(); }
    public static boolean method_1678(Stat s) { return s.isAchievement(); }
    public static String method_1679(Stat s, int n) { return s.getFormattedValue(n); }
    public static String toString(Stat s) { return s.getStatName(); }

    public static boolean hasAchievementUnlocked(StatsCounter c, Achievement a) {
        if (c != null) return c.isUnlocked(a);
        Player p = Dims.who();
        java.util.Set<String> l = p == null ? null : got.get(p.username);
        return p != null && (l == null || l.contains(a.statId.toString()));
    }
    public static boolean method_1993(StatsCounter c, Achievement a) { return a.parent == null || hasAchievementUnlocked(c, a.parent); }
    public static void readStat(StatsCounter c, Stat s, int n) { if (s != null && c != null) c.add(s, n); else if (s != null && Dims.who() != null) Dims.who().addStat(s, n); }
    public static int writeStat(StatsCounter c, Stat s) { return c == null ? 0 : c.readStat(s); }
    public static void syncStats(StatsCounter c) { if (c != null) c.saveStats(); }

    private static final Map<String, java.util.Set<String>> got = new java.util.concurrent.ConcurrentHashMap<>();
    public static void told(Player p, java.io.DataInputStream in) throws java.io.IOException {
        java.util.Set<String> l = java.util.concurrent.ConcurrentHashMap.newKeySet();
        for (int n = in.readUnsignedShort(); n > 0; n--) l.add(in.readUTF());
        got.put(p.username, l);
    }

    public static void given(Player p, Stat s, int n) {
        java.util.Set<String> l = s instanceof Achievement && n > 0 ? got.get(p.username) : null;
        if (l != null && (((Achievement) s).parent == null || l.contains(((Achievement) s).parent.statId.toString()))) l.add(s.statId.toString());
    }
    public static byte[] mine(StatsCounter c) {
        List<String> l = new ArrayList<>();
        for (Stat s : c.getSavedStats().keySet()) if (s instanceof Achievement) l.add(s.statId.toString());
        return openhouse.mod.beta.mp.Wire.make(openhouse.mod.beta.mp.Wire.STATS, o -> { o.writeShort(l.size()); for (String s : l) o.writeUTF(s); });
    }

    public static void describe(Achievement a, String name, String desc) {
        ModLoader.AddLocalization(a.getStatKey(), name);
        ModLoader.AddLocalization(a.getStatKey() + ".desc", desc);
    }
}
