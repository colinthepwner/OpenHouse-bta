package openhouse.mod.beta;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.world.IVehicle;

public final class SEntity {
    private SEntity() { }

    public static float getEntityBrightness(Entity e, float pt) { return lit(e, e.getBrightness(pt), pt); }
    public static float lit(Entity e, float real, float pt) { return Light.on() && real < 0.9999f ? Light.is(e.calcLightIndex(pt)) : real; }

    public interface Beta {
        void beta_max(int hp);
        Mirror mirror();
        String beta_tex();
        void beta_tex(String s);
        net.minecraft.core.util.phys.AABB getCollisionBox(Entity e);
    }

    public static int get_health(Entity e) {
        if (!(e instanceof Mob)) return 0;
        try { return ((Mob) e).getHealth(); } catch (NullPointerException early) { return 0; }
    }
    public static void set_health(Entity e, int n) {
        if (!(e instanceof Mob)) return;

        if (e instanceof Beta) ((Beta) e).beta_max(n);
        try { ((Mob) e).setHealthRaw(n); } catch (NullPointerException early) { }
    }
    public static String get_texture(Entity e) { return e instanceof Beta ? ((Beta) e).beta_tex() : e.getEntityTexture(); }
    public static void set_texture(Entity e, String s) { if (e instanceof Beta) ((Beta) e).beta_tex(s); else openhouse.mod.beta.Beta.gap("texture of a " + e.getClass().getSimpleName()); }

    public static boolean attackEntityFrom(Entity e, Entity by, int n) { return e.hurt(by, n, net.minecraft.core.util.helper.DamageType.COMBAT); }
    public static void heal(Entity e, int n) {
        if (!(e instanceof Mob)) return;

        if (e instanceof Beta && get_health(e) > 0) ((Beta) e).beta_max(Math.min(20, get_health(e) + n));
        ((Mob) e).heal(n);
    }

    static final Own<Entity, net.minecraft.core.util.phys.AABB> BOX = new Own<>();
    static final Own<net.minecraft.core.util.phys.AABB, java.lang.ref.WeakReference<Entity>> BOX_OF = new Own<>();
    public static net.minecraft.core.util.phys.AABB get_boundingBox(Entity e) {
        net.minecraft.core.util.phys.AABB b = BOX.get(e);
        if (b == null) { b = net.minecraft.core.util.phys.AABB.getPermanentBB(0, 0, 0, 0, 0, 0); BOX.put(e, b); BOX_OF.put(b, new java.lang.ref.WeakReference<>(e)); }
        b.minX = e.bb.minX; b.minY = e.bb.minY; b.minZ = e.bb.minZ; b.maxX = e.bb.maxX; b.maxY = e.bb.maxY; b.maxZ = e.bb.maxZ;
        return b;
    }
    static void box_moved(net.minecraft.core.util.phys.AABB b) {
        java.lang.ref.WeakReference<Entity> r = BOX_OF.get(b);
        Entity e = r == null ? null : r.get();
        if (e != null) { e.bb.setMin(b.minX, b.minY, b.minZ); e.bb.setMax(b.maxX, b.maxY, b.maxZ); }
    }

    public static String getWolfOwner(net.minecraft.core.entity.animal.MobWolf w) {
        java.util.UUID u = w.getWolfOwner();
        if (u == null) return "";
        Player p = w.world == null ? null : w.world.getPlayerEntityByUUID(u);
        return p != null ? p.username : u.toString();
    }
    public static void setWolfOwner(net.minecraft.core.entity.animal.MobWolf w, String name) {
        if (name == null || name.isEmpty()) { w.setWolfOwner(null); return; }
        Player p = w.world == null ? null : w.world.getPlayerEntityByName(name);
        java.util.UUID u = p != null && p.uuid != null ? p.uuid : java.util.UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        w.setWolfOwner(u);
    }
    public static float getTailRotation(net.minecraft.core.entity.animal.MobWolf w) {
        if (w.isWolfAngry()) return 1.5393804F;
        if (w.isWolfTamed()) return (0.55F - (20 - w.getHealth()) * 0.02F) * (float) Math.PI;
        return (float) Math.PI / 5F;
    }

