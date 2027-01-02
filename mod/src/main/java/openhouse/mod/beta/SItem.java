package openhouse.mod.beta;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.world.World;
import openhouse.mod.beta.game.Block;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;

public final class SItem {
    private SItem() { }

    public static Item make(int id) { return new openhouse.mod.beta.game.Item(id); }
    public static Item item(int beta) {

        if (beta == 326 || beta == 327 || beta == 335) return bucket(beta);
        int t = Beta.item_to_bta(beta);
        return t > 0 && t < Item.itemsList.length ? Item.itemsList[t] : null;
    }

    static final java.util.Map<Integer, Item> WAS = new java.util.HashMap<>();
    public static final java.util.Map<Item, Item> INSTEAD = new java.util.IdentityHashMap<>();
    public static void was(int beta, Item van) { WAS.putIfAbsent(beta, van); }

    public static synchronized boolean just_his(int beta, Item it) { return !WAS.containsKey(beta) && (list == null || beta < 0 || beta >= list.length || list[beta] == it); }
    public static void set_static(Item it) {
        Item v = it instanceof openhouse.mod.beta.game.Item ? WAS.get(((openhouse.mod.beta.game.Item) it).shiftedIndex) : null;
        if (v != null) INSTEAD.put(v, it);
    }

    static Item[] list;
    public static java.util.Random get_itemRand() { return openhouse.mod.beta.game.Item.itemRand; }
    public static synchronized Item[] get_itemsList() {
        if (list == null) {
            list = new Item[32000];
            for (int i = 0; i < list.length; i++) list[i] = item(i);
        }
        return list;
    }
    public static synchronized void put(int beta, Item it) { if (list != null && beta >= 0 && beta < list.length) list[beta] = it; }

    public static int get_shiftedIndex(Item it) { return it == null ? -1 : it instanceof openhouse.mod.beta.game.Item ? ((openhouse.mod.beta.game.Item) it).shiftedIndex : Beta.item_to_beta(it.id); }
    public static int get_maxStackSize(Item it) { return it.getItemStackLimit(null); }
    public static void set_maxStackSize(Item it, int n) { it.setMaxStackSize(n); }
    public static int get_iconIndex(Item it) { return it instanceof openhouse.mod.beta.game.Item ? ((openhouse.mod.beta.game.Item) it).iconIndex : icon(get_shiftedIndex(it)); }
    public static void set_iconIndex(Item it, int i) { setIconIndex(it, i); }

    public static Item setIconIndex(Item it, int i) { if (it instanceof openhouse.mod.beta.game.Item) ((openhouse.mod.beta.game.Item) it).setIconIndex(i); return it; }
    public static Item setIconCoord(Item it, int x, int y) { if (it instanceof openhouse.mod.beta.game.Item) ((openhouse.mod.beta.game.Item) it).setIconCoord(x, y); return it; }
    static openhouse.mod.beta.game.Item own(Item it) { return it instanceof openhouse.mod.beta.game.Item ? (openhouse.mod.beta.game.Item) it : null; }

    public static int getHealAmount(Item it) {
        if (it instanceof openhouse.mod.beta.game.ItemFood) return ((openhouse.mod.beta.game.ItemFood) it).getHealAmount();
        return it instanceof net.minecraft.core.item.ItemFood ? ((net.minecraft.core.item.ItemFood) it).getHealAmount(new net.minecraft.core.item.ItemStack(it)) : 0;
    }
    public static boolean getIsWolfsFavoriteMeat(Item it) {
        if (it instanceof openhouse.mod.beta.game.ItemFood) return ((openhouse.mod.beta.game.ItemFood) it).getIsWolfsFavoriteMeat();
        return it instanceof net.minecraft.core.item.ItemFood && ((net.minecraft.core.item.ItemFood) it).getIsWolfsFavoriteMeat();
    }
    public static int getIconFromDamage(Item it, int d) { return it instanceof openhouse.mod.beta.game.Item ? ((openhouse.mod.beta.game.Item) it).getIconFromDamage(d) : icon(get_shiftedIndex(it)); }
    public static int getIconIndex(Item it, ItemStack s) { return getIconFromDamage(it, s == null ? 0 : SItemStack.get_itemDamage(s)); }

    public static Item setMaxStackSize(Item it, int n) { return it.setMaxStackSize(n); }

