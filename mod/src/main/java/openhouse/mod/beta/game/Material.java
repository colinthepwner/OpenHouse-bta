package openhouse.mod.beta.game;

import net.minecraft.core.block.material.Materials;

import java.util.IdentityHashMap;
import java.util.Map;

public class Material {
    public static final Map<net.minecraft.core.block.material.Material, Material> BY_BTA = new IdentityHashMap<>();

    public static final Material air = new Transparent(MapColor.airColor).on(Materials.AIR);
    public static final Material grassMaterial = new Material(MapColor.grassColor).on(Materials.GRASS);
    public static final Material ground = new Material(MapColor.dirtColor).on(Materials.DIRT);
    public static final Material wood = new Material(MapColor.woodColor).setBurning().on(Materials.WOOD);
    public static final Material rock = new Material(MapColor.stoneColor).setNoHarvest().on(Materials.STONE);
    public static final Material iron = new Material(MapColor.ironColor).setNoHarvest().on(Materials.METAL);
    public static final Material water = new Liquid(MapColor.waterColor).setNoPushMobility().on(Materials.WATER);
    public static final Material lava = new Liquid(MapColor.tntColor).setNoPushMobility().on(Materials.LAVA);
    public static final Material leaves = new Material(MapColor.foliageColor).setBurning().setIsTranslucent().setNoPushMobility().on(Materials.LEAVES);
    public static final Material plants = new Logic(MapColor.foliageColor).setNoPushMobility().on(Materials.PLANT);
    public static final Material sponge = new Material(MapColor.clothColor).on(Materials.SPONGE);
    public static final Material cloth = new Material(MapColor.clothColor).setBurning().on(Materials.CLOTH);
    public static final Material fire = new Transparent(MapColor.airColor).setNoPushMobility().on(Materials.FIRE);
    public static final Material sand = new Material(MapColor.sandColor).on(Materials.SAND);
    public static final Material circuits = new Logic(MapColor.airColor).setNoPushMobility().on(Materials.DECORATION);
    public static final Material glass = new Material(MapColor.airColor).setIsTranslucent().on(Materials.GLASS);
    public static final Material tnt = new Material(MapColor.tntColor).setBurning().setIsTranslucent().on(Materials.EXPLOSIVE);
    public static final Material field_996 = new Material(MapColor.foliageColor).setNoPushMobility().on(Materials.CORAL);
    public static final Material ice = new Material(MapColor.iceColor).setIsTranslucent().on(Materials.ICE);
    public static final Material snow = new Logic(MapColor.snowColor).setIsGroundCover().setIsTranslucent().setNoHarvest().setNoPushMobility().on(Materials.TOP_SNOW);
    public static final Material builtSnow = new Material(MapColor.snowColor).setNoHarvest().on(Materials.SNOW);
    public static final Material cactus = new Material(MapColor.foliageColor).setIsTranslucent().setNoPushMobility().on(Materials.CACTUS);
    public static final Material clay = new Material(MapColor.clayColor).on(Materials.CLAY);
    public static final Material pumpkin = new Material(MapColor.foliageColor).setNoPushMobility().on(Materials.VEGETABLE);
    public static final Material portal = new Portal(MapColor.airColor).setImmovableMobility().on(Materials.PORTAL);
    public static final Material cakeMaterial = new Material(MapColor.airColor).setNoPushMobility().on(Materials.CAKE);
    public static final Material field_971 = new Material(MapColor.clothColor).setNoHarvest().setNoPushMobility().on(Materials.WEB);
    public static final Material field_972 = new Material(MapColor.stoneColor).setImmovableMobility().on(Materials.PISTON);

    public boolean canBurn, groundCover, isOpaque, canHarvest = true;
    public int mobilityFlag;
    public final MapColor materialMapColor;
    public net.minecraft.core.block.material.Material bta;

    public Material(MapColor c) { materialMapColor = c == null ? MapColor.airColor : c; }

    Material on(net.minecraft.core.block.material.Material m) { bta = m; BY_BTA.putIfAbsent(m, this); return this; }

    public boolean getIsLiquid() { return false; }
    public boolean isSolid() { return true; }
    public boolean getCanBlockGrass() { return true; }
    public boolean getIsSolid() { return true; }
    public Material setIsTranslucent() { isOpaque = true; return this; }
    public Material setNoHarvest() { canHarvest = false; return this; }
    public Material setBurning() { canBurn = true; return this; }
    public boolean getBurning() { return canBurn; }
    public Material setIsGroundCover() { groundCover = true; return this; }
    public boolean getIsGroundCover() { return groundCover; }
    public boolean getIsTranslucent() { return !isOpaque && getIsSolid(); }
    public boolean getIsHarvestable() { return canHarvest; }
    public int getMaterialMobility() { return mobilityFlag; }
    public Material setNoPushMobility() { mobilityFlag = 1; return this; }
    public Material setImmovableMobility() { mobilityFlag = 2; return this; }