    public static void addChatMessage(Player p, String s) {
        if (p == null || s == null || openhouse.mod.beta.game.Item.ECHO.get() > 0) return;

        if (s.indexOf(' ') < 0 && s.indexOf('.') > 0) p.sendTranslatedChatMessage(s.startsWith("tile.bed.") ? "messages" + s.substring(4) : s); else p.sendMessage(s);
    }

    public static void displayGUIChest(Player p, openhouse.mod.beta.game.IInventory i) {
        if (p != null && i != null) p.displayContainerScreen(STileEntity.as_container(i));
    }

    public static net.minecraft.core.player.inventory.menu.MenuAbstract get_craftingInventory(Player p) { return SMenu.seen(p.containerMenu); }

    public static void set_inventory(Player p, net.minecraft.core.player.inventory.container.ContainerInventory i) { if (i != null && p.inventory != i) Priv.put(Player.class, "inventory", p, i); }
    public static void set_craftingInventory(Player p, net.minecraft.core.player.inventory.menu.MenuAbstract m) { p.containerMenu = SMenu.real(p, m); }
    public static net.minecraft.core.player.inventory.menu.MenuAbstract get_inventorySlots(Player p) { return SMenu.seen(p.inventoryMenu); }
    public static void set_inventorySlots(Player p, net.minecraft.core.player.inventory.menu.MenuAbstract m) { if (m instanceof net.minecraft.core.player.inventory.menu.MenuInventory) SMenu.his(p, (net.minecraft.core.player.inventory.menu.MenuInventory) m); }
    public static void closeScreen(Player p) { Guis.open(p, null); }
    public static void displayWorkbenchGUI(Player p, int x, int y, int z) { p.displayWorkbenchScreen(new net.minecraft.core.world.pos.TilePos(x, y, z)); }
    public static void displayGUIFurnace(Player p, net.minecraft.core.block.entity.TileEntityFurnace t) { p.displayFurnaceScreen(t); }
    public static void displayGUIDispenser(Player p, net.minecraft.core.block.entity.TileEntityDispenser t) { p.displayDispenserScreen(t); }
    public static void displayGUIEditSign(Player p, net.minecraft.core.block.entity.TileEntitySign t) { p.displaySignEditorScreen(t); }

    public static float setTailRotation(net.minecraft.core.entity.animal.MobWolf w) { return getTailRotation(w); }
    public static void onItemPickup(Player p, Entity e, int n) {
        if (e instanceof net.minecraft.core.entity.EntityItem && ((net.minecraft.core.entity.EntityItem) e).item != null) {
            net.minecraft.core.item.ItemStack s = ((net.minecraft.core.entity.EntityItem) e).item.copy();
            s.stackSize = n;
            p.onItemPickup(e, s);
        }
    }

    public static Entity get_ridingEntity(Entity e) { return e.vehicle instanceof Entity ? (Entity) e.vehicle : null; }
    public static void set_ridingEntity(Entity e, Entity v) { e.vehicle = v; }
    public static void mountEntity(Entity e, Entity v) {
        if (v == null || e.vehicle == v) { if (e.vehicle != null) { e.startRiding(null); openhouse.mod.beta.Ride.off(e); } return; }
        e.startRiding(v);
    }

    public static net.minecraft.core.entity.EntityItem dropItem(Entity e, int beta_id, int n) { return dropItemWithOffset(e, beta_id, n, 0f); }
    public static net.minecraft.core.entity.EntityItem dropItemWithOffset(Entity e, int beta_id, int n, float y) {
        net.minecraft.core.item.ItemStack s = SItemStack.make(beta_id, n, 0);
        return s == null || e.world == null || e.world.isClientSide ? null : e.dropItem(s, y);
    }

    public static String getEntityString(Entity e) {
        net.minecraft.core.entity.EntityDispatcher.EntityDispatcherEntry<?> d = net.minecraft.core.entity.EntityDispatcher.getInstance().entryForClass(e.getClass());
        return d == null ? null : d.stringID;
    }
    public static boolean addEntityID(Entity e, com.mojang.nbt.tags.CompoundTag t) { return e.save(t); }
    public static void writeToNBT(Entity e, com.mojang.nbt.tags.CompoundTag t) { e.saveWithoutId(t); }
    public static boolean isInsideOfMaterial(Entity e, openhouse.mod.beta.game.Material m) { return m != null && e.isUnderLiquid(m.bta()); }
    public static boolean handleWaterMovement(Entity e) { return e.checkAndHandleWater(true); }
    public static boolean handleLavaMovement(Entity e) { return e.isInLava(); }
    public static void setOnFireFromLava(Entity e) { e.lavaHurt(); }
    public static boolean isOffsetPositionInLiquid(Entity e, double x, double y, double z) { return !e.isFree(x, y, z); }
    public static void setInPortal(Entity e) { Dims.standing(e); }
    public static boolean isSneaking(Entity e) { return e.isSneaking(); }

