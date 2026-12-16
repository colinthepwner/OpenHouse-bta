package openhouse.mod.beta.game;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.enums.HumanArmorShape;
import net.minecraft.core.item.IArmorItem;
import net.minecraft.core.item.ItemStack;
import openhouse.mod.beta.SEntity;
import openhouse.mod.beta.client.Brush;
import openhouse.mod.beta.client.GL11;

public class RenderPlayer extends RenderLiving {
    public ModelBiped modelBipedMain = (ModelBiped) mainModel;
    public ModelBiped modelArmorChestplate = new ModelBiped(1f);
    public ModelBiped modelArmor = new ModelBiped(0.5f);

    public RenderPlayer() { super(new ModelBiped(0f), 0.5f); }

    public boolean setArmorModel(Player p, int i, float pt) {
        if (i > 3) return false;
        ItemStack s = p.getItemInArmorSlot(new HumanArmorShape[]{ HumanArmorShape.HEAD, HumanArmorShape.CHEST, HumanArmorShape.LEGS, HumanArmorShape.BOOTS }[i]);
        if (s == null || !(s.getItem() instanceof IArmorItem) || ((IArmorItem<?>) s.getItem()).getArmorMaterial() == null) return false;
        net.minecraft.core.util.collection.NamespaceID n = ((IArmorItem<?>) s.getItem()).getArmorMaterial().identifier;
        loadTexture("/assets/" + n.namespace() + "/textures/armor/" + n.value() + "_" + (i == 2 ? 2 : 1) + ".png");
        ModelBiped m = i == 2 ? modelArmor : modelArmorChestplate;
        m.bipedHead.showModel = m.bipedHeadwear.showModel = i == 0;
        m.bipedBody.showModel = i == 1 || i == 2;
        m.bipedRightArm.showModel = m.bipedLeftArm.showModel = i == 1;
        m.bipedRightLeg.showModel = m.bipedLeftLeg.showModel = i == 2 || i == 3;
        setRenderPassModel(m);
        return true;
    }

    public void renderPlayer(Player p, double x, double y, double z, float yaw, float pt) {
        ModelBiped[] all = { modelArmorChestplate, modelArmor, modelBipedMain };
        boolean me = p == renderManager.livingPlayer;
        for (ModelBiped m : all) { m.field_629 = p.inventory.getCurrentItem() != null; m.isSneak = p.isSneaking(); }
        super.doRenderLiving(p, x, y - openhouse.mod.beta.SEntity.get_yOffset(p) - (p.isSneaking() && !me ? 0.125 : 0), z, yaw, pt);
        ModelRenderer.square = false;
        for (ModelBiped m : all) m.field_629 = m.isSneak = false;
    }

