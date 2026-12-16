package openhouse.mod.beta.game;

public class ModelBase {
    public float onGround;
    public boolean isRiding;

    public void render(float swing, float swing_amt, float age, float head_yaw, float pitch, float scale) { }
    public void setRotationAngles(float swing, float swing_amt, float age, float head_yaw, float pitch, float scale) { }
    public void setLivingAnimations(net.minecraft.core.entity.Mob m, float swing, float swing_amt, float pt) { }
}
