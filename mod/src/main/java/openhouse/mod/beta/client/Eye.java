package openhouse.mod.beta.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.util.phys.AABB;
import net.minecraft.core.util.phys.HitResult;
import net.minecraft.core.world.World;
import net.minecraft.core.world.pos.TilePos;
import openhouse.mod.beta.Beta;
import openhouse.mod.beta.SAABB;
import openhouse.mod.beta.forge.ForgeHooksClient;
import openhouse.mod.beta.game.Block;
import openhouse.mod.beta.game.EntityRenderer;
import openhouse.mod.beta.game.ItemRenderer;
import openhouse.mod.beta.game.MovingObjectPosition;
import openhouse.mod.beta.game.RenderGlobal;
import org.joml.Matrix4f;
import org.joml.primitives.AABBdc;

public final class Eye {
    private Eye() { }

    static Minecraft mc() { return Minecraft.getMinecraft(); }
    static EntityRenderer er() { return openhouse.mod.beta.game.Minecraft.theMinecraft.field_2818; }
    static RenderGlobal rg() { return openhouse.mod.beta.game.Minecraft.theMinecraft.field_2805; }
    static boolean zoomed() { EntityRenderer e = er(); return e != null && e.zoom() != 1 && e.zoom() > 0; }

    public static void frame() { asked = drawn = false; rg().damagePartialTime = mc().renderGlobal.destroyProgress; clock(); }

    static float tps = 20f, speed = 1f;
    static void clock() {
        openhouse.mod.beta.game.Timer t = openhouse.mod.beta.game.Minecraft.theMinecraft.clock();
        net.minecraft.core.Timer b = mc().timer;
        if (t == null) return;
        boolean mine = mc().currentWorld != null && !mc().currentWorld.isClientSide;
        float to = mine ? t.ticksPerSecond : 20f, sp = mine ? t.timerSpeed : 1f;
        if (to != tps) b.ticksPerSecond = tps = to;
        if (sp != speed) b.fps = speed = sp;
        t.renderPartialTicks = t.elapsedPartialTicks = b.partialTicks;
        t.elapsedTicks = b.frames;
    }

    public static float fov(float f) { return zoomed() ? (float) Math.toDegrees(2 * Math.atan(Math.tan(Math.toRadians(f) / 2) / er().zoom())) : f; }
    public static void shift(Matrix4f m) {
        if (zoomed() && (er().zoom_x() != 0 || er().zoom_y() != 0)) new Matrix4f().translation((float) er().zoom_x(), (float) -er().zoom_y(), 0f).mul(m, m);
    }

    static boolean ours;
    static boolean plain(ItemRenderer r) { return ours || r == null || r.getClass() == ItemRenderer.class; }
    static void theirs(String what, Brush.Job j) { ours = true; try { Brush.guard(what, j); } finally { ours = false; } }
    static void bta(Runnable r) { boolean was = ours; ours = true; try { r.run(); } finally { ours = was; } }

    public static boolean hand(float pt) {
        if (zoomed()) return true;
        ItemRenderer r = er() == null ? null : er().itemRenderer;
        if (plain(r)) return false;
        ClientGuis.fields();
        theirs("the hand", () -> r.renderItemInFirstPerson(pt));
        return true;
    }
    public static boolean overlays(float pt) {
        if (zoomed()) return true;
        ItemRenderer r = er() == null ? null : er().itemRenderer;
        if (plain(r)) return false;
        theirs("the hand's overlays", () -> r.renderOverlays(pt));
        return true;
    }
    public static void equip() {
        ItemRenderer r = er() == null ? null : er().itemRenderer;
        if (!plain(r)) try { r.updateEquippedItem(); } catch (Throwable t) { Beta.log_once("updateEquippedItem: " + t); }
    }
    public static void bta_hand(float pt) { bta(() -> mc().worldRenderer.itemRenderer.renderItemInFirstPerson(pt)); }
    public static void bta_overlays(float pt) { bta(() -> mc().worldRenderer.itemRenderer.renderOverlays(pt)); }
    public static void drop_hand() { mc().worldRenderer.itemRenderer.resetEquippedProgress(); }
    public static void aim(float pt) { mc().worldRenderer.getMouseOver(pt); }

    static boolean asked, drawn;

    public static boolean outline(HitResult h, float pt) {
        if (ours) return false;
        if (zoomed()) return true;
        if (!ForgeHooksClient.highlights() || h == null || mc().thePlayer == null) return false;
        if (!asked) {
            asked = true;
            Player p = mc().thePlayer;
            ItemStack s = p.inventory.getCurrentItem();

            Brush.renderer("a mod's outline, ", h, () -> { GL11.glBindTexture(3553, Pages.sheet(Pages.TERRAIN, 0).tex); drawn = ForgeHooksClient.highlight(rg(), p, MovingObjectPosition.of(h), s, pt); });
        }
        return drawn;
    }
    public static void cracks(MovingObjectPosition hit, float how_far, float pt) {
        if (!(mc().objectMouseOver instanceof HitResult.Tile)) return;
        float was = mc().renderGlobal.destroyProgress;
        mc().renderGlobal.destroyProgress = how_far;
        try { bta(() -> mc().renderGlobal.drawBlockBreaking(mc().activeCamera, (HitResult.Tile) mc().objectMouseOver, pt)); }
        finally { mc().renderGlobal.destroyProgress = was; }
    }
    public static AABB box(World w, int x, int y, int z) {
        TilePos p = new TilePos(x, y, z);
        net.minecraft.core.block.Block<?> b = w.getBlockType(p);
        if (b == null || b == net.minecraft.core.block.Blocks.AIR) return null;
        if (b.getLogic() instanceof Block) ((Block) b.getLogic()).setBlockBoundsBasedOnState(w, x, y, z);
        AABBdc a = b.getSelectionAABB(w, p);
        return a == null ? null : SAABB.make(a.minX(), a.minY(), a.minZ(), a.maxX(), a.maxY(), a.maxZ());
    }
}