    public net.minecraft.core.block.material.Material bta() {
        if (bta != null) return bta;
        Material me = this;
        bta = new net.minecraft.core.block.material.Material(materialMapColor.bta) {
            @Override public boolean isLiquid() { return me.getIsLiquid(); }
            @Override public boolean isSolid() { return me.isSolid(); }
            @Override public boolean blocksLight() { return me.getCanBlockGrass(); }
            @Override public boolean blocksMotion() { return me.getIsSolid(); }
            @Override public boolean isFlammable() { return me.getBurning(); }
            @Override public boolean isReplaceable() { return me.getIsGroundCover(); }
            @Override public boolean isAlwaysDestroyable() { return me.getIsHarvestable(); }
            @Override public int getPushReaction() { return me.getMaterialMobility(); }
        };
        BY_BTA.putIfAbsent(bta, this);
        return bta;
    }

    public static Material of(net.minecraft.core.block.material.Material m) {
        if (m == null) return air;
        Material b = BY_BTA.get(m);
        if (b != null) return b;
        synchronized (BY_BTA) {
            b = BY_BTA.get(m);
            if (b != null) return b;
            Material f = family(m);
            if (f != null) { BY_BTA.put(m, f); return f; }
            Material n = m.isLiquid() ? new Liquid(MapColor.airColor) : !m.isSolid() ? new Logic(MapColor.airColor) : new Material(MapColor.stoneColor);
            if (m.isFlammable()) n.setBurning();
            if (m.isReplaceable()) n.setIsGroundCover();
            if (!m.isAlwaysDestroyable()) n.setNoHarvest();
            if (!m.blocksLight()) n.setIsTranslucent();
            n.mobilityFlag = m.getPushReaction();
            return n.on(m);
        }
    }

    private static Material family(net.minecraft.core.block.material.Material m) {
        try { return m.isStone() ? rock : m.isMetal() ? iron : null; } catch (LinkageError e) { return null; }
    }

    private static final Material[] ORDER = { air, grassMaterial, ground, wood, rock, iron, water, lava, leaves, plants, sponge, cloth, fire, sand, circuits, glass, tnt, field_996, ice, snow, builtSnow, cactus, clay, pumpkin, portal, cakeMaterial, field_971, field_972 };
    private static final String REAL = ".ebcedjegghhnneeedikpeeeedlooBAjjBBlBjjjjffeeeqdeeomeddoefdjceeddooedoefdeeoootsuvwjddxeneyxzoodd";
    private static volatile Material[] own = new Material[0];

    public static volatile net.minecraft.core.block.material.Material[] mixed = {};

    public static Material real(net.minecraft.core.block.Block<?> b, int id) {
        if (id <= 0 || id >= REAL.length() || REAL.charAt(id) == '.' || openhouse.mod.beta.Beta.to_beta(b.id()) != id) return null;
        char c = REAL.charAt(id);
        Material r = ORDER[c >= 'a' ? c - 'a' : 26 + c - 'A'];
        net.minecraft.core.block.material.Material m = b.getMaterial();
        if (of(m) == r) return r;
        synchronized (BY_BTA) {
            if (b.id() >= own.length) own = java.util.Arrays.copyOf(own, b.id() + 1);
            own[b.id()] = r;
            for (Object q : mixed) if (q == m) return r;
            net.minecraft.core.block.material.Material[] n = java.util.Arrays.copyOf(mixed, mixed.length + 1);
            n[n.length - 1] = m;
            mixed = n;
        }
        return r;
    }

    static void replaced(int bta) { synchronized (BY_BTA) { if (bta > 0 && bta < own.length) own[bta] = null; } }
    public static Material own(int bta) { Material[] o = own; return bta > 0 && bta < o.length ? o[bta] : null; }

    public static class Liquid extends Material {
        public Liquid(MapColor c) { super(c); setIsGroundCover(); setNoPushMobility(); }
        @Override public boolean getIsLiquid() { return true; }
        @Override public boolean getIsSolid() { return false; }
        @Override public boolean isSolid() { return false; }
    }
    public static class Logic extends Material {
        public Logic(MapColor c) { super(c); }
        @Override public boolean isSolid() { return false; }
        @Override public boolean getCanBlockGrass() { return false; }
        @Override public boolean getIsSolid() { return false; }
    }
    public static class Transparent extends Material {
        public Transparent(MapColor c) { super(c); setIsGroundCover(); }
        @Override public boolean isSolid() { return false; }
        @Override public boolean getCanBlockGrass() { return false; }
        @Override public boolean getIsSolid() { return false; }
    }
    public static class Portal extends Material {
        public Portal(MapColor c) { super(c); }
        @Override public boolean isSolid() { return false; }
        @Override public boolean getCanBlockGrass() { return false; }
        @Override public boolean getIsSolid() { return false; }
    }
}
