package openhouse.mod.beta;

import org.lwjgl.input.Keyboard;

import java.util.BitSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class Keys {
    private Keys() { }
    static final boolean SRV = Beta.server();

    public static final Set<Integer> ASKED = ConcurrentHashMap.newKeySet();
    static BitSet held = new BitSet();

    public static final int JUMP = 254;
    static int ev_key; static char ev_char; static boolean ev_down; static String clip;

    public static BitSet held() { return held; }
    public static void hold(BitSet b) { held = b; }
    public static void event(int key, char c, boolean down, String paste) { ev_key = key; ev_char = c; ev_down = down; clip = paste; }

    public static boolean in_gui;
    private static final long[] looked = new long[256];
    public static boolean taken(int k) { return k > 0 && k < 256 && looked[k] != 0 && System.nanoTime() - looked[k] < 500_000_000L; }

    public static boolean isKeyDown(int k) {
        if (k < 0 || k > 255) return k < 0 && Mice.isButtonDown(k + 100);
        ASKED.add(k);
        if (in_gui) looked[k] = System.nanoTime();
        return SRV ? held.get(k) : Keyboard.isKeyDown(k);
    }

    static boolean kept; static int kept_key; static char kept_char; static boolean kept_down;
    public static boolean next() {
        if (SRV) return false;
        if (kept) { ev_key = kept_key; ev_char = kept_char; ev_down = kept_down; kept = false; }
        else if (!Keyboard.next()) return false;
        else { ev_key = Math.max(0, Keyboard.getEventKey()); ev_char = Keyboard.getEventCharacter(); ev_down = Keyboard.getEventKeyState(); }
        if (ev_down && ev_key > 0 && ev_char == 0 && (ev_char = plain(ev_key)) == 0 && Keyboard.next()) {
            int k = Keyboard.getEventKey();
            char c = Keyboard.getEventCharacter();
            if (k <= 0 && c != 0) ev_char = c;
            else { kept = true; kept_key = Math.max(0, k); kept_char = c; kept_down = Keyboard.getEventKeyState(); }
        }
        openhouse.mod.beta.client.ClientGuis.key_read();
        return true;
    }
    static char plain(int k) {
        switch (k) {
            case 14: return 8;
            case 15: return 9;
            case 28: return 13;
            case 1: return 27;
            default:
        }
        if (!Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) && !Keyboard.isKeyDown(Keyboard.KEY_RCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RMENU)) return 0;
        String n = Keyboard.getKeyName(k);
        return n != null && n.length() == 1 && n.charAt(0) >= 'A' && n.charAt(0) <= 'Z' ? (char) (n.charAt(0) - 'A' + 1) : 0;
    }
    public static int getEventKey() { return ev_key; }
    public static char getEventCharacter() { return ev_char; }
    public static boolean getEventKeyState() { return ev_down; }
    public static long getEventNanoseconds() { return SRV ? System.nanoTime() : Keyboard.getEventNanoseconds(); }
    public static boolean isRepeatEvent() { return !SRV && Keyboard.isRepeatEvent(); }
    public static void enableRepeatEvents(boolean on) { if (!SRV) Keyboard.enableRepeatEvents(on); }
    public static boolean areRepeatEventsEnabled() { return !SRV && Keyboard.areRepeatEventsEnabled(); }
    public static boolean isCreated() { return SRV || Keyboard.isCreated(); }
    public static void poll() { }
    public static String getKeyName(int k) {
        if (!SRV) return Keyboard.getKeyName(k);
        for (Map.Entry<String, Integer> e : NAMES.entrySet()) if (e.getValue() == k) return e.getKey();
        return null;
    }
    public static int getKeyIndex(String s) { return SRV ? NAMES.getOrDefault(s, 0) : Keyboard.getKeyIndex(s); }

    static final Map<String, Integer> NAMES = SRV ? names() : null;
    static Map<String, Integer> names() {
        Map<String, Integer> m = new LinkedHashMap<>();
        int n = 0;
        for (String s : ("NONE ESCAPE 1 2 3 4 5 6 7 8 9 0 MINUS EQUALS BACK TAB Q W E R T Y U I O P LBRACKET RBRACKET RETURN LCONTROL A S D F G H J K L SEMICOLON APOSTROPHE GRAVE LSHIFT"
            + " BACKSLASH Z X C V B N M COMMA PERIOD SLASH RSHIFT MULTIPLY LMENU SPACE CAPITAL F1 F2 F3 F4 F5 F6 F7 F8 F9 F10 NUMLOCK SCROLL NUMPAD7 NUMPAD8 NUMPAD9 SUBTRACT NUMPAD4"
            + " NUMPAD5 NUMPAD6 ADD NUMPAD1 NUMPAD2 NUMPAD3 NUMPAD0 DECIMAL").split(" ")) m.put(s, n++);
        String[] far = ("F11 87 F12 88 F13 100 F14 101 F15 102 NUMPADEQUALS 141 NUMPADENTER 156 RCONTROL 157 NUMPADCOMMA 179 DIVIDE 181 SYSRQ 183 RMENU 184 PAUSE 197 HOME 199 UP 200 PRIOR 201"
            + " LEFT 203 RIGHT 205 END 207 DOWN 208 NEXT 209 INSERT 210 DELETE 211 LMETA 219 RMETA 220 APPS 221").split(" ");
        for (int i = 0; i < far.length; i += 2) m.put(far[i], Integer.parseInt(far[i + 1]));
        return m;
    }
    public static String clipboard() {
        if (SRV) return clip;
        try { return Pen.P.clipboard(); } catch (Throwable t) { return null; }
    }
}