    @Override public void skin(Mob e) {
        if (!(net.minecraft.client.render.EntityRendererDispatcher.instance.getRenderer((Player) e) instanceof net.minecraft.client.render.entity.MobRendererPlayer b)) { super.skin(e); return; }
        b.loadEntityTexture((Player) e);
        int w = org.lwjgl.opengl.GL41.glGetTexLevelParameteri(3553, 0, org.lwjgl.opengl.GL41.GL_TEXTURE_WIDTH);
        ModelRenderer.square = w > 0 && w == org.lwjgl.opengl.GL41.glGetTexLevelParameteri(3553, 0, org.lwjgl.opengl.GL41.GL_TEXTURE_HEIGHT);
    }
    public void renderName(Player p, double x, double y, double z) {
        if (p == renderManager.livingPlayer || renderManager.livingPlayer == null || p.distanceTo(renderManager.livingPlayer) >= (p.isSneaking() ? 32f : 64f)) return;
        renderLivingLabel(p, p.getDisplayName(), x, p.isPlayerSleeping() ? y - 1.5 : y, z, 64);
    }
    public void renderSpecials(Player p, float pt) {
        ItemStack s = p.getItemInArmorSlot(HumanArmorShape.HEAD);
        if (s != null && Brush.cube(s)) {
            GL11.glPushMatrix();
            modelBipedMain.bipedHead.postRender(0.0625f);
            GL11.glTranslatef(0f, -0.25f, 0f);
            GL11.glRotatef(180f, 0f, 1f, 0f);
            GL11.glScalef(0.625f, -0.625f, 0.625f);
            renderManager.itemRenderer.renderItem(p, s);
            GL11.glPopMatrix();
        }
        ears(p, pt);
        cape(p, pt);
        s = p.inventory.getCurrentItem();
        if (s != null && p.bobberEntity != null) s = new ItemStack(net.minecraft.core.item.Items.STICK);
        if (s != null) RenderBiped.in_hand(modelBipedMain, p, s, s.getItem() instanceof Item && ((Item) s.getItem()).shouldRotateAroundWhenRendering());
    }
    private void ears(Player p, float pt) {
        if (!p.username.equals("deadmau5") || !loadDownloadableImageTexture(p.skinURL, null)) return;
        float yaw = p.yRotO + (p.yRot - p.yRotO) * pt - (p.yBodyRotO + (p.yBodyRot - p.yBodyRotO) * pt), pitch = p.xRotO + (p.xRot - p.xRotO) * pt;
        for (int i = -1; i <= 1; i += 2) {
            GL11.glPushMatrix();
            GL11.glRotatef(yaw, 0f, 1f, 0f);
            GL11.glRotatef(pitch, 1f, 0f, 0f);
            GL11.glTranslatef(0.375f * i, -0.375f, 0f);
            GL11.glRotatef(-pitch, 1f, 0f, 0f);
            GL11.glRotatef(-yaw, 0f, 1f, 0f);
            GL11.glScalef(4f / 3f, 4f / 3f, 4f / 3f);
            modelBipedMain.renderEars(0.0625f);
            GL11.glPopMatrix();
        }
    }
    private void cape(Player p, float pt) {
        if (!p.playerConfig.capeEnabled() || !loadDownloadableImageTexture("https://api.betterthanadventure.net/capes?username=" + p.username, null) && !loadDownloadableImageTexture(p.capeURL, null)) return;
        double dx = SEntity.get_field_530(p) + (SEntity.get_field_533(p) - SEntity.get_field_530(p)) * pt - (p.xo + (p.x - p.xo) * pt);
        double dy = SEntity.get_field_531(p) + (SEntity.get_field_534(p) - SEntity.get_field_531(p)) * pt - (p.yo + (p.y - p.yo) * pt);
        double dz = SEntity.get_field_532(p) + (SEntity.get_field_535(p) - SEntity.get_field_532(p)) * pt - (p.zo + (p.z - p.zo) * pt);
        float body = (p.yBodyRotO + (p.yBodyRot - p.yBodyRotO) * pt) * (float) Math.PI / 180f;
        double sin = MathHelper.sin(body), cos = -MathHelper.cos(body);
        float up = Math.max(-6f, Math.min(32f, (float) dy * 10f)), back = Math.max(0f, (float) (dx * sin + dz * cos) * 100f), side = (float) (dx * cos - dz * sin) * 100f;
        up += MathHelper.sin((p.walkDistO + (p.walkDist - p.walkDistO) * pt) * 6f) * 32f * (SEntity.get_field_524(p) + (SEntity.get_field_525(p) - SEntity.get_field_524(p)) * pt);
        if (p.isSneaking()) up += 25f;
        GL11.glPushMatrix();
        GL11.glTranslatef(0f, 0f, 0.125f);
        GL11.glRotatef(6f + back / 2f + up, 1f, 0f, 0f);
        GL11.glRotatef(side / 2f, 0f, 0f, 1f);
        GL11.glRotatef(-side / 2f, 0f, 1f, 0f);
        GL11.glRotatef(180f, 0f, 1f, 0f);
        modelBipedMain.renderCloak(0.0625f);
        GL11.glPopMatrix();
    }
    public void method_347(Player p, float pt) { GL11.glScalef(0.9375f, 0.9375f, 0.9375f); }
    public void drawFirstPersonHand() {
        modelBipedMain.onGround = 0f;
        modelBipedMain.setRotationAngles(0f, 0f, 0f, 0f, 0f, 0.0625f);
        modelBipedMain.bipedRightArm.render(0.0625f);
    }
    public void method_346(Player p, double x, double y, double z) {
        if (p.isAlive() && p.isPlayerSleeping()) super.method_826(p, x + p.sleepOffX, y + p.sleepOffY, z + p.sleepOffZ); else super.method_826(p, x, y, z);
    }
    public void method_343(Player p, float age, float body, float pt) {
        if (p.isAlive() && p.isPlayerSleeping()) {
            GL11.glRotatef(p.getBedOrientationInDegrees(), 0f, 1f, 0f);
            GL11.glRotatef(getDeathMaxRotation(p), 0f, 0f, 1f);
            GL11.glRotatef(270f, 0f, 1f, 0f);
        } else super.rotateCorpse(p, age, body, pt);
    }

    @Override public void passSpecialRender(Mob e, double x, double y, double z) {
        if (!openhouse.mod.Locator.active(net.minecraft.client.Minecraft.getMinecraft()) && net.minecraft.client.option.GameSettings.IMMERSIVE_MODE.drawNames()) renderName((Player) e, x, y, z);
    }
    @Override public void preRenderCallback(Mob e, float pt) { method_347((Player) e, pt); }
    @Override public boolean shouldRenderPass(Mob e, int i, float pt) { return setArmorModel((Player) e, i, pt); }
    @Override public void renderEquippedItems(Mob e, float pt) { renderSpecials((Player) e, pt); }
    @Override public void rotateCorpse(Mob e, float age, float body, float pt) { method_343((Player) e, age, body, pt); }
    @Override public void method_826(Mob e, double x, double y, double z) { method_346((Player) e, x, y, z); }
    @Override public void doRenderLiving(Mob e, double x, double y, double z, float yaw, float pt) { renderPlayer((Player) e, x, y, z, yaw, pt); }
    @Override public void doRender(Entity e, double x, double y, double z, float yaw, float pt) { if (e instanceof Player) renderPlayer((Player) e, x, y, z, yaw, pt); }
}
