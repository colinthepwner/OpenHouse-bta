package openhouse.mod.beta.ml;

import net.minecraft.core.entity.player.Player;

public abstract class BaseModMp extends BaseMod {

    public final int getId() { return toString().hashCode(); }
    @Override public void ModsLoaded() { ModLoaderMp.Init(); }

    public void HandlePacket(Packet230ModLoader p) { }
    public void HandleTileEntityPacket(int x, int y, int z, int type, int[] ints, float[] floats, String[] strings) { }

    public void HandlePacket(Packet230ModLoader p, Player from) { }
    public void HandleLogin(Player p) { }
    public void HandleSendKey(Player p, int key) { }
    public boolean hasClientSide() { return true; }
}