    public static boolean get_noClip(Entity e) { return e.hasNoPhysics(); }
    public static void set_noClip(Entity e, boolean b) { e.setNoPhysics(b); }

    public static String get_skinUrl(Entity e) { return e instanceof Player ? ((Player) e).skinURL : null; }
    public static void set_skinUrl(Entity e, String s) { if (e instanceof Player) ((Player) e).skinURL = s; }
    public static String get_cloakUrl(Entity e) { return e instanceof Player ? ((Player) e).capeURL : null; }
    public static void set_cloakUrl(Entity e, String s) { if (e instanceof Player) ((Player) e).capeURL = s; }

    public static int getItemIcon(Mob m, net.minecraft.core.item.ItemStack s) {
        boolean out = m instanceof Player && ((Player) m).bobberEntity != null && s.getItem() == net.minecraft.core.item.Items.TOOL_FISHINGROD;
        return SItemStack.getIconIndex(s) + (out ? 16 : 0);
    }

    public static int getDropItemId(Mob m) {
        int his = openhouse.mod.beta.jar.Drops.item(m);
        if (his >= 0) return his;
        for (net.minecraft.core.WeightedRandomLootObject o : m.mobDrops) if (o.getDefinedItemStack() != null) return o.getDefinedItemStack().itemID;
        return 0;
    }
    public static float get_field_1057(Mob m) { return 0f; }
    public static void set_field_1057(Mob m, float f) { }

    public static net.minecraft.core.util.phys.Vec3 getLookVec(Entity e) { return SVec3.of(e.getViewVector(1f)); }
    public static net.minecraft.core.util.phys.Vec3 getLook(Mob m, float f) { return SVec3.of(m.getViewVector(f)); }
    public static net.minecraft.core.util.phys.Vec3 getPosition(Mob m, float f) { return SVec3.of(m.getPosition(f, false)); }
    public static openhouse.mod.beta.game.MovingObjectPosition rayTrace(Mob m, double d, float f) {
        net.minecraft.core.util.phys.Vec3 a = getPosition(m, f), l = getLook(m, f);
        return SWorld.rayTraceBlocks(m.world, a, SVec3.make(a.x + l.x * d, a.y + l.y * d, a.z + l.z * d));
    }

    static final ClassValue<java.lang.reflect.Method> HELD = new ClassValue<>() {
        @Override public java.lang.reflect.Method computeValue(Class<?> c) { try { return c.getMethod("getHeldItem"); } catch (ReflectiveOperationException e) { return null; } }
    };
    public static net.minecraft.core.item.ItemStack getHeldItem(Mob m) {
        java.lang.reflect.Method h = m == null ? null : HELD.get(m.getClass());
        try { return h == null ? null : (net.minecraft.core.item.ItemStack) h.invoke(m); } catch (ReflectiveOperationException x) { return null; }
    }

