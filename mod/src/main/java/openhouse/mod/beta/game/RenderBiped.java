package openhouse.mod.beta.game;

import net.minecraft.core.entity.Mob;
import net.minecraft.core.item.ItemStack;
import openhouse.mod.beta.client.Brush;
import openhouse.mod.beta.client.GL11;

public class RenderBiped extends RenderLiving {
    public ModelBiped modelBipedMain;
    public RenderBiped(ModelBiped m, float shadow) { super(m, shadow); modelBipedMain = m; }

    @Override public void renderEquippedItems(Mob e, float pt) {
        ItemStack s = held(e);
        if (s != null) in_hand(modelBipedMain, e, s, false);
    }

    public static final ClassValue<java.lang.reflect.Method> HELD = new ClassValue<>() {
        @Override public java.lang.reflect.Method computeValue(Class<?> c) { try { return c.getMethod("getHeldItem"); } catch (ReflectiveOperationException e) { return null; } }
    };
    static ItemStack held(Mob e) { return openhouse.mod.beta.SEntity.getHeldItem(e); }

    static void in_hand(ModelBiped m, Mob e, ItemStack s, boolean turned) {
        if (s.getItem() == null) return;
        GL11.glPushMatrix();
        m.bipedRightArm.postRender(0.0625f);
        GL11.glTranslatef(-0.0625f, 0.4375f, 0.0625f);
        if (Brush.cube(s)) {
            GL11.glTranslatef(0f, 0.1875f, -0.3125f);
            GL11.glRotatef(20f, 1f, 0f, 0f);
            GL11.glRotatef(45f, 0f, 1f, 0f);
            GL11.glScalef(0.375f, -0.375f, 0.375f);
        } else if (Brush.tool(s)) {
            if (turned) { GL11.glRotatef(180f, 0f, 0f, 1f); GL11.glTranslatef(0f, -0.125f, 0f); }
            GL11.glTranslatef(0f, 0.1875f, 0f);
            GL11.glScalef(0.625f, -0.625f, 0.625f);
            GL11.glRotatef(-100f, 1f, 0f, 0f);
            GL11.glRotatef(45f, 0f, 1f, 0f);
        } else {
            GL11.glTranslatef(0.25f, 0.1875f, -0.1875f);
            GL11.glScalef(0.375f, 0.375f, 0.375f);
            GL11.glRotatef(60f, 0f, 0f, 1f);
            GL11.glRotatef(-90f, 1f, 0f, 0f);
            GL11.glRotatef(20f, 0f, 0f, 1f);
        }
        RenderManager.instance.itemRenderer.renderItem(e, s);
        GL11.glPopMatrix();
    }
}