    public static boolean onItemUse(Item it, ItemStack s, Player p, World w, int x, int y, int z, int side) {
        if (own(it) != null) return own(it).onItemUse(s, p, w, x, y, z, side);
        net.minecraft.core.util.helper.Side sd = net.minecraft.core.util.helper.Side.fromId(side);
        return it.onUseOnBlock(s, w, p, new net.minecraft.core.world.pos.TilePos(x, y, z), sd, 0.5, 0.5);
    }
    public static ItemStack onItemRightClick(Item it, ItemStack s, World w, Player p) { return own(it) != null ? own(it).onItemRightClick(s, w, p) : it.onUse(s, w, p); }
    public static float getStrVsBlock(Item it, ItemStack s, Block b) { return b == null ? 1.0F : own(it) != null ? own(it).getStrVsBlock(s, b) : it.getStrVsBlock(s, b.block); }
    public static boolean canHarvestBlock(Item it, Block b) {
        if (b == null) return false;
        if (own(it) != null) return own(it).canHarvestBlock(b);
        return net.minecraft.core.item.Item.itemsList[it.id] == it && it.canHarvestBlock(new ItemStack(it), null, b.block) || Picks.can(it, b);
    }
    public static int getDamageVsEntity(Item it, Entity e) { return own(it) != null ? own(it).getDamageVsEntity(e) : it.getDamageVsEntity(new ItemStack(it), e); }
    public static boolean hitEntity(Item it, ItemStack s, Mob hit, Mob by) { return it.hitEntity(s, hit, by); }
    public static boolean onBlockDestroyed(Item it, ItemStack s, int id, int x, int y, int z, Mob m) {
        if (own(it) != null) return own(it).onBlockDestroyed(s, id, x, y, z, m);
        net.minecraft.core.block.Block<?> b = Beta.bta_block(Beta.to_bta(id, 0));
        return b != null && m != null && it.onBlockDestroyed(s, m.world, m, b, new net.minecraft.core.world.pos.TilePos(x, y, z), net.minecraft.core.util.helper.Side.TOP);
    }
    public static void saddleEntity(Item it, ItemStack s, Mob m) { if (own(it) != null) own(it).saddleEntity(s, m); }
    public static void onUpdate(Item it, ItemStack s, World w, Entity e, int slot, boolean held) { it.inventoryTick(s, w, e, slot, held); }
    public static void onCreated(Item it, ItemStack s, World w, Player p) { it.onCraftedBy(s, w, p); }
    public static int getPlacedBlockMetadata(Item it, int d) { return own(it) != null ? own(it).getPlacedBlockMetadata(d) : it.id < net.minecraft.core.block.Blocks.blocksList.length ? d : 0; }
    public static int getColorFromDamage(Item it, int d) { return own(it) != null ? own(it).getColorFromDamage(d) : 0xFFFFFF; }
    public static boolean isFull3D(Item it) { return own(it) != null ? own(it).isFull3D() : kind(it, "ItemTool") || kind(it, "ItemSword") || kind(it, "ItemHoe"); }
    public static boolean get_bFull3D(Item it) { return isFull3D(it); }
    public static boolean shouldRotateAroundWhenRendering(Item it) { return own(it) != null && own(it).shouldRotateAroundWhenRendering(); }
    public static boolean getHasSubtypes(Item it) { return it.getHasSubtypes(); }
    public static String getItemNameIS(Item it, ItemStack s) { return own(it) != null ? own(it).getItemNameIS(s) : it.getLanguageKey(s); }
    public static String getStatName(Item it) { return getItemName(it) + ".name"; }
    public static Item setMaxDamage(Item it, int d) { if (own(it) != null) own(it).setMaxDamage(d); else Beta.gap("setMaxDamage on " + it.getKey()); return it; }
    public static Item setHasSubtypes(Item it, boolean b) { if (own(it) != null) own(it).setHasSubtypes(b); return it; }
    public static Item setFull3D(Item it) { if (own(it) != null) own(it).setFull3D(); return it; }
    public static void set_bFull3D(Item it, boolean b) { if (own(it) != null) own(it).bFull3D = b; }
    public static Item setItemName(Item it, String n) { if (it instanceof openhouse.mod.beta.game.Item) ((openhouse.mod.beta.game.Item) it).setItemName(n); return it; }
    public static int getItemStackLimit(Item it) { return it.getItemStackLimit(null); }
    public static int getMaxDamage(Item it) { return it.getMaxDamage(); }
    public static boolean isDamagable(Item it) { return it.getMaxDamage() > 0; }
    public static String getItemName(Item it) { return own(it) != null ? own(it).getItemName() : it.getKey(); }
    public static boolean hasContainerItem(Item it) { return it.hasContainerItem(); }
    public static Item getContainerItem(Item it) { return it.getContainerItem(); }
    public static Item setContainerItem(Item it, Item c) { return it.setContainerItem(c); }

