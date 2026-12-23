package openhouse.mod.beta.game;

import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.EntityDispatcher;
import net.minecraft.core.world.World;
import openhouse.mod.beta.ml.ModLoader;

import java.util.HashMap;
import java.util.Map;

public class EntityList {
    public static final Map<String, Class<? extends Entity>> stringToClassMapping = new HashMap<>() {

        @Override public Class<? extends Entity> put(String n, Class<? extends Entity> c) {
            Class<? extends Entity> was = super.put(n, c);
            if (up && c != null && EntityDispatcher.getInstance().entryForClass(c) == null) ModLoader.RegisterEntityID(c, n, 0);
            return was;
        }
    };
    private static boolean up;
    public static final Map<Class<?>, String> classToStringMapping = new HashMap<>();
    public static final Map<Integer, Class<? extends Entity>> IDtoClassMapping = new HashMap<>();
    public static final Map<Class<?>, Integer> classToIDMapping = new HashMap<>();
    static void put(Class<? extends Entity> c, String n, int id) { stringToClassMapping.put(n, c); classToStringMapping.put(c, n); if (id != 0) { IDtoClassMapping.put(id, c); classToIDMapping.put(c, id); } }
    static {
        put(net.minecraft.core.entity.projectile.ProjectileArrow.class, "Arrow", 10);
        put(net.minecraft.core.entity.projectile.ProjectileSnowball.class, "Snowball", 11);
        put(net.minecraft.core.entity.EntityItem.class, "Item", 1);
        put(net.minecraft.core.entity.EntityPainting.class, "Painting", 9);
        put(net.minecraft.core.entity.monster.MobCreeper.class, "Creeper", 50);
        put(net.minecraft.core.entity.monster.MobSkeleton.class, "Skeleton", 51);
        put(net.minecraft.core.entity.monster.MobSpider.class, "Spider", 52);
        put(net.minecraft.core.entity.monster.MobGiant.class, "Giant", 53);
        put(net.minecraft.core.entity.monster.MobZombie.class, "Zombie", 54);
        put(net.minecraft.core.entity.monster.MobSlime.class, "Slime", 55);
        put(net.minecraft.core.entity.monster.MobGhast.class, "Ghast", 56);
        put(net.minecraft.core.entity.monster.MobZombiePig.class, "PigZombie", 57);
        put(net.minecraft.core.entity.animal.MobPig.class, "Pig", 90);
        put(net.minecraft.core.entity.animal.MobSheep.class, "Sheep", 91);
        put(net.minecraft.core.entity.animal.MobCow.class, "Cow", 92);
        put(net.minecraft.core.entity.animal.MobChicken.class, "Chicken", 93);
        put(net.minecraft.core.entity.animal.MobSquid.class, "Squid", 94);
        put(net.minecraft.core.entity.animal.MobWolf.class, "Wolf", 95);
        put(net.minecraft.core.entity.EntityPrimedTNT.class, "PrimedTnt", 20);
        put(net.minecraft.core.entity.EntityFallingBlock.class, "FallingSand", 21);
        put(net.minecraft.core.entity.vehicle.EntityMinecart.class, "Minecart", 40);
        put(net.minecraft.core.entity.vehicle.EntityBoat.class, "Boat", 41);
        up = true;
    }

    @SuppressWarnings("unchecked")
    public static synchronized void add(Class<?> c, String n, int id) { if (n != null && Entity.class.isAssignableFrom(c)) put((Class<? extends Entity>) c, n, id); }
    public static void addMapping(Class<?> c, String n, int id) { ModLoader.RegisterEntityID(c, n, id); }

    public static synchronized Class<? extends Entity> type(String n) {
        Class<? extends Entity> c = stringToClassMapping.get(n);
        if (c != null || n == null) return c;
        EntityDispatcher.EntityDispatcherEntry<?> d = EntityDispatcher.getInstance().entryForId(n);
        return d == null ? null : d.entityClass;
    }
    public static synchronized String name(String id) { Class<? extends Entity> c = type(id); String n = c == null ? null : classToStringMapping.get(c); return n == null ? id : n; }
    static Entity make(Class<? extends Entity> c, World w) {
        if (c == null) return null;
        try { return EntityDispatcher.getInstance().createEntityInWorld(c, w); } catch (Throwable t) { openhouse.mod.beta.Beta.log_once("making a " + c.getSimpleName() + ": " + t); return null; }
    }
    public static Entity createEntityInWorld(String n, World w) { return make(type(n), w); }
    public static Entity createEntityFromNBT(CompoundTag t, World w) {
        Entity e = make(type(t.getString("id")), w);
        if (e != null) e.load(t);
        else System.out.println("Skipping Entity with id " + t.getString("id"));
        return e;
    }
    public static synchronized Entity createEntity(int id, World w) { return make(IDtoClassMapping.get(id), w); }
    public static synchronized int getEntityID(Entity e) { Integer n = classToIDMapping.get(e.getClass()); return n == null ? 0 : n; }
    public static synchronized String getEntityString(Entity e) {
        String n = classToStringMapping.get(e.getClass());
        if (n != null) return n;
        EntityDispatcher.EntityDispatcherEntry<?> d = EntityDispatcher.getInstance().entryForClass(e.getClass());
        return d == null ? null : d.stringID;
    }
}
