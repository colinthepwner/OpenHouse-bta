package openhouse.mod.beta.game;

public class ModelSlime extends ModelBase {
    public ModelRenderer slimeBodies, slimeRightEye, slimeLeftEye, slimeMouth;

    public ModelSlime(int u) {
        slimeBodies = new ModelRenderer(0, u);
        slimeBodies.addBox(-4f, 16f, -4f, 8, 8, 8);
        if (u > 0) {
            slimeBodies = new ModelRenderer(0, u);
            slimeBodies.addBox(-3f, 17f, -3f, 6, 6, 6);
            slimeRightEye = new ModelRenderer(32, 0);
            slimeRightEye.addBox(-3.25f, 18f, -3.5f, 2, 2, 2);
            slimeLeftEye = new ModelRenderer(32, 4);
            slimeLeftEye.addBox(1.25f, 18f, -3.5f, 2, 2, 2);
            slimeMouth = new ModelRenderer(32, 8);
            slimeMouth.addBox(0f, 21f, -3.5f, 1, 1, 1);
        }
    }

    @Override public void render(float swing, float swing_amt, float age, float head_yaw, float pitch, float s) {
        setRotationAngles(swing, swing_amt, age, head_yaw, pitch, s);
        slimeBodies.render(s);
        if (slimeRightEye != null) { slimeRightEye.render(s); slimeLeftEye.render(s); slimeMouth.render(s); }
    }
}
