package openhouse.mod.beta.game;

public enum EnumOptions {
    MUSIC("options.music", true, false), SOUND("options.sound", true, false), INVERT_MOUSE("options.invertMouse", false, true),
    SENSITIVITY("options.sensitivity", true, false), RENDER_DISTANCE("options.renderDistance", false, false),
    VIEW_BOBBING("options.viewBobbing", false, true), ANAGLYPH("options.anaglyph", false, true),
    ADVANCED_OPENGL("options.advancedOpengl", false, true), FRAMERATE_LIMIT("options.framerateLimit", false, false),
    DIFFICULTY("options.difficulty", false, false), GRAPHICS("options.graphics", false, false),
    AMBIENT_OCCLUSION("options.ao", false, true), GUI_SCALE("options.guiScale", false, false);

    public final boolean enumFloat, enumBoolean;
    public final String enumString;
    EnumOptions(String s, boolean f, boolean b) { enumString = s; enumFloat = f; enumBoolean = b; }
    public static EnumOptions getEnumOptions(int i) { return i >= 0 && i < values().length ? values()[i] : null; }
    public boolean getEnumFloat() { return enumFloat; }
    public boolean getEnumBoolean() { return enumBoolean; }
    public int returnEnumOrdinal() { return ordinal(); }
    public String getEnumString() { return enumString; }
}
