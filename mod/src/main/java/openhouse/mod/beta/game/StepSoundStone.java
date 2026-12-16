package openhouse.mod.beta.game;

public class StepSoundStone extends StepSound {
    public StepSoundStone(String name, float vol, float pitch) { super(name, vol, pitch); }
    @Override public String stepSoundDir() { return "random.glass"; }
}
