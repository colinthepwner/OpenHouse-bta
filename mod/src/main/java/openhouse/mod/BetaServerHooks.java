package openhouse.mod;

public final class BetaServerHooks {
    private BetaServerHooks() { }

    public static boolean hurt(Object player, float pitch, boolean death) {
        openhouse.mod.voice.VoiceWire.HurtHook h = openhouse.mod.voice.VoiceWire.hurt, sp = openhouse.mod.voice.VoiceWire.local_hurt;
        try { return h != null && h.play(player, pitch, death) || sp != null && sp.play(player, pitch, death); } catch (Throwable t) { return false; }
    }
}
