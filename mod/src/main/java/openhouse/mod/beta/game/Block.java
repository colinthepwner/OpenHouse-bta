package openhouse.mod.beta.game;

import net.minecraft.core.block.BlockLogic;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.EntityItem;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.enums.EnumDropCause;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.util.helper.Side;
import net.minecraft.core.util.phys.AABB;
import net.minecraft.core.world.World;
import net.minecraft.core.world.WorldSource;
import net.minecraft.core.world.pos.TilePosc;
import openhouse.mod.beta.Beta;
import openhouse.mod.beta.SItemStack;
import openhouse.mod.beta.SWorld;
import org.joml.primitives.AABBd;
import org.joml.primitives.AABBdc;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class Block extends BlockLogic {
    public static StepSound soundPowderFootstep = StepSound.POWDER, soundWoodFootstep = StepSound.WOOD,
        soundGravelFootstep = StepSound.GRAVEL, soundGrassFootstep = StepSound.GRASS, soundStoneFootstep = StepSound.STONE,
        soundMetalFootstep = StepSound.METAL, soundGlassFootstep = StepSound.GLASS, soundClothFootstep = StepSound.CLOTH,
        soundSandFootstep = StepSound.SAND;
    public static final Block[] blocksList = new Block[256];
    public static final boolean[] tickOnLoad = new boolean[256], opaqueCubeLookup = new boolean[256], isBlockContainer = new boolean[256],
        canBlockGrass = new boolean[256], field_1944 = new boolean[256];
    public static final int[] lightOpacity = new int[256], lightValue = new int[256];

    public static Block stone = new BlockStone(vb(1), 1, 1);
    public static BlockGrass grass = new BlockGrass(vb(2), 2, 3);
    public static Block dirt = new BlockDirt(vb(3), 3, 2);
    public static Block cobblestone = view(4, 16);
    public static Block planks = view(5, 4);
    public static Block sapling = new BlockSapling(vb(6), 6, 15);
    public static Block bedrock = view(7, 17);
    public static Block waterMoving = new BlockFlowing(vb(8), 8, 205);
    public static Block waterStill = new BlockStationary(vb(9), 9, 205);
    public static Block lavaMoving = new BlockFlowing(vb(10), 10, 237);
    public static Block lavaStill = new BlockStationary(vb(11), 11, 237);
    public static Block sand = new BlockSand(vb(12), 12, 18);
    public static Block gravel = new BlockGravel(vb(13), 13, 19);
    public static Block oreGold = new BlockOre(vb(14), 14, 32);
    public static Block oreIron = new BlockOre(vb(15), 15, 33);
    public static Block oreCoal = new BlockOre(vb(16), 16, 34);
    public static Block wood = new BlockLog(vb(17), 17, 20);
    public static BlockLeaves leaves = new BlockLeaves(vb(18), 18, 52);
    public static Block sponge = new BlockSponge(vb(19), 19, 48);
    public static Block glass = new BlockGlass(vb(20), 20, 49);
    public static Block oreLapis = new BlockOre(vb(21), 21, 160);
    public static Block blockLapis = view(22, 144);
    public static Block dispenser = new BlockDispenser(vb(23), 23, 45);
    public static Block sandStone = new BlockSandStone(vb(24), 24, 192);
    public static Block musicBlock = new BlockNote(vb(25), 25, 74);
    public static Block blockBed = new BlockBed(vb(26), 26, 134);
    public static Block railPowered = new BlockRail(vb(27), 27, 179);
    public static Block railDetector = new BlockDetectorRail(vb(28), 28, 195);
    public static Block pistonStickyBase = new BlockPistonBase(vb(29), 29, 106);
    public static Block web = new BlockWeb(vb(30), 30, 11);
    public static BlockTallGrass tallGrass = new BlockTallGrass(vb(31), 31, 39);
    public static BlockDeadBush deadBush = new BlockDeadBush(vb(32), 32, 55);
    public static Block pistonBase = new BlockPistonBase(vb(33), 33, 107);
    public static BlockPistonExtension pistonExtension = new BlockPistonExtension(vb(34), 34, 107);
    public static Block cloth = new BlockCloth(vb(35), 35, 64);
    public static BlockPistonMoving pistonMoving = new BlockPistonMoving(vb(36), 36, 0);
    public static BlockFlower plantYellow = new BlockFlower(vb(37), 37, 13);
    public static BlockFlower plantRed = new BlockFlower(vb(38), 38, 12);
    public static BlockFlower mushroomBrown = new BlockMushroom(vb(39), 39, 29);
    public static BlockFlower mushroomRed = new BlockMushroom(vb(40), 40, 28);
    public static Block blockGold = new BlockOreStorage(vb(41), 41, 23);
    public static Block blockSteel = new BlockOreStorage(vb(42), 42, 22);
    public static Block stairDouble = new BlockStep(vb(43), 43, 6);
    public static Block stairSingle = new BlockStep(vb(44), 44, 6);
    public static Block brick = view(45, 7);
    public static Block tnt = new BlockTNT(vb(46), 46, 8);
    public static Block bookShelf = new BlockBookshelf(vb(47), 47, 35);
    public static Block cobblestoneMossy = view(48, 36);
    public static Block obsidian = new BlockObsidian(vb(49), 49, 37);
    public static Block torchWood = new BlockTorch(vb(50), 50, 80);
    public static BlockFire fire = new BlockFire(vb(51), 51, 31);
    public static Block mobSpawner = new BlockMobSpawner(vb(52), 52, 65);
    public static Block stairCompactPlanks = new BlockStairs(vb(53), 53, 4);
    public static Block chest = new BlockChest(vb(54), 54, 26);
    public static Block redstoneWire = new BlockRedstoneWire(vb(55), 55, 164);
    public static Block oreDiamond = new BlockOre(vb(56), 56, 50);
    public static Block blockDiamond = new BlockOreStorage(vb(57), 57, 24);
    public static Block workbench = new BlockWorkbench(vb(58), 58, 59);
    public static Block crops = new BlockCrops(vb(59), 59, 88);
    public static Block tilledField = new BlockFarmland(vb(60), 60, 87);
    public static Block stoneOvenIdle = new BlockFurnace(vb(61), 61, 45);
    public static Block stoneOvenActive = new BlockFurnace(vb(62), 62, 45);
    public static Block signPost = new BlockSign(vb(63), 63, 4);
    public static Block doorWood = new BlockDoor(vb(64), 64, 97);
    public static Block ladder = new BlockLadder(vb(65), 65, 83);
    public static Block rail = new BlockRail(vb(66), 66, 128);
    public static Block stairCompactCobblestone = new BlockStairs(vb(67), 67, 16);
    public static Block signWall = new BlockSign(vb(68), 68, 4);
    public static Block lever = new BlockLever(vb(69), 69, 96);
    public static Block pressurePlateStone = new BlockPressurePlate(vb(70), 70, 1);
    public static Block doorSteel = new BlockDoor(vb(71), 71, 98);
    public static Block pressurePlatePlanks = new BlockPressurePlate(vb(72), 72, 4);
    public static Block oreRedstone = new BlockRedstoneOre(vb(73), 73, 51);
    public static Block oreRedstoneGlowing = new BlockRedstoneOre(vb(74), 74, 51);
    public static Block torchRedstoneIdle = new BlockRedstoneTorch(vb(75), 75, 115);
    public static Block torchRedstoneActive = new BlockRedstoneTorch(vb(76), 76, 99);
    public static Block button = new BlockButton(vb(77), 77, 1);
    public static Block snow = new BlockSnow(vb(78), 78, 66);
    public static Block ice = new BlockIce(vb(79), 79, 67);
    public static Block blockSnow = new BlockSnowBlock(vb(80), 80, 66);
    public static Block cactus = new BlockCactus(vb(81), 81, 70);
    public static Block blockClay = new BlockClay(vb(82), 82, 72);
    public static Block reed = new BlockReed(vb(83), 83, 73);
    public static Block jukebox = new BlockJukeBox(vb(84), 84, 74);
    public static Block fence = new BlockFence(vb(85), 85, 4);
    public static Block pumpkin = new BlockPumpkin(vb(86), 86, 102);
    public static Block netherrack = new BlockNetherrack(vb(87), 87, 103);
    public static Block slowSand = new BlockSoulSand(vb(88), 88, 104);
    public static Block glowStone = new BlockGlowStone(vb(89), 89, 105);
    public static BlockPortal portal = new BlockPortal(vb(90), 90, 14);
    public static Block pumpkinLantern = new BlockPumpkin(vb(91), 91, 102);
    public static Block cake = new BlockCake(vb(92), 92, 121);
    public static Block redstoneRepeaterIdle = new BlockRedstoneRepeater(vb(93), 93, 131);
    public static Block redstoneRepeaterActive = new BlockRedstoneRepeater(vb(94), 94, 147);
    public static Block lockedChest = new BlockLockedChest(vb(95), 95, 26);
    public static Block trapdoor = new BlockTrapDoor(vb(96), 96, 84);

    static net.minecraft.core.block.Block<?> vb(int id) { net.minecraft.core.block.Block<?> b = Beta.bta_block(Beta.to_bta(id, 0)); return b != null ? b : Blocks.STONE; }

    public int blockIndexInTexture;
    public final int blockID;
    public float blockHardness, blockResistance;
    public boolean blockConstructorCalled = true, enableStats = true;
    public double minX, minY, minZ, maxX, maxY, maxZ;
    public StepSound stepSound = soundPowderFootstep;
    public float blockParticleGravity = 1.0F;
    public final Material blockMaterial;
    public float slipperiness = 0.6F;
    public String blockName;

    public final boolean view;

    public static final Map<net.minecraft.core.block.Block<?>, Block> MINE = Collections.synchronizedMap(new IdentityHashMap<>());
    public static final List<Block> OWN = Collections.synchronizedList(new ArrayList<>());

    public Block(int want, Material m) {
        super(make(want, m), (m == null ? Material.rock : m).bta());
        int id = got;
        blockMaterial = m == null ? Material.rock : m;
        blockID = id;
        view = false;
        MINE.put(block, this);
        OWN.add(this);
        blocksList[id] = this;
        if (this instanceof openhouse.mod.beta.forge.IOverrideReplace) openhouse.mod.beta.forge.ForgeHooks.any_replace = true;
        if (block.id() < 1000) swap_in(block, this);
        else Beta.own_block(id, block.id());
        setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
        opaqueCubeLookup[id] = isOpaqueCube();
        lightOpacity[id] = isOpaqueCube() ? 255 : 0;
        canBlockGrass[id] = !blockMaterial.getCanBlockGrass();
        isBlockContainer[id] = false;
        block.withSound(stepSound);
        late_init(block);
    }

    public Block(int id, int tex, Material m) {
        this(id, m);
        blockIndexInTexture = tex;
    }

    public Block(net.minecraft.core.block.Block<?> b, int id, int tex) {
        super(b, b.getMaterial());
        blockID = id;
        view = true;
        blockIndexInTexture = tex;
        Material real = Material.real(b, id);
        blockMaterial = real != null ? real : Material.of(b.getMaterial());
        blockHardness = b.blockHardness;
        blockResistance = b.blastResistance * 3.0F;
        stepSound = StepSound.of(b.getSound());
        slipperiness = b.friction;
        blockParticleGravity = b.blockParticleGravity;
        AABBdc bb = b.getBounds();
        if (bb != null) { minX = bb.minX(); minY = bb.minY(); minZ = bb.minZ(); maxX = bb.maxX(); maxY = bb.maxY(); maxZ = bb.maxZ(); }
        else { maxX = maxY = maxZ = 1.0; }
        blocksList[id] = this;
        opaqueCubeLookup[id] = b.isSolidRender();
        lightOpacity[id] = b.lightBlock != null ? b.lightBlock : (b.isSolidRender() ? 255 : 0);
        lightValue[id] = b.emission;
        canBlockGrass[id] = !blockMaterial.getCanBlockGrass();
        tickOnLoad[id] = b.shouldTick;
        isBlockContainer[id] = b.isEntityTile;
        Views.ALL.add(this);
    }

    static Block view(int id, int tex) { return new Block(vb(id), id, tex); }

    static net.minecraft.core.block.Block<?> make(int id, Material m) {
        if (id <= 0 || id >= 256) throw new IllegalArgumentException("Block id " + id + " is outside beta's 1-255");
        String ns = "beta_" + Beta.mod;
        got = id;
        if (redo && blocksList[id] != null && blocksList[id].view) blocksList[id] = null;

        boolean liquid = m != null && m.getIsLiquid();
        boolean second = blocksList[id - 1] != null && blocksList[id - 1].blockMaterial != null && blocksList[id - 1].blockMaterial.getIsLiquid() && blocksList[id - 1].block.namespaceId().toString().startsWith(ns + ":");
        if ((blocksList[id] != null || liquid) && ns.equals(moved_by) && id == moved + 1 && moved_to < 255 && blocksList[moved_to + 1] == null && Beta.beta_block_free(moved_to + 1)) got = moved_to + 1;
        else if (blocksList[id] != null || liquid && !second && id < 255 && blocksList[id + 1] != null && !blocksList[id + 1].block.namespaceId().toString().startsWith(ns + ":")) got = free_slot(id, ns, liquid);
        if (got != id) { moved_by = ns; moved = id; moved_to = got; }
        net.minecraft.core.block.Block<?> was = id <= 96 && got == id ? swap_for(id) : null;
        if (was != null) return was;
        boolean[] taken = new boolean[Blocks.blocksList.length];
        for (int i = 0; i < taken.length; i++) taken[i] = Blocks.blocksList[i] != null || i < 1000;
        int bta = Beta.bta_id("block", ns + ":" + id, 1000, Blocks.blocksList.length, taken);
        return Blocks.register(ns + ".b" + id, ns + ":block/b" + id, bta, b -> {
            Block l = MINE.get(b);
            return l != null ? l : new BlockLogic(b, net.minecraft.core.block.material.Materials.STONE);
        });
    }

    public static String moved_by;
    public static int moved, moved_to;
    public static int got;
    public static boolean redo;

    static int free_slot(int id, String ns, boolean pair) {
        Block had = blocksList[id] != null ? blocksList[id] : blocksList[id + 1];
        net.minecraft.core.block.Block<?> b = had.block;
        if (b.namespaceId().toString().equals(ns + ":block/b" + id))
            throw new IllegalArgumentException("Slot " + id + " is already occupied by " + blocksList[id] + " when adding a block of " + Beta.mod);
        int i = Beta.moved_id(ns + ":" + id, id, n -> n > 96 && blocksList[n] == null && Beta.beta_block_free(n) && (!pair || n < 255 && blocksList[n + 1] == null && Beta.beta_block_free(n + 1)));
        if (i > 0) { Beta.log("block " + had.blockID + " of " + Beta.mod + " is " + b.namespaceId() + " already, it's " + i + " now"); return i; }
        throw new IllegalArgumentException("no beta block number left for " + id + " of " + Beta.mod);
    }

    public static final java.util.Set<String> KEEP = new java.util.HashSet<>(java.util.Arrays.asList("Door", "Ladder", "Sign", "Portal", "Rail", "PistonBase", "PistonHead", "PistonMoving", "FlowerStackable", "Jukebox", "WireRedstone", "TNT", "LayerBase", "LayerSnow", "Fluid", "FluidFlowing", "FluidStill"));
    static net.minecraft.core.block.Block<?> swap_for(int id) {
        net.minecraft.core.block.Block<?> b = Beta.bta_block(Beta.to_bta(id, 0));
        if (b == null || b.id() >= 1000 || b.getLogic() == null) return null;
        for (Class<?> c = b.getLogic().getClass(); c != BlockLogic.class && c != null; c = c.getSuperclass())
            if (KEEP.contains(c.getSimpleName().replace("BlockLogic", ""))) { Beta.gap("a new " + b.namespaceId() + ", it goes beside the game's"); return null; }
        return b;
    }

    public static final Map<net.minecraft.core.block.Block<?>, BlockLogic> WAS = new IdentityHashMap<>();

    private BlockLogic at(WorldSource w, TilePosc p) {
        net.minecraft.core.block.Block<?> b = w.getBlockType(p);
        return b != null && b != block && Beta.to_beta(b.id()) == blockID ? b.getLogic() : lg();
    }
    public BlockLogic lg() { BlockLogic l = WAS.get(block); return l != null ? l : block.getLogic(); }

    static void swap_in(net.minecraft.core.block.Block<?> b, Block mine) {
        try {
            if (b.getLogic() != null) WAS.putIfAbsent(b, b.getLogic());
            for (String n : new String[] { "logic", "logicSupplier" }) {
                Field f = net.minecraft.core.block.Block.class.getDeclaredField(n);
                f.setAccessible(true);
                f.set(b, n.equals("logic") ? mine : (net.minecraft.core.block.BlockLogicSupplier<Block>) x -> mine);
            }
            Material.replaced(b.id());
            Beta.log(b.namespaceId() + " is " + Beta.mod + "'s now");
        } catch (ReflectiveOperationException e) { Beta.log("couldn't swap " + b.namespaceId() + ": " + e); }
    }

    public static Field has_init;
    public static Method cache;
    static void late_init(net.minecraft.core.block.Block<?> b) {
        try {
            if (has_init == null) { has_init = Blocks.class.getDeclaredField("hasInit"); has_init.setAccessible(true); }
            if (!has_init.getBoolean(null)) return;
        } catch (ReflectiveOperationException e) { return; }
        b.init();
        if (Item.itemsList[b.id()] == null) Item.itemsList[b.id()] = b.blockItemSupplier.get();
        recache(b);
    }

    static void recache(net.minecraft.core.block.Block<?> b) {
        if (b.getLogic() == null) return;
        try {
            if (cache == null) { cache = Blocks.class.getDeclaredMethod("cacheBlock", net.minecraft.core.block.Block.class); cache.setAccessible(true); }
            cache.invoke(null, b);
        } catch (ReflectiveOperationException ignored) { }
    }

    public static List<Block> own() { synchronized (OWN) { return new ArrayList<>(OWN); } }

    private static void itemize(net.minecraft.core.block.Block<?> b) {
        if (b == null || b.id() >= Item.itemsList.length || Item.itemsList[b.id()] != null) return;
        Beta.log(b.namespaceId() + " has no item, it gets the plain one");
        Item.itemsList[b.id()] = b.blockItemSupplier.get();
    }
    public static void sync_all() {
        synchronized (OWN) { for (Block b : OWN) { b.sync(); itemize(b.block); } }
        for (Block b : Views.ALL) b.push();
        BlockFire.burn();
        ItemTool.tags();
    }

    static final class Views { static final List<Block> ALL = new ArrayList<>(); }
    public Object[] seen;
    private Object[] look() { return new Object[] { blockHardness, blockResistance, slipperiness, blockParticleGravity, lightValue[blockID], lightOpacity[blockID], tickOnLoad[blockID], stepSound }; }
    private void push() {
        Object[] now = look();
        if (WAS.containsKey(block) || java.util.Arrays.equals(seen, now)) return;
        for (int i = 1; i < 1000; i++) {
            net.minecraft.core.block.Block<?> b = Beta.to_beta(i) == blockID ? Blocks.blocksList[i] : null;
            if (b == null) continue;
            for (int k = 0; k < now.length; k++) if (!now[k].equals(seen[k])) switch (k) {
                case 0: b.withHardness(blockHardness); break;
                case 1: b.withBlastResistance(blockResistance / 3.0F); break;
                case 2: b.friction = slipperiness; break;
                case 3: b.blockParticleGravity = blockParticleGravity; break;
                case 4: b.withLightEmission(lightValue[blockID]); break;
                case 5: b.withLightBlock(lightOpacity[blockID]); break;
                case 6: b.setTicking(tickOnLoad[blockID]); break;
                default: b.withSound(stepSound);
            }
            recache(b);
        }
        seen = now;
    }
    static { for (Block b : Views.ALL) b.seen = b.look(); }
    public void sync() {
        if (view) return;
        block.withHardness(blockHardness);
        block.withBlastResistance(blockResistance / 3.0F);
        block.friction = slipperiness;
        block.blockParticleGravity = blockParticleGravity;
        block.withSound(stepSound);
        block.withLightEmission(lightValue[blockID]);
        block.withLightBlock(lightOpacity[blockID]);
        block.setTicking(tickOnLoad[blockID]);
        if (!enableStats) block.withDisabledStats();
        recache(block);
    }

    public Block disableNeighborNotifyOnMetadataChange() { field_1944[blockID] = true; return this; }

    @Override public void initializeBlock() { super.initializeBlock(); }
    public Block setStepSound(StepSound s) { stepSound = s; if (!view) block.withSound(s); return this; }
    public Block setLightOpacity(int v) { lightOpacity[blockID] = v; if (!view) { block.withLightBlock(v); recache(block); } return this; }
    public Block setLightValue(float v) { lightValue[blockID] = (int) (15.0F * v); if (!view) { block.withLightEmission(lightValue[blockID]); recache(block); } return this; }
    public Block setResistance(float v) { blockResistance = v * 3.0F; if (!view) block.withBlastResistance(v); return this; }
    public boolean renderAsNormalBlock() { return view ? block.isCubeShaped() : true; }

    public static final byte[] TYPES = new byte[256];
    static {
        int[][] t = { {1, 6, 30, 31, 32, 37, 38, 39, 40, 83}, {2, 50, 75, 76}, {3, 51}, {4, 8, 9, 10, 11}, {5, 55}, {6, 59}, {7, 64, 71}, {8, 65}, {9, 27, 28, 66},
            {10, 53, 67}, {11, 85}, {12, 69}, {13, 81}, {14, 26}, {15, 93, 94}, {16, 29, 33}, {17, 34}, {-1, 36, 63, 68} };
        for (int[] r : t) for (int i = 1; i < r.length; i++) TYPES[r[i]] = (byte) r[0];
    }
    public int getRenderType() { return view ? TYPES[blockID] : 0; }
    public Block setHardness(float v) {
        blockHardness = v;
        if (blockResistance < v * 5.0F) blockResistance = v * 5.0F;
        if (!view) block.withHardness(v);
        return this;
    }
    public Block setBlockUnbreakable() { setHardness(-1.0F); return this; }
    public float getHardness() { return blockHardness; }
    public Block setTickOnLoad(boolean b) { tickOnLoad[blockID] = b; if (!view) { block.setTicking(b); recache(block); } return this; }
    public void setBlockBounds(float x0, float y0, float z0, float x1, float y1, float z1) { minX = x0; minY = y0; minZ = z0; maxX = x1; maxY = y1; maxZ = z1; }
    public float getBlockBrightness(WorldSource w, int x, int y, int z) { return openhouse.mod.beta.Light.on() ? openhouse.mod.beta.Light.at(w, x, y, z, lightValue[blockID]) : w.getBrightness(x, y, z, lightValue[blockID]); }
    public boolean shouldSideBeRendered(WorldSource w, int x, int y, int z, int side) {
        if (side == 0 && minY > 0.0) return true;
        if (side == 1 && maxY < 1.0) return true;
        if (side == 2 && minZ > 0.0) return true;
        if (side == 3 && maxZ < 1.0) return true;
        if (side == 4 && minX > 0.0) return true;
        if (side == 5 && maxX < 1.0) return true;
        return !SWorld.isBlockOpaqueCube(w, x, y, z);
    }
    public boolean getIsBlockSolid(WorldSource w, int x, int y, int z, int side) { return SWorld.getBlockMaterial(w, x, y, z).isSolid(); }
    public int getBlockTexture(WorldSource w, int x, int y, int z, int side) { return getBlockTextureFromSideAndMetadata(side, SWorld.getBlockMetadata(w, x, y, z)); }

    public int getBlockTextureFromSideAndMetadata(int side, int meta) { return view && !Beta.server() ? openhouse.mod.beta.client.BetaModels.slot(this, side, meta) : getBlockTextureFromSide(side); }
    public int getBlockTextureFromSide(int side) { return view && !Beta.server() ? openhouse.mod.beta.client.BetaModels.slot(this, side, 0) : blockIndexInTexture; }
    public AABB getSelectedBoundingBoxFromPool(World w, int x, int y, int z) {
        if (view) return SWorld.bb(lg().getSelectionAABB(w, pos(x, y, z)));
        return AABB.getPermanentBB(x + minX, y + minY, z + minZ, x + maxX, y + maxY, z + maxZ);
    }
    @SuppressWarnings({"rawtypes", "unchecked"})
    public void getCollidingBoundingBoxes(World w, int x, int y, int z, AABB box, ArrayList out) {
        AABB b = getCollisionBoundingBoxFromPool(w, x, y, z);
        if (b != null && box.intersects(b)) out.add(b);
    }
    public AABB getCollisionBoundingBoxFromPool(World w, int x, int y, int z) {
        if (view) return SWorld.bb(lg().getCollisionAABB(w, pos(x, y, z)));
        return AABB.getPermanentBB(x + minX, y + minY, z + minZ, x + maxX, y + maxY, z + maxZ);
    }
    public boolean isOpaqueCube() { return view ? block.isSolidRender() : true; }

    public void updateTick(World w, int x, int y, int z, Random r) { if (view) lg().updateTick(w, pos(x, y, z), r, false); }
    public void randomDisplayTick(World w, int x, int y, int z, Random r) { if (view) lg().animationTick(w, pos(x, y, z), r); }
    public void onBlockDestroyedByPlayer(World w, int x, int y, int z, int meta) { }
    public void onNeighborBlockChange(World w, int x, int y, int z, int id) { if (view) lg().onNeighborChanged(w, pos(x, y, z), Beta.bta_block(Beta.to_bta(id, 0))); }
    public int tickRate() { return view ? lg().tickDelay() : 10; }
    public void onBlockAdded(World w, int x, int y, int z) { if (view) lg().onPlacedByWorld(w, pos(x, y, z)); }
    public void onBlockRemoval(World w, int x, int y, int z) { if (view) lg().onRemoved(w, pos(x, y, z), w.getBlockMetadata(x, y, z)); }
    public int quantityDropped(Random r) { return 1; }
    public int quantityDropped(int meta, Random r) { return quantityDropped(r); }
    public int idDropped(int meta, Random r) { return blockID; }

    public int getLightValue(WorldSource w, int x, int y, int z) { return lightValue[blockID]; }
    public boolean isLadder() { return false; }
    public boolean isBlockNormalCube(World w, int x, int y, int z) { return blockMaterial.getIsTranslucent() && renderAsNormalBlock(); }
    public boolean isBlockSolidOnSide(World w, int x, int y, int z, int side) { return isBlockNormalCube(w, x, y, z); }
    public boolean isBlockReplaceable(World w, int x, int y, int z) { return false; }
    public boolean isBlockBurning(World w, int x, int y, int z) { return false; }
    public boolean isAirBlock(World w, int x, int y, int z) { return false; }
    public float getHardness(int meta) { return blockHardness; }
    public float blockStrength(World w, Player p, int x, int y, int z) { return blockStrength(p, SWorld.getBlockMetadata(w, x, y, z)); }
    public float blockStrength(Player p, int meta) {
        return openhouse.mod.beta.forge.ForgeHooks.on(this) || getHardness(meta) != blockHardness ? openhouse.mod.beta.forge.ForgeHooks.blockStrength(this, p, meta) : blockStrength(p);
    }
    public boolean canHarvestBlock(Player p, int meta) { return openhouse.mod.beta.forge.ForgeHooks.canHarvestBlock(this, p, meta); }
    public Boolean own_harvest;
    public boolean own_harvest() {
        if (own_harvest == null) try { own_harvest = getClass().getMethod("canHarvestBlock", Player.class, int.class).getDeclaringClass() != Block.class; } catch (Throwable e) { own_harvest = false; }
        return own_harvest;
    }
    public float blockStrength(Player p) {
        if (blockHardness < 0.0F) return 0.0F;
        return !p.canHarvestBlock(block) ? 1.0F / blockHardness / 100.0F : p.getCurrentPlayerStrVsBlock(block) / blockHardness / 30.0F;
    }
    public final void dropBlockAsItem(World w, int x, int y, int z, int meta) { dropBlockAsItemWithChance(w, x, y, z, meta, 1.0F); }
    public void dropBlockAsItemWithChance(World w, int x, int y, int z, int meta, float chance) {
        if (w.isClientSide) return;
        if (view) { lg().dropWithCause(w, EnumDropCause.PROPER_TOOL, pos(x, y, z), Beta.to_bta_meta(blockID, meta), null, null); return; }
        int n = quantityDropped(meta, w.rand);
        for (int i = 0; i < n; i++) {
            if (w.rand.nextFloat() > chance) continue;
            int id = idDropped(meta, w.rand);
            if (id > 0) dropBlockAsItem_do(w, x, y, z, SItemStack.make(id, 1, damageDropped(meta)));
        }
    }
    public void dropBlockAsItem_do(World w, int x, int y, int z, ItemStack s) {
        if (w.isClientSide || s == null) return;
        float f = 0.7F;
        double dx = w.rand.nextFloat() * f + (1.0F - f) * 0.5, dy = w.rand.nextFloat() * f + (1.0F - f) * 0.5, dz = w.rand.nextFloat() * f + (1.0F - f) * 0.5;
        EntityItem e = new EntityItem(w, x + dx, y + dy, z + dz, s);
        e.pickupDelay = 10;
        w.entityJoinedWorld(e);
    }
    public int damageDropped(int meta) { return 0; }
    public float getExplosionResistance(Entity e) { return view ? lg().getBlastResistance(e) : blockResistance / 5.0F; }
    public void onBlockDestroyedByExplosion(World w, int x, int y, int z) { if (view) lg().onDestroyedByExplosion(w, pos(x, y, z)); }
    public int getRenderBlockPass() { return 0; }
    public boolean canPlaceBlockOnSide(World w, int x, int y, int z, int side) { return canPlaceBlockAt(w, x, y, z); }
    public boolean canPlaceBlockAt(World w, int x, int y, int z) {
        if (view) return lg().canPlaceAt(w, pos(x, y, z));
        int id = SWorld.getBlockId(w, x, y, z);
        if (id == 0) return true;
        Block b = blocksList[id];
        return b == null ? w.canPlaceInsideBlock(x, y, z) : b.blockMaterial.getIsGroundCover();
    }
    public boolean blockActivated(World w, int x, int y, int z, Player p) { return view && lg().onInteracted(w, pos(x, y, z), p, Side.TOP, 0.5, 0.5); }
    public void onEntityWalking(World w, int x, int y, int z, Entity e) { if (view) lg().onEntityWalkedOn(w, pos(x, y, z), e); }
    public void onBlockPlaced(World w, int x, int y, int z, int side) { }
    public void onBlockClicked(World w, int x, int y, int z, Player p) { if (view) lg().onAttacked(w, pos(x, y, z), p, Side.TOP, 0.5, 0.5); }

    public MovingObjectPosition collisionRayTrace(World w, int x, int y, int z, net.minecraft.core.util.phys.Vec3 a, net.minecraft.core.util.phys.Vec3 b) {
        org.joml.Vector3d s = new org.joml.Vector3d(a.x, a.y, a.z), e = new org.joml.Vector3d(b.x, b.y, b.z);
        return MovingObjectPosition.of(view ? lg().collisionRayTrace(w, pos(x, y, z), s, e, false) : super.collisionRayTrace(w, pos(x, y, z), s, e, false));
    }
    public void velocityToAddToEntity(World w, int x, int y, int z, Entity e, net.minecraft.core.util.phys.Vec3 v) { }
    public void setBlockBoundsBasedOnState(WorldSource w, int x, int y, int z) { }
    public int getRenderColor(int meta) { return 0xFFFFFF; }
    public int colorMultiplier(WorldSource w, int x, int y, int z) { return 0xFFFFFF; }
    public boolean isPoweringTo(WorldSource w, int x, int y, int z, int side) { return view && at(w, pos(x, y, z)).isEmittingSignal(w, pos(x, y, z), Side.fromId(side)); }
    public boolean canProvidePower() { return view && lg().isSignalSource(); }
    public void onEntityCollidedWithBlock(World w, int x, int y, int z, Entity e) { if (view) lg().onEntityCollision(w, pos(x, y, z), e); }
    public boolean isIndirectlyPoweringTo(World w, int x, int y, int z, int side) { return view && at(w, pos(x, y, z)).isEmittingDirectSignal(w, pos(x, y, z), Side.fromId(side)); }
    public void setBlockBoundsForItemRender() { }
    public void harvestBlock(World w, Player p, int x, int y, int z, int meta) { dropBlockAsItem(w, x, y, z, meta); }
    public boolean canBlockStay(World w, int x, int y, int z) { return !view || lg().canStay(w, pos(x, y, z)); }
    public void onBlockPlacedBy(World w, int x, int y, int z, Mob m) { }
    public Block setBlockName(String n) { blockName = "tile." + n; openhouse.mod.beta.ml.ModLoader.named(this, blockName); return this; }
    public String translateBlockName() { return openhouse.mod.beta.ml.ModLoader.translate(getBlockName() + ".name"); }
    public String getBlockName() { return blockName; }
    public void playBlock(World w, int x, int y, int z, int a, int b) { if (view) lg().triggerEvent(w, pos(x, y, z), a, b); }
    public boolean getEnableStats() { return enableStats; }
    public Block disableStats() { enableStats = false; return this; }
    public int getMobilityFlag() { return blockMaterial.getMaterialMobility(); }

    @Override public String toString() { return "beta block " + blockID + (blockName != null ? " " + blockName : "") + (view ? " (" + block.getKey() + ")" : ""); }

    static net.minecraft.core.world.pos.TilePos pos(int x, int y, int z) { return new net.minecraft.core.world.pos.TilePos(x, y, z); }

    @Override public void updateTick(World w, TilePosc p, Random r, boolean random_tick) { if (view) super.updateTick(w, p, r, random_tick); else try { updateTick(w, p.x(), p.y(), p.z(), r); } catch (Throwable t) { broke("tick", t); } }
    @Override public void animationTick(World w, TilePosc p, Random r) { if (view) super.animationTick(w, p, r); else randomDisplayTick(w, p.x(), p.y(), p.z(), r); }
    @Override public void onNeighborChanged(World w, TilePosc p, net.minecraft.core.block.Block<?> b) {

        if (view) super.onNeighborChanged(w, p, b); else try { onNeighborBlockChange(w, p.x(), p.y(), p.z(), b == null ? 0 : Beta.to_beta(b.id())); } catch (Throwable t) { broke("neighbor change", t); }
    }
    @Override public int tickDelay() { return view ? super.tickDelay() : tickRate(); }

    public static final ThreadLocal<net.minecraft.core.world.pos.TilePos> added = new ThreadLocal<>();
    private void add(World w, TilePosc p) { try { onBlockAdded(w, p.x(), p.y(), p.z()); } catch (Throwable t) { broke("being placed", t); } added.set(pos(p.x(), p.y(), p.z())); }
    @Override public void onPlacedByWorld(World w, TilePosc p) {
        if (view) { super.onPlacedByWorld(w, p); return; }
        net.minecraft.core.world.pos.TilePos a = added.get();
        added.remove();
        if (a == null || a.x() != p.x() || a.y() != p.y() || a.z() != p.z()) try { onBlockAdded(w, p.x(), p.y(), p.z()); } catch (Throwable t) { broke("being placed", t); }
    }
    @Override public void onRemoved(World w, TilePosc p, int data) { openhouse.mod.beta.forge.ForgeHooks.last_meta = data; if (view) super.onRemoved(w, p, data); else try { onBlockRemoval(w, p.x(), p.y(), p.z()); } catch (Throwable t) { broke("being removed", t); } }
    @Override public void onPlacedByMob(World w, TilePosc p, Side s, Mob m, double hx, double hy) {
        if (view) { super.onPlacedByMob(w, p, s, m, hx, hy); return; }
        add(w, p);
        try { onBlockPlaced(w, p.x(), p.y(), p.z(), s == null ? 1 : s.id); onBlockPlacedBy(w, p.x(), p.y(), p.z(), m); } catch (Throwable t) { broke("being placed", t); }
    }
    @Override public void onPlacedOnSide(World w, TilePosc p, Side s, double hx, double hy) {
        if (view) { super.onPlacedOnSide(w, p, s, hx, hy); return; }
        add(w, p);
        onBlockPlaced(w, p.x(), p.y(), p.z(), s == null ? 1 : s.id);
    }
    @Override public void onDestroyedByPlayer(World w, TilePosc p, Side s, int data, Player pl, Item it) {
        if (view) super.onDestroyedByPlayer(w, p, s, data, pl, it); else onBlockDestroyedByPlayer(w, p.x(), p.y(), p.z(), data);
    }
    @Override public float getStrength(World w, TilePosc p, Side s, Player pl) { return view ? super.getStrength(w, p, s, pl) : blockStrength(w, pl, p.x(), p.y(), p.z()); }
    @Override public float getBlastResistance(Entity e) { return view ? super.getBlastResistance(e) : getExplosionResistance(e); }
    @Override public void onDestroyedByExplosion(World w, TilePosc p) { if (view) super.onDestroyedByExplosion(w, p); else onBlockDestroyedByExplosion(w, p.x(), p.y(), p.z()); }
    @Override public boolean canPlaceOnSide(World w, TilePosc p, Side s) { return view ? super.canPlaceOnSide(w, p, s) : canPlaceBlockOnSide(w, p.x(), p.y(), p.z(), s == null ? 1 : s.id); }
    @Override public boolean canPlaceAt(World w, TilePosc p) { return view ? super.canPlaceAt(w, p) : canPlaceBlockAt(w, p.x(), p.y(), p.z()); }
    @Override public boolean canStay(World w, TilePosc p) { return view ? super.canStay(w, p) : canBlockStay(w, p.x(), p.y(), p.z()); }
    @Override public boolean onInteracted(World w, TilePosc p, Player pl, Side s, double hx, double hy) { return view ? super.onInteracted(w, p, pl, s, hx, hy) : click(w, p, pl); }
    private boolean click(World w, TilePosc p, Player pl) { try { return openhouse.mod.beta.Dims.used(this, w, p, pl); } catch (Throwable t) { broke("right click", t); return true; } }

    private void broke(String what, Throwable t) {
        if (t instanceof ThreadDeath || t instanceof OutOfMemoryError) throw (Error) t;
        StringBuilder at = new StringBuilder();
        for (StackTraceElement x : t.getStackTrace()) if (at.length() < 300) at.append(" < ").append(x.getClassName()).append('.').append(x.getMethodName()).append(':').append(x.getLineNumber());
        Beta.log_once(this + ", " + what + ": " + t + at);
    }
    @Override public void onAttacked(World w, TilePosc p, Player pl, Side s, double hx, double hy) { if (view) super.onAttacked(w, p, pl, s, hx, hy); else onBlockClicked(w, p.x(), p.y(), p.z(), pl); }
    @Override public void onEntityWalkedOn(World w, TilePosc p, Entity e) { if (view) super.onEntityWalkedOn(w, p, e); else try { onEntityWalking(w, p.x(), p.y(), p.z(), e); } catch (Throwable t) { broke("being walked on", t); } }
    @Override public void onEntityCollision(World w, TilePosc p, Entity e) { if (view) super.onEntityCollision(w, p, e); else try { openhouse.mod.beta.Dims.touched(this, w, p, e); } catch (Throwable t) { broke("being touched", t); } }

    @Override public void onEntityInside(World w, TilePosc p, Entity e, org.joml.Vector3d v) {
        if (view) { super.onEntityInside(w, p, e, v); return; }
        net.minecraft.core.util.phys.Vec3 t = net.minecraft.core.util.phys.Vec3.getPermanentVec3(v.x, v.y, v.z);
        velocityToAddToEntity(w, p.x(), p.y(), p.z(), e, t);
        v.set(t.x, t.y, t.z);
    }
    @Override public void triggerEvent(World w, TilePosc p, int a, int b) { if (view) super.triggerEvent(w, p, a, b); else playBlock(w, p.x(), p.y(), p.z(), a, b); }
    @Override public int getPistonPushReaction(World w, TilePosc p) { return view ? super.getPistonPushReaction(w, p) : getMobilityFlag(); }
    public Boolean own_ray;
    @Override public net.minecraft.core.util.phys.HitResult collisionRayTrace(World w, TilePosc p, org.joml.Vector3dc a, org.joml.Vector3dc b, boolean sel) {
        if (own_ray == null) own_ray = !view && Beta.overrides(this, Block.class, "collisionRayTrace", World.class, int.class, int.class, int.class, net.minecraft.core.util.phys.Vec3.class, net.minecraft.core.util.phys.Vec3.class);
        if (!own_ray) return super.collisionRayTrace(w, p, a, b, sel);
        MovingObjectPosition m = collisionRayTrace(w, p.x(), p.y(), p.z(), net.minecraft.core.util.phys.Vec3.getPermanentVec3(a.x(), a.y(), a.z()), net.minecraft.core.util.phys.Vec3.getPermanentVec3(b.x(), b.y(), b.z()));
        return m == null ? null : new net.minecraft.core.util.phys.HitResult.Tile(pos(m.blockX, m.blockY, m.blockZ), Side.fromId(Math.max(m.sideHit, 0)), new org.joml.Vector3d(m.hitVec.x, m.hitVec.y, m.hitVec.z));
    }
    @Override public boolean isEmittingSignal(WorldSource w, TilePosc p, Side s) { return view ? super.isEmittingSignal(w, p, s) : isPoweringTo(w, p.x(), p.y(), p.z(), s == null ? 0 : s.id); }
    @Override public boolean isSignalSource() { return view ? super.isSignalSource() : canProvidePower(); }
    @Override public boolean isEmittingDirectSignal(World w, TilePosc p, Side s) { return view ? super.isEmittingDirectSignal(w, p, s) : isIndirectlyPoweringTo(w, p.x(), p.y(), p.z(), s == null ? 0 : s.id); }
    @Override public boolean isSolidRender() { return view ? super.isSolidRender() : isOpaqueCube(); }
    @Override public boolean isCubeShaped() { return view ? super.isCubeShaped() : renderAsNormalBlock(); }
    @Override public AABBdc getBoundsFromState(WorldSource w, TilePosc p) {
        if (view) return super.getBoundsFromState(w, p);
        setBlockBoundsBasedOnState(w, p.x(), p.y(), p.z());
        return new AABBd(minX, minY, minZ, maxX, maxY, maxZ);
    }
    @Override public AABBdc getBounds() { return view ? super.getBounds() : new AABBd(minX, minY, minZ, maxX, maxY, maxZ); }
    @Override public AABBdc getCollisionAABB(WorldSource w, TilePosc p) {
        if (view || !(w instanceof World)) return super.getCollisionAABB(w, p);
        AABB b = getCollisionBoundingBoxFromPool((World) w, p.x(), p.y(), p.z());
        return b == null ? null : new AABBd(b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ);
    }
    @Override public AABBdc getSelectionAABB(WorldSource w, TilePosc p) {
        if (view || !(w instanceof World)) return super.getSelectionAABB(w, p);
        AABB b = getSelectedBoundingBoxFromPool((World) w, p.x(), p.y(), p.z());
        return b == null ? super.getSelectionAABB(w, p) : new AABBd(b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ);
    }
    @SuppressWarnings({"rawtypes", "unchecked"})
    @Override public void getCollisionAABBs(World w, TilePosc p, AABBdc box, List<AABBdc> out) {
        if (view) { super.getCollisionAABBs(w, p, box, out); return; }
        ArrayList got = new ArrayList();
        getCollidingBoundingBoxes(w, p.x(), p.y(), p.z(), SWorld.bb(box), got);
        for (Object o : got) if (o instanceof AABB) { AABB b = (AABB) o; out.add(new AABBd(b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ)); }
    }

    @Override public void dropWithCause(World w, EnumDropCause cause, TilePosc p, int data, TileEntity te, Player pl) {
        if (view) { super.dropWithCause(w, cause, p, data, te, pl); return; }
        if (w.isClientSide || cause == EnumDropCause.IMPROPER_TOOL) return;
        if (cause == EnumDropCause.PICK_BLOCK || cause == EnumDropCause.SILK_TOUCH) { super.dropWithCause(w, cause, p, data, te, pl); return; }
        if (pl != null && cause == EnumDropCause.PROPER_TOOL) harvestBlock(w, pl, p.x(), p.y(), p.z(), data);
        else dropBlockAsItemWithChance(w, p.x(), p.y(), p.z(), data, cause == EnumDropCause.EXPLOSION ? 0.3F : 1.0F);
    }
    @Override public ItemStack[] getBreakResult(World w, EnumDropCause cause, int data, TileEntity te) {
        if (view || cause == EnumDropCause.PICK_BLOCK || cause == EnumDropCause.SILK_TOUCH) return super.getBreakResult(w, cause, data, te);
        if (cause == EnumDropCause.IMPROPER_TOOL) return null;
        Random r = w != null ? w.rand : new Random();
        int n = quantityDropped(data, r), id = idDropped(data, r);
        if (n <= 0 || id <= 0) return null;
        ItemStack s = SItemStack.make(id, n, damageDropped(data));
        return s == null ? null : new ItemStack[]{s};
    }
}
