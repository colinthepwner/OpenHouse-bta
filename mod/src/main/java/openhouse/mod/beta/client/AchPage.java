package openhouse.mod.beta.client;

import net.minecraft.client.gui.achievements.ScreenAchievements;
import net.minecraft.client.gui.achievements.data.AchievementPage;
import net.minecraft.client.gui.achievements.pages.AchievementPageOverworld;
import net.minecraft.client.render.texture.stitcher.IconCoordinate;
import net.minecraft.core.achievement.Achievement;
import openhouse.mod.beta.SStat;
import openhouse.mod.beta.ml.ACPage;
import openhouse.mod.beta.ml.SAPI;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public final class AchPage extends AchievementPageOverworld {
    final String mod;
    final ACPage own;
    AchPage(String mod, Achievement first, ACPage own) { super("beta." + mod, first.iconStack); this.mod = mod; this.own = own; }

    @Override public IconCoordinate getBackgroundTile(ScreenAchievements s, int layer, Random r, int x, int y) {
        if (own == null) return super.getBackgroundTile(s, layer, r, x, y);
        if (layer != 0) return null;
        try { return BetaModels.icon(own.bgGetSprite(r, x, Math.max(y + 18, 0))); } catch (RuntimeException e) { return null; }
    }
    @Override public void postProcessBackground(ScreenAchievements s, Random r, ScreenAchievements.BGLayer l, int x, int y) { if (own == null) super.postProcessBackground(s, r, l, x, y); }
    static ACPage page(Achievement a) { for (Object p : SAPI.pages()) if (((ACPage) p).list.contains(a)) return (ACPage) p; return null; }
    @Override public String getName() { return mod; }
    @Override public String getDescription() { return ""; }
    @Override public AchievementEntry onOpenAchievement() { return getAchievementEntries().get(0); }

    public static net.minecraft.core.achievement.stat.StatsCounter counter(Object mc) { return ((net.minecraft.client.Minecraft) mc).statsCounter; }

    private static int done;
    public static synchronized void fill(List<AchievementPage> pages) {
        if (done == SStat.placed.size()) return;
        done = SStat.placed.size();
        pages.removeIf(p -> p instanceof AchPage);
        Map<String, AchPage> by = new LinkedHashMap<>();
        for (Object[] p : new ArrayList<>(SStat.placed)) {
            Achievement a = (Achievement) p[1];
            ACPage own = page(a);
            by.computeIfAbsent(own == null ? (String) p[0] : own.title, m -> new AchPage(m, a, own)).addAchievement(a, (Integer) p[2], (Integer) p[3]);
        }
        for (AchPage p : by.values()) {
            for (AchievementEntry e : new ArrayList<>(p.getAchievementEntries())) {
                Achievement up = e.achievement.parent;
                if (up == null || p.hasAchievement(up)) continue;
                for (AchievementPage o : pages) if (o.getEntry(up) != null) { p.addAchievement(up, o.getEntry(up).x, o.getEntry(up).y); break; }
            }
            pages.add(p);
        }
    }
}