    static final java.util.Map<String, openhouse.mod.beta.game.Item> VIEWS = new java.util.concurrent.ConcurrentHashMap<>();
    static Class<?> kind_class(String kind) {
        try { return Class.forName(Beta.GAME + kind); } catch (ClassNotFoundException e) { throw new NoClassDefFoundError(kind); }
    }
    public static boolean is(Object o, String kind) {
        if (o == null) return false;
        if (o instanceof openhouse.mod.beta.game.Item) return kind_class(kind).isInstance(o);
        return o instanceof Item && kind((Item) o, kind);
    }

    public static Object as(Object o, String kind) {
        if (!(o instanceof Item) || o instanceof openhouse.mod.beta.game.Item || !kind((Item) o, kind)) return o;
        return view((Item) o, get_shiftedIndex((Item) o));
    }
    static boolean kind(Item it, String kind) { return kind_class(kind).isAssignableFrom(kind_of(it)); }
    static Item view(Item it) { return view(it, get_shiftedIndex(it)); }
    static Item view(Item it, int beta) {
        return VIEWS.computeIfAbsent(it.id + ":" + beta, k -> openhouse.mod.beta.game.Item.view_of(beta == 326 || beta == 327 || beta == 335 ? openhouse.mod.beta.game.ItemBucket.class : kind_of(it), it, beta, icon(beta)));
    }
    static Item bucket(int beta) { return view(net.minecraft.core.item.Items.BUCKET_IRON, beta); }
    static Class<? extends openhouse.mod.beta.game.Item> kind_of(Item it) {
        int b = Beta.item_to_beta(it.id);
        if (it.id < net.minecraft.core.block.Blocks.blocksList.length) switch (b) {
            case 6: return openhouse.mod.beta.game.ItemSapling.class;
            case 17: return openhouse.mod.beta.game.ItemLog.class;
            case 18: return openhouse.mod.beta.game.ItemLeaves.class;
            case 29: case 33: return openhouse.mod.beta.game.ItemPiston.class;
            case 35: return openhouse.mod.beta.game.ItemCloth.class;
            case 44: return openhouse.mod.beta.game.ItemSlab.class;
            default: return openhouse.mod.beta.game.ItemBlock.class;
        }

        if (it instanceof net.minecraft.core.item.tool.ItemToolPickaxe) return openhouse.mod.beta.game.ItemPickaxe.class;
        if (it instanceof net.minecraft.core.item.tool.ItemToolAxe) return openhouse.mod.beta.game.ItemAxe.class;
        if (it instanceof net.minecraft.core.item.tool.ItemToolShovel) return openhouse.mod.beta.game.ItemSpade.class;
        if (it instanceof net.minecraft.core.item.tool.ItemToolSword) return openhouse.mod.beta.game.ItemSword.class;
        if (it instanceof net.minecraft.core.item.tool.ItemToolHoe) return openhouse.mod.beta.game.ItemHoe.class;
        if (it instanceof net.minecraft.core.item.IArmorItem && ((net.minecraft.core.item.IArmorItem<?>) it).getArmorShape() instanceof net.minecraft.core.enums.HumanArmorShape) return openhouse.mod.beta.game.ItemArmor.class;
        switch (b) {
            case 259: return openhouse.mod.beta.game.ItemFlintAndSteel.class;
            case 261: return openhouse.mod.beta.game.ItemBow.class;
            case 263: return openhouse.mod.beta.game.ItemCoal.class;
            case 282: return openhouse.mod.beta.game.ItemSoup.class;
            case 295: return openhouse.mod.beta.game.ItemSeeds.class;
            case 321: return openhouse.mod.beta.game.ItemPainting.class;
            case 323: return openhouse.mod.beta.game.ItemSign.class;
            case 324: case 330: return openhouse.mod.beta.game.ItemDoor.class;
            case 325: return openhouse.mod.beta.game.ItemBucket.class;
            case 328: case 342: case 343: return openhouse.mod.beta.game.ItemMinecart.class;
            case 329: return openhouse.mod.beta.game.ItemSaddle.class;
            case 331: return openhouse.mod.beta.game.ItemRedstone.class;
            case 332: return openhouse.mod.beta.game.ItemSnowball.class;
            case 333: return openhouse.mod.beta.game.ItemBoat.class;
            case 338: case 354: case 356: return openhouse.mod.beta.game.ItemReed.class;
            case 344: return openhouse.mod.beta.game.ItemEgg.class;
            case 346: return openhouse.mod.beta.game.ItemFishingRod.class;
            case 351: return openhouse.mod.beta.game.ItemDye.class;
            case 355: return openhouse.mod.beta.game.ItemBed.class;
            case 357: return openhouse.mod.beta.game.ItemCookie.class;
            case 358: return openhouse.mod.beta.game.ItemMap.class;
            case 359: return openhouse.mod.beta.game.ItemShears.class;
            case 2256: case 2257: return openhouse.mod.beta.game.ItemRecord.class;
        }
        if (it instanceof net.minecraft.core.item.ItemFood && !(it instanceof net.minecraft.core.item.ItemBucket)) return openhouse.mod.beta.game.ItemFood.class;
        return openhouse.mod.beta.game.Item.class;
    }

