package openhouse.mod.beta.game;

import net.minecraft.core.entity.Mob;
import net.minecraft.core.item.ItemStack;
import openhouse.mod.beta.Beta;
import openhouse.mod.beta.client.Brush;
import openhouse.mod.beta.client.Eye;
import openhouse.mod.beta.client.GL11;

public class ItemRenderer {
    public Minecraft mc;
    public ItemStack itemToRender = null;
    public float equippedProgress = 0f, prevEquippedProgress = 0f;
    public RenderBlocks renderBlocksInstance = new RenderBlocks();
    public int field_2407 = -1;

    public ItemRenderer(Minecraft mc) { this.mc = mc; }
    public void renderItem(Mob e, ItemStack s) {
        if (s == null || s.getItem() == null) return;
        GL11.glPushMatrix();
        Brush.item(s);
        GL11.glPopMatrix();
    }
    public void renderItemInFirstPerson(float pt) { if (!Beta.server()) Eye.bta_hand(pt); }
    public void renderOverlays(float pt) { if (!Beta.server()) Eye.bta_overlays(pt); }
    public void updateEquippedItem() { }
    public void method_1863() { equippedProgress = 0f; if (!Beta.server()) Eye.drop_hand(); }
    public void method_1865() { method_1863(); }
}
