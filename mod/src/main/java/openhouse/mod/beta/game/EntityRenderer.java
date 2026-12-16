package openhouse.mod.beta.game;

public class EntityRenderer {
    public static boolean field_2340 = false;
    public static int anaglyphField;
    public Minecraft mc;
    public float farPlaneDistance = 0f;
    public ItemRenderer itemRenderer;
    public int rendererUpdateCount;
    public java.util.Random random = new java.util.Random();
    public net.minecraft.core.entity.Entity pointedEntity = null;
    public double cameraZoom = 1, cameraYaw = 0, cameraPitch = 0;
    public EntityRenderer(Minecraft mc) { this.mc = mc; itemRenderer = new ItemRenderer(mc); }
    public void updateRenderer() { }
    public void getMouseOver(float pt) { if (!openhouse.mod.beta.Beta.server()) openhouse.mod.beta.client.Eye.aim(pt); }
    public double zoom() { return cameraZoom; }
    public double zoom_x() { return cameraYaw; }
    public double zoom_y() { return cameraPitch; }
    public void updateCameraAndRender(float pt) { }

    public void method_1843() { if (!openhouse.mod.beta.Beta.server()) openhouse.mod.beta.client.Brush.overlay(); }
}
