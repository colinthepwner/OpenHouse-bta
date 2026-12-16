package openhouse.mod.beta.game;

public class GuiAchievement extends Gui {
    public Minecraft theGame;
    public int achievementWindowWidth, achievementWindowHeight;
    public String field_2574, field_2575;
    public net.minecraft.core.achievement.Achievement theAchievement;
    public long field_2577;
    public GuiAchievement(Minecraft mc) { theGame = mc; }
    public void queueTakenAchievement(net.minecraft.core.achievement.Achievement a) { show(a, net.minecraft.core.lang.I18n.getInstance().translateKey("gui.achievement.label.get"), a.getStatName(), false); }
    public void queueAchievementInformation(net.minecraft.core.achievement.Achievement a) { show(a, a.getStatName(), a.getDescription(), true); }
    private void show(net.minecraft.core.achievement.Achievement a, String top, String text, boolean info) {
        field_2574 = top; field_2575 = text; theAchievement = a; field_2577 = System.currentTimeMillis();
        if (!openhouse.mod.beta.Beta.server()) openhouse.mod.beta.client.Popup.show(a, () -> theAchievement == a ? new String[] { field_2574, field_2575 } : null, info);
    }
    public void updateAchievementWindow() { }
}
