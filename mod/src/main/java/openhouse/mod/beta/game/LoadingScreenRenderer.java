package openhouse.mod.beta.game;

import openhouse.mod.beta.Beta;
import openhouse.mod.beta.client.ClientGuis;

public class LoadingScreenRenderer implements IProgressUpdate {
    public Minecraft mc;
    public LoadingScreenRenderer(Minecraft mc) { this.mc = mc; }

    public void printText(String s) { method_1795(s); }
    public void method_1795(String s) { if (!Beta.server()) ClientGuis.loading(s); }
    public void method_1492(String s) { method_1795(s); }
    public void displayLoadingString(String s) { if (!Beta.server()) ClientGuis.loading_line(s); }
    public void setLoadingProgress(int n) { if (!Beta.server()) ClientGuis.loading_done(n); }
}
