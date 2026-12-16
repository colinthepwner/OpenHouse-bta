package openhouse.mod.beta.game;

public class StepSoundSand extends StepSound {
    public StepSoundSand(String name, float vol, float pitch) { super(name, vol, pitch); }
    @Override public String stepSoundDir() { return "step.gravel"; }
}