    public static boolean get_isJumping(Mob m) { return m instanceof Player && openhouse.mod.beta.Beta.server() ? openhouse.mod.beta.server.ServerGuis.jumping((Player) m) : m.isJumping(); }
    public static double get_posY(Entity e) { return SEye.y(e, e.y); }
    public static void set_posY(Entity e, double v) { SEye.y(e, v, true); }
    public static double get_prevPosY(Entity e) { return SEye.y(e, e.yo); }
    public static void set_prevPosY(Entity e, double v) { SEye.y(e, v, false); }
    public static double get_lastTickPosY(Entity e) { return SEye.y(e, e.yo); }
    public static void set_lastTickPosY(Entity e, double v) { SEye.y(e, v, false); }
    public static float get_yOffset(Entity e) { return SEye.local(e) ? e.heightOffset + SEye.UP : e.heightOffset; }
    public static void set_yOffset(Entity e, float v) { e.heightOffset = SEye.local(e) ? v - SEye.UP : v; }
    public static float getEyeHeight(Entity e) { return SEye.local(e) || SEye.OLD && e instanceof Player && e.heightOffset > 0f ? 0.12f : e.getHeadHeight(); }
    private static double feet(Entity e, double y) { return SEye.local(e) ? y - SEye.UP : y; }
    public static void setPosition(Entity e, double x, double y, double z) { e.setPos(x, feet(e, y), z); }
    public static void setPositionAndRotation(Entity e, double x, double y, double z, float yaw, float pitch) { e.absMoveTo(x, feet(e, y), z, yaw, pitch); }
    public static double getDistance(Entity e, double x, double y, double z) { return e.distanceTo(x, feet(e, y), z); }
    public static double getDistanceSq(Entity e, double x, double y, double z) { return e.distanceToSqr(x, feet(e, y), z); }
    public static void setPositionAndRotation2(Entity e, double x, double y, double z, float a, float b, int n) { e.lerpTo(x, y, z, a, b, n); }
    public static net.minecraft.core.util.phys.AABB getBoundingBox(Entity e) { return SWorld.bb(e.getCollisionAABB()); }
    public static net.minecraft.core.util.phys.AABB getCollisionBox(Entity e, Entity o) { return e instanceof Beta ? ((Beta) e).getCollisionBox(o) : null; }

    public static com.mojang.nbt.tags.ListTag newDoubleNBTList(Entity e, double[] d) {
        com.mojang.nbt.tags.ListTag l = new com.mojang.nbt.tags.ListTag();
        for (double x : d) l.addTag(new com.mojang.nbt.tags.DoubleTag(x));
        return l;
    }
    public static com.mojang.nbt.tags.ListTag newFloatNBTList(Entity e, float[] d) {
        com.mojang.nbt.tags.ListTag l = new com.mojang.nbt.tags.ListTag();
        for (float x : d) l.addTag(new com.mojang.nbt.tags.FloatTag(x));
        return l;
    }

    public static boolean isInRangeToRenderDist(Entity e, double d) { return e.shouldRenderAtSqrDistance(d, 1); }

    public static double lift(Entity e, double x, double y, double z) {
        if (e.world == null || !e.world.isClientSide || e.hasNoPhysics() || e instanceof net.minecraft.core.entity.Mob || e instanceof net.minecraft.core.entity.projectile.Projectile) return y;
        double r = e.bbWidth / 2.0 - 1 / 32.0, at = y - e.heightOffset, top = at;
        if (r <= 0) return y;
        for (org.joml.primitives.AABBdc c : e.world.getCubes(e, new org.joml.primitives.AABBd(x - r, at, z - r, x + r, at + e.bbHeight, z + r)))
            if (c.maxY() > top && c.maxY() - at < 0.1) top = c.maxY();
        return y + top - at;
    }

    static final ClassValue<Boolean> BUMPS = new ClassValue<Boolean>() {
        @Override protected Boolean computeValue(Class<?> c) {
            try { return Wire.modded(c.getMethod("getCollisionBox", Entity.class).getDeclaringClass()); } catch (Throwable t) { return false; }
        }
    };

    public static void updateCloak(net.minecraft.core.entity.player.Player p) { }
    private static final java.util.Set<String> COPIES = java.util.concurrent.ConcurrentHashMap.newKeySet();
    public static void broke(Entity e, Throwable t, int times) {
        if (t instanceof ThreadDeath || t instanceof OutOfMemoryError) throw (Error) t;

        if (e.world != null && e.world.isClientSide && e instanceof Mob && t instanceof NullPointerException) {
            if (COPIES.add(e.getClass().getPackageName())) openhouse.mod.beta.Beta.log_once(e.getClass().getPackageName() + ": its mobs think on the server only, here they follow (" + e.getClass().getSimpleName() + (t.getStackTrace().length > 0 ? ", " + t.getStackTrace()[0] : "") + ")");
            return;
        }
        StringBuilder at = new StringBuilder();
        for (StackTraceElement x : t.getStackTrace()) if (at.length() < 300) at.append(" < ").append(x.getClassName()).append('.').append(x.getMethodName()).append(':').append(x.getLineNumber());
        openhouse.mod.beta.Beta.log_once(e.getClass().getSimpleName() + " tick: " + t + at);

        if (times >= 20 && !e.world.isClientSide && openhouse.mod.beta.game.Minecraft.theMinecraft.field_2806 != null) { openhouse.mod.beta.Beta.log_once(e.getClass().getSimpleName() + " can't tick at all, taken out"); e.remove(); }
    }

