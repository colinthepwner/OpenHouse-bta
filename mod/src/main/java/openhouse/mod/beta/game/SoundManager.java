package openhouse.mod.beta.game;

import openhouse.mod.beta.Beta;
import openhouse.mod.beta.Pen;

public class SoundManager {

    public static SoundSystem sndSystem = new SoundSystem();
    public static boolean loaded = true;
    public java.util.Random rand = new java.util.Random();

    public void loadSoundSettings(GameSettings gs) { }
    public void onSoundOptionsChanged() { }
    public void playRandomMusicIfReady() { }
    private static boolean held() { return !Beta.server() && openhouse.mod.beta.client.ClientGuis.held("make a sound"); }
    public void playSoundFX(String s, float vol, float pitch) { if (s != null && !held()) Pen.P.sound(Beta.sound(s), vol, pitch); }
    public void playSound(String s, float x, float y, float z, float vol, float pitch) { if (s != null && !held()) Pen.P.sound_at(Beta.sound(s), x, y, z, vol, pitch); }
    public void playStreaming(String s, float x, float y, float z, float vol, float pitch) { if (!held()) Pen.P.record(s, x, y, z); }

    public void addSound(String s, java.io.File f) { }
    public void addStreaming(String s, java.io.File f) { }
    public void addMusic(String s, java.io.File f) { }
}
