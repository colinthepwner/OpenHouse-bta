package openhouse.mod.beta.game;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.world.World;
import openhouse.mod.beta.Beta;
import openhouse.mod.beta.client.MpClient;

public class NetClientHandler extends NetHandler {
    @Override public boolean isServerHandler() { return false; }
    public void addToSendQueue(Packet p) { if (!Beta.server()) MpClient.send(p); }
    public void disconnect() { if (!Beta.server()) MpClient.hang_up(); }
    public Entity getEntityByID(int id) {
        World w = Minecraft.theMinecraft.field_2804;
        if (w != null) for (Entity e : w.entities) if (e.id == id) return e;
        return null;
    }
}