    static final int[][] ICONS = {{256, 82},{257, 98},{258, 114},{259, 5},{260, 10},{261, 21},{262, 37},{263, 7},{264, 55},{265, 23},{266, 39},{267, 66},{268, 64},{269, 80},{270, 96},{271, 112},{272, 65},{273, 81},{274, 97},{275, 113},{276, 67},{277, 83},{278, 99},{279, 115},{280, 53},{281, 71},{282, 72},{283, 68},{284, 84},{285, 100},{286, 116},{287, 8},{288, 24},{289, 40},{290, 128},{291, 129},{292, 130},{293, 131},{294, 132},{295, 9},{296, 25},{297, 41},{298, 0},{299, 16},{300, 32},{301, 48},{302, 1},{303, 17},{304, 33},{305, 49},{306, 2},{307, 18},{308, 34},{309, 50},{310, 3},{311, 19},{312, 35},{313, 51},{314, 4},{315, 20},{316, 36},{317, 52},{318, 6},{319, 87},{320, 88},{321, 26},{322, 11},{323, 42},{324, 43},{325, 74},{326, 75},{327, 76},{328, 135},{329, 104},{330, 44},{331, 56},{332, 14},{333, 136},{334, 103},{335, 77},{336, 22},{337, 57},{338, 27},{339, 58},{340, 59},{341, 30},{342, 151},{343, 167},{344, 12},{345, 54},{346, 69},{347, 70},{348, 73},{349, 89},{350, 90},{351, 78},{352, 28},{353, 13},{354, 29},{355, 45},{356, 86},{357, 92},{358, 60},{359, 93},{2256, 240},{2257, 241}};
    static int icon(int beta) { for (int[] r : ICONS) if (r[0] == beta) return r[1]; return 0; }