    public static void not_yet(Entity e, int hp) {
        if (e instanceof Mob) {
            if (hp <= 0) return;
            if (get_health(e) <= 0) ((Mob) e).setHealthRaw(hp);
        }
        e.removed = false;
    }
    public static boolean bumps(Class<?> c) { return BUMPS.get(c); }
    public static void bump(net.minecraft.core.world.World w, Entity e, org.joml.primitives.AABBdc box, java.util.List<org.joml.primitives.AABBdc> out) {
        org.joml.primitives.AABBd near = new org.joml.primitives.AABBd(box.minX() - 0.25, box.minY() - 0.25, box.minZ() - 0.25, box.maxX() + 0.25, box.maxY() + 0.25, box.maxZ() + 0.25);
        for (Entity o : new java.util.ArrayList<>(w.getEntitiesWithinAABB(Entity.class, near))) {
            if (o == e) continue;
            net.minecraft.core.util.phys.AABB b = ((Beta) e).getCollisionBox(o);
            if (b == null) continue;
            org.joml.primitives.AABBd j = SWorld.jbb(b);
            if (j.intersectsAABB(new org.joml.primitives.AABBd(box))) out.add(j);
        }
    }

    public static net.minecraft.core.entity.projectile.ProjectileArrow make(net.minecraft.core.world.World w, double x, double y, double z) { return new net.minecraft.core.entity.projectile.ProjectileArrow(w, x, y, z, 0); }
    public static net.minecraft.core.entity.projectile.ProjectileArrow make(net.minecraft.core.world.World w, Mob m) { return new net.minecraft.core.entity.projectile.ProjectileArrow(w, m, m instanceof Player, 0); }
    public static net.minecraft.core.entity.EntityPainting make(net.minecraft.core.world.World w, int x, int y, int z, int side) {
        net.minecraft.core.entity.EntityPainting p = new net.minecraft.core.entity.EntityPainting(w);
        hang(p, x, y, z, side);
        return p;
    }

    public static void hang(net.minecraft.core.entity.EntityPainting p, int x, int y, int z, int side) {
        p.blockX = x; p.blockY = y; p.blockZ = z;
        java.util.List<net.minecraft.core.enums.ArtType> ok = new java.util.ArrayList<>();
        for (net.minecraft.core.enums.ArtType a : net.minecraft.core.enums.ArtType.values) { p.art = a; p.setDirection(side); if (p.canStay()) ok.add(a); }
        if (!ok.isEmpty()) p.art = ok.get(p.world.rand.nextInt(ok.size()));
        p.setDirection(side);
    }
    public static net.minecraft.core.entity.EntityFallingBlock make(net.minecraft.core.world.World w, double x, double y, double z, int id) {
        return new net.minecraft.core.entity.EntityFallingBlock(w, x, y, z, openhouse.mod.beta.Beta.to_bta(id, 0), 0, null);
    }
    public static net.minecraft.core.world.World getWorld(net.minecraft.core.entity.EntityFallingBlock e) { return e.world; }

    public static int get_minecartType(net.minecraft.core.entity.vehicle.EntityMinecart m) { return m.getType(); }
    public static void set_minecartType(net.minecraft.core.entity.vehicle.EntityMinecart m, int t) { m.setType((byte) t); }
    public static int get_fuel(net.minecraft.core.entity.vehicle.EntityMinecart m) { return m.getFuel(); }
    public static int get_blockID(net.minecraft.core.entity.EntityFallingBlock e) { return e.carriedBlock == null ? 0 : openhouse.mod.beta.Beta.to_beta(e.carriedBlock.blockId); }
    public static void set_blockID(net.minecraft.core.entity.EntityFallingBlock e, int id) { if (e.carriedBlock != null) e.carriedBlock.blockId = openhouse.mod.beta.Beta.to_bta(id, 0); }
    public static void set_fuel(net.minecraft.core.entity.vehicle.EntityMinecart m, int n) { m.setFuel(n); }

