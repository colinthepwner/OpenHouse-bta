package openhouse.mod.beta.game;

import net.minecraft.core.sound.BlockSound;

public class StepSound extends BlockSound {
    public final String field_2598;
    public final float field_2599, field_2600;

    public StepSound(String name, float vol, float pitch) {
        super("step." + name, "step." + name, vol, pitch);
        field_2598 = name; field_2599 = vol; field_2600 = pitch;
    }

    public float getVolume() { return field_2599; }
    public float getPitch() { return field_2600; }
    public String stepSoundDir() { return "step." + field_2598; }
    public String method_1978() { return "step." + field_2598; }

    @Override public String getBreakSoundName() { return stepSoundDir(); }
    @Override public String getStepSoundName() { return method_1978(); }

    public static final StepSound POWDER = new StepSound("stone", 1.0F, 1.0F), WOOD = new StepSound("wood", 1.0F, 1.0F),
        GRAVEL = new StepSound("gravel", 1.0F, 1.0F), GRASS = new StepSound("grass", 1.0F, 1.0F),
        STONE = new StepSound("stone", 1.0F, 1.0F), METAL = new StepSound("stone", 1.0F, 1.5F),
        GLASS = new StepSound("stone", 1.0F, 1.0F) { @Override public String stepSoundDir() { return "random.glass"; } },
        CLOTH = new StepSound("cloth", 1.0F, 1.0F),
        SAND = new StepSound("sand", 1.0F, 1.0F) { @Override public String stepSoundDir() { return "step.gravel"; } };

    public static StepSound of(BlockSound s) {
        if (s == null) return STONE;
        if (s instanceof StepSound) return (StepSound) s;
        String n = s.getStepSoundName();
        if (n.contains("wood")) return WOOD;
        if (n.contains("gravel")) return GRAVEL;
        if (n.contains("grass")) return GRASS;
        if (n.contains("cloth")) return CLOTH;
        if (n.contains("sand")) return SAND;
        if ("random.glass".equals(s.getBreakSoundName())) return GLASS;
        return s.getPitch() > 1.2F ? METAL : STONE;
    }
}
