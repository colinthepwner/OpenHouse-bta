package openhouse.mod.beta.game;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.world.World;
import openhouse.mod.beta.Beta;
import openhouse.mod.beta.Guis;
import openhouse.mod.beta.client.ClientGuis;

import java.io.File;

public class Minecraft {
    public static Minecraft theMinecraft = new Minecraft();

    public static Minecraft field_2791 = theMinecraft;

    public PlayerController field_2801 = new PlayerControllerSP(this);
    public int field_2802 = 854, field_2803 = 480;
    public World field_2804;

    public Player field_2806;

    public RenderGlobal field_2805 = new RenderGlobal();
    public RenderEngine field_2814 = new RenderEngine();
    { field_2805.renderEngine = field_2814; }

    public EffectRenderer field_2808 = new EffectRenderer(null, field_2814);
    public FontRenderer field_2815 = new FontRenderer();
    public EntityRenderer field_2818 = new EntityRenderer(this);

    public net.minecraft.core.achievement.stat.StatsCounter field_2773;
    public net.minecraft.core.entity.Mob field_2807;

    public Session field_2809 = new Session("Player", "-");
    public String field_2810 = "";
    public boolean field_2812 = false;
    public volatile boolean field_2813 = false;
    public GuiScreen field_2816 = null;

    public GuiAchievement field_2819 = new GuiAchievement(this);
    public GuiIngame field_2820 = new GuiIngame(this);
    public boolean field_2821 = false;
    public MovingObjectPosition field_2823 = null;
    public GameSettings field_2824 = new GameSettings(this, method_2123());

    public SoundManager field_2766 = new SoundManager();
    public static long[] field_2769 = new long[512], field_2770 = new long[512];
    public static int field_2771 = 0;
    public static long field_2772 = 0L;
    public volatile boolean field_2774 = true;
    public String field_2775 = "";
    public boolean field_2778 = false;
    public boolean field_2779 = false;

    public Timer field_2784 = new Timer(20f);
    public Timer clock() { return field_2784; }
    public LoadingScreenRenderer field_2817 = new LoadingScreenRenderer(this);
    public TexturePackList field_2768 = new TexturePackList(this, method_2123());

    public java.awt.Canvas field_2811 = Beta.server() ? null : openhouse.mod.beta.client.Pane.make();

    public net.minecraft.core.world.save.ISaveFormat field_2792;
    public static byte[] field_2800 = new byte[0];

    public Object bta;

    public static File method_2123() { return net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().toFile(); }

    public static File method_2116(String n) { return method_2123(); }

    public boolean method_2138() { return field_2804 != null && field_2804.isClientSide; }

    public static final NetClientHandler LINE = new NetClientHandler();
    public NetClientHandler method_2145() { return method_2138() ? LINE : null; }

    public void method_2112(GuiScreen g) { Guis.open(field_2806, g); }

    public void method_2133() { if (!Beta.server()) ClientGuis.focus(true); }
    public void method_2134() { if (!Beta.server()) ClientGuis.focus(false); }
    public void method_2135() { if (field_2816 == null) method_2112(new GuiIngameMenu()); }
    public void method_2136() { if (!Beta.server()) ClientGuis.fullscreen(); }
    public void method_2132() { if (!Beta.server()) ClientGuis.quit(); }

    public void method_2113(World w) { if (w == null && !Beta.server()) ClientGuis.leave(); }

    public void method_2114(World w, String s) { method_2115(w, s, null); }
    public void method_2115(World w, String s, Player p) { if (p != null) openhouse.mod.beta.Dims.change(p); else if (w == null) method_2113(null); else if (w != field_2804) Beta.log_once("a mod wants to play a world it made itself (" + s + "), can't"); }

    public void method_2120(String dir, String name, long seed) { if (!Beta.server()) ClientGuis.play(dir, name, seed); }
    public net.minecraft.core.world.save.ISaveFormat method_2127() { return Beta.server() ? null : ClientGuis.saves(); }
    public void method_2125(String dir, String name) { method_2120(dir, name, 0L); }
    public void method_2139() { openhouse.mod.beta.Dims.go(field_2806, -1); }

    public void method_2103() { if (!Beta.server()) ClientGuis.pick(); }

    public boolean method_2124(String s) { return false; }

    public void method_2118(String n, File f) { }

    public static boolean method_2146() { return !theMinecraft.field_2824.hideGUI; }
    public static boolean method_2147() { return theMinecraft.field_2824.fancyGraphics; }
    public static boolean method_2148() { return theMinecraft.field_2824.ambientOcclusion; }
    public static boolean method_2149() { return theMinecraft.field_2824.showDebugInfo; }

    public static int gui_scale(int w, int h) { return Beta.server() ? 0 : ClientGuis.scale(w, h); }
}