    public static int getFleeceColor(net.minecraft.core.entity.animal.MobSheep s) { return s.getFleeceColor().blockMeta; }
    public static void setFleeceColor(net.minecraft.core.entity.animal.MobSheep s, int c) { s.setFleeceColor(net.minecraft.core.util.helper.DyeColor.colorFromBlockMeta(c)); }
    static final float[][] FLEECE = { { 1, 1, 1 }, { 0.95f, 0.7f, 0.2f }, { 0.9f, 0.5f, 0.85f }, { 0.6f, 0.7f, 0.95f }, { 0.9f, 0.9f, 0.2f }, { 0.5f, 0.8f, 0.1f }, { 0.95f, 0.7f, 0.8f }, { 0.3f, 0.3f, 0.3f },
        { 0.6f, 0.6f, 0.6f }, { 0.3f, 0.6f, 0.7f }, { 0.7f, 0.4f, 0.9f }, { 0.2f, 0.4f, 0.8f }, { 0.5f, 0.4f, 0.3f }, { 0.4f, 0.5f, 0.2f }, { 0.8f, 0.3f, 0.3f }, { 0.1f, 0.1f, 0.1f } };
    public static float[][] get_fleeceColorTable() { return FLEECE; }
    public static int getRandomFleeceColor(java.util.Random r) {
        int n = r.nextInt(100);
        return n < 5 ? 15 : n < 10 ? 7 : n < 15 ? 8 : n < 18 ? 12 : r.nextInt(500) == 0 ? 6 : 0;
    }

    public static float getCurrentPlayerStrVsBlock(Player p, openhouse.mod.beta.game.Block b) { return b == null ? 1f : p.getCurrentPlayerStrVsBlock(bta(b)); }
    public static boolean canHarvestBlock(Player p, openhouse.mod.beta.game.Block b) { return b != null && p.canHarvestBlock(bta(b)); }
    static net.minecraft.core.block.Block<?> bta(openhouse.mod.beta.game.Block b) { return openhouse.mod.beta.Beta.bta_block(openhouse.mod.beta.Beta.to_bta(b.blockID, 0)); }

    public static void set_timeInPortal(Player p, float f) {
        if (p.portalColor == null) { p.portalColor = net.minecraft.core.util.helper.DyeColor.PURPLE; p.portalID = net.minecraft.core.block.Blocks.PORTAL_NETHER.id(); }
        p.timeInPortal = f;
    }

    static final java.util.Map<Player, double[]> capes = new java.util.WeakHashMap<>();
    static synchronized double[] cape(Player p) {
        double[] c = capes.computeIfAbsent(p, k -> new double[]{ k.x, k.y, k.z, k.x, k.y, k.z, 0, 0, k.tickCount });
        double[] to = { p.x, p.y, p.z };
        for (int n = (int) Math.min(20, p.tickCount - c[8]); n > 0; n--) {
            for (int i = 0; i < 3; i++) {
                c[i] = c[i + 3];
                double d = to[i] - c[i + 3];
                if (Math.abs(d) > 10) c[i] = c[i + 3] = to[i]; else c[i + 3] += d * 0.25;
            }
            c[6] = c[7];
            c[7] += ((p.onGround && p.getHealth() > 0 ? Math.min(0.1, Math.hypot(p.xd, p.zd)) : 0) - c[7]) * 0.4;
        }
        c[8] = p.tickCount;
        return c;
    }
    public static float get_field_524(Player p) { return (float) cape(p)[6]; }
    public static float get_field_525(Player p) { return (float) cape(p)[7]; }
    public static void set_field_524(Player p, float f) { cape(p)[6] = f; }
    public static void set_field_525(Player p, float f) { cape(p)[7] = f; }
    public static double get_field_530(Player p) { return cape(p)[0]; }
    public static double get_field_531(Player p) { return cape(p)[1]; }
    public static double get_field_532(Player p) { return cape(p)[2]; }
    public static double get_field_533(Player p) { return cape(p)[3]; }
    public static double get_field_534(Player p) { return cape(p)[4]; }
    public static double get_field_535(Player p) { return cape(p)[5]; }
    public static void set_field_530(Player p, double d) { cape(p)[0] = d; }
    public static void set_field_531(Player p, double d) { cape(p)[1] = d; }
    public static void set_field_532(Player p, double d) { cape(p)[2] = d; }
    public static void set_field_533(Player p, double d) { cape(p)[3] = d; }
    public static void set_field_534(Player p, double d) { cape(p)[4] = d; }
    public static void set_field_535(Player p, double d) { cape(p)[5] = d; }

