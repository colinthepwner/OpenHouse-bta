package openhouse.mod.beta.game;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.IArmorWearing;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.enums.HumanArmorShape;
import net.minecraft.core.item.IArmorItem;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.item.material.ArmorMaterial;
import net.minecraft.core.util.collection.NamespaceID;
import net.minecraft.core.util.helper.DamageType;
import net.minecraft.core.world.World;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ItemArmor extends Item implements IArmorItem<HumanArmorShape> {
    public static int[] damageReduceAmountArray = { 3, 8, 6, 3 }, maxDamageArray = { 11, 16, 15, 13 };
    public int armorLevel, armorType, damageReduceAmount, renderIndex;

    public ItemArmor(int id, int level, int render, int type) {
        super(id);
        armorLevel = level; armorType = type; renderIndex = render;
        damageReduceAmount = damageReduceAmountArray[type];
        setMaxDamage(maxDamageArray[type] * 3 << level);
        setMaxStackSize(1);
    }
    public ItemArmor(int id) { super(id); }
    @Override protected void view(int beta) {
        super.view(beta);
        armorType = ((IArmorItem<?>) van).getArmorShape().getSlotIndex();

        int set = beta >= 298 && beta <= 317 ? (beta - 298) / 4 : 3;
        armorLevel = set == 4 ? 1 : set; renderIndex = set;
        damageReduceAmount = damageReduceAmountArray[armorType];
    }

    public static final List<String> LOOKS = Collections.synchronizedList(new ArrayList<>(java.util.Arrays.asList("minecraft:cloth", "minecraft:chain", "minecraft:iron", "minecraft:diamond", "minecraft:gold")));
    public static final Map<Integer, ArmorMaterial> MATS = Collections.synchronizedMap(new HashMap<>());
    public static int add_look(String ns, String name) {
        String k = ns + ":" + name;
        synchronized (LOOKS) {
            if (LOOKS.contains(k)) return LOOKS.indexOf(k);
            LOOKS.add(k);
            return LOOKS.size() - 1;
        }
    }
    static ArmorMaterial mat(int look) {
        return MATS.computeIfAbsent(look, k -> {
            String n = k >= 0 && k < LOOKS.size() ? LOOKS.get(k) : LOOKS.get(0);
            int c = n.indexOf(':');
            ArmorMaterial m = new ArmorMaterial(NamespaceID.getPermanent(n.substring(0, c), n.substring(c + 1)), 200);
            for (DamageType t : DamageType.values()) m.withProtectionPercentage(t, 80.0F);

            try {
                Field f = ArmorMaterial.class.getDeclaredField("ARMOR_MATERIALS");
                f.setAccessible(true);
                ((List<?>) f.get(null)).remove(m);
            } catch (ReflectiveOperationException e) { openhouse.mod.beta.Beta.log_once("armor list: " + e); }
            return m;
        });
    }

    @Override public ArmorMaterial getArmorMaterial() { return mat(renderIndex); }
    @Override public HumanArmorShape getArmorShape() { return HumanArmorShape.values()[armorType & 3]; }
    @Override public int armorPieceProtection() { return damageReduceAmount; }
    @Override public net.minecraft.core.item.Item asItem() { return this; }

    @Override public ItemStack onUse(ItemStack s, World w, Player p) {
        ItemStack r = super.onUse(s, w, p);
        if (r != s || own_use()) return r;
        ItemStack was = p.getItemInArmorSlot(getArmorShape());
        p.setItemInArmorSlot(getArmorShape(), s);
        return was;
    }
    private boolean own_use() {
        try { return getClass().getMethod("onItemRightClick", ItemStack.class, World.class, Player.class).getDeclaringClass() != Item.class; }
        catch (NoSuchMethodException e) { return false; }
    }

    public static float soak(Player who, DamageType t) {
        int sum = 0, left = 0, max = 0;
        float bta = 0.0F;
        for (HumanArmorShape h : HumanArmorShape.values()) {
            ItemStack s = who.getItemInArmorSlot(h);
            if (s == null || !(s.getItem() instanceof ItemArmor)) continue;
            ItemArmor a = (ItemArmor) s.getItem();
            sum += a.damageReduceAmount;
            left += Math.max(s.getMaxDamage() - s.getMetadata(), 0);
            max += s.getMaxDamage();
            bta += a.getArmorMaterial().getProtection(t) * a.getArmorPieceProtectionPercentage();
        }
        return max == 0 ? 0.0F : ((sum - 1) * left / max + 1) / 25.0F - bta;
    }

    public static void wear(Player who, int hit, int took) {
        for (HumanArmorShape h : HumanArmorShape.values()) {
            ItemStack s = who.getItemInArmorSlot(h);
            if (s == null || !(s.getItem() instanceof ItemArmor) || hit <= took) continue;
            s.damageItem(hit - took, who);
            if (s.stackSize <= 0) who.setItemInArmorSlot(h, null);
        }
    }
}
