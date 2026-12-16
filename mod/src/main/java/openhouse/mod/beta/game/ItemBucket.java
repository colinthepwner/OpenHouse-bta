package openhouse.mod.beta.game;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.util.phys.HitResult;
import net.minecraft.core.world.World;
import openhouse.mod.beta.SItemStack;
import openhouse.mod.beta.SWorld;

public class ItemBucket extends Item {
    public int isFull;
    public ItemBucket(int id, int full) { super(id); setMaxStackSize(1); isFull = full; }
    @Override protected void view(int beta) { super.view(beta); isFull = beta == 326 ? Block.waterMoving.blockID : beta == 327 ? Block.lavaMoving.blockID : beta == 335 ? -1 : 0; }

    @Override public ItemStack onItemRightClick(ItemStack s, World w, Player p) {
        HitResult at = p.rayCast(5.0, 1.0F, isFull == 0, false, false);
        if (!(at instanceof HitResult.Tile)) return s;
        HitResult.Tile t = (HitResult.Tile) at;
        int x = t.tilePos.x(), y = t.tilePos.y(), z = t.tilePos.z();
        if (isFull == 0) {
            if (SWorld.getBlockMetadata(w, x, y, z) != 0) return s;
            Material m = SWorld.getBlockMaterial(w, x, y, z);
            if (m != Material.water && m != Material.lava) return s;
            SWorld.setBlockWithNotify(w, x, y, z, 0);
            return SItemStack.make(m == Material.water ? 326 : 327, 1, 0);
        }
        if (isFull < 0) return SItemStack.make(325, 1, 0);
        switch (t.side.id) { case 0: y--; break; case 1: y++; break; case 2: z--; break; case 3: z++; break; case 4: x--; break; case 5: x++; break; }
        if (!SWorld.isAirBlock(w, x, y, z) && SWorld.getBlockMaterial(w, x, y, z).isSolid()) return s;
        if (WorldProvider.of(w).isHellWorld && isFull == Block.waterMoving.blockID) {
            SWorld.playSoundEffect(w, x + 0.5, y + 0.5, z + 0.5, "random.fizz", 0.5F, 2.6F + (w.rand.nextFloat() - w.rand.nextFloat()) * 0.8F);
            for (int i = 0; i < 8; i++) SWorld.spawnParticle(w, "largesmoke", x + Math.random(), y + Math.random(), z + Math.random(), 0.0, 0.0, 0.0);
        } else SWorld.setBlockAndMetadataWithNotify(w, x, y, z, isFull, 0);
        return SItemStack.make(325, 1, 0);
    }
}
