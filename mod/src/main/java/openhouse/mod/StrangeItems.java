package openhouse.mod;

import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.net.packet.Packet;
import net.minecraft.core.net.packet.PacketAddItemEntity;
import net.minecraft.core.net.packet.PacketAddPainting;
import net.minecraft.core.net.packet.PacketAddPlayer;
import net.minecraft.core.net.packet.PacketContainerSetContent;
import net.minecraft.core.net.packet.PacketContainerSetSlot;
import net.minecraft.core.net.packet.PacketSetEquippedItem;

public final class StrangeItems {
    private StrangeItems() { }
    private static boolean off, said;

    static boolean none(int id) {
        if (id <= 0 || id < Item.itemsList.length && Item.itemsList[id] != null) return false;
        if (!said) { said = true; System.out.println("[openhouse] the server has items this game doesn't know (" + id + "), they show as nothing"); }
        return true;
    }
    static ItemStack clean(ItemStack s) { return s != null && none(s.itemID) ? null : s; }

    public static boolean pass(Packet p) {
        if (off) return true;
        try { return look(p); } catch (LinkageError e) { off = true; return true; }
    }
    private static boolean look(Packet p) {
        if (p instanceof PacketContainerSetContent) {
            PacketContainerSetContent c = (PacketContainerSetContent) p;
            c.carriedItem = clean(c.carriedItem);
            for (int i = 0; c.stackList != null && i < c.stackList.length; i++) c.stackList[i] = clean(c.stackList[i]);
        } else if (p instanceof PacketContainerSetSlot) ((PacketContainerSetSlot) p).myItemStack = clean(((PacketContainerSetSlot) p).myItemStack);
        else if (p instanceof PacketAddItemEntity) return !none(((PacketAddItemEntity) p).itemID);
        else if (p instanceof PacketAddPlayer) { if (none(((PacketAddPlayer) p).currentItem)) ((PacketAddPlayer) p).currentItem = 0; }
        else if (p instanceof PacketAddPainting) { if (none(((PacketAddPainting) p).itemID)) ((PacketAddPainting) p).itemID = 0; }
        else if (p instanceof PacketSetEquippedItem) return !none(((PacketSetEquippedItem) p).itemID);
        return true;
    }
}
