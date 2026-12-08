package openhouse.mod;

public final class ShareIds {
    private ShareIds() { }

    public static String list() {
        StringBuilder ids = new StringBuilder();
        net.minecraft.core.item.Item[] its = net.minecraft.core.item.Item.itemsList;
        if (its != null) for (net.minecraft.core.item.Item it : its) if (it != null && it.namespaceID != null) ids.append(it.namespaceID).append(' ').append(it.id).append('\n');
        net.minecraft.core.block.Block<?>[] bls = net.minecraft.core.block.Blocks.blocksList;
        if (bls != null) for (net.minecraft.core.block.Block<?> bl : bls) if (bl != null && bl.namespaceId() != null) ids.append(bl.namespaceId()).append(' ').append(bl.id()).append('\n');
        return ids.length() == 0 ? null : ids.toString();
    }
}