    public static net.minecraft.client.input.PlayerInput get_movementInput(Player p) { return openhouse.mod.beta.client.SMove.input(p); }
    public static void set_movementInput(Player p, net.minecraft.client.input.PlayerInput i) { openhouse.mod.beta.client.SMove.input(p, i); }
    public static openhouse.mod.beta.game.Minecraft get_mc(Player p) { return openhouse.mod.beta.ml.ModLoader.getMinecraftInstance(); }
    static openhouse.mod.beta.game.ChunkCoordinates cc(net.minecraft.core.world.pos.TilePos p) { return p == null ? null : new openhouse.mod.beta.game.ChunkCoordinates(p.x, p.y, p.z); }
    static net.minecraft.core.world.pos.TilePos tp(openhouse.mod.beta.game.ChunkCoordinates c) { return c == null ? null : new net.minecraft.core.world.pos.TilePos(c.x, c.y, c.z); }
    public static openhouse.mod.beta.game.ChunkCoordinates get_bedChunkCoordinates(Player p) { return cc(p.bedTilePos); }
    public static void set_bedChunkCoordinates(Player p, openhouse.mod.beta.game.ChunkCoordinates c) { p.bedTilePos = tp(c); }
    public static openhouse.mod.beta.game.ChunkCoordinates getPlayerSpawnCoordinate(Player p) { return cc(p.getPlayerSpawnPoint()); }
    public static void setPlayerSpawnCoordinate(Player p, openhouse.mod.beta.game.ChunkCoordinates c) { p.setPlayerSpawnPoint(tp(c)); }
    public static openhouse.mod.beta.game.ChunkCoordinates method_507(net.minecraft.core.world.World w, openhouse.mod.beta.game.ChunkCoordinates c) { return c == null ? null : cc(Player.getValidBedSpawnCoordinates(w, tp(c))); }
    public static openhouse.mod.beta.game.EnumStatus sleepInBedAt(Player p, int x, int y, int z) { return status(p.sleepInBedAt(x, y, z)); }
    public static openhouse.mod.beta.game.EnumStatus status(net.minecraft.core.enums.EnumSleepStatus r) {
        if (r == null) return null;
        try { return openhouse.mod.beta.game.EnumStatus.valueOf(r.name()); } catch (IllegalArgumentException e) { return openhouse.mod.beta.game.EnumStatus.OTHER_PROBLEM; }
    }
    public static void wakeUpPlayer(Player p, boolean at_once, boolean tell, boolean spawn) {
        net.minecraft.core.world.pos.TilePos bed = p.bedTilePos;
        p.wakeUpPlayer(at_once, tell);
        if (spawn && bed != null) p.setPlayerSpawnPoint(bed);
    }
    public static void sendChatMessage(Player p, String s) { own_call(p, "sendChatMessage", s); }
    public static int getPlayerArmorValue(Player p) { Object o = own_call(p, "getPlayerProtectionAmount", null); return o instanceof Integer ? (Integer) o : 0; }

    static Object own_call(Player p, String n, String s) {
        try { return s == null ? p.getClass().getMethod(n).invoke(p) : p.getClass().getMethod(n, String.class).invoke(p, s); }
        catch (Throwable t) { openhouse.mod.beta.Beta.log_once(n + " on a " + p.getClass().getSimpleName() + ": " + t); return null; }
    }
    public static void setHealth(Player p, int n) { p.setHealthRaw(n); }

    public static final class Path_ {
        private Path_() { }

        public static net.minecraft.core.util.phys.Vec3 getPosition(net.minecraft.core.world.pathfinder.Path p, Entity e) { return SVec3.of(p.getPos(e)); }
    }

    public static float getCurrentPlayerStrVsBlock(Player p, openhouse.mod.beta.game.Block b, int meta) { return b == null ? 1.0F : p.getCurrentPlayerStrVsBlock(b.block); }
}
