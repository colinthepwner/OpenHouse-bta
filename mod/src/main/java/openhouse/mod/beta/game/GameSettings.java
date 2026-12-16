package openhouse.mod.beta.game;

import openhouse.mod.beta.Beta;
import openhouse.mod.beta.Keys;
import openhouse.mod.beta.client.ClientGuis;

public class GameSettings {
    public float musicVolume = 1.0F;
    public float soundVolume = 1.0F;
    public float mouseSensitivity = 0.5F;
    public boolean invertMouse = false;
    public int renderDistance = 0;
    public boolean viewBobbing = true;
    public boolean anaglyph = false;
    public boolean advancedOpengl = false;
    public int limitFramerate = 1;
    public boolean fancyGraphics = true;
    public boolean ambientOcclusion = true;
    public String skin = "Default";
    public KeyBinding keyBindForward = new KeyBinding("key.forward", 17);
    public KeyBinding keyBindLeft = new KeyBinding("key.left", 30);
    public KeyBinding keyBindBack = new KeyBinding("key.back", 31);
    public KeyBinding keyBindRight = new KeyBinding("key.right", 32);
    public KeyBinding keyBindJump = new KeyBinding("key.jump", 57);
    public KeyBinding keyBindInventory = new KeyBinding("key.inventory", 18);
    public KeyBinding keyBindDrop = new KeyBinding("key.drop", 16);
    public KeyBinding keyBindChat = new KeyBinding("key.chat", 20);
    public KeyBinding keyBindToggleFog = new KeyBinding("key.fog", 33);
    public KeyBinding keyBindSneak = new KeyBinding("key.sneak", 42);
    public KeyBinding[] keyBindings = { keyBindForward, keyBindLeft, keyBindBack, keyBindRight, keyBindJump, keyBindSneak, keyBindDrop, keyBindInventory, keyBindChat, keyBindToggleFog };
    public Minecraft mc;
    public java.io.File optionsFile;
    public int difficulty = 2;
    public boolean hideGUI = false;
    public boolean thirdPersonView = false;
    public boolean showDebugInfo = false;
    public String lastServer = "";
    public boolean field_1445 = false;
    public boolean smoothCamera = false;
    public boolean field_1447 = false;
    public float field_1448 = 1.0F;
    public float field_1449 = 1.0F;
    public int guiScale = 0;

    public GameSettings(Minecraft mc, java.io.File dir) { this.mc = mc; optionsFile = new java.io.File(dir, "options.txt"); }
    public GameSettings() { }

    public String getKeyBindingDescription(int i) { return StringTranslate.getInstance().translateKey(keyBindings[i].keyDescription); }
    public String getOptionDisplayString(int i) { return Keys.getKeyName(keyBindings[i].keyCode); }
    public void setKeyBinding(int i, int key) { keyBindings[i].keyCode = key; saveOptions(); }
    public void setOptionFloatValue(EnumOptions o, float v) {
        if (o == EnumOptions.MUSIC) musicVolume = v;
        if (o == EnumOptions.SOUND) soundVolume = v;
        if (o == EnumOptions.SENSITIVITY) mouseSensitivity = v;
        saveOptions();
    }
    public void setOptionValue(EnumOptions o, int d) {
        switch (o) {
            case INVERT_MOUSE: invertMouse = !invertMouse; break;
            case RENDER_DISTANCE: renderDistance = renderDistance + d & 3; break;
            case GUI_SCALE: guiScale = guiScale + d & 3; break;
            case VIEW_BOBBING: viewBobbing = !viewBobbing; break;
            case DIFFICULTY: difficulty = difficulty + d & 3; break;
            case GRAPHICS: fancyGraphics = !fancyGraphics; break;
            case AMBIENT_OCCLUSION: ambientOcclusion = !ambientOcclusion; break;
            default: break;
        }
        saveOptions();
    }
    public float getOptionFloatValue(EnumOptions o) { return o == EnumOptions.MUSIC ? musicVolume : o == EnumOptions.SOUND ? soundVolume : o == EnumOptions.SENSITIVITY ? mouseSensitivity : 0.0F; }
    public boolean getOptionOrdinalValue(EnumOptions o) {
        switch (o) {
            case INVERT_MOUSE: return invertMouse;
            case VIEW_BOBBING: return viewBobbing;
            case ANAGLYPH: return anaglyph;
            case ADVANCED_OPENGL: return advancedOpengl;
            case AMBIENT_OCCLUSION: return ambientOcclusion;
            default: return false;
        }
    }
    public static final String[] FAR = { "Far", "Normal", "Short", "Tiny" }, HARD = { "Peaceful", "Easy", "Normal", "Hard" }, SCALE = { "Auto", "Small", "Normal", "Large" };
    public String getKeyBinding(EnumOptions o) {
        if (o == null) return "";
        String s = StringTranslate.getInstance().translateKey(o.getEnumString()) + ": ";
        if (o.getEnumFloat()) return s + (int) (getOptionFloatValue(o) * (o == EnumOptions.SENSITIVITY ? 200F : 100F)) + "%";
        if (o.getEnumBoolean()) return s + (getOptionOrdinalValue(o) ? "ON" : "OFF");
        switch (o) {
            case RENDER_DISTANCE: return s + FAR[renderDistance & 3];
            case DIFFICULTY: return s + HARD[difficulty & 3];
            case GUI_SCALE: return s + SCALE[guiScale & 3];
            case GRAPHICS: return s + (fancyGraphics ? "Fancy" : "Fast");
            default: return s;
        }
    }
    public void loadOptions() { if (!Beta.server()) ClientGuis.options(this, false); }
    public void saveOptions() { if (!Beta.server()) ClientGuis.options(this, true); }
}
