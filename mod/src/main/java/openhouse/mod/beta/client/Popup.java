package openhouse.mod.beta.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.toasts.AchievementToast;
import net.minecraft.client.gui.toasts.IToastable;
import net.minecraft.core.achievement.Achievement;

import java.util.function.Supplier;

public final class Popup extends AchievementToast {
    private final Supplier<String[]> now;
    private final boolean info;
    private String[] words;
    private long at;
    private Popup(Achievement a, Supplier<String[]> now, boolean info) { super(a, false); this.now = now; this.info = info; words = now.get(); }
    public static void show(Achievement a, Supplier<String[]> now, boolean info) { Minecraft.getMinecraft().guiToasts.addToast(new Popup(a, now, info)); }
    private String word(int i) { String[] w = now.get(); if (w != null) words = w; return words[i] == null ? "" : words[i]; }
    @Override public String getTitle(long t) { return word(0); }
    @Override public String getMessage(long t) { return word(1); }
    @Override public void onToastStart() { at = System.currentTimeMillis(); if (!info) super.onToastStart(); }
    @Override public double getAnimationProgress(long t) { return (System.currentTimeMillis() - at) / 3000.0; }
    @Override public boolean isEquivalentToast(IToastable o) { return o == this; }
}