    public static Item get_shovelSteel() { return item(256); }
    public static Item get_pickaxeSteel() { return item(257); }
    public static Item get_axeSteel() { return item(258); }
    public static Item get_flintAndSteel() { return item(259); }
    public static Item get_appleRed() { return item(260); }
    public static Item get_bow() { return item(261); }
    public static Item get_arrow() { return item(262); }
    public static Item get_coal() { return item(263); }
    public static Item get_diamond() { return item(264); }
    public static Item get_ingotIron() { return item(265); }
    public static Item get_ingotGold() { return item(266); }
    public static Item get_swordSteel() { return item(267); }
    public static Item get_swordWood() { return item(268); }
    public static Item get_shovelWood() { return item(269); }
    public static Item get_pickaxeWood() { return item(270); }
    public static Item get_axeWood() { return item(271); }
    public static Item get_swordStone() { return item(272); }
    public static Item get_shovelStone() { return item(273); }
    public static Item get_pickaxeStone() { return item(274); }
    public static Item get_axeStone() { return item(275); }
    public static Item get_swordDiamond() { return item(276); }
    public static Item get_shovelDiamond() { return item(277); }
    public static Item get_pickaxeDiamond() { return item(278); }
    public static Item get_axeDiamond() { return item(279); }
    public static Item get_stick() { return item(280); }
    public static Item get_bowlEmpty() { return item(281); }
    public static Item get_bowlSoup() { return item(282); }
    public static Item get_swordGold() { return item(283); }
    public static Item get_shovelGold() { return item(284); }
    public static Item get_pickaxeGold() { return item(285); }
    public static Item get_axeGold() { return item(286); }
    public static Item get_silk() { return item(287); }
    public static Item get_feather() { return item(288); }
    public static Item get_gunpowder() { return item(289); }
    public static Item get_hoeWood() { return item(290); }
    public static Item get_hoeStone() { return item(291); }
    public static Item get_hoeSteel() { return item(292); }
    public static Item get_hoeDiamond() { return item(293); }
    public static Item get_hoeGold() { return item(294); }
    public static Item get_seeds() { return item(295); }
    public static Item get_wheat() { return item(296); }
    public static Item get_bread() { return item(297); }
    public static Item get_helmetLeather() { return item(298); }
    public static Item get_plateLeather() { return item(299); }
    public static Item get_legsLeather() { return item(300); }
    public static Item get_bootsLeather() { return item(301); }
    public static Item get_helmetChain() { return item(302); }
    public static Item get_plateChain() { return item(303); }
    public static Item get_legsChain() { return item(304); }
    public static Item get_bootsChain() { return item(305); }
    public static Item get_helmetSteel() { return item(306); }
    public static Item get_plateSteel() { return item(307); }
    public static Item get_legsSteel() { return item(308); }
    public static Item get_bootsSteel() { return item(309); }
    public static Item get_helmetDiamond() { return item(310); }
    public static Item get_plateDiamond() { return item(311); }
    public static Item get_legsDiamond() { return item(312); }
    public static Item get_bootsDiamond() { return item(313); }
    public static Item get_helmetGold() { return item(314); }
    public static Item get_plateGold() { return item(315); }
    public static Item get_legsGold() { return item(316); }
    public static Item get_bootsGold() { return item(317); }
    public static Item get_flint() { return item(318); }
    public static Item get_porkRaw() { return item(319); }
    public static Item get_porkCooked() { return item(320); }
    public static Item get_painting() { return item(321); }
    public static Item get_appleGold() { return item(322); }
    public static Item get_sign() { return item(323); }
    public static Item get_doorWood() { return item(324); }
    public static Item get_bucketEmpty() { return item(325); }
    public static Item get_bucketWater() { return item(326); }
    public static Item get_bucketLava() { return item(327); }
    public static Item get_minecartEmpty() { return item(328); }
    public static Item get_saddle() { return item(329); }
    public static Item get_doorSteel() { return item(330); }
    public static Item get_redstone() { return item(331); }
    public static Item get_snowball() { return item(332); }
    public static Item get_boat() { return item(333); }
    public static Item get_leather() { return item(334); }
    public static Item get_bucketMilk() { return item(335); }
    public static Item get_brick() { return item(336); }
    public static Item get_clay() { return item(337); }
    public static Item get_reed() { return item(338); }
    public static Item get_paper() { return item(339); }
    public static Item get_book() { return item(340); }
    public static Item get_slimeBall() { return item(341); }
    public static Item get_minecartCrate() { return item(342); }
    public static Item get_minecartPowered() { return item(343); }
    public static Item get_egg() { return item(344); }
    public static Item get_compass() { return item(345); }
    public static Item get_fishingRod() { return item(346); }
    public static Item get_pocketSundial() { return item(347); }
    public static Item get_lightStoneDust() { return item(348); }
    public static Item get_fishRaw() { return item(349); }
    public static Item get_fishCooked() { return item(350); }
    public static Item get_dyePowder() { return item(351); }
    public static Item get_bone() { return item(352); }
    public static Item get_sugar() { return item(353); }
    public static Item get_cake() { return item(354); }
    public static Item get_bed() { return item(355); }
    public static Item get_redstoneRepeater() { return item(356); }
    public static Item get_cookie() { return item(357); }
    public static Item get_mapItem() { return item(358); }
    public static Item get_shears() { return item(359); }
    public static Item get_record13() { return item(2256); }
    public static Item get_recordCat() { return item(2257); }

    public static float getStrVsBlock(Item it, ItemStack s, openhouse.mod.beta.game.Block b, int meta) {
        if (it instanceof openhouse.mod.beta.game.Item) return ((openhouse.mod.beta.game.Item) it).getStrVsBlock(s, b, meta);
        return b == null ? 1.0F : it.getStrVsBlock(s, b.block);
    }
}
